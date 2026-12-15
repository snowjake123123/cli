package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 邮件发送追踪远程服务接口
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@FeignClient(contextId = "remoteMailSendTraceService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "trace")
public interface RemoteMailSendTraceService {

    /**
     * 获取邮件追踪地址
     *
     * @return 邮件追踪地址
     */
    @GetMapping("getTraceAddress")
    @IgnoreAuth
    BaseResult<String> getTraceAddress();
}
