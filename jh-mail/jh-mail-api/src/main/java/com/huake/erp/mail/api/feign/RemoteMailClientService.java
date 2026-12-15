package com.huake.erp.mail.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.mail.api.dto.MailAuthTestDto;
import com.huake.erp.mail.api.vo.account.MailAccountTestVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 邮件客户端远程服务接口
 *
 * @author 杨海生
 * @since 2025-07-13
 */
@FeignClient(contextId = "remoteMailClientService", value = ServiceNameConstants.MAIL_SERVICE, path = ApiUrlConstant.MAIL + "client")
public interface RemoteMailClientService {

    /**
     * 邮箱账号测试-EDM
     *
     * @param authTestVo 邮箱账号信息
     * @return 收件箱概览信息
     */
    @PostMapping("ping/edm")
    BaseResult<MailAccountTestVo> mailAccountTest(@RequestBody MailAuthTestDto authTestVo);

    @PostMapping("testPing")
    boolean testPingOverseas(@RequestParam("receiveHost") String receiveHost, @RequestParam("smtpHost") String smtpHost);
}
