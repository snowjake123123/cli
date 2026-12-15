package com.huake.erp.file.controller;

import com.huake.erp.file.api.dto.MailAttachmentDto;
import com.huake.erp.file.api.dto.ObjIdsAndObjTypeDto;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.IFileService;
import com.huake.erp.log.annotation.LogIgnore;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 文件上传
 *
 * @author 杨海生
 * @since 2025-07-11
 */
@Slf4j
@RestController
@RequestMapping(ApiUrlConstant.FILES)
@Api(tags = "文件上传")
public class FileController {

    @Resource
    private IFileService iFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    /**
     * 保存邮件同步附件-通过DTO的方式
     *
     * @param attachments 附件信息
     * @param objType     业务类型
     */
    @IgnoreAuth
    @PostMapping("uploadMailAttachment")
    @ApiOperation(value = "保存邮件同步附件-通过DTO的方式")
    public BaseResult<Void> uploadMailAttachment(@LogIgnore @RequestBody List<MailAttachmentDto> attachments,
                                                 @RequestParam("objType") Integer objType,
                                                 @RequestParam(value = "tenantId") Long tenantId,
                                                 @RequestParam(value = "orgId") Long orgId,
                                                 @RequestParam(value = "userId") Long userId) {
        iFileService.uploadMailAttachment(attachments, objType, tenantId, orgId, userId);
        return BaseResult.ofSuccess();
    }

    /**
     * 根据消息ID查询消息附件和文件关联关系
     */
    @IgnoreAuth
    @PostMapping("getFilesByObjIdsAndObjType")
    @ApiOperation(value = "根据消息ID查询消息附件和文件关联关系")
    public BaseResult<List<BizFileResp>> getFilesByObjIdsAndObjType(@LogIgnore @RequestBody ObjIdsAndObjTypeDto dto) {
        return BaseResult.ofSuccess(fileRelatedSearchService.queryFileRespByObj(dto.getObjIds(), dto.getObjType()));
    }

    /**
     * 测试feign调用
     */
    @IgnoreAuth
    @PostMapping("testFeign")
    @ApiOperation(value = "测试feign调用")
    public List<String> testFeign() {
        System.out.println(1 / 0);
        return List.of("1", "2", "3");
    }

}
