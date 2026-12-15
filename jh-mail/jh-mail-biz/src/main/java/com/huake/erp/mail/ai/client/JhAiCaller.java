package com.huake.erp.mail.ai.client;

/**
 * 调 jh-ai 时的身份与幂等信息（放在 X-JH-* 请求头里，jh-ai 用来计费和留痕）
 *
 * @param tenantId  企业 ID
 * @param orgId     公司 ID，可空
 * @param userId    当前用户
 * @param userName  用户姓名
 * @param requestId 幂等键（≤64），可空
 * @author ai
 * @since 2026-11-16
 */
public record JhAiCaller(Long tenantId, Long orgId, Long userId, String userName, String requestId) {
}
