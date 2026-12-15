package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.List;

/**
 * 单据产品行库存分配 SKU 页签（含本 SKU 数量汇总与仓库仓位批次分配明细）。
 *
 * @author 杨海生
 * @since 2026-08-27
 */
@Getter
@Setter
@ToString
@ApiModel("单据产品行库存分配 SKU 页签")
public class WmsAllocatedInventorySkuTabRespVo {

    /**
     * 产品 SKU ID
     */
    @ApiModelProperty("产品 SKU ID")
    private Long skuPdId;

    /**
     * 产品 SKU 编码
     */
    @ApiModelProperty("产品 SKU 编码")
    private String skuPdCode;

    /**
     * 供应商名称（当前 SKU 快照主数据供货商，按页签独立填充；未填充的出口为空）
     */
    @ApiModelProperty("供应商名称（当前 SKU 快照主数据供货商）")
    private String supplierName;

    /**
     * 发货数量
     */
    @ApiModelProperty("发货数量")
    private BigDecimal sendNum;

    /**
     * 工厂直发数量
     */
    @ApiModelProperty("工厂直发数量")
    private BigDecimal directDeliveryNum;

    /**
     * 非工厂直发数量（生产、领料场景复用为拣配数量=已拣待发合计）
     */
    @ApiModelProperty("非工厂直发数量")
    private BigDecimal nonDirectDeliveryNum;

    /**
     * 分配合计（页签明细本次分配数量之和）
     */
    @ApiModelProperty("分配合计（页签明细本次分配数量之和）")
    private BigDecimal allocatedQty;

    /**
     * 待分配数量（当前 SKU 需求数量减分配合计，不足取 0；无明确需求口径的出口为空）
     */
    @ApiModelProperty("待分配数量（当前 SKU 需求数量减分配合计，不足取 0；无明确需求口径的出口为空）")
    private BigDecimal pendingAllocationQty;

    /**
     * 分配合计是否覆盖当前 SKU 全部需求数量（待分配为 0；无明确需求口径的出口为空）
     */
    @ApiModelProperty("分配合计是否覆盖当前 SKU 全部需求数量（待分配为 0；无明确需求口径的出口为空）")
    private Boolean allocationCompleteFlag;

    /**
     * 当前 SKU 的仓库仓位批次分配明细
     */
    @ApiModelProperty("当前 SKU 的仓库仓位批次分配明细")
    private List<WmsAllocatedInventoryDetailRespVo> allocationItems;
}
