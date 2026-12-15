package com.huake.erp.marketing.lead.aggregation.enums;


import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 线索聚合官网字段编码枚举
 *
 * @author heyangyang
 * @since 2026-08-03
 */
@Getter
@AllArgsConstructor
public enum MarketingLeadAggregationFieldCodeEnum {

    PHONE("phone", "电话"),
    EMAIL("email", "邮箱"),
    MESSAGE("message", "留言"),
    NAME("name", "姓名"),
    COMPANY("company", "公司名称"),
    LEAD_ID("leadId", "官网提交唯一ID");;

    private String code;
    private String desc;


}
