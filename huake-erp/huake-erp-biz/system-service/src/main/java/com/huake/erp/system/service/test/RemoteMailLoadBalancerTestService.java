package com.huake.erp.system.service.test;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * 邮件负载均衡测试远程服务
 *
 * @author 杨海生
 * @since 2026-07-21
 */
@FeignClient(contextId = "remoteMailLoadBalancerTestService", value = ServiceNameConstants.MAIL_SERVICE,
        path = ApiUrlConstant.MAIL + "test")
public interface RemoteMailLoadBalancerTestService {

    /**
     * 获取当前处理请求的邮件服务实例信息
     *
     * @return 当前邮件服务实例信息
     */
    @PostMapping("load-balancer")
    BaseResult<Object> getCurrentInstance();
}
