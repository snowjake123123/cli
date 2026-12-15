package com.huake.erp.pm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 委外拣配单-产品信息
 *
 * @author heyangyang
 * @since 2025-08-26
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("pm_outsourcing_outbound_material")
@ApiModel(value = "PmOutsourcingOutboundMaterial对象", description = "委外拣配单-产品信息")
public class PmOutsourcingOutboundMaterial extends BizCommonSkuSnapshotVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
    * 主键id
    */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "material_id", type = IdType.ASSIGN_ID)
    private Long materialId;

    /**
    * 委外出库单ID
    */
    @ApiModelProperty(value = "委外出库单ID")
    private Long outboundId;

    /**
    * spu快照ID
    */
    @ApiModelProperty(value = "spu快照ID")
    private Long spuSnapshotId;

    /**
    * sku快照ID
    */
    @ApiModelProperty(value = "sku快照ID")
    private Long skuSnapshotId;

    /**
    * 订单数量
    */
    @ApiModelProperty(value = "订单数量")
    private BigDecimal orderNum;

    /**
    * 发货数量
    */
    @ApiModelProperty(value = "发货数量")
    private BigDecimal sendNum;

    /**
    * 合格数量
    */
    @ApiModelProperty(value = "合格数量")
    private BigDecimal qualifiedNum;

    /**
    * 包装数量
    */
    @ApiModelProperty(value = "包装数量")
    private BigDecimal packingNum;

    @ApiModelProperty(value = "包裹编号")
    private String parcelGroupCode;

    /**
    * 打包状态 0 未打包、1 部分打包、2 已打包
    */
    @ApiModelProperty(value = "打包状态 0 未打包、1 部分打包、2 已打包")
    private Integer packingStatus;

    /**
     * 出库单价
     */
    @ApiModelProperty(value = "出库单价")
    @TableField("outbound_unit_price")
    private BigDecimal outboundUnitPrice;

    /**
     * 出库成本
     */
    @ApiModelProperty(value = "出库成本")
    @TableField("outbound_cost")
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
     * 先进先出单价
     */
    @ApiModelProperty(value = "先进先出单价")
    @TableField("cost_FIFO")
    private BigDecimal costFIFO;

    /**
     * 移动加权平均单价
     */
    @ApiModelProperty(value = "移动加权平均单价")
    @TableField("cost_MWAM")
    private BigDecimal costMWAM;


}
