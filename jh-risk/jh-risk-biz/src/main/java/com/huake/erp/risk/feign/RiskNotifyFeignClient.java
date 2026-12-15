package com.huake.erp.risk.feign;

import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

/**
 * 跨服务调用主服务接口（消息推送 + 邮件发送）
 * <p>通过 Nacos 服务发现直连主服务 jh-main-biz（站内信/邮件接口均部署于主服务）。
 * 内部鉴权头（Feign-Request / SecurityCurrentUser / Authorization）由调用方动态传入。</p>
 *
 * @author workbuddy
 * @since 2026-08-19
 */
@FeignClient(name = "jh-main-biz", contextId = "riskNotifyFeignClient")
public interface RiskNotifyFeignClient {

    /**
     * 推送站内信（POST /message/pushMessage）
     *
     * @param feignRequest        内部调用标识头值
     * @param securityCurrentUser Base64(JSON 的 SecurityCurrentUser)
     * @param authorization       Authorization 头
     * @param messageKeyEnum      消息模板 key
     * @param pushParam           消息内容体
     * @return 调用结果
     */
    @PostMapping(value = "/message/pushMessage", consumes = "application/json", produces = "application/json")
    BaseResult<Void> pushMessage(
            @RequestHeader("Feign-Request") String feignRequest,
            @RequestHeader("SecurityCurrentUser") String securityCurrentUser,
            @RequestHeader("Authorization") String authorization,
            @RequestParam("messageKeyEnum") String messageKeyEnum,
            @RequestBody Map<String, Object> pushParam);

    /**
     * 发送风控通知邮件（POST /edm/risk/notify/mail）
     *
     * @param feignRequest        内部调用标识头值
     * @param securityCurrentUser Base64(JSON 的 SecurityCurrentUser)
     * @param authorization       Authorization 头
     * @param body                {toEmails, subject, content}
     * @return 是否成功
     */
    @PostMapping(value = "/edm/risk/notify/mail", consumes = "application/json", produces = "application/json")
    BaseResult<Boolean> sendMail(
            @RequestHeader("Feign-Request") String feignRequest,
            @RequestHeader("SecurityCurrentUser") String securityCurrentUser,
            @RequestHeader("Authorization") String authorization,
            @RequestBody Map<String, Object> body);
}