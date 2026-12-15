package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 退货出库单产品信息表(WmsReturnOutboundDeliveryProduct)实体类
 *
 * @author lwk
 * @date 2025/10/14
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wms_return_outbound_delivery_product")
@ApiModel(value = "WmsReturnOutboundDeliveryProduct", description = "退货出库单产品信息表")
public class WmsReturnOutboundDeliveryProduct extends BizCommonSkuSnapshotVo {

    @ApiModelProperty(value = "主键id")
    private Long id;

    @ApiModelProperty(value = "spu快照ID")
    private Long spuSnapshotId;

    @ApiModelProperty(value = "sku快照ID")
    private Long skuSnapshotId;

    @ApiModelProperty(value = "退货出库单id")
    private Long billId;

    @ApiModelProperty(value = "订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty(value = "退货数量")
    private BigDecimal returnNum;

    @ApiModelProperty(value = "标品退货数量")
    @TableField(exist = false)
    private BigDecimal returnsNormCount;

    @ApiModelProperty(value = "赠品退货数量")
    @TableField(exist = false)
    private BigDecimal returnsGiftCount;

    @ApiModelProperty(value = "次品退货数量")
    @TableField(exist = false)
    private BigDecimal returnsInferiorCount;

    @ApiModelProperty(value = "实际入库数量")
    private BigDecimal entryCount;

    @ApiModelProperty(value = "实际生产数量")
    private BigDecimal productionCount;

    @ApiModelProperty(value = "出库单价")
    private BigDecimal outboundUnitPrice;

    @ApiModelProperty(value = "出库成本")
    private BigDecimal outboundCost;

    /**
     * 先进先出单价
     */
    @ApiModelProperty(value = "先进先出单价")
    @TableField("unit_price_FIFO")
    private BigDecimal unitPriceFIFO;

    /**
     * 移动加权平均单价
     */
    @ApiModelProperty(value = "移动加权平均单价")
    @TableField("unit_price_MWAM")
    private BigDecimal unitPriceMWAM;

    /**
     * 先进先出成本
     */
    @ApiModelProperty(value = "先进先出成本")
    @TableField("cost_FIFO")
    private BigDecimal costFIFO;

    /**
     * 移动加权平均成本
     */
    @ApiModelProperty(value = "移动加权平均成本")
    @TableField("cost_MWAM")
    private BigDecimal costMWAM;

    @ApiModelProperty(value = "退货原因 - 基础资料ID")
    private Long returnReasonId;

    @ApiModelProperty(value = "退货原因")
    private String returnReason;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    @ApiModelProperty(value = "备注")
    private String remark;
}
