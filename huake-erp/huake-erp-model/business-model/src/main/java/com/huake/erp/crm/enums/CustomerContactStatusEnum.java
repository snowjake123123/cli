package com.huake.erp.crm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 高级搜索联系时间-联系状态
 * 0 全部（不加联系时间条件） 1 未联系（时间段内无联系记录，含从未联系过） 2 已联系（时间段内有过联系）
 *
 * @author heyangyang
 * @since 2026-09-16
 */
@Getter
@AllArgsConstructor
public enum CustomerContactStatusEnum {

    ALL(0, "全部"),
    UNCONTACTED(1, "未联系"),
    CONTACTED(2, "已联系");

    private final Integer key;

    private final String desc;

    /**
     * 是否是未联系
     *
     * @param contactStatus 联系状态
     * @return boolean true/false
     */
    public static boolean isUncontacted(Integer contactStatus) {
        return UNCONTACTED.getKey().equals(contactStatus);
    }

    /**
     * 是否是已联系
     *
     * @param contactStatus 联系状态
     * @return boolean true/false
     */
    public static boolean isContacted(Integer contactStatus) {
        return CONTACTED.getKey().equals(contactStatus);
    }

}
