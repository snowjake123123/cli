package com.huake.erp.wms.enums;

/**
 * 库存盘点单盘点状态枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-09
 */
public enum WmsInventoryStatusEnum {

    /**
     * 库存盘点单盘点状态枚举类
     */
    NEVER_START_INVENTORY(0, "从未开始盘点（新生成的盘点单）"),
    RESTART_INVENTORY(1, "正在盘点状态（重新开始/开始盘点且未点击结束盘点按钮）"),
    END_INVENTORY(2, "已结束盘点状态（重新开始/开始盘点后点击结束盘点后的状态）");

    /**
     * 枚举值
     */
    private final Integer val;
    /**
     * 枚举描述
     */
    private final String desc;

    WmsInventoryStatusEnum(Integer val, String desc) {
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
