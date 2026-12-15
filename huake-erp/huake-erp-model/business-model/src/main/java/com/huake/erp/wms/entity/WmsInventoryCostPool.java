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
 * 库存成本池实体。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Getter
@Setter
@ToString
@TableName(value = "wms_inventory_cost_pool")
@ApiModel(value = "WmsInventoryCostPool", description = "库存成本池实体类")
public class WmsInventoryCostPool implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("产品 ID")
    private Long pdId;

    @ApiModelProperty("SKU 产品 ID")
    private Long skuPdId;

    @ApiModelProperty("库存类型: 1 标品 2 赠品库 3 次品库 4 直发")
    private Integer warehouseType;

    @ApiModelProperty("成本范围: 0 公共库存 1 订单专项库存")
    private Integer costScopeType;

    @ApiModelProperty("关联订单类型，公共库存为 0")
    private Integer relatedOrderType;

    @ApiModelProperty("关联订单 ID，公共库存为 0")
    private Long relatedOrderId;

    @ApiModelProperty("关联订单产品行 ID，公共库存为 0")
    private Long relatedOrderLineId;

    @ApiModelProperty("成本方法: 0 移动加权平均 1 财务 FIFO")
    private Integer costMethod;

    @ApiModelProperty("当前成本数量")
    private BigDecimal costedQty;

    @ApiModelProperty("当前成本总金额")
    private BigDecimal totalAmount;

    @ApiModelProperty("移动加权平均单位成本，FIFO 汇总行不作为出库计价依据")
    private BigDecimal averageUnitCost;

    @ApiModelProperty("币种")
    private String currency;

    @ApiModelProperty("最后成本结转顺序键")
    private String lastSettlementOrderKey;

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

    @ApiModelProperty("组织 ID")
    private Long orgId;

    @ApiModelProperty("租户 ID")
    private Long tenantId;
}
