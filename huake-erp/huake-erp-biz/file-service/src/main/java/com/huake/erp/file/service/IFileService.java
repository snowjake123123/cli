package com.huake.erp.file.service;

import cn.hutool.core.lang.Tuple;
import com.huake.erp.file.api.dto.MailAttachmentDto;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.FileUploadBatchReqVo;
import com.huake.erp.model.system.vo.req.FileUploadEndSaveVo;
import com.huake.erp.model.system.vo.req.FileUploadReq;
import com.huake.erp.model.system.vo.req.SysFileVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.List;

/**
 * 文件上传接口
 *
 * @author xiaokang
 * @since 2022-12-28
 */
public interface IFileService {


    /**
     * 文件上传接口
     *
     * @param req 文件参数
     * @return 访问地址
     */
    BizFileResp uploadFile(FileUploadReq req);


    /**
     * 批量上传附件
     *
     * @param fileUploadBatchReqVo 附件信息
     * @return #{@link BizFileResp}
     */
    List<BizFileResp> batchUploadFile(FileUploadBatchReqVo fileUploadBatchReqVo);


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
     * @return #{@link SysFileVo}
     */
    List<SysFileVo> batchUploadFile(MultipartFile[] files, Integer objType, Long objId, Boolean isRelated, Long tenantId, Long orgId, Long userId, String realName);

    /**
     * 保存邮件同步附件-通过流的方式
     *
     * @param tuples 附件信息
     */
    void uploadMailInputStream(List<Tuple> tuples, Integer objType, Long tenantId, Long orgId, Long userId);

    /**
     * 保存邮件同步附件-通过DTO的方式
     *
     * @param attachments 附件信息
     * @param objType     业务类型
     * @param tenantId    租户id
     * @param orgId       组织id
     */
    void uploadMailAttachment(List<MailAttachmentDto> attachments, Integer objType, Long tenantId, Long orgId, Long userId);

    /**
     * 校验文件是否存在
     *
     * @param md5      文件md5
     * @param fileName 文件名称
     * @return #{@link Object}
     */
    BaseResult<Object> checkFileMd5(String md5, String fileName);


    /**
     * 下载附件
     *
     * @param response  resp
     * @param relatedId 附件关联id
     */
    void downloadFile(HttpServletRequest request, HttpServletResponse response, Long relatedId);


    /**
     * 根据文件关联id打包下载
     *
     * @param relatedIds 文件关联id
     * @return BizFileResp
     */
    BaseResult<String> downloadZipRelFile(HttpServletResponse response, List<Long> relatedIds, String downloadName);


    /**
     * 文件上传完成后增加文件数据
     *
     * @param req 文件参数
     * @return obj
     */
    BaseResult<List<SysFileVo>> uploadEndSave(FileUploadEndSaveVo req);

    /**
     * 文件拷贝并返回地址
     *
     * @param relatedId 文件关联id
     */
    BaseResult<String> copyAndGetByRelated(Long relatedId);


    /**
     * 未关联文件预览
     *
     * @param fileId   文件id
     * @param fileName 上传文件名称
     */
    BaseResult<String> copyAndGetByFile(Long fileId, String fileName);

    /**
     * 创建minio分片上传
     *
     * @param durationSeconds url超时时间
     * @param objType         业务类型
     * @param objName         文件名称
     * @param chunkSize       分片个数
     * @return obj
     */
    BaseResult<Object> createMultipartUpload(Long durationSeconds, Integer objType, String objName, Integer chunkSize);

    /**
     * 分片上传完后合并
     *
     * @param objName  文件名称
     * @param uploadId 合并id
     */
    BaseResult<Object> completeMultipartUpload(String objName, String uploadId);

}
