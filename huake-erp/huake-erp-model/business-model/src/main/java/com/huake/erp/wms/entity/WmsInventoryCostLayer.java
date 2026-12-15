package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 库存成本层实体
 *
 * @author 杨海生
 * @since 2026-08-10
 */
@Setter
@Getter
@ToString
@TableName(value = "wms_inventory_cost_layer")
@ApiModel(value = "WmsInventoryCostLayer", description = "库存成本层实体类")
public class WmsInventoryCostLayer implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("成本层编号")
    private String layerNo;

    @ApiModelProperty("产品 ID")
    private Long pdId;

    @ApiModelProperty("SKU 产品 ID")
    private Long skuPdId;

    @ApiModelProperty("库存类型")
    private Integer warehouseType;

    @ApiModelProperty("成本范围: 0 公共库存 1 订单专项库存")
    private Integer costScopeType;

    @ApiModelProperty("关联订单类型，公共库存为 0")
    private Integer relatedOrderType;

    @ApiModelProperty("关联订单 ID，公共库存为 0")
    private Long relatedOrderId;

    @ApiModelProperty("关联订单产品行 ID，公共库存为 0")
    private Long relatedOrderLineId;

    @ApiModelProperty("系统批次号快照")
    private String systemBatchNo;

    @ApiModelProperty("外部批次号快照")
    private String externalBatchNo;

    @ApiModelProperty("成本方法: 0 移动加权平均 1 财务FIFO")
    private Integer costMethod;

    @ApiModelProperty("来源类型: 0 旧入库明细 1 WMS入库库存变动明细 2 人工 3 导入 4 移动绑定 5 系统生成")
    private Integer sourceType;

    @ApiModelProperty("成本层或成本池来源稳定键")
    private String sourceKey;

    @ApiModelProperty("旧入库记录 ID，仅迁移来源使用")
    private Long legacyIbdId;

    @ApiModelProperty("WMS 入库库存变动单 ID")
    private Long sourceWmsInventoryMovementId;

    @ApiModelProperty("WMS 入库库存变动明细 ID")
    private Long sourceWmsInventoryMovementDetailId;

    @ApiModelProperty("入库单据类型")
    private Integer inboundBillType;

    @ApiModelProperty("入库单据 ID")
    private Long inboundBillId;

    @ApiModelProperty("入库单据产品行 ID")
    private Long inboundBillLineId;

    @ApiModelProperty("入库单据编号快照")
    private String inboundBillCode;

    @ApiModelProperty("入库单据制单人 ID 快照")
    private Long inboundBillCreatorId;

    @ApiModelProperty("系统批次来源类型")
    private Integer batchSourceType;

    @ApiModelProperty("WMS 原库存业务生效时间")
    private LocalDateTime sourceEffectiveAt;

    @ApiModelProperty("成本层生效时间")
    private LocalDateTime effectiveAt;

    @ApiModelProperty("原始成本数量")
    private BigDecimal originalQty;

    @ApiModelProperty("剩余成本数量")
    private BigDecimal remainingQty;

    @ApiModelProperty("原始成本金额")
    private BigDecimal originalAmount;

    @ApiModelProperty("剩余成本金额")
    private BigDecimal remainingAmount;

    @ApiModelProperty("单位成本")
    private BigDecimal unitCost;

    @ApiModelProperty("币种")
    private String currency;

    @ApiModelProperty("同一来源的成本修订版本")
    private Long costVersion;

    @ApiModelProperty("状态: 0 ACTIVE 1 CONSUMED 2 REVERSED")
    private Integer status;

    @ApiModelProperty("乐观锁版本")
    private Long version;

    @ApiModelProperty("删除标志: 0 未删除 1 已删除")
    private Integer deleteFlag;

    @ApiModelProperty("创建时间")
    private LocalDateTime createTime;

    @ApiModelProperty("更新人")
    private Long updateBy;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("更新时间")
    private LocalDateTime updateTime;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;
}
