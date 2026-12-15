package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 其它入库单主表。
 */
@TableName("wms_other_in_order")
public class WmsOtherInOrder extends WmsOtherOrder {

    /**
     * Keep the serialized workflow lambda bound to this table-mapped class.
     */
    @Override
    public Integer getFlowState() {
        return super.getFlowState();
    }
}
