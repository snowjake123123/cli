package com.huake.erp.fms.service.filing;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFiling;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingMaterial;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingMaterialFile;
import com.huake.erp.fms.dao.FmsTaxRefundFilingMapper;
import com.huake.erp.fms.dao.FmsTaxRefundFilingMaterialFileMapper;
import com.huake.erp.fms.dao.FmsTaxRefundFilingMaterialMapper;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;
import com.huake.erp.fms.filing.vo.req.FilingMaterialFileDeleteReqVo;
import com.huake.erp.fms.filing.vo.resp.FilingFileItemVo;
import com.huake.erp.fms.filing.vo.resp.FilingMaterialRowsRespVo;
import com.huake.erp.fms.service.workbench.FmsTaxRefundOperationLogService;
import com.huake.erp.fms.workbench.enums.TaxRefundOperationTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.SysFileVo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.entity.SysUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static com.huake.erp.fms.service.filing.FmsTaxRefundFilingMaterialSyncService.FILE_SOURCE_MANUAL;

/**
 * 退税备案库资料服务。
 * 提供资料上传弹框行数据、行上传追加文件、行文件删除与报关资料查看；
 * 行内文件清空后该行回到未上传，备案进度动态计算无需回写。
 *
 * <p>来源同步（file_source=2）的落库时机:由 FmsTaxRefundFilingMaterialTriggerService 的显式
 * 触发点驱动（登记/电子报关单导入/匹配/删除侧，见该类触发点清单）——本服务 materialRows 中的
 * 来源附件变更（订单合同增删等）由 TriggerService 第 4 类触发点实时驱动（分期接入中）。</p>
 *
 * <p>手动上传通过公共文件服务保存文件本体，再在同一事务内写入备案附件和通用文件关联。
 * 通用关联的业务对象为备案附件引用，附件移到其他资料行时仍可沿用该关联。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Slf4j
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.TAX_REFUND_FILING_MANUAL_FILE})
public class FmsTaxRefundFilingMaterialService implements IFileObjService {

    /** 单文件大小上限 20MB */
    private static final long MAX_FILE_SIZE = 20 * 1024 * 1024L;

    /** 允许的扩展名白名单（小写） */
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "jpg", "jpeg", "png", "xls", "xlsx", "doc", "docx");

    @Resource
    private FmsTaxRefundFilingMapper filingMapper;
    @Resource
    private SysUserMapper sysUserMapper;
    @Resource
    private FmsTaxRefundFilingMaterialMapper materialMapper;
    @Resource
    private FmsTaxRefundFilingMaterialSyncService materialSyncService;
    @Resource
    private FmsTaxRefundFilingMaterialFileMapper materialFileMapper;
    @Resource
    private IFileService fileService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private FmsTaxRefundOperationLogService operationLogService;

    /** 文件管理按当前组织查询备案附件所属报关单号。 */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Set.of();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return materialFileMapper.selectList(new LambdaQueryWrapper<FmsTaxRefundFilingMaterialFile>()
                        .select(FmsTaxRefundFilingMaterialFile::getId, FmsTaxRefundFilingMaterialFile::getCustomsNo)
                        .eq(FmsTaxRefundFilingMaterialFile::getOrgId, simpleUser.getOrgId())
                        .eq(FmsTaxRefundFilingMaterialFile::getFileSource, FILE_SOURCE_MANUAL)
                        .in(FmsTaxRefundFilingMaterialFile::getId, ids))
                .stream().map(file -> {
                    FileTypeModel model = new FileTypeModel();
                    model.setObjId(file.getId());
                    model.setCode(file.getCustomsNo());
                    return model;
                }).collect(Collectors.toSet());
    }

    /**
     * 资料上传弹框行数据（单票）
     * @param customsNo 海关编号
     * @return 资料行列表（materialId、materialType、relatedBillType、relatedBillNo、files、最近上传人等）
     */
    @Transactional(rollbackFor = Exception.class)
    public FilingMaterialRowsRespVo materialRows(String customsNo) {
        FilingMaterialRowsRespVo resp = new FilingMaterialRowsRespVo();
        resp.setRows(new ArrayList<>());
        if (StrUtil.isBlank(customsNo)) {
            return resp;
        }
        // 步骤 1:定位主表行
        FmsTaxRefundFiling filing = getFilingByCustomsNo(customsNo);
        if (filing == null || !lockActiveFiling(filing.getId())) {
            return resp;
        }
        List<FmsTaxRefundFilingMaterial> materials = materialSyncService.loadAndEnsureUnlinkedRows(filing);
        materials.sort(Comparator.comparing(FmsTaxRefundFilingMaterial::getMaterialType)
                .thenComparing(FmsTaxRefundFilingMaterial::getManualFlag)
                .thenComparing(FmsTaxRefundFilingMaterial::getId));
        List<FmsTaxRefundFilingMaterialFile> materialFiles = materialFileMapper.selectList(
                new LambdaQueryWrapper<FmsTaxRefundFilingMaterialFile>()
                        .eq(FmsTaxRefundFilingMaterialFile::getOrgId, filing.getOrgId())
                        .in(FmsTaxRefundFilingMaterialFile::getMaterialId,
                                materials.stream().map(FmsTaxRefundFilingMaterial::getId).toList())
                        .orderByAsc(FmsTaxRefundFilingMaterialFile::getUploadTime)
                        .last("FOR UPDATE"));
        Map<Long, List<FmsTaxRefundFilingMaterialFile>> filesByMaterialId = materialFiles.stream()
                .collect(Collectors.groupingBy(FmsTaxRefundFilingMaterialFile::getMaterialId));
        Map<Long, String> uploaderNames = loadUploaderNames(materialFiles);
        Map<Long, String> filePaths = loadFilePaths(materialFiles);
        for (FmsTaxRefundFilingMaterial material : materials) {
            FilingMaterialRowsRespVo.Row row = new FilingMaterialRowsRespVo.Row();
            row.setMaterialId(material.getId());
            row.setMaterialType(material.getMaterialType());
            row.setRelatedBillType(material.getRelatedBillType());
            row.setRelatedBillNo(material.getRelatedBillNo());
            row.setManualFlag(material.getManualFlag());
            List<FmsTaxRefundFilingMaterialFile> files = filesByMaterialId
                    .getOrDefault(material.getId(), new ArrayList<>());
            List<FilingMaterialRowsRespVo.FileItem> fileItems = new ArrayList<>(files.size());
            for (FmsTaxRefundFilingMaterialFile file : files) {
                FilingMaterialRowsRespVo.FileItem item = new FilingMaterialRowsRespVo.FileItem();
                item.setMaterialFileId(file.getId());
                item.setFileId(file.getFileId());
                item.setFileName(file.getFileName());
                item.setFilePath(filePaths.get(file.getFileId()));
                item.setUploadTime(file.getUploadTime());
                item.setUploadByName(uploadName(file, uploaderNames));
                fileItems.add(item);
            }
            row.setFiles(fileItems);
            // 行内最近一次上传（取行内最新上传时间/上传人）
            Optional<FmsTaxRefundFilingMaterialFile> latest = files.stream()
                    .filter(file -> file.getUploadTime() != null)
                    .max(Comparator.comparing(FmsTaxRefundFilingMaterialFile::getUploadTime));
            latest.ifPresent(latestFile -> {
                row.setLastUploadTime(latestFile.getUploadTime());
                row.setLastUploadByName(uploadName(latestFile, uploaderNames));
            });
            resp.getRows().add(row);
        }
        return resp;
    }

    /** 校验备案资料行及上传文件，追加一条附件引用。 */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void materialUpload(Long materialId, MultipartFile file) {
        if (materialId == null || file == null || file.isEmpty()) {
            throw new ServiceException(FmsErrorCode.E74211, "资料行或上传文件为空");
        }
        // 行存在校验（逻辑删过滤）
        FmsTaxRefundFilingMaterial material = materialMapper.selectById(materialId);
        if (material == null || !lockActiveFiling(material.getFilingId())) {
            throw new ServiceException(FmsErrorCode.E74209);
        }
        material = materialMapper.selectOne(new LambdaQueryWrapper<FmsTaxRefundFilingMaterial>()
                .eq(FmsTaxRefundFilingMaterial::getId, materialId).last("FOR UPDATE"));
        if (material == null) {
            throw new ServiceException(FmsErrorCode.E74209);
        }
        String originalName = StrUtil.nullToEmpty(file.getOriginalFilename());
        String extension = StrUtil.subAfter(originalName, ".", true).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new ServiceException(FmsErrorCode.E74211,
                    "《" + originalName + "》格式不支持（仅支持 pdf/jpg/jpeg/png/xls/xlsx/doc/docx）");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ServiceException(FmsErrorCode.E74211, "《" + originalName + "》超过 20MB 大小限制");
        }
        String fileHash;
        try (InputStream input = file.getInputStream()) {
            fileHash = DigestUtil.md5Hex(input);
        } catch (IOException e) {
            throw new ServiceException(FmsErrorCode.E74211, "无法读取 " + originalName);
        }
        // 取得备案锁后读取已提交的附件引用，避免并发上传漏判。
        if (materialFileMapper.selectDuplicateFileId(material.getOrgId(), materialId, fileHash) != null) {
            throw new ServiceException(FmsErrorCode.E74211, "当前资料行已有相同内容的文件");
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Integer objType = FileObjTypeEnum.TAX_REFUND_FILING_MANUAL_FILE.getObjType();
        List<SysFileVo> uploadedFiles = fileService.batchUploadFile(
                new MultipartFile[]{file}, objType, null, false,
                simpleUser.getTenantId(), simpleUser.getOrgId(), simpleUser.getUserId(), simpleUser.getRealName());
        if (CollUtil.isEmpty(uploadedFiles)) {
            throw new ServiceException(FmsErrorCode.E74211, "文件上传结果不完整，请重试");
        }
        SysFileVo uploaded = uploadedFiles.stream()
                .filter(item -> item != null && item.getFileId() != null && fileHash.equals(item.getMd5Code()))
                .findFirst()
                .orElseThrow(() -> new ServiceException(FmsErrorCode.E74211, "文件上传结果不完整，请重试"));

        FmsTaxRefundFilingMaterialFile materialFile = new FmsTaxRefundFilingMaterialFile();
        materialFile.setOrgId(material.getOrgId());
        materialFile.setMaterialId(material.getId());
        materialFile.setFilingId(material.getFilingId());
        materialFile.setCustomsNo(material.getCustomsNo());
        materialFile.setMaterialType(material.getMaterialType());
        materialFile.setFileId(uploaded.getFileId());
        materialFile.setFileName(originalName);
        materialFile.setFileSource(FILE_SOURCE_MANUAL);
        materialFile.setUploadBy(simpleUser.getUserId());
        materialFile.setUploadByName(simpleUser.getRealName());
        materialFile.setUploadTime(new Date());
        materialFile.setVersion(1);
        materialFileMapper.insert(materialFile);

        SysFileRelated relation = new SysFileRelated();
        relation.setObjType(objType);
        relation.setObjId(materialFile.getId());
        relation.setFileId(materialFile.getFileId());
        relation.setFileName(originalName);
        relation.setObjFileName(originalName);
        relation.setFileBytes(file.getSize());
        relation.setTenantId(simpleUser.getTenantId());
        relation.setOrgId(material.getOrgId());
        relation.setCreateBy(simpleUser.getUserId());
        relation.setCreateTime(materialFile.getUploadTime());
        sysFileRelatedService.saveFileRelated(List.of(relation));
        operationLogService.record(TaxRefundOperationTypeEnum.FILING_FILE_UPLOAD, 1);
    }

    /** 删除备案库引用，资料匹配可重新引入仍有效的来源文件。 */
    @Transactional(rollbackFor = Exception.class)
    public void materialFileDelete(FilingMaterialFileDeleteReqVo req) {
        if (req == null || CollUtil.isEmpty(req.getMaterialFileIds())) {
            return;
        }
        Long orgId = SecurityUtil.getUser().getOrgId();
        List<FmsTaxRefundFilingMaterialFile> files = materialFileMapper.selectList(
                new LambdaQueryWrapper<FmsTaxRefundFilingMaterialFile>()
                        .eq(FmsTaxRefundFilingMaterialFile::getOrgId, orgId)
                        .in(FmsTaxRefundFilingMaterialFile::getId, req.getMaterialFileIds()));
        if (CollUtil.isEmpty(files)) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        Set<Long> activeFilingIds = files.stream().map(FmsTaxRefundFilingMaterialFile::getFilingId)
                .distinct().sorted().filter(this::lockActiveFiling).collect(Collectors.toSet());
        int deletedCount = 0;
        List<Long> deletedManualIds = new ArrayList<>();
        for (FmsTaxRefundFilingMaterialFile file : files) {
            if (activeFilingIds.contains(file.getFilingId())) {
                int deleted = FmsTaxRefundFilingMaterialSyncService.isSourceReference(file)
                        ? materialFileMapper.removeSourceReference(file.getId())
                        : materialFileMapper.deleteById(file.getId());
                deletedCount += deleted;
                if (deleted > 0 && FILE_SOURCE_MANUAL.equals(file.getFileSource())) {
                    deletedManualIds.add(file.getId());
                }
            }
        }
        sysFileRelatedService.deleteFileRelatedByObjIdsAndObjType(
                deletedManualIds, FileObjTypeEnum.TAX_REFUND_FILING_MANUAL_FILE.getObjType());
        if (deletedCount > 0) {
            operationLogService.record(TaxRefundOperationTypeEnum.FILING_FILE_DELETE, deletedCount);
        }
    }

    private boolean lockActiveFiling(Long filingId) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        if (filingMapper.selectFilingById(filingId, orgId) == null) {
            return false;
        }
        return filingMapper.selectOne(new LambdaQueryWrapper<FmsTaxRefundFiling>()
                .select(FmsTaxRefundFiling::getId)
                .eq(FmsTaxRefundFiling::getId, filingId)
                .eq(FmsTaxRefundFiling::getOrgId, SecurityUtil.getUser().getOrgId())
                .last("FOR UPDATE")) != null;
    }

    /**
     * 报关资料查看弹框（无操作列）。
     *
     * <p>该类型下全部资料行（含多来源多行）的文件合并展示，按上传时间倒序；
     * 用户上传及来源单据引用的文件均展示。</p>
     *
     * @param customsNo    海关编号
     * @param materialType 资料类型
     * @return 文件列表（fileId、fileName、filePath、uploadTime、uploadByName）
     */
    public List<FilingFileItemVo> materialFiles(String customsNo, FilingMaterialTypeEnum materialType) {
        if (StrUtil.isBlank(customsNo) || materialType == null) {
            return new ArrayList<>();
        }
        FmsTaxRefundFiling filing = getFilingByCustomsNo(customsNo);
        if (filing == null) {
            return new ArrayList<>();
        }
        // 该类型的全部资料行
        List<FmsTaxRefundFilingMaterial> materials = materialMapper.selectList(
                new LambdaQueryWrapper<FmsTaxRefundFilingMaterial>()
                        .eq(FmsTaxRefundFilingMaterial::getFilingId, filing.getId())
                        .eq(FmsTaxRefundFilingMaterial::getMaterialType, materialType.getValue()));
        if (materials.isEmpty()) {
            return new ArrayList<>();
        }
        // 行下全部文件，按上传时间倒序（查看弹框最新的在前）
        List<FmsTaxRefundFilingMaterialFile> files = materialFileMapper.selectList(new LambdaQueryWrapper<FmsTaxRefundFilingMaterialFile>()
                        .in(FmsTaxRefundFilingMaterialFile::getMaterialId,
                                materials.stream().map(FmsTaxRefundFilingMaterial::getId).collect(Collectors.toList()))
                        .orderByDesc(FmsTaxRefundFilingMaterialFile::getUploadTime));
        Map<Long, String> uploaderNames = loadUploaderNames(files);
        Map<Long, String> filePaths = loadFilePaths(files);
        return files.stream()
                .map(file -> {
                    FilingFileItemVo item = new FilingFileItemVo();
                    item.setFileId(file.getFileId());
                    item.setFileName(file.getFileName());
                    item.setFilePath(filePaths.get(file.getFileId()));
                    item.setUploadTime(file.getUploadTime());
                    item.setUploadByName(uploadName(file, uploaderNames));
                    return item;
                })
                .collect(Collectors.toList());
    }

    // ==================== 私有方法 ====================

    /**
     * 按海关编号定位备案库主表行（org=当前用户组织；@TableLogic 自动滤已删）。
     */
    private FmsTaxRefundFiling getFilingByCustomsNo(String customsNo) {
        return filingMapper.selectFilingByCustomsNo(customsNo.trim(), SecurityUtil.getUser().getOrgId());
    }

    private Map<Long, String> loadFilePaths(List<FmsTaxRefundFilingMaterialFile> files) {
        Set<Long> fileIds = files.stream()
                .map(FmsTaxRefundFilingMaterialFile::getFileId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> paths = new HashMap<>();
        for (SysFile file : sysFileService.selectUnDelFileByFileIds(fileIds)) {
            paths.put(file.getFileId(), StrUtil.blankToDefault(file.getFilePath(), null));
        }
        return paths;
    }

    private Map<Long, String> loadUploaderNames(List<FmsTaxRefundFilingMaterialFile> files) {
        Set<Long> ids = files.stream().filter(file -> StrUtil.isBlank(file.getUploadByName()))
                .map(FmsTaxRefundFilingMaterialFile::getUploadBy)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> names = new HashMap<>();
        if (!ids.isEmpty()) {
            for (SysUser user : sysUserMapper.selectBatchIds(ids)) {
                names.put(user.getUserId(), user.getRealName());
            }
        }
        return names;
    }

    private String uploadName(FmsTaxRefundFilingMaterialFile file, Map<Long, String> uploaderNames) {
        return StrUtil.blankToDefault(file.getUploadByName(), uploaderNames.get(file.getUploadBy()));
    }

}
