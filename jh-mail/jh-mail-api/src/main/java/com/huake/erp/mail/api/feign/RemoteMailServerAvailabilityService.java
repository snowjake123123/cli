package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 邮箱服务器可用性远程服务接口
 *
 * @author 杨海生
 * @since 2025-7-28
 */
@FeignClient(contextId = "remoteMailServerAvailabilityService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "serverAvailability")
public interface RemoteMailServerAvailabilityService {

    /**
     * 维护邮箱服务器可用性数据（支持国外测试）
     * 执行所有邮箱品牌的可用性测试，支持国内外分布式测试
     *
     * @param enableOverseasTest 是否开启国外测试
     * @return 执行结果
     */
    @IgnoreAuth
    @PostMapping("mailServer")
    BaseResult<Void> mailServer(@RequestParam("enableOverseasTest") Boolean enableOverseasTest);
}
