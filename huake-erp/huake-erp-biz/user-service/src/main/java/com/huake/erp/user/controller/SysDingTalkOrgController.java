package com.huake.erp.user.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.service.SysDingTalkOrgService;
import com.huake.erp.user.vo.req.SysDingTalkOrgBindReqVo;
import com.huake.erp.user.vo.resp.SysDingTalkOrgDetailRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 钉钉组织绑定管理接口
 *
 * @author lwk
 * @since 2026-07-22
 */
@RestController
@RequestMapping(ApiUrlConstant.USER + "dingtalk/org")
@Api(tags = "钉钉组织绑定管理")
public class SysDingTalkOrgController {

    @Resource
    private SysDingTalkOrgService dingTalkOrgService;

    @PostMapping("detail")
    @ApiOperation("查询钉钉组织绑定详情")
    public BaseResult<SysDingTalkOrgDetailRespVo> detail() {
        return BaseResult.ofSuccess(dingTalkOrgService.detail());
    }

    @PostMapping("bind")
    @SysLog(value = "绑定钉钉组织", logType = LogEnumType.UPDATE)
    @ApiOperation("验证凭证并绑定钉钉组织")
    public BaseResult<SysDingTalkOrgDetailRespVo> bind(@RequestBody SysDingTalkOrgBindReqVo reqVo) {
        return BaseResult.ofSuccess(dingTalkOrgService.bind(reqVo));
    }

    @PostMapping("unbind")
    @SysLog(value = "解除钉钉组织绑定", logType = LogEnumType.DEL)
    @ApiOperation("解除钉钉组织绑定")
    public BaseResult<Object> unbind() {
        dingTalkOrgService.unbind();
        return BaseResult.ofSuccess();
    }
}
