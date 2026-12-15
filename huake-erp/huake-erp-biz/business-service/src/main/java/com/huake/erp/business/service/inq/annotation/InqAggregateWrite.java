package com.huake.erp.business.service.inq.annotation;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 询价既有业务入口的聚合写边界；表达式仅由代码声明，不接受客户端表达式。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface InqAggregateWrite {

    /**
     * 采购头主键表达式。
     */
    String purchase() default "";

    /**
     * 销售头主键表达式。
     */
    String sales() default "";

    /**
     * 普通产品主键表达式。
     */
    String products() default "";

    /**
     * 推荐产品主键表达式。
     */
    String recommendations() default "";

    /**
     * 报价主键表达式。
     */
    String quotations() default "";

    /**
     * 销售需求主键表达式。
     */
    String demands() default "";

    /**
     * 本次采纳的报价映射集合表达式。
     */
    String adoptions() default "";

    /**
     * 需要发现存续询价关系的下游单据集合表达式。
     */
    String bills() default "";

    /**
     * 下游单据类型，服务端固定枚举数字，0表示不涉及关系发现。
     */
    BizSourceBillTypeEnum billType() default BizSourceBillTypeEnum.NONE;

    /**
     * 文件请求集合表达式，从真实对象解析全部所属。
     */
    String files() default "";

    /**
     * 是否记录销售实际干预。
     */
    boolean salesAction() default false;

    /**
     * 是否在已有业务鉴权下按锁后当前态执行。
     */
    boolean systemAction() default false;

    /**
     * 是否显式删除报价入口。
     */
    boolean allowQuotationDelete() default false;

    /**
     * 是否允许删除已转为推荐品的合并来源推荐卡。
     */
    boolean allowMergedRecommendationDelete() default false;

    /**
     * 是否允许快捷建档为无档案关联的询价产品卡首次写入产品档案关联。
     */
    boolean allowInquiryCardArchive() default false;

    /**
     * 显式开放手动新增单档案引用或APP统一修改，仍强制手动新增单权限。
     */
    boolean allowPersonalReference() default false;

    /**
     * 是否允许入口内通过专用权限校验修改手动新增单制单人。
     */
    boolean allowPreparedByChange() default false;

}
