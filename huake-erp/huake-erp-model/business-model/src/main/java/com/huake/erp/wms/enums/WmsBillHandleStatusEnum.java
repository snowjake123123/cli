package com.huake.erp.wms.enums;

/**
 * 盘点单盈亏处理枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-09
 */
public enum WmsBillHandleStatusEnum {

    /**
     * 盘点单盈亏处理枚举类
     */
    UNDISPOSED(1, "未处理"),
    PROCESSED(2, "已处理");

    /**
     * 枚举值
     */
    private final Integer val;
    /**
     * 枚举描述
     */
    private final String desc;

    WmsBillHandleStatusEnum(Integer val, String desc) {
        this.val = val;
        this.desc = desc;
    }

    public Integer getVal() {
        return val;
    }

    public String getDesc() {
        return desc;
    }

}
