package com.huake.erp.business.enums.sale;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 销售/采购 询价单单据状态枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-07-09
 */
@Getter
@AllArgsConstructor
public enum BizInquiryStatusEnum {

    UN_COMPLETED(1, "未完成"),
    CONSULTING(2, "咨询中"),
    COMPLETED(3, "已完成");

    /**
     * 单据状态
     */
    private final Integer value;

    /**
     * 状态描述
     */
    private final String desc;

}
