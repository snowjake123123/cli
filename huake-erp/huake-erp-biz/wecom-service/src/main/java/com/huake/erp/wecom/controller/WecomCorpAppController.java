package com.huake.erp.wecom.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wecom.service.WecomIntegrationService;
import com.huake.erp.wecom.vo.req.CallbackConfigQueryReqVo;
import com.huake.erp.wecom.vo.req.CallbackConfigResetReqVo;
import com.huake.erp.wecom.vo.req.CorpAppDetailReqVo;
import com.huake.erp.wecom.vo.req.CreateCorpAppReqVo;
import com.huake.erp.wecom.vo.req.UpdateCredentialReqVo;
import com.huake.erp.wecom.vo.resp.CallbackConfigRespVo;
import com.huake.erp.wecom.vo.resp.CorpAppCreateBindRespVo;
import com.huake.erp.wecom.vo.resp.CorpAppOnboardingProgressRespVo;
import com.huake.erp.wecom.vo.resp.CorpAppRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 企微组织配置、ERP组织绑定及通讯录管理接口。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@RestController
@Validated
@RequestMapping(ApiUrlConstant.WE_COM + "corp-apps")
@Api(tags = "企业微信集成")
public class WecomCorpAppController {

    @Resource
    private WecomIntegrationService wecomIntegrationService;

    @PostMapping("create")
    @ApiOperation("创建或重绑组织企微自建应用")
    @SysLog(value = "创建或重绑组织企微自建应用", logType = LogEnumType.INSERT)
    public BaseResult<CorpAppCreateBindRespVo> createCorpApp(@Valid @RequestBody CreateCorpAppReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.createCorpApp(req));
    }

    @PostMapping("onboarding-progress/query")
    @ApiOperation("查询企微自建应用接入进度")
    public BaseResult<CorpAppOnboardingProgressRespVo> getOnboardingProgress() {
        return BaseResult.ofSuccess(wecomIntegrationService.getOnboardingProgress());
    }

    @PostMapping("list")
    @ApiOperation("查询当前租户企微应用配置")
    public BaseResult<List<CorpAppRespVo>> listCorpApps() {
        return BaseResult.ofSuccess(wecomIntegrationService.listCorpApps());
    }

    @PostMapping("detail")
    @ApiOperation("查询企微应用配置详情")
    public BaseResult<CorpAppRespVo> getCorpApp(@Valid @RequestBody CorpAppDetailReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.getCorpApp(req.getCorpAppId()));
    }

    @PostMapping("credential/update")
    @ApiOperation("更新企微应用Secret并重新校验")
    @SysLog(value = "更新企微应用凭证", logType = LogEnumType.UPDATE)
    public BaseResult<CorpAppRespVo> updateCredential(@Valid @RequestBody UpdateCredentialReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.updateCredential(req.getCorpAppId(), req));
    }

    @PostMapping("callback-config/query")
    @ApiOperation("查询企微回调URL、Token和EncodingAESKey")
    public BaseResult<CallbackConfigRespVo> getCallbackConfig(
            @Valid @RequestBody CallbackConfigQueryReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.getCallbackConfig(req.getCorpAppId()));
    }

    @PostMapping("callback-config/reset")
    @ApiOperation("重置企微回调Token和EncodingAESKey")
    @SysLog(value = "重置企微回调凭证", logType = LogEnumType.UPDATE)
    public BaseResult<CallbackConfigRespVo> resetCallbackConfig(
            @Valid @RequestBody CallbackConfigResetReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.resetCallbackConfig(req.getCorpAppId()));
    }

}
