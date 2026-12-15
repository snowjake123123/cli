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
 * 库存成本结转实体。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Getter
@Setter
@ToString
@TableName(value = "wms_inventory_cost_settlement")
@ApiModel(value = "WmsInventoryCostSettlement", description = "库存成本结转实体类")
public class WmsInventoryCostSettlement implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("成本结转编号")
    private String settlementNo;

    @ApiModelProperty("结转类型: 0 入库 1 出库 2 采购生产退货 3 销售退货退料 4 冲销入库 5 冲销出库 6 归属转移")
    private Integer settlementType;

    @ApiModelProperty("WMS 库存归属变化稳定键，仅归属转移结转填写")
    private String ownershipChangeKey;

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

    @ApiModelProperty("WMS 库存变动单 ID")
    private Long wmsInventoryMovementId;

    @ApiModelProperty("WMS 库存变动明细 ID")
    private Long wmsInventoryMovementDetailId;

    @ApiModelProperty("WMS 实际出库库存明细 ID，入库结转为 0")
    private Long wmsOutboundInventoryDetailId;

    @ApiModelProperty("成本范围内的稳定结转顺序键")
    private String settlementOrderKey;

    /**
     * 成本事实唯一键，区分库存事实和逆向事件。
     */
    @ApiModelProperty("成本事实唯一键，区分库存事实和逆向事件")
    private String costFactKey;

    @ApiModelProperty("WMS 实际收发库存明细集合摘要")
    private String inventoryFactDigest;

    @ApiModelProperty("WMS 库存业务生效时间")
    private LocalDateTime inventoryEffectiveAt;

    @ApiModelProperty("WMS 库存事实落库时间")
    private LocalDateTime inventoryRecordedAt;

    @ApiModelProperty("成本实际入账时间")
    private LocalDateTime costPostingAt;

    @ApiModelProperty("最终会计期间，格式 YYYY-MM")
    private String accountingPeriod;

    @ApiModelProperty("入账类型: 0 正常 1 开放期重放 2 以前期间调整")
    private Integer postingType;

    @ApiModelProperty("是否当前有效版本: 0 否 1 是")
    private Integer currentFlag;

    @ApiModelProperty("成本重放批次 ID，非重放为 0")
    private Long replayBatchId;

    @ApiModelProperty("成本方法: 0 移动加权平均 1 财务 FIFO")
    private Integer costMethod;

    @ApiModelProperty("业务发生时是否为 COST_CAL_TYPE 选用结果: 0 否 1 是")
    private Integer selectedFlag;

    @ApiModelProperty("本次成本数量")
    private BigDecimal quantity;

    @ApiModelProperty("原业务单价口径金额")
    private BigDecimal originalBusinessAmount;

    @ApiModelProperty("当前成本方法的库存成本金额")
    private BigDecimal inventoryCostAmount;

    @ApiModelProperty("库存成本金额减原业务金额")
    private BigDecimal costVarianceAmount;

    @ApiModelProperty("历史迁移成本差异固定原因")
    private String costDifferenceReason;

    @ApiModelProperty("历史迁移成本差异来源最后修改人")
    private Long differenceModifiedBy;

    @ApiModelProperty("历史迁移成本差异来源最后修改时间")
    private LocalDateTime differenceModifiedAt;

    @ApiModelProperty("退货或逆向引用的原成本结转 ID")
    private Long originalSettlementId;

    @ApiModelProperty("FIFO 层变化或 MWAM 成本池变化的 JSON 结果")
    private String resultPayload;

    @ApiModelProperty("成本结转结果修订版本")
    private Long costResultVersion;

    @ApiModelProperty("状态: 0 PREPARED 1 PROCESSING 2 COMPLETED 3 REJECTED 4 MANUAL")
    private Integer status;

    @ApiModelProperty("处理重试次数")
    private Integer retryCount;

    @ApiModelProperty("最后错误码")
    private String lastErrorCode;

    @ApiModelProperty("完成时间")
    private LocalDateTime completedAt;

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
