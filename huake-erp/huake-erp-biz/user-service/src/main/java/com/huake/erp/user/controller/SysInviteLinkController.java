package com.huake.erp.user.controller;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysInviteLink;
import com.huake.erp.user.service.SysInviteLinkService;
import com.huake.erp.user.vo.req.SysInviteLinkGenerateVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

/**
 * 用户邀请注册管理控制层
 *
 * @author lwk
 * @since 2025-08-20
 */
@RestController
@RequestMapping(ApiUrlConstant.USER + "invite/")
@Api(tags = "用户邀请链接管理")
public class SysInviteLinkController {

    @Resource
    private SysInviteLinkService inviteLinkService;

    @PostMapping("generate")
    @ApiOperation(value = "生成链接", notes = "类型:1-二维码 2-链接")
    public BaseResult<SysInviteLink> generate(@RequestBody SysInviteLinkGenerateVo inviteLinkGenerateVo, HttpServletRequest request) {
        return BaseResult.ofSuccess(inviteLinkService.generate(inviteLinkGenerateVo, request));
    }
}
