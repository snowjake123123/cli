package com.huake.erp.crm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 客户时间排序类型
 *
 * @author heyangyang
 * @since 2026-03-26
 */
@Getter
@AllArgsConstructor
public enum CustomerDateTypeEnum {

    CREATE(1, "创建时间排序"),
    CHARGE(2, "分管时间排序"),
    CONTRACT(3, "联系时间排序"),
    RELEASE(4, "释放时间排序"),
    FAVOURITE(5, "收藏时间排序"),
    DELETE(6, "删除时间排序");

    private final Integer dateType;

    private final String desc;

    /**
     * 是否是创建时间排序
     *
     * @return  boolean true/false
     */
    public static boolean isCreate(Integer dateType) {
        return CREATE.getDateType().equals(dateType);
    }
    /**
     * 是否是分管时间排序
     *
     * @return  boolean true/false
     */
    public static boolean isCharge(Integer dateType) {
        return CHARGE.getDateType().equals(dateType);
    }
    /**
     * 是否是联系时间排序
     *
     * @return  boolean true/false
     */
    public static boolean isContact(Integer dateType) {
        return CONTRACT.getDateType().equals(dateType);
    }
    /**
     * 是否是释放时间排序
     *
     * @return  boolean true/false
     */
    public static boolean isRelease(Integer dateType) {
        return RELEASE.getDateType().equals(dateType);
    }
    /**
     * 是否是收藏时间排序
     *
     * @return  boolean true/false
     */
    public static boolean isFavourite(Integer dateType) {
        return FAVOURITE.getDateType().equals(dateType);
    }
    /**
     * 是否是删除时间排序
     *
     * @return  boolean true/false
     */
    public static boolean isDelete(Integer dateType) {
        return DELETE.getDateType().equals(dateType);
    }

}
