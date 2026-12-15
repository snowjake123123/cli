package com.huake.erp.wecom.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wecom.service.WecomIntegrationService;
import com.huake.erp.wecom.vo.req.OrgBindDetailReqVo;
import com.huake.erp.wecom.vo.req.OrgBindOverviewReqVo;
import com.huake.erp.wecom.vo.req.OrgBindUnbindReqVo;
import com.huake.erp.wecom.vo.resp.OrgBindOverviewRespVo;
import com.huake.erp.wecom.vo.resp.OrgBindRespVo;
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
 * ERP 组织绑定、企微通讯录和客户关系管理接口。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@RestController
@Validated
@RequestMapping(ApiUrlConstant.WE_COM + "org-binds")
@Api(tags = "企业微信绑定")
public class WecomCorpBindsController {

    @Resource
    private WecomIntegrationService wecomIntegrationService;

    @PostMapping("current")
    @ApiOperation("查询ERP组织当前企微绑定")
    public BaseResult<OrgBindRespVo> getCurrentOrgBind() {
        return BaseResult.ofSuccess(wecomIntegrationService.getCurrentOrgBind());
    }

    @PostMapping("detail")
    @ApiOperation("查询ERP组织企微绑定详情")
    public BaseResult<OrgBindRespVo> getOrgBind(@Valid @RequestBody OrgBindDetailReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.getOrgBind(req.getOrgBindId()));
    }

    @PostMapping("overview/query")
    @ApiOperation("查询企微组织绑定概览及统计")
    public BaseResult<OrgBindOverviewRespVo> getOrgBindOverview(@Valid @RequestBody OrgBindOverviewReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.getOrgBindOverview(req.getOrgBindId()));
    }

    @PostMapping("unbind")
    @ApiOperation("解绑ERP组织与企微组织")
    @SysLog(value = "解绑ERP组织企微绑定", logType = LogEnumType.UPDATE)
    public BaseResult<Void> unbindOrg(@Valid @RequestBody OrgBindUnbindReqVo req) {
        wecomIntegrationService.unbindOrg(req.getOrgBindId());
        return BaseResult.ofSuccess();
    }

}
