package com.huake.erp.wecom.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wecom.service.WecomIntegrationService;
import com.huake.erp.wecom.vo.req.InternalUserDetailReqVo;
import com.huake.erp.wecom.vo.req.InternalUserMatchReqVo;
import com.huake.erp.wecom.vo.req.InternalUserPageReqVo;
import com.huake.erp.wecom.vo.req.InternalUserUnbindReqVo;
import com.huake.erp.wecom.vo.req.InternalUserUnmatchReqVo;
import com.huake.erp.wecom.vo.req.SensitiveInfoAuthSessionCreateReqVo;
import com.huake.erp.wecom.vo.resp.CurrentInternalUserRespVo;
import com.huake.erp.wecom.vo.resp.InternalUserRespVo;
import com.huake.erp.wecom.vo.resp.SensitiveInfoAuthSessionRespVo;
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
 * 企业微信内部员工
 *
 * @author sunxk
 * @since 2026-08-04
 */
@RestController
@Validated
@RequestMapping(ApiUrlConstant.WE_COM + "internal-users")
@Api(tags = "企业微信内部员工")
public class WecomInternalUserController {

    @Resource
    private WecomIntegrationService wecomIntegrationService;

    @PostMapping("page")
    @ApiOperation("分页查询企微内部员工")
    public BaseResult<Page<InternalUserRespVo>> pageInternalUsers(@Valid @RequestBody InternalUserPageReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.pageInternalUsers(req));
    }

    @PostMapping("unActive/list")
    @ApiOperation("离职企微内部员工列表")
    public BaseResult<List<InternalUserRespVo>> unActiveInternalUsers(@Valid @RequestBody InternalUserPageReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.unActiveInternalUsers(req));
    }

    @PostMapping("detail")
    @ApiOperation("查询企微内部员工详情")
    public BaseResult<InternalUserRespVo> getInternalUser(@Valid @RequestBody InternalUserDetailReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.getInternalUser(req.getOrgBindId(), req.getInternalUserId()));
    }

    @PostMapping("current")
    @ApiOperation("查询当前登录用户的企微员工绑定状态")
    public BaseResult<CurrentInternalUserRespVo> getCurrentInternalUser() {
        return BaseResult.ofSuccess(wecomIntegrationService.getCurrentInternalUser());
    }

    @PostMapping("match")
    @ApiOperation("手工匹配企微员工")
    @SysLog(value = "手工匹配企微员工", logType = LogEnumType.UPDATE)
    public BaseResult<Void> matchInternalUser(@Valid @RequestBody InternalUserMatchReqVo req) {
        wecomIntegrationService.matchInternalUser(req);
        return BaseResult.ofSuccess();
    }

    @PostMapping("unmatch")
    @ApiOperation("取消匹配")
    @SysLog(value = "取消匹配", logType = LogEnumType.UPDATE)
    public BaseResult<Void> unmatchInternalUser(@Valid @RequestBody InternalUserUnmatchReqVo req) {
        wecomIntegrationService.unmatchInternalUser(req.getOrgBindId(), req.getInternalUserBindId());
        return BaseResult.ofSuccess();
    }

    @PostMapping("sensitive-info-auth-sessions")
    @ApiOperation("企微敏感信息OAuth2授权会话")
    public BaseResult<SensitiveInfoAuthSessionRespVo> createSensitiveInfoAuthSession(
            @Valid @RequestBody SensitiveInfoAuthSessionCreateReqVo req) {
        return BaseResult.ofSuccess(wecomIntegrationService.createSensitiveInfoAuthSession(req.getOrgBindId()));
    }

    @PostMapping("unbind")
    @ApiOperation("解除已确认的企微员工身份绑定")
    @SysLog(value = "解除企微员工身份绑定", logType = LogEnumType.UPDATE)
    public BaseResult<Void> unbindInternalUser(@Valid @RequestBody InternalUserUnbindReqVo req) {
        wecomIntegrationService.unbindInternalUser(req.getOrgBindId(), req.getInternalUserBindId());
        return BaseResult.ofSuccess();
    }
}
