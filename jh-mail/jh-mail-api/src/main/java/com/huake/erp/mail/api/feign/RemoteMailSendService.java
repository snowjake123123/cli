package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.mail.api.dto.MailSendDto;
import com.huake.erp.mail.api.vo.send.MailSendResultDto;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;

/**
 * 邮件发送远程服务接口
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@FeignClient(contextId = "remoteMailSendService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "send")
public interface RemoteMailSendService {

    /**
     * 发送邮件
     *
     * @param edmMailSendDto 直接邮件发送请求DTO，仅支持普通单发；massSendSingleShow=true 会被拒绝
     * @return 发送结果
     */
    @PostMapping("sendMail")
    @IgnoreAuth
    BaseResult<MailSendResultDto> sendMail(MailSendDto edmMailSendDto);
}
