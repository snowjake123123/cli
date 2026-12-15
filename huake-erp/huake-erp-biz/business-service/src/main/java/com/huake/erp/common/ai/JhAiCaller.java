package com.huake.erp.common.ai;

/**
 * 调 jh-ai 时的身份与幂等信息（放在 X-JH-* 请求头里，jh-ai 用来计费和留痕）
 *
 * @param tenantId  企业 ID
 * @param orgId     公司 ID，可空
 * @param userId    当前用户
 * @param userName  用户姓名
 * @param requestId 幂等键（≤64），同一企业内重复提交返回第一次的结果；可空
 * @param sessionId 录音会话 ID，可空
 * @author ai
 * @since 2026-11-16
 */
public record JhAiCaller(Long tenantId, Long orgId, Long userId, String userName, String requestId, String sessionId) {

    /**
     * 不带会话的调用
     *
     * @param tenantId  企业 ID
     * @param orgId     公司 ID
     * @param userId    用户 ID
     * @param userName  用户姓名
     * @param requestId 幂等键
     * @return 身份
     */
    public static JhAiCaller of(Long tenantId, Long orgId, Long userId, String userName, String requestId) {
        return new JhAiCaller(tenantId, orgId, userId, userName, requestId, null);
    }

    /**
     * 换一个幂等键
     *
     * @param newRequestId 幂等键
     * @return 新身份
     */
    public JhAiCaller withRequestId(String newRequestId) {
        return new JhAiCaller(tenantId, orgId, userId, userName, newRequestId, sessionId);
    }
}
