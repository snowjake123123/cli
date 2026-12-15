package com.huake.erp.print.schema;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 打印字段：中英文名、类型、加进表格时是否默认合计、有没有英文版
 *
 * @author kian
 * @since 2026-11-02
 */
@Target({ElementType.RECORD_COMPONENT, ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface PrintField {

    /**
     * 中文名
     *
     * @return 中文名
     */
    String name();

    /**
     * 英文名
     *
     * @return 英文名
     */
    String nameEn();

    /**
     * 类型
     *
     * @return 类型
     */
    FieldType type() default FieldType.TEXT;

    /**
     * 加进表格时默认合计（单价这类不能相加的不标）
     *
     * @return 是否合计
     */
    boolean sum() default false;

    /**
     * 标签按这个字段复制份数（例如箱数），只对标签记录来源列表（{@link PrintList#labelSource()}）里的数字字段有意义
     *
     * @return 是否可作份数
     */
    boolean copies() default false;

    /**
     * 有英文版（用户 2026-11-03 定：模板里每个字段自己选用中文还是英文）。同一个 record 里要有一个
     * 「组件名 + En」的 String 组件放英文（英文没填时放中文）；它不标 @PrintField，不单独出现在字段表里
     *
     * @return 是否有英文版
     */
    boolean en() default false;

    /**
     * 受 ERP 字段权限控制（用户 2026-11-11 定）：单据详情查看方案里的「模块编码.字段编码」
     * （sys_rule_bill_module.mdl_code + sys_rule_bill_field.field_code，例如 orderProducts.orderPrice）。
     * 用户在单据详情里看不到这个字段时，打印取数也不给（{@link com.huake.erp.print.auth.PrintFieldPermission}）。不受控时留空
     *
     * @return 字段权限键
     */
    String guard() default "";
}
