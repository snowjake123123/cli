package com.huake.erp.crm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * @author heyangyang
 * @since 2022-12-22
 */
@Getter
@AllArgsConstructor
public enum CustomerDealStatusEnum {

    /*
     * 未成交
     */
    UNSETTLED("0", "未成交"),
    /*
     * 已成交
     */
    CLOSED("1", "已成交");

    private final String dealStatus;

    private final String dealStatusExplain;
    /**
     * 获取值集合
     */
    public static final List<String> DEAL_STATUS_VALUE_LIST =
            Arrays.stream(CustomerDealStatusEnum.values()).map(CustomerDealStatusEnum::getDealStatus).toList();

    /**
     * 获取描述集合
     */
    public static final List<String> DEAL_STATUS_EXPLAIN_LIST =
            Arrays.stream(CustomerDealStatusEnum.values()).map(CustomerDealStatusEnum::getDealStatusExplain).toList();

    /**
     * 获取成交状态
     *
     * @param value k
     * @return v
     */
    public static String getDealStatusExplainByValue(String value) {
        for (CustomerDealStatusEnum codes : values()) {
            if (codes.dealStatus.equals(value)) {
                return codes.dealStatusExplain;
            }
        }
        return null;
    }

    /**
     * 是否成交客户
     *
     * @param dealStatus 客户状态
     * @return 是否成交客户
     */
    public static boolean isClosed(String dealStatus) {
        return CustomerDealStatusEnum.CLOSED.getDealStatus().equals(dealStatus);
    }

    /**
     * 是否成交客户
     *
     * @param dealStatus 客户状态
     * @return 是否成交客户
     */
    public static boolean isClosedExplain(String dealStatus) {
        return CustomerDealStatusEnum.CLOSED.getDealStatusExplain().equals(dealStatus);
    }

    /**
     * 是否未成交客户
     *
     * @param dealStatus 客户状态
     * @return 是否未成交客户
     */
    public static boolean isUnsettled(String dealStatus) {
        return CustomerDealStatusEnum.UNSETTLED.getDealStatus().equals(dealStatus);
    }

    public static String getDealStatusEnumByExplain(String dealStatusExplain) {
        for (CustomerDealStatusEnum codes : values()) {
            if (codes.dealStatusExplain.equals(dealStatusExplain)) {
                return codes.dealStatus;
            }
        }
        return null;
    }
}
