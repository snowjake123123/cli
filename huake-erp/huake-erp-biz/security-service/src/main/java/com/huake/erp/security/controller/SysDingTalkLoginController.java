package com.huake.erp.security.controller;

import com.huake.erp.common.tools.util.ClientTypeUtil;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.service.SysDingTalkLoginService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * 钉钉扫码登录接口
 *
 * @author lwk
 * @since 2026-07-22
 */
@RestController
@RequestMapping("/security/dingtalk/login")
@Api(tags = "钉钉扫码登录")
public class SysDingTalkLoginController {

    @Resource
    private SysDingTalkLoginService dingTalkLoginService;

    @IgnoreAuth
    @PostMapping("authorize")
    @ApiOperation("获取钉钉OAuth授权地址")
    public BaseResult<Map<String, Object>> authorize(@RequestParam Long orgId, HttpServletRequest request) {
        String clientType = ClientTypeUtil.getClientType(request);
        String url = dingTalkLoginService.authorize(orgId, clientType);
        Map<String, Object> result = new HashMap<>(2);
        result.put("authorizationUrl", url);
        return BaseResult.ofSuccess(result);
    }

    @IgnoreAuth
    @GetMapping("callback")
    @ApiOperation("钉钉OAuth回调")
    public String callback(@RequestParam String authCode, @RequestParam String state, HttpServletRequest request) {
        String resultCode = dingTalkLoginService.callback(authCode, state);
        // 302到固定前端结果页，resultCode通过临时Cookie传递
        return "redirect:/dingtalk-login-result?code=" + resultCode;
    }

    @IgnoreAuth
    @PostMapping("result")
    @ApiOperation("消费登录结果票据，签发会话")
    public BaseResult<Map<String, Object>> result(@RequestParam String resultCode, HttpServletRequest request) {
        String clientType = ClientTypeUtil.getClientType(request);
        String token = dingTalkLoginService.consumeResult(resultCode, clientType);
        Map<String, Object> result = new HashMap<>(2);
        result.put("token", token);
        return BaseResult.ofSuccess(result);
    }
}
