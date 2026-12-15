package com.huake.erp.file.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Tuple;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.FileConstant;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.FileDownloadUtils;
import com.huake.erp.common.tools.util.FileNameFormatUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.api.dto.MailAttachmentDto;
import com.huake.erp.file.config.AssertAllowedMimeTypeConfig;
import com.huake.erp.file.config.FileConfig;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.IFileService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.PrivateFileGuard;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.file.util.FileByteSizeConvert;
import com.huake.erp.file.util.FileUploadUtils;
import com.huake.erp.file.util.InputStreamUploadUtils;
import com.huake.erp.file.util.MinIoUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.FileDownLoadVo;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.FileUploadBatchReqVo;
import com.huake.erp.model.system.vo.req.FileUploadEndSaveVo;
import com.huake.erp.model.system.vo.req.FileUploadReq;
import com.huake.erp.model.system.vo.req.SysFileVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import io.minio.CreateMultipartUploadResponse;
import io.minio.ListPartsResponse;
import io.minio.messages.Part;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 附件管理
 *
 * @author xiaokang
 * @since 2022-12-28
 */
@Slf4j
@Service
public class FileServiceImpl implements IFileService {
    private static final Pattern MD5_HEX = Pattern.compile("[0-9a-fA-F]{32}");
    /**
     * 邮件附件 Tuple 中文件摘要（MD5）的位置
     */
    private static final int FILE_CODE_INDEX = 4;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private SysFileRelatedService fileRelatedService;
    @Resource
    private PrivateFileGuard privateFileGuard;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;


    /**
     * 允许上传的多媒体类型配置文件
     */
    @Resource
    private AssertAllowedMimeTypeConfig mimeTypeConfig;


    /**
     * 文件上传接口
     *
     * @param req 文件参数
     * @return 访问地址
     */
    @Override
    public BizFileResp uploadFile(FileUploadReq req) {
        Integer objType = req.getObjType();
        if (Objects.isNull(objType)) {
            throw new ServiceException(FileErrorCode.PLEASE_SPECIFY_BUSINESS_TYPE);
        }
        MultipartFile[] files = new MultipartFile[1];
        files[0] = req.getFile();
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysFileVo> sysFiles = batchUploadFile(files, objType, req.getObjId(), req.getIsRelated(), user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName());
        if (CollUtil.isNotEmpty(sysFiles)) {
            SysFileVo file = sysFiles.get(0);
            if (Objects.isNull(file)) {
                return null;
            }
            return BeanUtil.copyProperties(file, BizFileResp.class);
        }
        return null;
    }

    /**
     * 批量上传
     *
     * @param fileUploadBatchReqVo 附件信息
     * @return 批量上传的结果
     */
    @Override
    public List<BizFileResp> batchUploadFile(FileUploadBatchReqVo fileUploadBatchReqVo) {
        Integer objType = fileUploadBatchReqVo.getObjType();
        if (Objects.isNull(objType)) {
            throw new ServiceException(FileErrorCode.PLEASE_SPECIFY_BUSINESS_TYPE);
        }
        if (Objects.isNull(fileUploadBatchReqVo.getFileArray()) || fileUploadBatchReqVo.getFileArray().length == 0) {
            throw new ServiceException(FileErrorCode.PLEASE_SPECIFY_FILE);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysFileVo> sysFiles = batchUploadFile(fileUploadBatchReqVo.getFileArray(), objType,
                fileUploadBatchReqVo.getObjId(), fileUploadBatchReqVo.getIsRelated(), user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName());
        List<BizFileResp> result = Lists.newArrayList();
        if (CollUtil.isEmpty(sysFiles)) {
            return result;
        }
        for (SysFileVo sysFile : sysFiles) {
            if (Objects.isNull(sysFile)) {
                continue;
            }
            BizFileResp fileResp = BeanUtil.copyProperties(sysFile, BizFileResp.class);
            result.add(fileResp);
        }
        return result;
    }


    /**
     * 下载附件
     *
     * @param response  resp
     * @param relatedId 附件关联id
     */
    @Override
    public void downloadFile(HttpServletRequest request, HttpServletResponse response, Long relatedId) {
        privateFileGuard.rejectRelated(List.of(relatedId));
        SysFileRelated fileRelated = fileRelatedService.getFileRelatedById(relatedId);
        if (fileRelated == null || CharSequenceUtil.isBlank(fileRelated.getFilePath())) {
            throw new ServiceException(FileErrorCode.FILE_NOT_EXIST);
        }
        try {
            SysFile sysFile = sysFileService.getFileByFileId(fileRelated.getFileId());
            if (sysFile == null || CharSequenceUtil.isBlank(sysFile.getFilePath())) {
                throw new ServiceException(FileErrorCode.FILE_NOT_EXIST);
            }
            FileDownloadUtils.downloadFile(response, BeanUtil.copyProperties(sysFile, FileDownLoadVo.class));
        } catch (Exception e) {
            log.error("文件下载异常 {}", e.getMessage(), e);
            throw new ServiceException(FileErrorCode.FILE_DOWNLOAD_ERROR);
        }
    }


    /**
     * 根据文件关联id打包下载
     *
     * @param relatedIds 文件关联id
     * @return BizFileResp
     */
    @Override
    public BaseResult<String> downloadZipRelFile(HttpServletResponse response, List<Long> relatedIds, String downloadName) {
        if (CollUtil.isEmpty(relatedIds)) {
            return BaseResult.ofFail(FileErrorCode.PLEASE_SELECT_THE_FILE_YOU_NEED_TO_DOWNLOAD);
        }
        privateFileGuard.rejectRelated(relatedIds);
        List<SysFileRelated> relatedFiles = fileRelatedService.getBaseMapper().selectByIds(relatedIds);
        List<SysFile> sysFiles = sysFileService.selectUnDelFileByFileIds(relatedFiles.stream().map(SysFileRelated::getFileId).toList());
        if (CollUtil.isEmpty(relatedFiles) || CollUtil.isEmpty(sysFiles)) {
            return BaseResult.ofFail(FileErrorCode.FILE_TO_BE_DOWNLOADED_DOES_NOT_EXIST);
        }
        Map<Long, SysFile> sysFileMap = sysFiles.stream().collect(Collectors.toMap(SysFile::getFileId, sysFile -> sysFile, (k1, k2) -> k1));
        List<SysFile> files = new ArrayList<>();
        for (SysFileRelated relatedFile : relatedFiles) {
            SysFile file = sysFileMap.get(relatedFile.getFileId());
            if (Objects.nonNull(file)) {
                if (CharSequenceUtil.isNotBlank(relatedFile.getObjFileName())) {
                    String objFileName = relatedFile.getObjFileName();
                    // 获取文件名和后缀
                    String extension = CharSequenceUtil.subAfter(objFileName, ".", true);
                    if (file.getFileExt().equals(extension)) {
                        file.setFileRealName(relatedFile.getObjFileName());
                    } else {
                        file.setFileRealName(relatedFile.getObjFileName() + "." + file.getFileExt());
                    }
                }
                files.add(file);
            }
        }
        FileDownloadUtils.downloadZipFile(response, files, downloadName);
        return BaseResult.ofSuccess();
    }


    /**
     * 批量上传附件
     *
     * @param files     附件信息
     * @param objType   业务类型
     * @param objId     业务id
     * @param isRelated 是否关联业务
     * @param tenantId  租户id
     * @param orgId     组织id
     * @param userId    用户id
     * @return #{@link SysFile}
     */
    @Override
    public List<SysFileVo> batchUploadFile(MultipartFile[] files, Integer objType, Long objId, Boolean isRelated, Long tenantId, Long orgId, Long userId, String realName) {
        privateFileGuard.rejectType(objType);
        // 检查租户存储容量是否超限
        if (sysFileService.checkTenantCapacity(tenantId)) {
            throw new ServiceException(CommonErrorCode.TENANT_FILE_CAPACITY_OVER_LIMIT);
        }
        // 校验上传格式
        for (MultipartFile file : files) {
            FileUploadUtils.assertAllowed(file, mimeTypeConfig.getDefaultAllowedExtension());
        }
        List<SysFile> sysFileData = new ArrayList<>();
        for (MultipartFile file : files) {
            SysFile sysFile = new SysFile();
            try (InputStream inputStream = file.getInputStream()) {
                sysFile.setMd5Code(DigestUtil.md5Hex(inputStream));
                sysFile.setFileBytes((long) inputStream.available());
                sysFile.setFileRealName(file.getOriginalFilename());
                sysFileData.add(sysFile);
            } catch (Exception e) {
                log.error("文件计算MD5值失败！sysFile = {}", file);
            }
        }
        List<SysFileVo> uploadedFile = sysFileService.dealSysFilesByMd5Code(sysFileData);
        List<SysFile> fileList = BeanUtil.copyToList(uploadedFile, SysFile.class);
        List<SysFile> sysFiles = FileUploadUtils.upload(files, objType, fileList, tenantId, orgId);
        uploadedFile.addAll(sysFileService.saveFile(sysFiles, objType, objId, isRelated, tenantId, orgId, userId, realName));
        return uploadedFile;
    }


    /**
     * 保存邮件同步附件-通过流的方式
     *
     * @param tuples   附件信息
     * @param objType  业务类型
     * @param tenantId 租户id
     * @param orgId    组织id
     */
    @Override
    public void uploadMailInputStream(List<Tuple> tuples, Integer objType, Long tenantId, Long orgId, Long userId) {
        // 对象名是 {租户}/{组织}/{业务目录}/{md5}.{扩展名}：类型必须是已知的公共业务、摘要必须是 MD5，不能借它把对象写进别的目录
        privateFileGuard.rejectType(objType);
        if (!Boolean.TRUE.equals(FileObjTypeEnum.containKey(objType))) {
            throw new ServiceException(FileErrorCode.PLEASE_SPECIFY_BUSINESS_TYPE);
        }
        // 每个附件都要有合法摘要（空的也不行：同扩展名会写到同一个对象名）
        if (tuples.stream().map(tuple -> (String) tuple.get(FILE_CODE_INDEX)).anyMatch(code -> code == null || !MD5_HEX.matcher(code).matches())) {
            throw new ServiceException(FileErrorCode.FILE_CODE_INVALID);
        }
        // 解析所有文件fileCode
        Set<String> allFileCode = parseAllFileCode(tuples);
        List<String> md5CodeList = allFileCode.stream().filter(Objects::nonNull).toList();
        // 查询fileCode存在的文件
        List<SysFile> existFiles = sysFileService.getFileByMd5Code(md5CodeList);
        // 过滤当前文件类型的文件
        existFiles = existFiles.stream().filter(v -> FileConfig.FILE_TYPE.equals(v.getFileSourceType())).collect(Collectors.toList());
        Map<String, List<SysFile>> existFileMd5CodeMap = existFiles.stream().collect(Collectors.groupingBy(SysFile::getMd5Code));
        Map<Long, List<SysFile>> fileMap = InputStreamUploadUtils.uploadByInputStream(existFileMd5CodeMap, tuples, objType, tenantId, orgId);
        if (MapUtil.isEmpty(fileMap)) {
            return;
        }
        Set<String> saveMd5CodeSet = new HashSet<>();
        // 文件服务器已存在的文件  不再次上传  避免空间浪费
        List<SysFile> reqFiles = new ArrayList<>();
        fileMap.forEach((key, value) -> reqFiles.addAll(value));
        // 需要保存的附件
        List<SysFile> saveFiles = new ArrayList<>();
        List<SysFile> updateFilePathList = new ArrayList<>();
        List<SysFile> trueExistsFiles = new ArrayList<>();
        for (SysFile sysFile : reqFiles) {
            sysFile.setFileSourceType(FileConfig.FILE_TYPE);
            // fileId为空说明是新上传的需要保存记录
            if (Boolean.FALSE.equals(sysFile.getIsExists())) {
                if (sysFile.getNeedUpdatePath()) {
                    // 需要修改
                    updateFilePathList.add(sysFile);
                } else {
                    // 需要新增
                    sysFile.setFileId(IdWorker.getId());
                    if (saveMd5CodeSet.add(sysFile.getMd5Code())) {
                        saveFiles.add(sysFile);
                    }
                }
            } else {
                // 真实存在的
                trueExistsFiles.add(sysFile);
            }
        }
        saveFileAndFileRelated(objType, saveFiles, updateFilePathList, trueExistsFiles, fileMap, tenantId, orgId, userId);
    }

    @Override
    public void uploadMailAttachment(List<MailAttachmentDto> attachments, Integer objType, Long tenantId, Long orgId, Long userId) {
        if (CollUtil.isEmpty(attachments)) {
            return;
        }

        // 转换DTO为Tuple格式
        List<Tuple> tuples = convertToTuples(attachments);

        // 复用现有的处理逻辑
        uploadMailInputStream(tuples, objType, tenantId, orgId, userId);
    }

    private List<Tuple> convertToTuples(List<MailAttachmentDto> attachments) {
        List<Tuple> tuples = Lists.newArrayList();

        for (MailAttachmentDto dto : attachments) {
            try {
                // 解码Base64文件内容
                byte[] fileBytes = java.util.Base64.getDecoder().decode(dto.getFileContent());

                // 创建ByteArrayDataSource
                javax.mail.util.ByteArrayDataSource dataSource =
                        new javax.mail.util.ByteArrayDataSource(fileBytes, dto.getContentType());
                dataSource.setName(dto.getFileName());

                // 创建Tuple对象：摘要由服务端按内容计算（用于查重和对象名，不信调用方报的）
                Tuple tuple = new Tuple(dataSource, dto.getMailId(), dto.getObjType(),
                        dto.getFileName(), DigestUtil.md5Hex(fileBytes));
                tuples.add(tuple);
            } catch (Exception e) {
                log.error("转换MailAttachmentDto为Tuple失败: {}", e.getMessage(), e);
            }
        }

        return tuples;
    }

    private static Set<String> parseAllFileCode(List<Tuple> tuples) {
        Set<String> fileCodes = new HashSet<>();
        for (Tuple tuple : tuples) {
            if (CharSequenceUtil.isBlank(tuple.get(FILE_CODE_INDEX))) {
                continue;
            }
            fileCodes.add(tuple.get(FILE_CODE_INDEX));
        }
        return fileCodes;
    }


    /**
     * 附件保存
     *
     * @param objType    业务类型
     * @param saveFiles  需要保存的
     * @param existFiles 已存在的
     * @param fileMap    邮件和file映射map
     */
    private void saveFileAndFileRelated(Integer objType, List<SysFile> saveFiles, List<SysFile> updateFilePathList, List<SysFile> existFiles,
                                        Map<Long, List<SysFile>> fileMap, Long tenantId, Long orgId, Long userId) {
        // 新增的
        if (CollUtil.isNotEmpty(saveFiles)) {
            sysFileService.batchSaveFiles(saveFiles);
        }
        // 修改的
        if (CollUtil.isNotEmpty(updateFilePathList)) {
            sysFileService.updateBatchById(updateFilePathList);
        }
        // 所有文件
        List<SysFile> allFiles = Lists.newArrayList(existFiles);
        allFiles.addAll(saveFiles);
        allFiles.addAll(updateFilePathList);
        Map<String, List<SysFile>> allMd5CodeMap = allFiles.stream().collect(Collectors.groupingBy(SysFile::getMd5Code));
        List<SysFileRelated> relatedList = Lists.newArrayList();
        fileMap.forEach((mailId, files) -> files.forEach(file -> {
            SysFileRelated fileRelated = new SysFileRelated();
            fileRelated.setObjType(objType);
            fileRelated.setObjId(mailId);
            List<SysFile> fileList = allMd5CodeMap.get(file.getMd5Code());
            if (CollUtil.isEmpty(fileList)) {
                return;
            }
            SysFile sysFile = fileList.get(0);
            fileRelated.setFileId(sysFile.getFileId());
            fileRelated.setFileBytes(FileByteSizeConvert.parse(sysFile.getFileSize()));
            // 当原始文件名为空时（如邮件内嵌附件无文件名），回退到已有文件记录的 fileRealName
            String fileName = file.getFileRealName();
            if (CharSequenceUtil.isBlank(fileName)) {
                fileName = sysFile.getFileRealName();
            }
            fileRelated.setObjFileName(fileName);
            fileRelated.setFileName(fileName);
            fileRelated.setTenantId(tenantId);
            fileRelated.setOrgId(orgId);
            fileRelated.setCreateTime(new Date());
            fileRelated.setCreateBy(userId);
            relatedList.add(fileRelated);
        }));
        fileRelatedService.saveFileRelated(relatedList);
    }


    /**
     * 校验文件是否存在
     *
     * @param md5      文件md5
     * @param fileName 文件名称
     * @return #{@link Object}
     */
    @Override
    public BaseResult<Object> checkFileMd5(String md5, String fileName) {
        try {
            // 与去重同一套候选：未删除的公共读文件、当前存储方式、对象确实存在（私有读文件不对通用上传开放）
            SysFile sysFile = sysFileService.getFileByMd5Code(List.of(md5)).stream()
                    .filter(f -> FileConfig.FILE_TYPE.equalsIgnoreCase(f.getFileSourceType()))
                    .filter(f -> Boolean.TRUE.equals(FileUploadUtils.fileExists(f)))
                    .findFirst().orElse(null);
            // 上传的文件 和 配置文件 同时存在 则 当前状态码为 200
            if (sysFile != null) {
                return BaseResult.ofSuccess(HttpStatus.OK.value(), "文件已上传成功", sysFile);
            }
            return BaseResult.ofSuccess(HttpStatus.NOT_FOUND.value(), "文件不存在", null);
        } catch (Exception e) {
            log.error("checkFileMd5 {}", e.getMessage(), e);
            return BaseResult.ofFail(FileErrorCode.CHECK_FILE_MD5_EXCEPTION);
        }
    }


    /**
     * 文件上传完成后增加文件数据
     *
     * @param req 文件参数
     * @return obj
     */
    @Override
    public BaseResult<List<SysFileVo>> uploadEndSave(FileUploadEndSaveVo req) {
        //保存文件信息
        SecurityUserInfo user = SecurityUtil.getUser();
        List<SysFileVo> sysFiles = sysFileService.saveFile(req.getSysFiles(), req.getObjType(), req.getObjId(), req.getIsRelated(),
                user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName());
        return BaseResult.ofSuccess(sysFiles);
    }


    /**
     * 文件拷贝并返回地址
     *
     * @param relatedId 文件关联id 非文件id
     */
    @Override
    public BaseResult<String> copyAndGetByRelated(Long relatedId) {
        privateFileGuard.rejectRelated(List.of(relatedId));
        SysFileRelated fileRelated = fileRelatedSearchService.getFileRelatedById(relatedId);
        if (fileRelated == null) {
            throw new ServiceException(FileErrorCode.REL_FILE_NOT_EXIST);
        }
        SysFile sysFile = sysFileService.getFileByFileId(fileRelated.getFileId());
        if (sysFile == null || CharSequenceUtil.isBlank(sysFile.getFilePath())) {
            throw new ServiceException(FileErrorCode.FILE_NOT_EXIST);
        }
        // 判断文件是否存在
        if (Boolean.FALSE.equals(FileUploadUtils.fileExists(sysFile))) {
            throw new ServiceException(FileErrorCode.FILE_ERROR);
        }

        String fileName = FileNameFormatUtil.format4OfficeAppView(fileRelated.getFileName());
        // 查询是否缓存过该文件
        sysFile.setFileRealName(fileName);
        String tempKey = FileConstant.getPreviewFileTempKey(sysFile.getMd5Code());
        String filePath = RedisUtil.hashGet(tempKey, fileName);
        if (CharSequenceUtil.isNotBlank(filePath)) {
            return BaseResult.ofSuccess(filePath);
        }
        String copyFilePath = FileUploadUtils.copyFile(sysFile);
        if (CharSequenceUtil.isNotBlank(copyFilePath)) {
            RedisUtil.hashSet(tempKey, fileName, copyFilePath, CommonConstants.ONE_DAY_MILLIONS);
        }
        return BaseResult.ofSuccess(copyFilePath);
    }


    /**
     * 未关联文件预览
     *
     * @param fileId   文件id
     * @param fileName 上传文件名称
     */
    @Override
    public BaseResult<String> copyAndGetByFile(Long fileId, String fileName) {
        privateFileGuard.rejectFiles(List.of(fileId));
        SysFile sysFile = sysFileService.getFileByFileId(fileId);
        if (sysFile == null || CharSequenceUtil.isBlank(sysFile.getFilePath())) {
            throw new ServiceException(FileErrorCode.FILE_NOT_EXIST);
        }
        // 判断文件是否存在
        if (Boolean.FALSE.equals(FileUploadUtils.fileExists(sysFile))) {
            throw new ServiceException(FileErrorCode.FILE_ERROR);
        }

        // 查询是否缓存过该文件
        fileName = FileNameFormatUtil.format4OfficeAppView(fileName);
        sysFile.setFileRealName(fileName);
        String tempKey = FileConstant.getPreviewFileTempKey(sysFile.getMd5Code());
        String filePath = RedisUtil.hashGet(tempKey, fileName);
        if (CharSequenceUtil.isNotBlank(filePath)) {
            return BaseResult.ofSuccess(filePath);
        }
        String copyFilePath = FileUploadUtils.copyFile(sysFile);
        if (CharSequenceUtil.isNotBlank(copyFilePath)) {
            RedisUtil.hashSet(tempKey, fileName, copyFilePath, CommonConstants.ONE_DAY_MILLIONS);
        }
        return BaseResult.ofSuccess(copyFilePath);
    }


    /**
     * 创建minio分片上传
     *
     * @param durationSeconds url超时时间
     * @param objType         业务类型
     * @param objName         文件名称
     * @param chunkSize       分片个数
     * @return obj
     */
    @Override
    public BaseResult<Object> createMultipartUpload(Long durationSeconds, Integer objType, String objName, Integer chunkSize) {
        privateFileGuard.rejectType(objType);
        if (FileConstant.FILE_OSS.equalsIgnoreCase(FileConfig.FILE_TYPE)) {
            return BaseResult.ofSuccess();
        } else if (FileConstant.FILE_MINIO.equalsIgnoreCase(FileConfig.FILE_TYPE)) {
            SecurityUserInfo user = SecurityUtil.getUser();
            Long tenantId = user.getTenantId();
            Long orgId = user.getOrgId();
            // 1. 根据文件名创建签名
            Map<String, Object> result = new HashMap<>();
            // 2. 获取uploadId
            try {
                CreateMultipartUploadResponse response = MinIoUtil.uploadId(null, objName, null, null, objType, tenantId, orgId);
                String uploadId = response.result().uploadId();
                result.put("uploadId", uploadId);
                // 3. 请求Minio 服务，获取每个分块带签名的上传URL
                Map<String, String> reqParams = new HashMap<>();
                reqParams.put("uploadId", uploadId);
                reqParams.put("response-content-type", "application/json");
                // 4. 循环分块数 从1开始
                for (int i = 1; i <= chunkSize; i++) {
                    reqParams.put("partNumber", String.valueOf(i));
                    // 获取URL
                    String uploadUrl = Objects.requireNonNull(MinIoUtil.getMiniSessionToken(durationSeconds, objName, objType, reqParams, tenantId, orgId)).getStsToken();
                    result.put("chunk_" + (i - 1), uploadUrl); // 添加到集合
                }
                //增加文件存储路径
                String ossFinalPath = FileUploadUtils.getOssFinalPath(tenantId, orgId, objType);
                result.put("objName", ossFinalPath + objName);
                return BaseResult.ofSuccess(result);
            } catch (Exception e) {
                log.info("createMultipartUpload.error", e);
            }
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 分片上传完后合并
     *
     * @param objName  文件名称
     * @param uploadId 合并id
     */
    @Override
    public BaseResult<Object> completeMultipartUpload(String objName, String uploadId) {
        try {
            Part[] parts = new Part[10000];
            ListPartsResponse partResult = MinIoUtil.listMultipart(null, objName, 1000, 0, uploadId);
            int partNumber = 1;
            log.info(partResult.result().partList().size() + "========================");
            for (Part part : partResult.result().partList()) {
                parts[partNumber - 1] = new Part(partNumber, part.etag());
                partNumber++;
            }
            MinIoUtil.completeMultipartUpload(null, objName, uploadId, parts, null, null);
        } catch (Exception e) {
            log.error("completeMultipartUpload exception", e);
            return BaseResult.ofFail(FileErrorCode.COMPLETE_MULTIPART_UPLOAD_EXCEPTION);
        }

        return BaseResult.ofSuccess();
    }

}


