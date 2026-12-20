package com.huake.erp.crm.service.agent;

import java.util.List;

/**
 * 公海客户口径：查询关键词长度与公海可见字段白名单（GGXM-7458 RQ-09）。
 *
 * <p>公海客户的判定只看客户主表状态 {@code crm_customer_base.customer_status}：
 * 1 为公海客户（{@code CustomerStatusEnum.PUBLIC}），0 为私海客户。状态为 1 的客户
 * 只开放公司基本信息，联系人、跟进、报价、订单一律不返回；认领后状态变为 0，即按私海口径返回全量。</p>
 *
 * <p>本类是纯函数，便于单测；真正的拦截在 {@link AgentCustomerService} 各出口执行。</p>
 *
 * @author 苗朝府
 * @since 2026-12-20
 */
public final class AgentCustomerPoolScope {

    /** 公海查询关键词最小长度：空、空白或不足 2 个字符无法定位客户，服务端直接拒绝 */
    public static final int KEYWORD_MIN_LENGTH = 2;

    /**
     * 公海入口可见字段白名单：客户 ID（定位用）、公司名、国家/地区、主营行业、官网（清洗后）。
     *
     * <p>联系人、电话、邮箱、地址、备注、跟进、报价、订单、金额均不在白名单内。</p>
     */
    public static final List<String> PUBLIC_FIELDS = List.of(
            "customerId", "customerName", "countryName", "industries", "website");

    /** 公海客户状态值：1=公海客户，对应 {@code CustomerStatusEnum.PUBLIC} */
    private static final int OPEN_POOL_STATUS = 1;

    private AgentCustomerPoolScope() {
    }

    /**
     * 是否公海客户（未转私海）。
     *
     * @param customerStatus 客户状态
     * @return true 表示公海客户
     */
    public static boolean isOpenPool(Integer customerStatus) {
        return customerStatus != null && customerStatus == OPEN_POOL_STATUS;
    }

    /**
     * 校验公海查询关键词。
     *
     * <p>提示文案不拼接关键词原文，避免把用户输入的敏感值带进错误信息。</p>
     *
     * @param keyword 关键词
     * @return null 表示合法；否则为可直接返回给调用方的提示
     */
    public static String keywordProblem(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return "公海查询必须提供关键词：至少 " + KEYWORD_MIN_LENGTH + " 个字符，例如公司名的一部分";
        }
        String trimmed = keyword.trim();
        if (trimmed.length() < KEYWORD_MIN_LENGTH) {
            return "公海查询关键词至少 " + KEYWORD_MIN_LENGTH + " 个字符：1 个字符无法定位客户，请补充后再查";
        }
        return null;
    }
}
