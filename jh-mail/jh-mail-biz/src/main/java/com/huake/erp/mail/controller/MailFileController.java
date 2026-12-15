package com.huake.erp.mail.controller;

import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.mail.service.MailSendInfoService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Set;

/**
 * 邮件文件业务接口
 *
 * @author 杨海生
 * @since 2025-01-17
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "/file")
@Api(tags = "邮件文件业务接口")
public class MailFileController {

    @Resource
    private MailSendInfoService mailSendInfoService;

    /**
     * 根据邮件ID获取业务编码
     */
    @PostMapping("getObjCode")
    @ApiOperation("根据邮件ID获取业务编码")
    public BaseResult<Set<FileTypeModel>> getObjCode(@RequestBody List<Long> ids) {
        Set<FileTypeModel> objCode = mailSendInfoService.getObjCode(ids);
        return BaseResult.ofSuccess(objCode);
    }
}
