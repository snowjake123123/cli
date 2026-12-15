package com.huake.erp.file.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.file.FileNameUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.common.handler.MybatisTenantCapacityInterceptor;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.FileConstant;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.api.dto.OssUploadItem;
import com.huake.erp.file.config.FileConfig;
import com.huake.erp.file.dao.SysFileMapper;
import com.huake.erp.file.dao.SysFileRelatedMapper;
import com.huake.erp.file.util.FileByteSizeConvert;
import com.huake.erp.file.util.FileUploadUtils;
import com.huake.erp.file.util.MinIoUtil;
import com.huake.erp.file.util.OssUtil;
import com.huake.erp.model.base.constants.PrivateFilePaths;
import com.huake.erp.model.base.enums.FileMainImgEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.util.FileStorageNameUtil;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.FileRenameReqVo;
import com.huake.erp.model.system.vo.req.SysFileVo;
import com.huake.erp.model.system.vo.resp.SysObjFileVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aop.framework.AopContext;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 附件信息表(SysFile)表服务实现类
 *
 * @author sunxk
 * @since 2023-01-12
 */
@Slf4j
@Service("sysFileService")
public class SysFileService extends ServiceImpl<SysFileMapper, SysFile> {

    @Resource
    private SysFileMapper sysFileMapper;

    @Resource
    private SysFileRelatedMapper sysFileRelatedMapper;

    @Resource
    private SysFileRelatedService fileRelatedService;
    @Resource
    private PrivateFileGuard privateFileGuard;


    /**
     * 批量获取附件 忽略已删除 只查询未删除的
     *
     * @param fileIds 附件ids
     * @return #{@link SysFile}
     */
    public List<SysFile> selectUnDelFileByFileIds(Collection<Long> fileIds) {
        if (CollUtil.isEmpty(fileIds)) {
            return Lists.newArrayList();
        }
        return sysFileMapper.getFileByFileIds(fileIds, NormalDeleteEnum.NORMAL.getKey());
    }


    /**
     * 批量查询 不忽略已删除
     *
     * @param fileIds 文件ids
     * @return #{@link SysFile}
     */
    public List<SysFile> selectFileByFileIds(Collection<Long> fileIds) {
        if (CollUtil.isEmpty(fileIds)) {
            return Lists.newArrayList();
        }
        return sysFileMapper.getFileByFileIds(fileIds, null);
    }


    /**
     * 根据文件ID获取文件对象
     *
     * @param fileId 文件ID
     * @return 文件路径
     */
    public SysFile getFileByFileId(Long fileId) {
        List<SysFile> sysFiles = selectUnDelFileByFileIds(Lists.newArrayList(fileId));
        if (CollUtil.isNotEmpty(sysFiles)) {
            return sysFiles.get(0);
        }
        return null;
    }

    /**
     * 根据文件ID获取文件路径
     *
     * @param fileId 文件ID
     * @return 文件路径
     */
    public String getFilePathByFileId(Long fileId) {
        SysFile sysFile = getFileByFileId(fileId);
        if (Objects.nonNull(sysFile) && CharSequenceUtil.isNotBlank(sysFile.getFilePath())) {
            return sysFile.getFilePath();
        }
        return "";
    }


    /**
     * 通过objId查询附件信息
     *
     * @param objId   关联业务id
     * @param objType 对象类型
     * @return 实例对象
     */
    public List<SysFile> queryFilesByObjIdAndType(Long objId, Integer objType) {
        return fileRelatedService.queryFilesByObjIdAndType(objId, objType);
    }


    /**
     * 批量关联附件到指定的业务数据
     *
     * @param fileReq 业务附件信息-批量保存入参
     * @return true or false
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean updateFileRelated(BizFileReq fileReq, Long objId) {
        if (Objects.isNull(fileReq)) {
            return false;
        }
        fileReq.setObjId(objId);
        return updateFileRelated(fileReq);
    }

    /**
     * 批量关联附件到指定的业务数据
     *
     * @param fileReq 业务附件信息-批量保存入参
     * @return true or false
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean updateFileRelated(BizFileReq fileReq) {
        if (Objects.isNull(fileReq)) {
            return false;
        }
        //删除
        List<Long> deleteIdList = fileReq.getDeleteIdList();
        if (CollUtil.isNotEmpty(deleteIdList)) {
            // 删除关联关系
            fileRelatedService.deleteRelatedByIds(deleteIdList);
        }
        //新增/更新
        List<SysFileRelated> addFileList = fileReq.getAddFileList();
        if (CollUtil.isNotEmpty(addFileList)) {
            // 更新文件关联关系(外部业务文件名称写入关联表)
            fileRelatedService.saveFileRelated(addFileList, fileReq.getObjType(), fileReq.getObjId());
        }
        return true;
    }


    /**
     * 批量关联附件到指定的业务数据
     *
     * @param fileReqList 业务附件信息-批量保存入参
     * @return true or false
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean updateFileRelated(List<BizFileReq> fileReqList) {
        if (CollUtil.isEmpty(fileReqList)) {
            return false;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        //删除
        List<SysFileRelated> addFileRelatedList = new ArrayList<>();
        List<Long> deleteIdList = new ArrayList<>();
        for (BizFileReq req : fileReqList) {
            //处理业务绑定删除逻辑
            if (CollUtil.isNotEmpty(req.getDeleteIdList())) {
                // 删除关联关系
                deleteIdList.addAll(req.getDeleteIdList());
            }
            //处理业务绑定新增 增加业务主键信息
            List<SysFileRelated> fileList = req.getAddFileList();
            if (CollUtil.isNotEmpty(fileList)) {
                for (SysFileRelated related : fileList) {
                    related.setObjId(req.getObjId());
                    related.setObjType(req.getObjType());
                    // ps: 业务方可以自己设置id，方便关联
                    if (related.getRelatedId() == null) {
                        related.setRelatedId(IdWorker.getId());
                    }
                    related.setOrgId(user.getOrgId());
                    related.setCreateTime(new Date());
                    related.setCreateBy(user.getUserId());
                    // 设置文件上传名称
                    related.setFileName(related.getFileRealName());
                    if (CharSequenceUtil.isBlank(related.getObjFileName())) {
                        related.setObjFileName(related.getFileRealName());
                    }
                    addFileRelatedList.add(related);
                }
            }
        }
        if (CollUtil.isNotEmpty(deleteIdList)) {
            fileRelatedService.deleteRelatedByIds(deleteIdList);
        }
        List<SysFileRelated> updateList = fileReqList.stream()
                .flatMap(fr -> fr.getUpdateFileList().stream()).toList();
        if (CollUtil.isNotEmpty(addFileRelatedList)) {
            // 幂等去重：剔除 (objId, objType, fileId) 已存在的关联，避免重复保存产生重复附件记录
            addFileRelatedList = distinctAddFileRelated(addFileRelatedList);
        }
        if (CollUtil.isNotEmpty(addFileRelatedList)) {
            // 保存文件关联信息
            privateFileGuard.rejectRelations(addFileRelatedList);
            fileRelatedService.saveBatch(addFileRelatedList);
        }
        if (CollUtil.isNotEmpty(updateList)) {
            // 更新文件关联信息
            privateFileGuard.rejectRelations(updateList);
            fileRelatedService.updateBatchById(updateList);
        }
        return true;
    }


    /**
     * 附件关联幂等去重：剔除 (objId, objType, fileId) 已存在的关联记录。
     * <p>业务背景：前端每次保存都会重新生成 addFileList（含同一文件），原实现直接 saveBatch，
     * 同一单据重复点击保存、或同一发票原件重复上传时，会在 sys_file_related 中落多条重复附件记录。</p>
     * <p>注意：关联已存在不代表本次提交没有意义。业务方会在 addFileList 中携带"设为主图"（is_main=0）
     * 这类属性变更，若整条丢弃，会出现"旧主图被清空、新主图没设上"的主图丢失现象
     * （产品档案"替换主图"选中已上传过的图片即是此场景）。因此对已存在且本次要求设为主图的关联，
     * 需要把主图标记合并到已有记录，而不是直接丢弃。</p>
     *
     * @param addFileRelatedList 待新增的关联集合
     * @return 去重后的关联集合
     */
    private List<SysFileRelated> distinctAddFileRelated(List<SysFileRelated> addFileRelatedList) {
        if (CollUtil.isEmpty(addFileRelatedList)) {
            return addFileRelatedList;
        }
        List<Long> relatedObjIds = addFileRelatedList.stream()
                .map(SysFileRelated::getObjId).filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(relatedObjIds)) {
            return addFileRelatedList;
        }
        List<SysFileRelated> existRelatedList = fileRelatedService
                .list(new LambdaQueryWrapper<SysFileRelated>().in(SysFileRelated::getObjId, relatedObjIds))
                .stream()
                .filter(r -> r.getObjId() != null && r.getObjType() != null && r.getFileId() != null)
                .toList();
        if (CollUtil.isEmpty(existRelatedList)) {
            return addFileRelatedList;
        }
        Map<String, SysFileRelated> existRelatedMap = existRelatedList.stream()
                .collect(Collectors.toMap(this::relatedUniqueKey, Function.identity(),
                        (oldValue, newValue) -> oldValue));
        List<SysFileRelated> filteredList = new ArrayList<>(addFileRelatedList.size());
        for (SysFileRelated related : addFileRelatedList) {
            SysFileRelated existRelated = existRelatedMap.get(relatedUniqueKey(related));
            if (Objects.isNull(existRelated)) {
                filteredList.add(related);
                continue;
            }
            // 关联已存在：本次若明确要求设为主图，把主图标记合并到已有记录，避免属性变更被静默丢弃
            if (FileMainImgEnum.IS_FILE_MAIN.getValue().equals(related.getIsMain())
                    && !FileMainImgEnum.IS_FILE_MAIN.getValue().equals(existRelated.getIsMain())) {
                mergeMainImgFlag(existRelated);
            }
        }
        log.info("updateFileRelated skip duplicated, objIds:{}, before:{}, after:{}",
                relatedObjIds, addFileRelatedList.size(), filteredList.size());
        return filteredList;
    }

    /**
     * 关联记录已存在时合并"设为主图"标记。
     * <p>先把同业务对象同类型的其他关联置为非主图，再把目标置为主图，保证主图唯一。</p>
     *
     * @param existRelated 已存在的关联记录
     */
    private void mergeMainImgFlag(SysFileRelated existRelated) {
        fileRelatedService.update(new LambdaUpdateWrapper<SysFileRelated>()
                .set(SysFileRelated::getIsMain, FileMainImgEnum.NOT_FILE_MAIN.getValue())
                .eq(SysFileRelated::getObjId, existRelated.getObjId())
                .eq(SysFileRelated::getObjType, existRelated.getObjType()));
        fileRelatedService.update(new LambdaUpdateWrapper<SysFileRelated>()
                .set(SysFileRelated::getIsMain, FileMainImgEnum.IS_FILE_MAIN.getValue())
                .eq(SysFileRelated::getRelatedId, existRelated.getRelatedId()));
        log.info("updateFileRelated merge main img to exist related, relatedId:{}, objId:{}, objType:{}",
                existRelated.getRelatedId(), existRelated.getObjId(), existRelated.getObjType());
    }

    /**
     * 关联唯一键：objId + objType + fileId
     *
     * @param related 关联记录
     * @return 唯一键
     */
    private String relatedUniqueKey(SysFileRelated related) {
        return related.getObjId() + "_" + related.getObjType() + "_" + related.getFileId();
    }


    /**
     * 批量关联附件到指定的业务数据
     *
     * @param fileReqList 业务附件信息-批量保存入参
     * @param objId       业务主键id
     * @return true or false
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean updateFileRelated(List<BizFileReq> fileReqList, Long objId) {
        log.info("update file related by objId,objId:{},fileReqList:{}", objId, fileReqList);
        if (CollUtil.isEmpty(fileReqList)) {
            return false;
        }
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        // feign 精简用户上下文(如群发单显异步任务)不携带 originalUser，回退当前用户，保证 orgId/createBy 取值
        SecurityUserInfo user = currentUser.getOriginalUser() != null ? currentUser.getOriginalUser() : currentUser;
        //删除
        List<SysFileRelated> addFileRelatedList = new ArrayList<>();
        List<Long> deleteIdList = new ArrayList<>();
        for (BizFileReq req : fileReqList) {
            if (CollUtil.isEmpty(req.getAddFileList()) && CollUtil.isEmpty(req.getUpdateFileList()) && CollUtil.isEmpty(req.getDeleteIdList())) {
                continue;
            }
            if (req.getObjId() == null || req.getObjId().equals(0L)) {
                if (objId != null && !objId.equals(0L)) {
                    req.setObjId(objId);
                } else {
                    throw new ServiceException(FileErrorCode.BUSINESS_PRIMARY_KEY_ID_CANNOT_BE_EMPTY);
                }
            }
            //处理业务绑定删除逻辑
            if (CollUtil.isNotEmpty(req.getDeleteIdList())) {
                // 删除关联关系
                deleteIdList.addAll(req.getDeleteIdList());
            }
            //处理业务绑定新增 增加业务主键信息
            List<SysFileRelated> fileList = req.getAddFileList();
            if (CollUtil.isNotEmpty(fileList)) {
                for (SysFileRelated related : fileList) {
                    related.setObjId(req.getObjId());
                    related.setObjType(req.getObjType());
                    // ps: 业务方可以自己设置id，方便关联
                    if (related.getRelatedId() == null) {
                        related.setRelatedId(IdWorker.getId());
                    }
                    related.setOrgId(user.getOrgId());
                    related.setCreateTime(new Date());
                    related.setCreateBy(user.getUserId());
                    // 设置文件上传名称
                    related.setFileName(related.getFileRealName());
                    if (CharSequenceUtil.isBlank(related.getObjFileName())) {
                        related.setObjFileName(related.getFileRealName());
                    }
                    addFileRelatedList.add(related);
                }
            }
        }
        if (CollUtil.isNotEmpty(deleteIdList)) {
            fileRelatedService.deleteRelatedByIds(deleteIdList);
        }
        //已处理主图的业务id集合
        Set<Long> mainPdImgFiles = new HashSet<>();
        //新增/更新
        if (CollUtil.isNotEmpty(addFileRelatedList)) {
            for (SysFileRelated fileRelated : addFileRelatedList) {
                if (FileMainImgEnum.IS_FILE_MAIN.getValue().equals(fileRelated.getIsMain()) &&
                        !mainPdImgFiles.contains(fileRelated.getObjId())) {
                    fileRelatedService.updateMainFile(fileRelated);
                    mainPdImgFiles.add(fileRelated.getObjId());
                }
            }
        }
        List<SysFileRelated> updateList = fileReqList.stream()
                .flatMap(fr -> fr.getUpdateFileList().stream()).toList();
        if (CollUtil.isNotEmpty(updateList)) {
            // 获取fileReq中的文件更新数据,如果有主图的数据则认为有主图更新操作,需清除以前的主图数据
            for (SysFileRelated update : updateList) {
                if (FileMainImgEnum.IS_FILE_MAIN.getValue().equals(update.getIsMain()) &&
                        !mainPdImgFiles.contains(update.getObjId())) {
                    fileRelatedService.updateMainFile(update);
                    mainPdImgFiles.add(update.getObjId());
                }
            }

        }
        if (CollUtil.isNotEmpty(addFileRelatedList)) {
            // 幂等去重：剔除 (objId, objType, fileId) 已存在的关联，避免重复保存产生重复附件记录
            addFileRelatedList = distinctAddFileRelated(addFileRelatedList);
        }
        if (CollUtil.isNotEmpty(addFileRelatedList)) {
            // 保存文件关联信息
            privateFileGuard.rejectRelations(addFileRelatedList);
            fileRelatedService.saveBatch(addFileRelatedList);
        }
        if (CollUtil.isNotEmpty(updateList)) {
            // 更新文件关联信息
            privateFileGuard.rejectRelations(updateList);
            fileRelatedService.updateBatchById(updateList);
        }
        return true;
    }

    /**
     * 一次性补建群发单显单收件人副本缺失的附件关联。
     * <p>
     * 历史缺陷：群发单显异步任务复制主邮件附件关联时，feign 精简用户上下文无 originalUser，
     * 保存时触发 NPE，副本邮件详情页无法展示附件。本方法跨库查询缺失关联后批量补建：
     * 租户/组织取主邮件附件行，创建人取任务提交人，创建时间取明细发送时间，幂等可重跑。
     *
     * @return 补建的关联记录数
     */
    public int repairMassSingleShowMailAttachments() {
        // 1. 跨库查询副本缺失的附件关联待补数据
        List<SysFileRelated> missingList = sysFileRelatedMapper.listMassSingleShowMissingAttachments();
        if (CollUtil.isEmpty(missingList)) {
            log.info("repair mass single show mail attachments finished, nothing to repair");
            return 0;
        }
        // 2. 预生成雪花主键：自定义 insertBatch 直接落 related_id 字段，必须在落库前取得 ID，
        //    与运行时 updateFileRelated 中 IdWorker.getId() 的生成方式保持一致
        for (SysFileRelated related : missingList) {
            related.setRelatedId(IdWorker.getId());
        }
        // 3. 循环外一次性批量写入
        sysFileRelatedMapper.insertBatch(missingList);
        log.info("repair mass single show mail attachments finished, repaired = {}", missingList.size());
        return missingList.size();
    }


    /**
     * 删除单据的所有附件
     *
     * @param objIds 单据id列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteFileByObjIds(Collection<Long> objIds) {
        fileRelatedService.deleteFileRelatedByObjIds(objIds);
    }

    /**
     * 批量删除指定类型的文件
     * 同时删除：OSS 物理文件、SysFile 记录、SysFileRelated 关联记录
     *
     * @param objIds  业务对象ID列表
     * @param objType 文件类型
     * @return 删除的文件数量
     */
    @Transactional(rollbackFor = Exception.class)
    public int batchDeleteFilesByObjIdsAndType(List<Long> objIds, Integer objType) {
        if (CollUtil.isEmpty(objIds) || Objects.isNull(objType)) {
            return 0;
        }

        // 1. 查询相关文件信息（用于获取文件路径以删除OSS物理文件）
        List<SysObjFileVo> objFileVos = fileRelatedService.getFileRelatedByObjIds(objIds, objType);
        if (CollUtil.isEmpty(objFileVos)) {
            log.info("没有找到 objType={} 的文件需要删除", objType);
            return 0;
        }

        // 2. 收集所有文件ID和存储路径
        Set<Long> fileIds = new HashSet<>();
        List<SysFile> filesToDelete = new ArrayList<>();
        for (SysObjFileVo objFileVo : objFileVos) {
            if (CollUtil.isNotEmpty(objFileVo.getFiles())) {
                for (SysFile file : objFileVo.getFiles()) {
                    fileIds.add(file.getFileId());
                    filesToDelete.add(file);
                }
            }
        }

        if (fileIds.isEmpty()) {
            return 0;
        }

        // 3. 先锁住这些文件（主键顺序），再删关联、查剩余引用：与 ServerFileService#relate 一样先锁文件，
        //    同时进行的关联要么已提交被看到，要么等这里提交后发现文件已删除而失败；锁顺序一致，并发释放同一文件也不会死锁
        sysFileMapper.lockLiveFiles(fileIds);
        fileRelatedService.deleteFileRelatedByObjIdsAndObjType(objIds, objType);

        // 4. 加锁读剩余引用，只有为空时才删除
        Set<Long> fileIdsWithRelated = fileRelatedService.getFileIdsWithRelated(fileIds);
        // 过滤出没有关联记录的文件ID
        Set<Long> fileIdsToDelete = fileIds.stream()
                .filter(fileId -> !fileIdsWithRelated.contains(fileId))
                .collect(Collectors.toSet());
        // 过滤出需要删除的文件；私有路径下的对象只有登记为私有读的记录才能删（公共记录指向私有对象时只删记录）
        List<SysFile> filesToReallyDelete = filesToDelete.stream()
                .filter(file -> fileIdsToDelete.contains(file.getFileId()))
                .filter(file -> Integer.valueOf(1).equals(file.getPrivateRead()) || !PrivateFilePaths.isPrivate(file.getFileStoragePath()))
                .collect(Collectors.toList());

        if (CollUtil.isEmpty(fileIdsToDelete)) {
            log.info("批量删除文件关联完成，但所有文件仍被其他业务引用: objType={}, objIds数量={}",
                    objType, objIds.size());
            return 0;
        }

        // 5. 逻辑删除 SysFile 记录
        LambdaUpdateWrapper<SysFile> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.in(SysFile::getFileId, fileIdsToDelete);
        updateWrapper.set(SysFile::getDeleteFlag, NormalDeleteEnum.DELETED.getKey());
        updateWrapper.set(SysFile::getDeleteTime, new Date());
        sysFileMapper.update(updateWrapper);

        // 6. 删除 OSS/MinIO 物理文件：对象删了不能回滚，等事务提交后再删
        deleteFilesAfterCommit(filesToReallyDelete);

        log.info("批量删除文件完成: objType={}, objIds数量={}, 文件数量={}",
                objType, objIds.size(), fileIdsToDelete.size());
        return fileIdsToDelete.size();
    }


    /**
     * 批量保存文件上传记录
     *
     * @param sysFiles 文件
     */
    public void batchSaveFiles(List<SysFile> sysFiles) {
        if (CollUtil.isEmpty(sysFiles)) {
            return;
        }
        super.saveBatch(sysFiles);
    }


    /**
     * 定时删除未被业务引用的文件
     *
     * @return #{@link SysFile}
     */
    public List<SysFile> getUnRelatedFile(Integer defaultDays) {
        Date daysAgo = DateUtil.offsetDay(new Date(), -defaultDays);
        return sysFileMapper.getUnRelatedFiles(daysAgo);
    }


    /**
     * 扫描并标记未关联文件
     */
    public void scanAndFlagUnRelatedFile() {
        sysFileMapper.scanAndFlagUnRelatedFile();
    }


    /**
     * 根据外网方位地址批量查询文件
     *
     * @return #{@link SysFile}
     */
    public Set<SysFile> getSysFileByFileStoragePaths(Set<String> filePaths) {
        if (CollUtil.isEmpty(filePaths)) {
            return new HashSet<>();
        }
        //将外网访问地址修改为file_storage_path
        Set<String> storagePaths = new HashSet<>();
        for (String filePath : filePaths) {
            storagePaths.add(filePath.replace(FileUploadUtils.loadExternalNet() + "/", ""));
        }
        return sysFileMapper.getSysFileByFilePaths(storagePaths);
    }


    /**
     * 批量查询文件信息 忽略租户
     *
     * @return #{@link SysFile}
     */
    public Map<Long, SysObjFileVo> getFileMapByObjIds(List<Long> objIds) {
        return getFileByObjIdsIgnoreTenant(objIds, null);
    }

    /**
     * 批量查询文件信息 忽略租户
     *
     * @return #{@link SysFile}
     */
    public Map<Long, SysObjFileVo> getFileByObjIdsIgnoreTenant(List<Long> objIds, Integer objType) {
        List<SysObjFileVo> objFileVos = fileRelatedService.getFileRelatedByObjIds(objIds, objType);
        if (CollUtil.isEmpty(objFileVos)) {
            return Maps.newHashMap();
        }
        return CollUtil.toMap(objFileVos, new HashMap<>(), SysObjFileVo::getObjId);
    }


    /**
     * 批量物理删除
     *
     * @param sysFiles 文件列表
     * @return #{@link SysFile}
     */
    private int doPhysicalDeleteByFileIds(List<SysFile> sysFiles) {
        if (CollUtil.isEmpty(sysFiles)) {
            return 0;
        }
        List<Long> fileIds = sysFiles.stream().map(SysFile::getFileId).toList();
        AtomicInteger atomicInteger = new AtomicInteger(0);
        if (CollUtil.isNotEmpty(fileIds)) {
            List<List<Long>> lists = Lists.partition(fileIds, IService.DEFAULT_BATCH_SIZE);
            lists.forEach(list -> atomicInteger.getAndAdd(sysFileMapper.physicalDeleteByFileIds(list)));
        }
        return atomicInteger.get();
    }

    /**
     * 更改附件名称
     *
     * @param fileRenameReqVo 修改名称参数
     * @return 是否成功
     */
    public BaseResult<Object> rename(FileRenameReqVo fileRenameReqVo) {
        // 附件是否存在
        SysFile sysFile = getFileByFileId(fileRenameReqVo.getFileId());
        if (Objects.isNull(sysFile)) {
            return BaseResult.ofFail(FileErrorCode.FILE_NOT_EXIST);
        }
        privateFileGuard.rejectFiles(List.of(sysFile.getFileId()));

        // 更新关联附件名称
        fileRelatedService.update(new LambdaUpdateWrapper<SysFileRelated>()
                .set(SysFileRelated::getObjFileName, fileRenameReqVo.getFileRealName())
                .set(SysFileRelated::getFileName, fileRenameReqVo.getFileRealName())
                .eq(SysFileRelated::getObjId, fileRenameReqVo.getObjId())
                .eq(SysFileRelated::getFileId, fileRenameReqVo.getFileId())
                .eq(SysFileRelated::getObjType, fileRenameReqVo.getObjType()));
        return BaseResult.ofSuccess();
    }


    /**
     * 根据文件全名集合返回文件FILE list
     *
     * @param reqFiles 文件集合 只存文件的fullName和realName
     * @return 文件FILE list
     */
    public List<SysFileVo> dealSysFilesByMd5Code(List<SysFile> reqFiles) {
        if (CollUtil.isEmpty(reqFiles)) {
            return Lists.newArrayList();
        }
        //文件fullName和realName的映射关系map key重复则覆盖
        List<String> md5Codes = reqFiles.stream().map(SysFile::getMd5Code).toList();
        List<SysFile> sysFileList = getFileByMd5Code(md5Codes).stream()
                .filter(file -> !FileStorageNameUtil.isAbnormal(file.getFileStoragePath())).toList();
        // 已存在的fullName map
        Map<String, List<SysFile>> md5CodeMap = sysFileList.stream().collect(Collectors.groupingBy(SysFile::getMd5Code));
        List<SysFileVo> result = new ArrayList<>();
        //过滤数据库中数据
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        Date currentTime = new Date();
        for (SysFile reqFile : reqFiles) {
            if (md5CodeMap.containsKey(reqFile.getMd5Code())) {
                List<SysFile> sysFiles = md5CodeMap.get(reqFile.getMd5Code());
                for (SysFile sysFile : sysFiles) {
                    // 判断文件是否存在时，级联判断当前存储方式和已存在文件是否属于同一存储方式
                    if (Boolean.TRUE.equals(FileUploadUtils.fileExists(sysFile)) && FileConfig.FILE_TYPE.equalsIgnoreCase(sysFile.getFileSourceType())) {
                        // 设置本次上传文件名称
                        sysFile.setFileRealName(reqFile.getFileRealName());
                        sysFile.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
                        SysFileVo fileVo = BeanUtil.copyProperties(sysFile, SysFileVo.class);
                        fileVo.setCreateName(user.getRealName());
                        fileVo.setCreateTime(currentTime);
                        // 文件字节数大小转换
                        fileVo.setFileBytes(FileByteSizeConvert.parse(fileVo.getFileSize()));
                        result.add(fileVo);
                        break;
                    }
                }
            }
        }
        return result;
    }


    /**
     * 通过md5Codes批量查询可复用的公共读文件
     *
     * @param md5Codes md5Codes
     * @return #{@link SysFile}
     */
    public List<SysFile> getFileByMd5Code(List<String> md5Codes) {
        if (CollUtil.isEmpty(md5Codes)) {
            return Lists.newArrayList();
        }
        return baseMapper.getByMd5Code(md5Codes, 0);
    }


    /**
     * 根据MD5查询当前MD5文件中存在其他相同MD5文件但是未删除文件集合，这些文件依然不能删除
     *
     * @param checkMd5Data 需删除文件的MD5集合
     * @param daysAgo      文件删除时间
     * @return 未删除文件集合
     */
    public List<String> queryNoDeleteFile(Set<String> checkMd5Data, Date daysAgo) {
        return baseMapper.queryNoDeleteFile(checkMd5Data, daysAgo);
    }


    /**
     * 保存上传记录
     *
     * @param reqFiles  附件id
     * @param objType   附件类型
     * @param objId     对象id
     * @param isRelated 是否关联了业务
     * @return #{@link SysFile}
     */
    public List<SysFileVo> saveFile(List<SysFile> reqFiles, Integer objType, Long objId, Boolean isRelated, Long tenantId, Long orgId, Long userId, String realName) {
        // 直传登记的类型和路径来自前端：不能登记私有业务，也不能把私有对象登记成公共文件
        privateFileGuard.rejectType(objType);
        privateFileGuard.rejectPaths(reqFiles.stream().map(SysFile::getFileStoragePath).filter(Objects::nonNull).toList());
        // 文件服务器已存在的文件  不再次上传  避免空间浪费
        List<String> md5Codes = reqFiles.stream().map(SysFile::getMd5Code).filter(Objects::nonNull).toList();
        List<SysFile> existFiles = getFileByMd5Code(md5Codes);
        existFiles = existFiles.stream().filter(v -> FileConfig.FILE_TYPE.equals(v.getFileSourceType()))
                .filter(file -> !FileStorageNameUtil.isAbnormal(file.getFileStoragePath())).collect(Collectors.toList());
        Map<String, List<SysFile>> existFileMd5CodeMap = existFiles.stream().collect(Collectors.groupingBy(SysFile::getMd5Code));
        // 需要保存的附件
        List<SysFile> saveFiles = new ArrayList<>();
        for (SysFile sysFile : reqFiles) {
            sysFile.setFileSourceType(FileConfig.FILE_TYPE);
            // 访问级别由服务端决定：通用上传一律公共读，私有读只经 ServerFileService 登记
            sysFile.setPrivateRead(0);
            boolean isExist = false;
            List<SysFile> existsMd5Files = existFileMd5CodeMap.get(sysFile.getMd5Code());
            if (CollUtil.isNotEmpty(existsMd5Files)) {
                for (SysFile existFile : existsMd5Files) {
                    // 判断文件是否存在时，级联判断当前存储方式和已存在文件是否属于同一存储方式
                    if (Boolean.TRUE.equals(FileUploadUtils.fileExists(existFile)) && FileConfig.FILE_TYPE.equalsIgnoreCase(existFile.getFileSourceType())) {
                        isExist = true;
                        break;
                    }
                }
            }
            if (isExist) {
                List<SysFile> files = existFileMd5CodeMap.get(sysFile.getMd5Code());
                SysFile existFile = files.get(0);
                sysFile.setFilePath(existFile.getFilePath());
                sysFile.setFileStoragePath(existFile.getFileStoragePath());
            } else {
                //文件id为空说明是前端上传完成后调用后端保存
                if (sysFile.getFileId() == null || sysFile.getFileId() == 0L) {
                    sysFile.setFileId(IdWorker.getId());
                    sysFile.setFileStoragePath(sysFile.getFileStoragePath());
                }
                saveFiles.add(sysFile);
            }
        }
        if (CollUtil.isNotEmpty(saveFiles)) {
            batchSaveFiles(saveFiles);
        }

        List<SysFile> allFiles = Lists.newArrayList(existFiles);
        allFiles.addAll(saveFiles);
        if (Boolean.TRUE.equals(isRelated)) {
            fileRelatedService.saveRelatedWithFile(allFiles, objType, objId, tenantId, orgId, userId);
        }
        List<SysFileVo> sysFileVos = BeanUtil.copyToList(allFiles, SysFileVo.class);
        Date currentTime = new Date();
        for (SysFileVo sysFileVo : sysFileVos) {
            sysFileVo.setCreateTime(currentTime);
            sysFileVo.setCreateName(realName);
        }
        return sysFileVos;
    }


    /**
     * 保存导入失败错误日志文件 有效期保留1天
     *
     * @param files 导入失败文件
     */
    public void saveImportFile(List<SysFile> files) {
        if (CollUtil.isEmpty(files)) {
            return;
        }
        Date now = new Date();
        DateTime offsetDay = DateUtil.offsetDay(now, -89);
        for (SysFile file : files) {
            file.setDeleteTime(offsetDay);
            file.setDeleteFlag(NormalDeleteEnum.DELETED.getKey());
        }
        super.saveBatch(files);
    }


    /**
     * 批量查询文件id对应的网络文件是否存在
     *
     * @param fileIds 查询fileIds
     * @return 不存在的fileIds
     */
    public Set<Long> checkFileExists(Set<Long> fileIds) {
        List<SysFile> sysFiles = selectUnDelFileByFileIds(fileIds);
        if (CollUtil.isEmpty(sysFiles)) {
            return fileIds;
        }
        Map<Long, SysFile> sysFileMap = sysFiles.stream().collect(Collectors.toMap(SysFile::getFileId, Function.identity()));
        sysFileMap.forEach((k, v) -> {
            if (FileConfig.FILE_TYPE.equals(v.getFileSourceType()) && Boolean.TRUE.equals(FileUploadUtils.fileExists(v))) {
                fileIds.remove(k);
            }
        });
        return fileIds;
    }


    /**
     * 定时清理临时目录：预览副本连同 Redis 预览缓存整目录清空；temp/ 下其他临时文件超过保留天数的删除。
     */
    public void deleteTempFiles() {
        RedisUtil.delByPattern(FileConstant.FILE_TEMP, RedisUtil.LikeType.ALL);
        FileUploadUtils.deleteByPrefix(List.of(FileConstant.FILE_UPLOAD_TMP), null);
        FileUploadUtils.deleteByPrefix(List.of(FileConstant.TEMP_ROOT),
                DateUtil.offsetDay(new Date(), -FileConstant.TEMP_RETENTION_DAYS));
    }


    /**
     * 定时删除未被业务引用的文件
     */
    @Transactional(rollbackFor = Exception.class)
    public void physicalDeleteUnRelatedFile() {
        //查询逻辑更新为查询大于配置天数的已删除数据
        List<SysFile> sysFiles = getUnRelatedFile(FileConfig.DEFAULT_DAYS);
        if (CollUtil.isEmpty(sysFiles)) {
            return;
        }
        // 物理删除文件记录+删除磁盘或oss文件
        int deleteFileNum = physicalDeleteByFileIds(sysFiles.stream().map(SysFile::getFileId).toList());
        log.info("job deleteUnRelatedFile delete num = {}", deleteFileNum);
    }


    /**
     * 批量物理删除附件  physicalDelete
     *
     * @param fileIds 附件ids
     * @return int
     */
    @Transactional(rollbackFor = Exception.class)
    public int physicalDeleteByFileIds(List<Long> fileIds) {
        if (CollUtil.isEmpty(fileIds)) {
            return 0;
        }
        List<SysFile> sysFiles = selectFileByFileIds(fileIds);
        if (CollUtil.isEmpty(sysFiles)) {
            return 0;
        }
        // 删除未关联文件
        int deleteNum = doPhysicalDeleteByFileIds(sysFiles);
        //过滤掉MD5值还存在其他文件中的数据
        Set<String> checkMd5Data = new HashSet<>();
        for (SysFile sysFile : sysFiles) {
            checkMd5Data.add(sysFile.getMd5Code());
        }
        List<String> fileNoDeleteIds = new ArrayList<>();
        if (!checkMd5Data.isEmpty()) {
            Date daysAgo = DateUtil.offsetDay(new Date(), -FileConfig.DEFAULT_DAYS);
            fileNoDeleteIds = queryNoDeleteFile(checkMd5Data, daysAgo);
        }
        List<SysFile> doDeleteFiles = Lists.newArrayList();
        for (SysFile sysFile : sysFiles) {
            if (fileNoDeleteIds.contains(sysFile.getMd5Code())) {
                continue;
            }
            doDeleteFiles.add(sysFile);
        }
        // 删除磁盘或OSS文件
        doDeleteFiles(doDeleteFiles);
        return deleteNum;
    }


    /**
     * 事务提交后删除文件服务器文件；回滚则保留。删除失败只记日志：记录已是删除状态，到期由定时物理删除再删一次。
     *
     * @param files 文件信息
     */
    private void deleteFilesAfterCommit(List<SysFile> files) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            doDeleteFiles(files);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                try {
                    // 公共读文件的 key 是固定的 md5.ext：提交后若同内容又被上传登记，对象已被新记录使用，不能删
                    Set<String> reused = new HashSet<>(sysFileMapper.selectLivePaths(files.stream().map(SysFile::getFileStoragePath).toList()));
                    doDeleteFiles(files.stream().filter(f -> !reused.contains(f.getFileStoragePath())).toList());
                } catch (RuntimeException e) {
                    log.error("事务已提交，文件服务器删除失败，等待定时物理删除重试 files={}",
                            files.stream().map(SysFile::getFileStoragePath).toList(), e);
                }
            }
        });
    }

    /**
     * 删除文件服务器文件
     *
     * @param files 文件信息
     */
    private void doDeleteFiles(List<SysFile> files) {
        if (CollUtil.isEmpty(files)) {
            return;
        }
        // 按照上传类型分类 本地上传和oss上传区分
        Map<String, List<SysFile>> sourceMap = files.stream().collect(Collectors.groupingBy(SysFile::getFileSourceType));
        if (sourceMap.containsKey(FileConstant.FILE_OSS)) {
            List<SysFile> sysFiles = sourceMap.get(FileConstant.FILE_OSS);
            List<String> keys = sysFiles.stream().map(SysFile::getFileStoragePath).toList();
            OssUtil.deleteObjects(keys);
        }
        if (sourceMap.containsKey(FileConstant.FILE_MINIO)) {
            List<SysFile> sysFiles = sourceMap.get(FileConstant.FILE_MINIO);
            List<String> keys = sysFiles.stream().map(SysFile::getFileStoragePath).toList();
            try {
                MinIoUtil.removeObjects(FileConfig.MINIO_BUCKET_NAME, keys);
            } catch (Exception e) {
                // 抛出去：物理删除要回滚记录、下次重试，不能留下没登记的对象
                throw new ServiceException(FileErrorCode.FILE_DELETE_FAILED, e);
            }
        }
    }


    /**
     * 修复文件名称
     */
    public BaseResult<Object> repairFileName() throws Exception {
        // 1、扫描所有文件名异常的文件
        List<SysFile> sysFiles = sysFileMapper.scanRepairFile();
        if (CollUtil.isEmpty(sysFiles)) {
            return BaseResult.ofSuccess(CommonErrorCode.NO_FILES_WITH_ABNORMAL_FILE_NAMES_WERE_FOUND);
        }

        StringBuilder info = new StringBuilder("info - ");
        StringBuilder warn = new StringBuilder("warn - ");
        // 2、重命名数据库文件
        List<SysFile> renameFiles = new ArrayList<>();
        for (SysFile sysFile : sysFiles) {
            Boolean fileExists = FileUploadUtils.fileExists(sysFile);
            if (Boolean.FALSE.equals(fileExists)) {
                warn.append("文件在oss不存在 - ").append(sysFile.getFilePath()).append(";");
                continue;
            }
            String filePath = sysFile.getFilePath();
            String fileStoragePath = sysFile.getFileStoragePath();

            InputStream inputStream = FileUploadUtils.loadInputSteamByFilePath(fileStoragePath);
            String oldFileName = FileNameUtil.mainName(filePath);
            String newFileName = DigestUtil.md5Hex(inputStream);
            String destinationObjectName = fileStoragePath.replace(oldFileName, newFileName);
            // 重命名文件名
            OssUtil.renameObject(fileStoragePath, destinationObjectName);
            info.append("oldFileName=").append(fileStoragePath).append("newFileName=").append(destinationObjectName).append(";");
            // 修改数据库文件路径
            sysFile.setFilePath(filePath.replace(oldFileName, newFileName));
            sysFile.setFileStoragePath(destinationObjectName);
            sysFile.setMd5Code(newFileName);
            renameFiles.add(sysFile);
        }
        if (CollUtil.isNotEmpty(renameFiles)) {
            sysFileMapper.renameFiles(renameFiles);
        }
        return BaseResult.ofSuccess(warn + "\n" + info);
    }

    /**
     * 上传前校验租户文件容量是否已满
     *
     * @param tenantId 租户id
     * @return boolean
     */
    public boolean checkTenantCapacity(Long tenantId) {
        return MybatisTenantCapacityInterceptor.isOverCapacity(tenantId);
    }

    public BaseResult<Object> dealHistoryDuplicateFile() {
        log.info("------------------------------开始处理重复的文件------------------------------");
        // 重新查询所有重复的文件
        List<SysFile> duplicateFiles = sysFileMapper.getDuplicateFiles();
        Map<String, List<SysFile>> duplicateFilesMap = duplicateFiles.stream().collect(Collectors.groupingBy(SysFile::getMd5Code));
        for (Map.Entry<String, List<SysFile>> entry : duplicateFilesMap.entrySet()) {
            String md5Code = entry.getKey();
            try {
                List<SysFile> sysFiles = entry.getValue();
                // 去重，相同文件路径的文件，保留第一个
                Map<String, SysFile> fileStoragePathMap = sysFiles.stream().collect(Collectors.toMap(SysFile::getFileStoragePath, Function.identity(), (oldValue, newValue) -> oldValue));
                Long existFileId = null;
                for (Map.Entry<String, SysFile> pathEntry : fileStoragePathMap.entrySet()) {
                    SysFile sysFile = pathEntry.getValue();
                    // 判断文件是否真实存在
                    Boolean fileExists = FileUploadUtils.fileExists(sysFile);
                    if (Boolean.TRUE.equals(fileExists)) {
                        existFileId = sysFile.getFileId();
                        break;
                    }
                    ThreadUtil.sleep(2);
                }
                if (Objects.isNull(existFileId)) {
                    log.error("无法处理的不存在的重复文件md5:{}", md5Code);
                    continue;
                }
                Long finalExistFileId = existFileId;
                List<Long> removeFileIds = sysFiles.stream().map(SysFile::getFileId).filter(fileId -> !fileId.equals(finalExistFileId)).collect(Collectors.toList());
                if (CollUtil.isNotEmpty(removeFileIds)) {
                    List<List<Long>> partition = ListUtil.partition(removeFileIds, 1000);
                    for (List<Long> partFileIds : partition) {
                        SysFileService sysFileServiceProxy = (SysFileService) AopContext.currentProxy();
                        sysFileServiceProxy.deleteAndUpdateFiles(existFileId, partFileIds);
                    }
                }
            } catch (Exception e) {
                log.error("处理不存在的重复文件md5Code:{}失败,异常：{}", md5Code, e);
                ThreadUtil.sleep(1000);
            }
        }
        log.info("------------------------------处理重复的文件完成------------------------------");
        return BaseResult.ofSuccess();
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteAndUpdateFiles(Long existFileId, List<Long> removeFileIds) {
        fileRelatedService.updateDuplicateFileId(existFileId, removeFileIds);
        sysFileMapper.logicDelete(removeFileIds);
    }

    public BaseResult<Object> dealMd50File() {
        log.info("------------------------------开始处理md5=0的文件------------------------------");
        // 查询所有重复的文件
        List<SysFile> files = sysFileMapper.getMd50Files();
        if (CollUtil.isEmpty(files)) {
            return BaseResult.ofFail(CommonErrorCode.CONNOT_FIND_DUPLICATE_FILE);
        }
        List<List<SysFile>> partition = ListUtil.partition(files, 1000);
        for (List<SysFile> sysFiles : partition) {
            List<SysFile> updateMd5Files = new ArrayList<>();
            for (SysFile sysFile : sysFiles) {
                try {
                    // 判断文件是否真实存在
                    Boolean fileExists = FileUploadUtils.fileExists(sysFile);
                    if (Boolean.FALSE.equals(fileExists)) {
                        log.error("无法处理的md5=0的不存在的文件FileId:{}", sysFile.getFileId());
                        continue;
                    }
                    try (InputStream inputStream = FileUploadUtils.loadInputSteamByFilePath(sysFile.getFileStoragePath())) {
                        String newMd5Code = DigestUtil.md5Hex(inputStream);
                        if ("0".equals(newMd5Code)) {
                            log.error("无法处理的md5=0的已存在的文件FileId:{}", sysFile.getFileId());
                            continue;
                        }
                        sysFile.setMd5Code(newMd5Code);
                        updateMd5Files.add(sysFile);
                    } catch (Exception e) {
                        log.error("获取文件FileId:{}文件流失败", sysFile.getFileId(), e);
                        throw new RuntimeException(e);
                    }
                    ThreadUtil.sleep(10);
                } catch (Exception e) {
                    log.error("处理的md5=0的文件FileId:{}失败,异常：{}", sysFile.getFileId(), e);
                    ThreadUtil.sleep(1000);
                }
            }
            if (CollUtil.isNotEmpty(updateMd5Files)) {
                sysFileMapper.batchUpdateMd5Code(updateMd5Files);
            }
        }
        log.info("------------------------------处理md5=0的文件完成------------------------------");
        return BaseResult.ofSuccess();
    }

    /**
     * 获取文件访问URL
     *
     * @param filePath 文件存储路径
     * @return 文件访问URL
     * @throws Exception 获取URL异常
     */
    public String getFileAccessUrl(String filePath) {
        if (CharSequenceUtil.isBlank(filePath)) {
            return null;
        }
        privateFileGuard.rejectPaths(List.of(filePath));

        String fileType = FileConfig.FILE_TYPE;
        if (FileConstant.FILE_OSS.equalsIgnoreCase(fileType)) {
            // 对于OSS，直接返回外网访问地址
            return FileUploadUtils.loadExternalNet() + "/" + filePath;
        } else if (FileConstant.FILE_MINIO.equalsIgnoreCase(fileType)) {
            // 对于MinIO，返回外网访问地址
            return FileUploadUtils.loadExternalNet() + "/" + filePath;
        }

        throw new ServiceException(FileErrorCode.UNSUPPORTED_FILE_STORAGE_TYPE, fileType);
    }

    /**
     * 获取文件流
     *
     * @param filePath OSS对象键或当前文件服务配置的外网访问URL
     * @return 文件流字节数组
     */
    public byte[] getFileInputStream(String filePath) {
        if (CharSequenceUtil.isBlank(filePath)) {
            log.error("文件地址为空, filePath: {}", filePath);
            return null;
        }

        String key = objectKey(filePath);
        privateFileGuard.rejectPaths(List.of(key));
        try (InputStream inputStream = FileUploadUtils.loadInputSteamByFilePath(key)) {
            if (inputStream == null) {
                log.error("获取文件流为空, filePath: {}", filePath);
                return null;
            }
            return org.apache.commons.io.IOUtils.toByteArray(inputStream);
        } catch (Exception e) {
            log.error("获取文件流失败, filePath: {}", filePath, e);
            throw new ServiceException(FileErrorCode.FILE_STREAM_GET_FAILED, e.getMessage());
        }
    }

    /**
     * 取流入参可以是 OSS key，也可以是本服务外网地址：还原成 key（仅还原本服务 URL 的编码，保留路径中的加号；原始 key 不解码）。
     */
    private static String objectKey(String filePath) {
        String externalNet = FileUploadUtils.loadExternalNet();
        String externalPrefix = CharSequenceUtil.isBlank(externalNet) ? null
                : (externalNet.endsWith("/") ? externalNet : externalNet + "/");
        return externalPrefix != null && filePath.startsWith(externalPrefix)
                ? URLDecoder.decode(filePath.substring(externalPrefix.length()).replace("+", "%2B"), StandardCharsets.UTF_8)
                : filePath;
    }

    private static String objectKeyOrNull(String filePath) {
        try {
            return objectKey(filePath);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Resource(name = "fileUploadExecutor")
    private ThreadPoolTaskExecutor fileUploadExecutor;

    /**
     * 批量下载文件内容
     * file-service 内部使用并行流下载，提升批量下载性能
     *
     * @param filePaths 文件路径列表
     * @return 文件路径 -> 文件内容字节数组 的映射
     */
    public Map<String, byte[]> batchGetFileInputStream(List<String> filePaths) {
        if (CollUtil.isEmpty(filePaths)) {
            return new HashMap<>();
        }
        // 私有文件整批拒绝：不能让并行读取里的拒绝被当成「读到空文件」。地址解码不了的单项跳过预检，仍在各自任务里按单项失败处理
        privateFileGuard.rejectPaths(filePaths.stream().filter(CharSequenceUtil::isNotBlank).map(SysFileService::objectKeyOrNull)
                .filter(Objects::nonNull).toList());

        // 使用 ConcurrentHashMap 保证线程安全
        Map<String, byte[]> result = new ConcurrentHashMap<>();
        List<CompletableFuture<Void>> futures = new ArrayList<>();

        for (String filePath : filePaths) {
            if (filePath == null) {
                continue;
            }
            CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                try {
                    result.put(filePath, getFileInputStream(filePath));
                } catch (Exception e) {
                    // 记录异常但不中断整体流程，根据业务需求决定是否放入null或空字节数组
                    log.warn("Failed to get file stream for path: {}", filePath, e);
                    result.put(filePath, new byte[0]);
                }
            }, fileUploadExecutor);
            futures.add(future);
        }

        try {
            // 等待所有任务完成
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        } catch (Exception e) {
            log.error("Batch get file stream failed with exception", e);
            throw new ServiceException(FileErrorCode.FILE_STREAM_GET_FAILED);
        }

        return result;
    }

    /**
     * 批量上传文件到 OSS
     * file-service 内部使用并行流上传，提升批量上传性能
     *
     * @param items 上传项列表
     * @return 文件路径 -> 是否成功 的映射
     */
    public Map<String, Boolean> batchUploadToOss(List<OssUploadItem> items) {
        if (CollUtil.isEmpty(items)) {
            return new HashMap<>();
        }
        privateFileGuard.rejectPaths(items.stream().filter(Objects::nonNull).map(OssUploadItem::getOssPath).filter(Objects::nonNull).toList());

        Map<String, Boolean> result = new ConcurrentHashMap<>();
        List<CompletableFuture<Void>> futures = new ArrayList<>();

        for (OssUploadItem item : items) {
            if (item == null || CharSequenceUtil.isBlank(item.getOssPath())) {
                continue;
            }
            CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                try {
                    result.put(item.getOssPath(), uploadToOss(item));
                } catch (Exception e) {
                    log.error("Failed to upload to oss for path: {}", item.getOssPath(), e);
                    result.put(item.getOssPath(), false);
                }
            }, fileUploadExecutor);
            futures.add(future);
        }

        try {
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        } catch (Exception e) {
            log.error("Batch upload to oss failed with exception", e);
            // 批量上传异常时，部分可能已经成功，这里可以选择抛出异常或者返回部分结果
            // 为保持一致性，这里记录日志并允许返回已完成的结果
        }

        return result;
    }

    private boolean uploadToOss(OssUploadItem item) {
        String contentBase64 = item.getContentBase64();
        if (CharSequenceUtil.isBlank(contentBase64)) {
            return false;
        }
        byte[] fileBytes;
        try {
            fileBytes = Base64.getDecoder().decode(contentBase64);
        } catch (IllegalArgumentException e) {
            log.error("Decode base64 content failed, ossPath: {}", item.getOssPath(), e);
            return false;
        }
        try (InputStream inputStream = new ByteArrayInputStream(fileBytes)) {
            String fileType = FileConfig.FILE_TYPE;
            String ossPath = item.getOssPath();
            if (FileConstant.FILE_OSS.equalsIgnoreCase(fileType)) {
                OssUtil.doUpload(inputStream, ossPath, item.getContentType());
                return true;
            }
            if (FileConstant.FILE_MINIO.equalsIgnoreCase(fileType)) {
                MinIoUtil.uploadFile(inputStream, FileConfig.MINIO_BUCKET_NAME, ossPath);
                return true;
            }
            log.error("Unsupported file storage type, fileType: {}", fileType);
            return false;
        } catch (Exception e) {
            log.error("Batch upload to oss failed, ossPath: {}", item.getOssPath(), e);
            return false;
        }
    }

    /**
     * 批量删除 OSS/MinIO 文件 (通过路径)
     *
     * @param ossPaths OSS 文件路径列表
     * @return 删除成功数量 (目前实现无法精确返回成功数，返回列表大小)
     */
    public int batchDeleteOssFiles(List<String> ossPaths) {
        if (CollUtil.isEmpty(ossPaths)) {
            return 0;
        }
        privateFileGuard.rejectPaths(ossPaths);

        String fileType = FileConfig.FILE_TYPE;
        if (FileConstant.FILE_OSS.equalsIgnoreCase(fileType)) {
            OssUtil.deleteObjects(ossPaths);
        } else if (FileConstant.FILE_MINIO.equalsIgnoreCase(fileType)) {
            try {
                MinIoUtil.removeObjects(FileConfig.MINIO_BUCKET_NAME, ossPaths);
            } catch (Exception e) {
                throw new ServiceException(FileErrorCode.FILE_DELETE_FAILED, e);
            }
        } else {
            log.warn("Unsupported file storage type for deletion: {}", fileType);
            return 0;
        }

        return ossPaths.size();
    }
}
