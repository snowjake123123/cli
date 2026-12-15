package com.huake.erp.mail.ai.suggest;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 主服务的智能建议上下文接口（透传用户令牌，按用户数据权限取依据档案和往来邮件 ID）
 *
 * @author ai
 * @since 2026-11-16
 */
@FeignClient(contextId = "mailAiContextClient", value = ServiceNameConstants.BUSINESS_SERVICE, path = "/internal/mail-ai")
public interface MailAiContextClient {

    /**
     * 依据档案与往来邮件
     *
     * @param query 地址、所选档案、封数、被回复邮件
     * @return 上下文
     */
    @PostMapping("/context")
    BaseResult<MailAiContext> context(@RequestBody Query query);

    /**
     * 请求
     *
     * @param address     第一个收件人
     * @param archiveType 所选档案类型
     * @param archiveId   所选档案 ID
     * @param limit       封数，0 只要依据
     * @param replyMailId 被回复邮件
     */
    record Query(String address, String archiveType, Long archiveId, Integer limit, Long replyMailId) {
    }
}
