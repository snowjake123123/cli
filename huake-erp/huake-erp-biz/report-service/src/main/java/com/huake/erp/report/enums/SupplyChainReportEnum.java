package com.huake.erp.report.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 供应链查询数据枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-07-08
 */
@Getter
@AllArgsConstructor
public enum SupplyChainReportEnum {

    NEW_PRODUCT(1, "新增产品数量"),
    OPTIMIZE_PRODUCT(2, "优化产品数量"),
    PRODUCT_ARCHIVES_PERFECTION_RATE(3, "产品档案完善率"),
    NEW_MAIN_INDUSTRY(4, "新增行业数量"),
    OPTIMIZE_MAIN_INDUSTRY(5, "优化行业数量"),
    APPLICATIONS_NUM(6, "应用方案数量"),
    NEW_SUPPLIER(7, "新增供应商数量"),
    OPTIMIZE_SUPPLIER(8, "优化供应商数量"),
    SUPPLIER_ARCHIVES_PERFECTION_RATE(9, "供应商档案完善率"),
    EMAIL_FOLLOW_UP(10, "邮件跟进数"),
    PHONE_FOLLOW_UP(11, "电话跟进"),
    ONLINE_FOLLOW_UP(12, "在线跟进"),
    INTERVIEW_FOLLOW_UP(13, "面谈跟进"),
    RECEIVE_NUM(14, "收件数量"),
    SENG_NUM(15, "发件数量"),
    EMAIL_RESPONSE_RATE(16, "邮件回复率"),
    UNDOCUMENTED_NUM(17, "未建档数量");

    private final Integer value;

    private final String desc;

}
