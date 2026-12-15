package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/**
 * 其它出库单主表。
 */
@TableName("wms_other_out_order")
public class WmsOtherOutOrder extends WmsOtherOrder {

    /**
     * Keep the serialized workflow lambda bound to this table-mapped class.
     */
    @Override
    public Integer getFlowState() {
        return super.getFlowState();
    }
}
