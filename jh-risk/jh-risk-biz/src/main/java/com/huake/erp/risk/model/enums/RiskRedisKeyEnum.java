package com.huake.erp.risk.model.enums;

import cn.hutool.core.text.CharSequenceUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 数据泄露风控专用 Redis 数据 Key 枚举（独立服务自包含，冗余存储，不依赖共享枚举）
 * <p>Key 模板与会话格式与 {@code RedisDataKeyEnum} 中的 RISK_* 常量保持一致；{租户ID:组织ID:} 前缀由 getRealKey 自动拼接。</p>
 *
 * @since 2026-08-28
 */
@Getter
@AllArgsConstructor
public enum RiskRedisKeyEnum {
    // 数据泄露风控-当日浏览计数；参数: 用户ID:模块ID:日期(yyyyMMdd)
    RISK_BROWSE_COUNT("risk:browse:{}:{}:{}", 60 * 60 * 26),
    // 数据泄露风控-模块级拦截状态；参数: 用户ID:模块ID
    RISK_BLOCK_STATUS("risk:status:{}:{}", 0),
    // 数据泄露风控-梯次当日已触发标记；参数: 用户ID:模块ID:梯次ID:日期(yyyyMMdd)
    RISK_TIER_HIT("risk:tier:hit:{}:{}:{}:{}", 60 * 60 * 26),
    // 数据泄露风控-解锁互斥锁；参数: 用户ID:模块ID
    RISK_UNLOCK_LOCK("risk:unlocking:{}:{}", 10),
    // 数据泄露风控-临时解锁窗口；参数: 用户ID:模块ID，值为解锁到期时间戳(ms)，窗口内对该模块直接放行
    RISK_UNLOCK_WINDOW("risk:unlock:window:{}:{}", 0),
    // 数据泄露风控-通知聚合窗口；参数: 模块ID:梯次ID
    RISK_NOTIFY_AGGREGATE("risk:notify:agg:{}:{}", 60 * 5),
    // 数据泄露风控-受控模块配置缓存
    RISK_MODULE_CONFIG("risk:module:config", 60 * 10),
    // 数据泄露风控-全局梯次基线配置缓存
    RISK_TIER_CONFIG("risk:tier:config", 60 * 10),
    // 数据泄露风控-当日已访问资源指纹；Hash，参数: 用户ID:模块ID:日期(yyyyMMdd)，field=具体详情路径，同一资源重复访问不累加计数
    RISK_BROWSE_RESOURCE("risk:resource:{}:{}:{}", 60 * 60 * 26),
    // 数据泄露风控-人机交互验证触发计数；参数: 用户ID:模块ID，TTL 取配置窗口期
    RISK_CHALLENGE_COUNT("risk:challenge:{}:{}", 0),
    // 数据泄露风控-组织内总经理默认白名单用户缓存；值为逗号分隔的用户ID，命中即豁免
    RISK_GMDEFAULT_USERS("risk:gmdefault:user", 60 * 10),
    // 数据泄露风控-用户级全局拦截状态；参数: 用户ID
    // 当任意模块触发拦截后全站拦截时使用，拦截期内该用户的任何请求都会被拦截
    RISK_USER_BLOCK_STATUS("risk:user:block:{}", 0),
    // CLI 短时请求频率固定窗口计数（GGXM-7458）；参数: 用户ID:窗口序号，按员工聚合全部 CLI 令牌
    RISK_CLI_RATE_WINDOW("risk:cli:rate:{}:{}", 120),
    // CLI 频率冷却截止时间戳（GGXM-7458）；参数: 用户ID，仅冷却 CLI 渠道，不写网页全站锁定
    RISK_CLI_COOLDOWN("risk:cli:cooldown:{}", 600),
    // CLI 列表/搜索当日已返回档案去重 Hash（GGXM-7458）；参数: 用户ID:模块ID:业务日，field=档案ID
    RISK_CLI_LIST_RESOURCE("risk:cli:list:resource:{}:{}:{}", 60 * 60 * 26);

    /**
     * Key模板
     */
    private final String keyTemp;
    /**
     * 自动失效时间，单位：秒， 0=不自动过期
     */
    private final long expire;

    private static final String COLONS = ":";
    private static final String TENANT = "{TENANT_ID}";
    private static final String ORG = "{ORG_ID}";

    /**
     * {租户ID:组织ID:} 前缀为自动拼接，无需命名
     */
    private static final String PREFIX = TENANT + COLONS + ORG + COLONS;

    /**
     * 获取Key
     *
     * @param params 参数
     * @return Key
     */
    public String getRealKey(Long tenantId, Long orgId, Object... params) {
        String prefix = PREFIX.replace(TENANT, String.valueOf(tenantId)).replace(ORG, String.valueOf(orgId));
        return CharSequenceUtil.format("{}{}", prefix, CharSequenceUtil.format(getKeyTemp(), params));
    }
}