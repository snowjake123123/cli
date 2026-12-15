package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 出库单产品与包裹组关联表
 *
 * @author heyangyang
 * @since 2025-04-07
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("wms_outbound_delivery_parcel_group_relation")
@ApiModel(value = "WmsOutboundDeliveryParcelGroupRelation对象", description = "出库单产品与包裹组关联表")
public class WmsOutboundDeliveryParcelGroupRelation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 包裹id
    */
    @ApiModelProperty(value = "包裹id")
    @TableId(value = "parcel_group_id", type = IdType.ASSIGN_ID)
    private Long parcelGroupId;

    /**
    * 出库单产品关联id
    */
    @ApiModelProperty(value = "出库单产品关联id")
    @TableField("outbound_delivery_product_id")
    private Long outboundDeliveryProductId;

    @TableField("packing_num")
    private BigDecimal packingNum;


}
