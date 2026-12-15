package com.huake.erp.crm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 待跟进枚举
 *
 * @author heyangyang
 * @since 2022-12-21
 */
@Getter
@AllArgsConstructor
public enum FollowedUpCustomerEnum {

    FILING_OF_NEW_CUSTOMERS(0, "新增客户,%s天建档未跟进"),
    NOT_CONCLUDED_AND_NOT_FOLLOWED_UP(1, "未成交客户,%s天无跟进"),
    NO_TRANSACTION_AND_NO_ORDER(2, "未成交客户,%s天未下单"),
    TRANSACTION_NOT_FOLLOWED_UP(3, "成交客户,%s天无跟进"),
    NO_NEW_ORDERS(4, "成交客户,%s天未新增订单"),
    GUIDING_SUGGESTIONS(5, "指导建议"),
    RECEIVE_MAIL(6, "该客户有未处理邮件"),
    HAS_SCHEDULE(7, "该客户有24小时内的日程安排");

    private final Integer reasonType;

    private final String reason;

}
