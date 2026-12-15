package com.huake.erp.crm.controller;

import com.huake.erp.crm.service.CrmMailRelationService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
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

/**
 * 客户邮件关联控制器
 *
 * @author 杨海生
 * @since 2026-01-27
 */
@RestController
@Api(tags = "客户邮件关联管理")
@RequestMapping(ApiUrlConstant.CRM + "mail-relation")
public class CrmMailRelationController {

    @Resource
    private CrmMailRelationService crmMailRelationService;

    @ApiOperation("根据邮件ID列表删除关联")
    @PostMapping("/deleteByMailIds")
    @SysLog(value = "删除邮件关联", logType = LogEnumType.DEL)
    public BaseResult<Boolean> deleteByMailIds(@RequestBody List<Long> mailIds) {
        crmMailRelationService.deleteByMailIds(mailIds);
        return BaseResult.ofSuccess(true);
    }
}
