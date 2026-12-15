package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSpuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 出库单产品信息
 *
 * @author heyangyang
 * @since 2025-04-07
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_outbound_delivery_product")
@ApiModel(value = "WmsOutboundDeliveryProduct对象", description = "出库单产品信息")
public class WmsOutboundDeliveryProduct extends BizCommonSpuSnapshotVo {


    @Serial
    private static final long serialVersionUID = -239366072366781814L;
    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "outbound_delivery_product_id", type = IdType.ASSIGN_ID)
    private Long outboundDeliveryProductId;

    /**
     * 采购订单id
     */
    @ApiModelProperty(value = "采购订单id")
    @TableField("bill_id")
    private Long billId;

    /**
     * 订单数量
     */
    @ApiModelProperty(value = "订单数量")
    @TableField("order_num")
    private BigDecimal orderNum;

    /**
     * 发货数量
     */
    @ApiModelProperty(value = "发货数量")
    @TableField("send_num")
    private BigDecimal sendNum;

    /**
     * 包装数量
     */
    @ApiModelProperty(value = "包装数量")
    @TableField("packing_num")
    private BigDecimal packingNum;

    /**
     * 销售订单id
     */
    @ApiModelProperty(value = "销售订单id")
    @TableField("sale_order_id")
    private Long saleOrderId;

    /**
     * 销售订单单号
     */
    @ApiModelProperty(value = "销售订单单号")
    @TableField("sale_order_code")
    private String saleOrderCode;

    /**
     * 销售订单类型
     */
    @ApiModelProperty(value = "销售订单类型")
    @TableField("sale_order_type")
    private Integer saleOrderType;

    /**
     * 销售订单制单人id
     */
    @ApiModelProperty(value = "销售订单制单人id")
    @TableField("sale_prepared_by")
    private Long salePreparedBy;

    /**
     * 销售订单制单人名称
     */
    @ApiModelProperty(value = "销售订单制单人名称")
    @TableField("sale_prepared_name")
    private String salePreparedName;
    /**
     * 租户号
     */
    @ApiModelProperty(value = "租户号")
    @TableField("tenant_id")
    private Long tenantId;

    @ApiModelProperty(name = "产品包装快照id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long packageSnapshotId;

    @ApiModelProperty(value = "包装数量")
    @TableField(exist = false)
    private BigDecimal packageCount;

    @ApiModelProperty(value = "包装单位")
    @TableField(exist = false)
    private String packageUnit;


}
