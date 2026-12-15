package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 库存对账不可变结果投影。
 *
 * @author kimi0614
 * @since 2026-08-20
 */
@Getter
@Setter
@TableName("fms_inventory_reconciliation_result")
public class FmsInventoryReconciliationResult implements Serializable {
    /**
     * 结果主键。
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 所属库存对账构建 ID。
     */
    private Long buildId;
    /**
     * 产品 ID。
     */
    private Long pdId;
    /**
     * SKU 产品 ID。
     */
    private Long skuPdId;
    /**
     * 仓库类型：1 标品，2 赠品，3 次品。
     */
    private Integer warehouseType;
    /**
     * 仓库 ID。
     */
    private Long warehouseId;
    /**
     * 产品编码快照。
     */
    private String pdCode;
    /**
     * SKU 编码快照。
     */
    private String skuPdCode;
    /**
     * ERP 仓库原始名称快照，返回时按当前语言转换。
     */
    private String warehouseName;
    /**
     * 产品中文名称快照。
     */
    private String pdCnName;
    /**
     * 产品中文型号快照。
     */
    private String pdCnModel;
    /**
     * 产品中文规格快照。
     */
    private String specsCnName;
    /**
     * 计量单位名称快照。
     */
    private String meterUnitName;
    /**
     * 期初仓内现存数量。
     */
    private BigDecimal openingBalance;
    /**
     * 期初应结转数量：起始时点前非调拨（单据类型 20/21）流水净额，与成本金额口径对齐。
     */
    private BigDecimal costBearingOpeningBalance;
    /**
     * 期末应结转数量：截止结束时点非调拨（单据类型 20/21）流水净额，与成本金额口径对齐。
     */
    private BigDecimal costBearingClosingBalance;
    /**
     * 期间正向入库毛数量。
     */
    private BigDecimal inboundQty;
    /**
     * 期间冲销入库毛数量。
     */
    private BigDecimal reverseInboundQty;
    /**
     * 期间净入库数量。
     */
    private BigDecimal entryBalance;
    /**
     * 期间正向出库毛数量。
     */
    private BigDecimal outboundQty;
    /**
     * 期间冲销出库毛数量。
     */
    private BigDecimal reverseOutboundQty;
    /**
     * 期间净出库数量。
     */
    private BigDecimal outboundBalance;
    /**
     * 期末仓内现存数量。
     */
    private BigDecimal closingBalance;
    /**
     * 截止结束时点应结转的累计正向入库数量。
     */
    private BigDecimal costBearingInboundQty;
    /**
     * 截止结束时点应结转的累计冲销入库数量。
     */
    private BigDecimal costBearingReverseInboundQty;
    /**
     * 截止结束时点应结转的累计正向出库数量。
     */
    private BigDecimal costBearingOutboundQty;
    /**
     * 截止结束时点应结转的累计冲销出库数量。
     */
    private BigDecimal costBearingReverseOutboundQty;
    /**
     * 期初成本金额的仓库展示分摊。
     */
    private BigDecimal openingBalanceAmount;
    /**
     * 期间正向入库毛金额的仓库展示分摊。
     */
    private BigDecimal inboundAmount;
    /**
     * 期间冲销入库毛金额的仓库展示分摊。
     */
    private BigDecimal reverseInboundAmount;
    /**
     * 期间净入库金额。
     */
    private BigDecimal entryAmount;
    /**
     * 期间正向出库毛金额的仓库展示分摊。
     */
    private BigDecimal outboundGrossAmount;
    /**
     * 期间冲销出库毛金额的仓库展示分摊。
     */
    private BigDecimal reverseOutboundAmount;
    /**
     * 期间净出库金额。
     */
    private BigDecimal outboundAmount;
    /**
     * 期末成本金额的仓库展示分摊。
     */
    private BigDecimal closingBalanceAmount;
    /**
     * 期末展示单位成本。
     */
    private BigDecimal invUnitPrice;
    /**
     * 数量状态：0 待校验，1 完整，2 异常。
     */
    private Integer quantityDataStatus;
    /**
     * 成本状态：0 待校验，1 完整，2 缺失，3 未完成，4 数量不一致，5 调整基线缺失。
     */
    private Integer costDataStatus;
    /**
     * 乐观锁版本。
     */
    private Long version;
    /**
     * 删除标志：0 有效，1 删除。
     */
    private Integer deleteFlag;
    /**
     * 创建时间。
     */
    private java.util.Date createTime;
    /**
     * 更新人。
     */
    private Long updateBy;
    /**
     * 创建人。
     */
    private Long createBy;
    /**
     * 更新时间。
     */
    private java.util.Date updateTime;
    /**
     * 组织 ID。
     */
    private Long orgId;
    /**
     * 租户 ID。
     */
    private Long tenantId;
}
