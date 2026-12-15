package com.huake.erp.wms.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 库存-仓库锁定(WmsInventoryLock)
 *
 * @author wangkai
 * @since 2023-05-10
 */

@Data
@TableName(value = "wms_inventory_lock")
@ApiModel(value = "WmsInventoryLock", description = "库存-仓库锁定")
public class WmsInventoryLock implements Serializable {
    @Serial
    private static final long serialVersionUID = 262170847107262685L;

    @TableId(value = "lock_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "lockId")
    private Long lockId;

    @ApiModelProperty(value = "仓库ID")
    private Long warehouseId;

    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "是否已锁定 1-已锁 0-未锁")
    private Boolean isLocked;

    @ApiModelProperty(value = "锁定时间")
    private Long createTime;

    @ApiModelProperty(value = "解锁时间")
    private Long updateTime;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;


}
