package com.huake.erp.system.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 主服务可用性远程服务接口
 *
 * @author 杨海生
 * @since 2026-07-13
 */
@FeignClient(contextId = "remoteMainServiceAvailabilityService", value = ServiceNameConstants.SYSTEM_SERVICE,
        path = ApiUrlConstant.SYSTEM + "availability")
public interface RemoteMainServiceAvailabilityService {

    /**
     * 查询主服务是否可接收邮件相关请求
     *
     * @return 是否可接收请求
     */
    @IgnoreAuth
    @GetMapping("mail")
    BaseResult<Boolean> isMailAvailable();
}
