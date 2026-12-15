package com.huake.erp.system.controller;

import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 主服务可用性控制器
 *
 * @author 杨海生
 * @since 2026-07-13
 */
@Api(tags = "主服务可用性")
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "availability")
@RequiredArgsConstructor
public class MainServiceAvailabilityController {

    private final ApplicationAvailability applicationAvailability;

    /**
     * 查询主服务是否可接收邮件相关请求
     *
     * @return 是否可接收请求
     */
    @IgnoreAuth
    @GetMapping("mail")
    @ApiOperation("查询主服务是否可接收邮件相关请求")
    public BaseResult<Boolean> isMailAvailable() {
        boolean available = applicationAvailability.getReadinessState() == ReadinessState.ACCEPTING_TRAFFIC;
        return BaseResult.ofSuccess(available);
    }
}
