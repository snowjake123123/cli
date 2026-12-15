package com.huake.erp.system.controller.test;

import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.SystemTimeSetReqVo;
import com.huake.erp.system.service.test.SystemTimeTestService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 测试主机的操作系统时间设置与自动校时入口，无需登录。
 *
 * @author 杨海生
 * @since 2026-11-02
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/test/system/time")
@Api(tags = "测试服务器时间")
@IgnoreAuth
public class SystemTimeTestController {

    private final SystemTimeTestService systemTimeTestService;

    /**
     * 有时间则设置主机时间，无时间则检查并恢复网络校时。
     *
     * @param request 可省略；systemTime 为空时自动校时
     * @return 操作后的服务器北京时间
     */
    @PostMapping
    @ApiOperation("设置测试服务器时间或恢复自动校时")
    public BaseResult<String> update(@Validated @RequestBody(required = false) SystemTimeSetReqVo request) {
        return BaseResult.ofSuccess(systemTimeTestService.update(request));
    }
}
