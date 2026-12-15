package com.huake.erp.mail.controller;

import com.huake.erp.mail.service.MailOpsService;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

/**
 * 邮件EML服务
 *
 * @author xiaokang
 * @since 2025-09-05
 */
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "eml/")
@Api(tags = "邮件EML服务")
public class MailEmlController {

    @Resource
    private MailOpsService mailOpsService;


    /**
     * 导出eml文件
     *
     * @param accountId 邮箱账号ID
     * @param mailId    邮件ID
     * @param folderId  文件夹ID
     * @param request   请求对象
     * @return 返回一个基础结果对象，如果操作成功，则结果对象标记为成功状态。
     */
    @GetMapping(value = "export/account/{accountId}/mail/{mailId}/folder/{folderId}")
    @ApiOperation(value = "导出eml文件")
    public ResponseEntity<InputStreamResource> exportEml(@PathVariable(value = "accountId") Long accountId,
                                                         @PathVariable(value = "mailId") Long mailId,
                                                         @PathVariable(value = "folderId") Long folderId,
                                                         HttpServletRequest request) {
        return mailOpsService.exportEml(accountId, mailId, folderId, request);
    }

}

