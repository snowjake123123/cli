package com.huake.erp.common.config.agent;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Agent/CLI 接口风控计量注解（GGXM-7458）。
 *
 * <p>标注在 Agent Controller 方法上，由 {@code AgentRiskMeterAspect} 在权限校验通过后调用 jh-risk：</p>
 * <ul>
 *   <li>{@link Metric#DETAIL}：档案详情/子资源访问，按归一键（如 {@code customer:{id}}）当日去重计数，
 *       命中模块日额、梯次或锁定时拒绝；</li>
 *   <li>{@link Metric#LIST}：名录列表/检索，按本次实际返回的不同档案 ID 跨页码/条件/令牌去重，
 *       达日额时不返回新增名录数据。</li>
 * </ul>
 *
 * <p>未标注的方法（选项、字典、写操作预览/确认等）不做档案计量；员工级频率由拦截器统一处理。
 * 模块是否在 jh-risk 受控由逻辑路径匹配决定，未配置模块时 jh-risk 返回“不受控”并放行。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AgentRiskMeter {

    /**
     * 计量类型。
     *
     * @return DETAIL 或 LIST
     */
    Metric value();

    /**
     * 档案类型前缀，如 {@code customer}/{@code supplier}/{@code product}/{@code mail}。
     * 留空时取方法上 {@link AgentAudit#targetType()} 的小写形式。
     *
     * @return 档案类型
     */
    String archiveType() default "";

    /**
     * DETAIL 从入参提取档案 ID 的字段名；留空时按 id/customerId/pdId/supplierId/mailId 顺序尝试。
     * 联系人、跟进等子资源接口入参为主档案 ID（如 customerId），由此归并到同一档案。
     *
     * @return 入参 ID 字段名
     */
    String idField() default "";

    /**
     * LIST 从返回记录中提取档案 ID 的字段名；留空时按 id/customerId/pdId/supplierId/mailId 尝试。
     *
     * @return 记录 ID 字段名
     */
    String listIdField() default "";

    /**
     * 传给 jh-risk 的逻辑资源路径，用于匹配 risk_module.detail_paths/菜单前缀。
     * 留空时使用请求路径去掉 contextPath 与 {@code /agent} 前缀（如
     * {@code /agent/crm/customer/detail} 归一为 {@code /crm/customer/detail}）。
     *
     * @return 逻辑路径
     */
    String webPath() default "";

    /**
     * 风控计量类型。
     */
    enum Metric {
        /** 档案详情（含归并到主档案的子资源访问） */
        DETAIL,
        /** 名录列表/检索 */
        LIST
    }
}
