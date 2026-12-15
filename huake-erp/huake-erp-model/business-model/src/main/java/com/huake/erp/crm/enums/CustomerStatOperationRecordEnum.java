package com.huake.erp.crm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 客户统计操作类型
 *
 * @author heyangyang
 * @since 2023-08-30
 */
@Getter
@AllArgsConstructor
public enum CustomerStatOperationRecordEnum {

    RECEIVE_CUSTOMER(0, "领取客户"),
    RELEASE_CUSTOMER(1, "释放客户"),
    FORCED_OPENING_CUSTOMER(2, "强开客户");

    private final Integer key;

    private final String desc;

}
