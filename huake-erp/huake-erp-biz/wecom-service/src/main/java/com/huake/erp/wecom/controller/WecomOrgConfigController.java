package com.huake.erp.wecom.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wecom.service.WecomIntegrationService;
import com.huake.erp.wecom.vo.req.OrgConfigQueryReqVo;
import com.huake.erp.wecom.vo.req.OrgConfigUpdateReqVo;
import com.huake.erp.wecom.vo.resp.OrgConfigRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * 企业微信设置管理接口。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@RestController
@Validated
@RequestMapping(ApiUrlConstant.WE_COM + "org-config")
@Api(tags = "企业微信设置")
public class WecomOrgConfigController {

    @Resource
    private WecomIntegrationService wecomIntegrationService;

    @PostMapping("query")
    @ApiOperation("查询企微组织功能配置")
    public BaseResult<OrgConfigRespVo> getOrgConfig(@Valid @RequestBody OrgConfigQueryReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.getOrgConfig(req.getOrgBindId()));
    }

    @PostMapping("update")
    @ApiOperation("更新企微组织功能配置")
    @SysLog(value = "更新企微组织功能配置", logType = LogEnumType.UPDATE)
    public BaseResult<OrgConfigRespVo> updateOrgConfig(@Valid @RequestBody OrgConfigUpdateReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.updateOrgConfig(req.getOrgBindId(), req));
    }
}
