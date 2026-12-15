package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * 邮件发送日志远程服务接口
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@FeignClient(contextId = "remoteMailSendLogService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "sendLog")
public interface RemoteMailSendLogService {


    /**
     * 巡检并重试发送失败邮件
     *
     * @return 操作结果
     */
    @IgnoreAuth
    @PostMapping("sendFailedInspection")
    BaseResult<Void> sendFailedInspection();

}
