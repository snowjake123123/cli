package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 客户完善度触发枚举
 *
 * @author heyangyang
 * @since 2023-10-17
 */
@Getter
@AllArgsConstructor
public enum CrmCompletionRateEnum {

    /**
     * 客户新增
     */
    CUSTOMER_INSERT("客户新增"),
    /**
     * 客户修改
     */
    CUSTOMER_UPDATE("客户修改"),
    /**
     * 联系人新增
     */
    CONTACTS_INSERT("联系人新增"),
    /**
     * 联系人修改
     */
    CONTACTS_UPDATE("联系人修改"),
    /**
     * 客户领取
     */
    CUSTOMER_COLLECTING("客户领取"),
    /**
     * 客户手动释放
     */
    CUSTOMER_RELEASE("客户手动释放"),
    /**
     * 客户强开
     */
    CONTACTS_FORCED_OPENING("客户强开"),
    /**
     * 客户合并
     */
    CONTACTS_MERGE("客户合并");
    /**
     * 说明
     */
    private final String desc;

}
