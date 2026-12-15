package com.huake.erp.mail.controller;

import com.huake.erp.mail.service.MailLoadBalancerTestService;
import com.huake.erp.mail.vo.MailLoadBalancerInstanceRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 邮件负载均衡测试控制器
 *
 * @author 杨海生
 * @since 2026-07-21
 */
@Api(tags = "邮件负载均衡测试")
@RestController
@RequestMapping(ApiUrlConstant.MAIL + "test")
@RequiredArgsConstructor
public class MailLoadBalancerTestController {

    private final MailLoadBalancerTestService mailLoadBalancerTestService;

    /**
     * 获取当前处理请求的邮件服务实例信息
     *
     * @return 当前邮件服务实例信息
     */
    @PostMapping("load-balancer")
    @ApiOperation("获取当前处理请求的邮件服务实例信息")
    public BaseResult<MailLoadBalancerInstanceRespVo> testLoadBalancer() {
        return BaseResult.ofSuccess(mailLoadBalancerTestService.getCurrentInstance());
    }
}
