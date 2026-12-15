package com.huake.erp.file.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.common.feign.config.ErpMainBizFeignConfig;
import com.huake.erp.file.api.dto.MailAttachmentDto;
import com.huake.erp.file.api.dto.ObjIdsAndObjTypeDto;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiOperation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 文件上传
 *
 * @author 杨海生
 * @since 2025-07-10
 */
@IgnoreAuth
@FeignClient(contextId = "remoteFileService",
        value = ServiceNameConstants.FILE_SERVICE,
        path = ApiUrlConstant.FILES,
        configuration = ErpMainBizFeignConfig.class)
public interface RemoteFileService {


    /**
     * 保存邮件同步附件-通过DTO的方式
     */
    @PostMapping("uploadMailAttachment")
    BaseResult<Void> uploadMailAttachment(@RequestBody List<MailAttachmentDto> attachments,
                                          @RequestParam("objType") Integer objType,
                                          @RequestParam(value = "tenantId") Long tenantId,
                                          @RequestParam(value = "orgId") Long orgId,
                                          @RequestParam(value = "userId") Long userId);


    /**
     * 根据消息ID查询消息附件和文件关联关系
     */
    @PostMapping("getFilesByObjIdsAndObjType")
    @ApiOperation(value = "根据消息ID查询消息附件和文件关联关系")
    BaseResult<List<BizFileResp>> getFilesByObjIdsAndObjType(@RequestBody ObjIdsAndObjTypeDto dto);


    /**
     * 测试Feign 测试用 无实际意义
     */
    @PostMapping("testFeign")
    List<String> testFeign();
}
