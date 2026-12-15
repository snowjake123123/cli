package com.huake.erp.wms.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 业务-订单溯源表(WmsOrderTrace)
 *
 * @author wangkai
 * @since 2023-05-05
 */

@Data
@TableName(value = "wms_order_trace")
@ApiModel(value = "WmsOrderTrace", description = "业务-订单溯源表")
public class WmsOrderTrace implements Serializable {

    @Serial
    private static final long serialVersionUID = -63914916193322643L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "订单类型，内销订单/出口订单/采购订单... 以BizSourceBillTypeEnum为准")
    private Integer orderType;

    @ApiModelProperty(value = "订单名称")
    @JsonIgnore
    @TableField(exist = false)
    private String orderName;

    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "订单编号")
    private String orderCode;

    @ApiModelProperty(value = "前置订单ID")
    private Long preOrderId;

    @ApiModelProperty(value = "流转时间")
    private Long traceTime;

    @ApiModelProperty(value = "组织ID")
    private Long orgId;


}
