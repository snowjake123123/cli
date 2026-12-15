package com.huake.erp.print.schema;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标在单据的打印数据类型（record）上：单据编码和数据里的根键。
 * 单据名称、所属模块、打印和模板的按钮权限不在这里写，由单据编码从单据登记和菜单自动查出（PrintBillService，用户 2026-11-05 定）。
 * 字段字典由 {@link SchemaGenerator} 从这个类型生成，数据也用同一个类型输出，两者不会对不上。
 *
 * @author kian
 * @since 2026-11-02
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface PrintDoc {

    /**
     * 单据编码：必须是单据登记 sys_rule_bill.bill_code 里的（SysRuleBillCodeEnum），也是 ql-print 里的单据编码
     *
     * @return 单据编码
     */
    String code();

    /**
     * 单据数据在打印数据里的根键，例如 order：字段路径为 order.code。模板按它引用字段，上线后不要改
     *
     * @return 根键
     */
    String key();
}
