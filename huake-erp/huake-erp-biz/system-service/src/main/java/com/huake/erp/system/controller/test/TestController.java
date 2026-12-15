package com.huake.erp.system.controller.test;

import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.system.service.test.TestService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 测试服务控制器
 *
 * @author 杨海生
 * @since 2026-07-21
 */
@RestController
@RequestMapping("test/")
@Api(tags = "测试服务")
@RequiredArgsConstructor
public class TestController {

    private final TestService testService;


    @PostMapping("test/http")
    @ApiOperation(value = "redis缓存删除")
    public BaseResult<Object> test(@RequestBody List<String> keys) {
        return testService.test(keys);
    }

    @PostMapping("test/feign")
    @ApiOperation(value = "redis缓存删除")
    public BaseResult<Object> testFeign(@RequestBody List<String> keys) {
        return testService.testFeign(keys);
    }

    /**
     * 测试主服务到邮件服务的负载均衡调用
     *
     * @return 当前处理请求的邮件服务实例信息
     */
    @PostMapping("mail/load-balancer")
    @ApiOperation(value = "邮件服务负载均衡测试")
    public BaseResult<Object> testMailLoadBalancer() {
        return testService.testMailLoadBalancer();
    }

}
