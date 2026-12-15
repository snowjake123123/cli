package com.huake.erp.file.controller;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.api.dto.OssUploadItem;
import com.huake.erp.file.service.FileHelper;
import com.huake.erp.file.service.FileHistoryRepairTaskService;
import com.huake.erp.file.vo.req.FileHistoryRepairReqVo;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.IFileService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.PrivateFileGuard;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.file.vo.req.OssTokenReqVo;
import com.huake.erp.log.annotation.LogIgnore;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.FileMiniMultipartUploadVo;
import com.huake.erp.model.system.vo.req.FileMiniTokenVo;
import com.huake.erp.model.system.vo.req.FileRenameReqVo;
import com.huake.erp.model.system.vo.req.FileUploadBatchReqVo;
import com.huake.erp.model.system.vo.req.FileUploadEndSaveVo;
import com.huake.erp.model.system.vo.req.FileUploadReq;
import com.huake.erp.model.system.vo.req.SysFileVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.vo.resp.SysObjFileVo;
import com.huake.erp.security.model.SecurityUserInfo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * 文件管理
 *
 * @author xiaokang
 * @since 2023-01-12
 */
@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.FILES)
@Api(tags = "附件管理")
public class SysFileController {


    @Resource
    private IFileService fileService;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private PrivateFileGuard privateFileGuard;

    @Resource
    private SysFileRelatedService fileRelatedService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private FileHelper fileHelper;

    @Resource
    private FileHistoryRepairTaskService fileHistoryRepairTaskService;

    /**
     * 批量预览或修复全库 OSS 历史异常附件，保留删除状态。
     *
     * @param reqVo 批量任务预览开关
     * @return 用于检索后台明细及汇总日志的任务 ID
     */
    @PostMapping("repairHistory")
    @ApiOperation(value = "批量修复历史异常附件", notes = "自动筛选全库异常文件，异步返回任务ID；明细和汇总见应用日志，默认仅预览")
    public BaseResult<Long> repairHistory(@RequestBody FileHistoryRepairReqVo reqVo) {
        return BaseResult.ofSuccess(fileHistoryRepairTaskService.submit(reqVo));
    }


    /**
     * 预存文件id
     *
     * @return #{@link obj}
     */
    @GetMapping(value = "getId")
    @ApiOperation(value = "预存文件id", notes = "upload")
    public BaseResult<Long> getFileId() {
        return BaseResult.ofSuccess(IdWorker.getId());
    }


    /**
     * 检查文件MD5
     *
     * @param md5      文件md5
     * @param fileName 文件名称
     * @return #{@link obj}
     */
    @GetMapping(value = "check")
    @ApiOperation(value = "检查文件MD5", notes = "upload")
    public BaseResult<Object> checkFileMd5(@RequestParam(value = "md5") String md5,
                                           @RequestParam(value = "fileName") String fileName) {
        return fileService.checkFileMd5(md5, fileName);
    }


    /**
     * 文件上传请求
     *
     * @param req 文件参数
     * @return 文件路径
     */
    @PostMapping("upload")
    @ApiOperation(value = "上传附件", notes = "upload")
    public BaseResult<BizFileResp> upload(FileUploadReq req) {
        try {
            return BaseResult.ofSuccess(fileService.uploadFile(req));
        } catch (Exception e) {
            log.error("上传附件失败", e);
            return BaseResult.ofFail(FileErrorCode.STREAM_FILE_UPLOAD_FAILED);
        }
    }

    /**
     * 文件上传请求
     *
     * @param fileUploadBatchReqVo 文件参数
     * @return 文件路径
     */
    @PostMapping(value = "upload/batch", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ApiOperation(value = "批量上传附件", notes = "upload")
    public BaseResult<List<BizFileResp>> uploadBatch(FileUploadBatchReqVo fileUploadBatchReqVo) {
        try {
            return BaseResult.ofSuccess(fileService.batchUploadFile(fileUploadBatchReqVo));
        } catch (Exception e) {
            log.error("上传附件失败", e);
            return BaseResult.ofFail(FileErrorCode.STREAM_FILE_UPLOAD_FAILED);
        }
    }

    /**
     * 查询附件
     *
     * @param fileId 文件id
     * @return #{@link SysFile}
     */
    @GetMapping("get/{fileId}")
    @ApiOperation(value = "查询附件", notes = "get")
    public BaseResult<SysFile> get(@PathVariable("fileId") Long fileId) {
        return BaseResult.ofSuccess(sysFileService.getFileByFileId(fileId));
    }

    /**
     * 查询附件和关联关系
     *
     * @param relatedId 文件关联表id
     * @return #{@link SysFile}
     */
    @GetMapping("getFileResp/{relatedId}")
    @ApiOperation(value = "查询附件和关联关系", notes = "get")
    public BaseResult<BizFileResp> getFileResp(@PathVariable("relatedId") Long relatedId) {
        return fileRelatedSearchService.getFileResp(relatedId);
    }

    /**
     * 查询附件和关联关系
     *
     * @param objId   关联ID
     * @param objType 关联类型
     * @return #{@link SysFile}
     */
    @GetMapping("get/rel/{objId}/{objType}")
    @ApiOperation(value = "查询附件和关联关系", notes = "查询附件和关联关系")
    public BaseResult<List<BizFileResp>> queryFileRespByObj(@PathVariable("objId") Long objId, @PathVariable("objType") Integer objType) {
        return BaseResult.ofSuccess(fileRelatedSearchService.queryFileRespByObj(Lists.newArrayList(objId), objType));
    }


    /**
     * 删除附件
     *
     * @param fileId 文件id
     * @return true
     */
    @PostMapping("delete/{fileId}/{objId}/{objType}")
    @ApiOperation(value = "删除附件", notes = "delete")
    @SysLog(value = "删除附件", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@PathVariable("fileId") Long fileId,
                                      @PathVariable("objId") Long objId,
                                      @PathVariable("objType") Integer objType) {
        fileRelatedService.deleteRelatedByIds(Lists.newArrayList(fileId), objId, objType);
        return BaseResult.ofSuccess();
    }


    /**
     * 查询fileId对应的文件是否存在
     *
     * @param fileIds 文件ids
     * @return 不存在的文件ids
     */
    @PostMapping("check/exists")
    @ApiOperation(value = "查询fileId对应的文件是否存在")
    public BaseResult<Set<Long>> checkFileExists(@RequestBody Set<Long> fileIds) {
        return BaseResult.ofSuccess(sysFileService.checkFileExists(fileIds));
    }


    /**
     * 批量获取文件流
     *
     * @param filePaths 文件路径列表
     * @return 文件路径 -> 文件内容字节数组 的映射
     */
    @IgnoreAuth
    @PostMapping("batchGetFileInputStream")
    @ApiOperation(value = "批量获取文件流")
    public BaseResult<Map<String, byte[]>> batchGetFileInputStream(@RequestBody List<String> filePaths) {
        try {
            return BaseResult.ofSuccess(sysFileService.batchGetFileInputStream(filePaths));
        } catch (ServiceException e) {
            // 业务拒绝（如私有文件 41036）原样返回，不改写成读取失败
            throw e;
        } catch (Exception e) {
            log.error("批量获取文件流失败 filePaths: {}", filePaths, e);
            return BaseResult.ofFailWithArgs(FileErrorCode.FILE_STREAM_GET_FAILED, e.getMessage());
        }
    }

    /**
     * 批量上传文件到 OSS
     * file-service 内部使用并行流上传，提升批量上传性能
     *
     * @param items 上传项列表
     * @return 文件路径 -> 是否成功 的映射
     */
    @PostMapping("batchUploadToOss")
    @ApiOperation(value = "批量上传文件到OSS")
    public BaseResult<Map<String, Boolean>> batchUploadToOss(@LogIgnore @RequestBody List<OssUploadItem> items) {
        try {
            return BaseResult.ofSuccess(sysFileService.batchUploadToOss(items));
        } catch (ServiceException e) {
            // 业务拒绝（如私有路径 41036）原样返回
            throw e;
        } catch (Exception e) {
            // 请求里带着文件内容（Base64），日志只记数量
            log.error("批量上传OSS失败, 共 {} 项", items == null ? 0 : items.size(), e);
            return BaseResult.ofFail(FileErrorCode.STREAM_FILE_UPLOAD_FAILED);
        }
    }

    @IgnoreAuth
    @PostMapping("getFileMapByObjIds")
    @ApiOperation(value = "批量查询文件信息 忽略租户")
    public BaseResult<Map<Long, SysObjFileVo>> getFileMapByObjIds(@RequestBody List<Long> objIds) {
        return BaseResult.ofSuccess(sysFileService.getFileMapByObjIds(objIds));
    }

    /**
     * 批量关联附件到指定的业务数据
     *
     * @param fileReq 业务附件信息-批量保存入参
     * @param objId   业务主键id
     * @return true or false
     */
    @PostMapping("updateFileRelated")
    @ApiOperation(value = "批量关联附件到指定的业务数据", notes = "update")
    public BaseResult<Boolean> updateFileRelated(@RequestBody BizFileReq fileReq, @RequestParam("objId") Long objId) {
        return BaseResult.ofSuccess(sysFileService.updateFileRelated(fileReq, objId));
    }

    /**
     * 批量关联附件到指定的业务数据
     *
     * @param fileReq 业务附件信息-批量保存入参
     * @return true or false
     */
    @PostMapping("updateFileRelatedSimple")
    @ApiOperation(value = "批量关联附件到指定的业务数据")
    public BaseResult<Boolean> updateFileRelatedSimple(@RequestBody BizFileReq fileReq) {
        return BaseResult.ofSuccess(sysFileService.updateFileRelated(fileReq));
    }

    /**
     * 根据外网方位地址批量查询文件
     *
     * @param filePaths 文件路径集合
     * @return #{@link SysFile}
     */
    @PostMapping("getSysFileByFileStoragePaths")
    @ApiOperation(value = "根据外网方位地址批量查询文件")
    public BaseResult<Set<SysFile>> getSysFileByFileStoragePaths(@RequestBody Set<String> filePaths) {
        return BaseResult.ofSuccess(sysFileService.getSysFileByFileStoragePaths(filePaths));
    }

    /**
     * 批量关联附件到指定的业务数据
     *
     * @param fileReqList 业务附件信息-批量保存入参
     * @param objId       业务主键id
     * @return true or false
     */
    @PostMapping("updateFileRelatedList")
    @ApiOperation(value = "批量关联附件到指定的业务数据")
    public BaseResult<Boolean> updateFileRelatedList(@RequestBody List<BizFileReq> fileReqList, @RequestParam("objId") Long objId) {
        return BaseResult.ofSuccess(sysFileService.updateFileRelated(fileReqList, objId));
    }

    /**
     * 一次性补建群发单显副本缺失的附件关联（异步执行）
     * <p>
     * 邮件数据量大、跨库查询耗时不可控，调用后立即返回，实际处理在后台异步进行，结果见日志
     *
     * @return 处理已启动的响应
     */
    @PostMapping("repairMassSingleShowAttachment")
    @ApiOperation(value = "一次性补建群发单显副本缺失的附件关联（异步）")
    public BaseResult<String> repairMassSingleShowAttachment() {
        SecurityUserInfo user = SecurityUtil.getUser();
        CompletableFuture.runAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                sysFileService.repairMassSingleShowMailAttachments();
            } catch (Exception e) {
                log.error("repair mass single show mail attachments failed", e);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        });
        return BaseResult.ofSuccess("附件关联补建任务已启动，请查看日志了解处理结果");
    }

    /**
     * 通过objId查询附件信息
     *
     * @param objId   关联业务id
     * @param objType 对象类型
     * @return 实例对象
     */
    @GetMapping("queryFilesByObjIdAndType/{objId}/{objType}")
    @ApiOperation(value = "通过objId查询附件信息")
    public BaseResult<List<SysFile>> queryFilesByObjIdAndType(@PathVariable("objId") Long objId, @PathVariable("objType") Integer objType) {
        return BaseResult.ofSuccess(sysFileService.queryFilesByObjIdAndType(objId, objType));
    }

    /**
     * 获取文件访问URL
     *
     * @param filePath 文件存储路径
     * @return 文件访问URL
     */
    @GetMapping("getFileAccessUrl")
    @ApiOperation(value = "获取文件访问URL")
    public BaseResult<String> getFileAccessUrl(@RequestParam("filePath") String filePath) {
        try {
            String accessUrl = sysFileService.getFileAccessUrl(filePath);
            return BaseResult.ofSuccess(accessUrl);
        } catch (ServiceException e) {
            // 业务拒绝（如私有文件 41036）原样返回，不改写成读取失败
            throw e;
        } catch (Exception e) {
            log.error("获取文件访问URL失败, filePath: {}", filePath, e);
            return BaseResult.ofFailWithArgs(FileErrorCode.E41030, e.getMessage());
        }
    }

    /**
     * 获取文件流
     *
     * @param filePath OSS对象键或当前文件服务配置的外网访问URL
     * @return 文件流字节数组
     */
    @GetMapping("getFileInputStream")
    @ApiOperation(value = "获取文件流")
    public BaseResult<byte[]> getFileInputStream(@RequestParam("filePath") String filePath) {
        try {
            byte[] fileBytes = sysFileService.getFileInputStream(filePath);
            return BaseResult.ofSuccess(fileBytes);
        } catch (ServiceException e) {
            // 业务拒绝（如私有文件 41036）原样返回，不改写成读取失败
            throw e;
        } catch (Exception e) {
            log.error("获取文件流失败, filePath: {}", filePath, e);
            return BaseResult.ofFailWithArgs(FileErrorCode.FILE_STREAM_GET_FAILED, e.getMessage());
        }
    }


    /**
     * 批量查询文件信息（忽略租户限制）
     *
     * @param objIds  对象ID列表
     * @param objType 对象类型
     * @return 对象ID与文件信息的映射
     */
    @IgnoreAuth
    @PostMapping("getFileByObjIdsIgnoreTenant")
    @ApiOperation(value = "批量查询文件信息（忽略租户限制）")
    public BaseResult<Map<Long, SysObjFileVo>> getFileByObjIdsIgnoreTenant(@RequestBody List<Long> objIds,
                                                                           @RequestParam("objType") Integer objType) {
        return BaseResult.ofSuccess(sysFileService.getFileByObjIdsIgnoreTenant(objIds, objType));
    }

    /**
     * 批量删除指定类型的文件
     * 同时删除：OSS 物理文件、SysFile 记录、SysFileRelated 关联记录
     *
     * @param objIds  业务对象ID列表
     * @param objType 文件类型
     * @return 删除的文件数量
     */
    @IgnoreAuth
    @PostMapping("batchDeleteFilesByType")
    @ApiOperation(value = "批量删除指定类型的文件")
    public BaseResult<Integer> batchDeleteFilesByType(@RequestBody List<Long> objIds,
                                                      @RequestParam("objType") Integer objType) {
        // 云记等私有业务走自己的已鉴权释放；这里只放行公共文件（类型和实际文件都要核对）
        privateFileGuard.rejectType(objType);
        privateFileGuard.rejectFiles(fileRelatedService.getFileRelatedByObjIds(objIds, objType).stream()
                .filter(vo -> vo.getFiles() != null).flatMap(vo -> vo.getFiles().stream()).map(SysFile::getFileId).toList());
        int deleted = sysFileService.batchDeleteFilesByObjIdsAndType(objIds, objType);
        return BaseResult.ofSuccess(deleted);
    }


    /**
     * 下载附件
     *
     * @param response http servlet响应对象
     */
    @GetMapping("/download")
    @ApiOperation(value = "下载附件")
    @SysLog(value = "下载附件", logType = LogEnumType.DOWNLOAD)
    public void downloadFile(HttpServletRequest request,
                             HttpServletResponse response,
                             @RequestParam("relatedId") Long relatedId) {
        fileService.downloadFile(request, response, relatedId);
    }


    /**
     * 文件拷贝并返回地址
     *
     * @param relatedId 文件关联id 非文件id
     */
    @GetMapping("/copyAndGet/{relatedId}")
    @ApiOperation(value = "文件拷贝并返回地址")
    public BaseResult<String> copyAndGet(@PathVariable("relatedId") Long relatedId) {
        return fileService.copyAndGetByRelated(relatedId);
    }


    /**
     * 未关联文件预览
     *
     * @param fileId   文件id
     * @param fileName 上传文件名称
     */
    @GetMapping("/copyAndGet/file/{fileId}")
    @ApiOperation(value = "未关联文件预览")
    public BaseResult<String> copyAndGetByFile(@PathVariable("fileId") Long fileId, @RequestParam("fileName") String fileName) {
        return fileService.copyAndGetByFile(fileId, fileName);
    }


    /**
     * 打包下载附件 通过关联ID
     *
     * @param response http servlet响应对象
     * @return 信息提示
     */
    @PostMapping("/download/zip/related")
    @ApiOperation(value = "打包下载附件")
    @SysLog(value = "打包下载附件", logType = LogEnumType.DOWNLOAD)
    public BaseResult<String> downloadZipRelFile(HttpServletResponse response, @RequestBody List<Long> relatedIds,
                                                 @RequestParam(value = "downloadName", required = false) String downloadName) {
        return fileService.downloadZipRelFile(response, relatedIds, downloadName);
    }


    /**
     * 修改文件名称
     */
    @PostMapping("update/name")
    @ApiOperation(value = "修改文件名称", notes = "update")
    @SysLog(value = "修改文件名称", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateFileName(@RequestBody FileRenameReqVo fileRenameReqVo) {
        return sysFileService.rename(fileRenameReqVo);
    }

    /**
     * 阿里云token获取
     *
     * @param ossTokenReqVo 临时凭证获取对象
     */
    @PostMapping("get/oss/token")
    @ApiOperation(value = "阿里云token获取,durationSeconds为token有效时间，临时访问凭证的有效时间，单位为秒。最小值为900，最大值以当前角色设定的最大会话时间为准。当前角色最大会话时间取值范围为900秒~3600秒", notes = "update")
    public BaseResult<Object> getOssToken(@RequestBody OssTokenReqVo ossTokenReqVo) {
        return fileHelper.getOssToken(ossTokenReqVo.getDurationSeconds(), ossTokenReqVo.getObjType(), null, ossTokenReqVo.getForceFresh());
    }

    /**
     * 文件上传完成后增加文件数据
     */
    @PostMapping("uploadEndSave")
    @ApiOperation(value = "文件上传完成后增加文件数据", notes = "update")
    @SysLog(value = "文件上传完成后增加文件数据", logType = LogEnumType.UPDATE)
    public BaseResult<List<SysFileVo>> uploadEndSave(@RequestBody FileUploadEndSaveVo req) {
        return fileService.uploadEndSave(req);
    }

    /**
     * 根据文件fullName获取文件数据
     */
    @PostMapping("get/files/code")
    @ApiOperation(value = "根据文件md5Code获取文件数据")
    public BaseResult<List<SysFileVo>> getSysFilesByMd5Code(@RequestBody List<SysFile> files) {
        // 检查租户存储容量是否超限
        if (sysFileService.checkTenantCapacity(SecurityUtil.getUser().getTenantId())) {
            return BaseResult.ofFail(CommonErrorCode.TENANT_FILE_CAPACITY_OVER_LIMIT);
        }
        return BaseResult.ofSuccess(sysFileService.dealSysFilesByMd5Code(files));
    }

    /**
     * miniIO token获取
     *
     * @param fileMiniTokenVo 文件临时凭证数据
     */
    @PostMapping("get/mini/token")
    @ApiOperation(value = "miniIO token获取", notes = "update")
    public BaseResult<Object> getMiniToken(@RequestBody FileMiniTokenVo fileMiniTokenVo) {
        return fileHelper.getOssToken(fileMiniTokenVo.getDurationSeconds(), fileMiniTokenVo.getObjType(), fileMiniTokenVo.getObjName(), false);
    }

    /**
     * 返回分片上传需要的签名数据URL及 uploadId
     *
     * @param fileMiniTokenVo 文件临时凭证数据
     */
    @PostMapping("get/mini/createMultipartUpload")
    @ApiOperation(value = "返回分片上传需要的签名数据URL及 uploadId", notes = "update")
    public BaseResult<Object> createMultipartUpload(@RequestBody FileMiniTokenVo fileMiniTokenVo) {
        return fileService.createMultipartUpload(fileMiniTokenVo.getDurationSeconds(), fileMiniTokenVo.getObjType(), fileMiniTokenVo.getObjName(), fileMiniTokenVo.getChunkSize());
    }

    /**
     * 分片上传完后合并
     *
     * @param fileMiniMultipartUploadVo 文件合并数据
     */
    @PostMapping("get/mini/completeMultipartUpload")
    @ApiOperation(value = "分片上传完后合并", notes = "update")
    public BaseResult<Object> completeMultipartUpload(@RequestBody FileMiniMultipartUploadVo fileMiniMultipartUploadVo) {
        return fileService.completeMultipartUpload(fileMiniMultipartUploadVo.getObjName(), fileMiniMultipartUploadVo.getUploadId());
    }

    /**
     * 处理历史fileBytes为0的数据
     *
     * @return {@link BaseResult }<{@link Object }>
     */
    @PostMapping("dealHistoryFileRelatedBytes")
    @ApiOperation(value = "处理历史fileBytes为0的数据", notes = "update")
    public BaseResult<Object> dealHistoryFileRelatedBytes() {
        return fileRelatedService.dealHistoryFileRelatedBytes();
    }

    /**
     * 处理历史重复文件数据
     *
     * @return {@link BaseResult }<{@link Object }>
     */
    @PostMapping("dealMd50File")
    @ApiOperation(value = "处理md5=0的历史文件数据", notes = "update")
    public BaseResult<Object> dealMd50File() {
        return sysFileService.dealMd50File();
    }

    /**
     * 处理历史重复文件数据
     *
     * @return {@link BaseResult }<{@link Object }>
     */
    @PostMapping("dealHistoryDuplicateFile")
    @ApiOperation(value = "处理历史重复文件数据", notes = "update")
    public BaseResult<Object> dealHistoryDuplicateFile() {
        return sysFileService.dealHistoryDuplicateFile();
    }
    /**
     * 批量删除 OSS 文件 (通过路径)
     * 邮件清理等免鉴权定时任务通过 Feign 调用，无登录用户上下文，实现须避免依赖当前登录用户
     *
     * @param ossPaths OSS 文件路径列表
     * @return 删除的数量
     */
    @IgnoreAuth
    @PostMapping("batchDeleteOssFiles")
    @ApiOperation(value = "批量删除OSS文件")
    public BaseResult<Integer> batchDeleteOssFiles(@RequestBody List<String> ossPaths) {
        try {
            return BaseResult.ofSuccess(sysFileService.batchDeleteOssFiles(ossPaths));
        } catch (ServiceException e) {
            // 业务拒绝（如私有路径 41036）原样返回
            throw e;
        } catch (Exception e) {
            log.error("批量删除OSS文件失败, paths: {}", ossPaths, e);
            return BaseResult.ofFail(FileErrorCode.FILE_DELETE_FAILED);
        }
    }
}

