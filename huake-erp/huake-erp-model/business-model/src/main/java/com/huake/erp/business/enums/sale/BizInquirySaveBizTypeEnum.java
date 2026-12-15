package com.huake.erp.business.enums.sale;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 销售询价单 报价状态
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-07-09
 */
@Getter
@AllArgsConstructor
public enum BizInquirySaveBizTypeEnum {

    BASE(0, "base", "基本信息"),
    INQUIRY_PRODUCT(1, "inquiryProduct", "采购询价产品"),
    RECOMMEND_PRODUCT(2, "recommendProduct", "推荐产品"),
    QUOTATION(3, "quotation", "报价信息");

    private static final Map<Integer, BizInquirySaveBizTypeEnum> ENUM_VALUE_MAP =
            Arrays.stream(BizInquirySaveBizTypeEnum.values()).collect(Collectors.toMap(BizInquirySaveBizTypeEnum::getType, Function.identity()));
    private final Integer type;       // 前端传入的bizType
    private final String code;        // 前端传入的bizType
    private final String desc;        // 业务描述

    public static BizInquirySaveBizTypeEnum getByType(Integer bizType) {
        return ENUM_VALUE_MAP.get(bizType);
    }
}
