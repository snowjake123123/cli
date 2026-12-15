package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.List;

/**
 * 单据产品行库存分配仓库仓位批次响应（外层产品信息与数量汇总，SKU 维度明细下沉页签）。
 *
 * @author kimi0614
 * @since 2026-08-11
 */
@Getter
@Setter
@ToString
@ApiModel("单据产品行库存分配仓库仓位批次响应")
public class WmsAllocatedInventoryWarehouseRespVo {

    /**
     * 产品 ID
     */
    @ApiModelProperty("产品 ID")
    private Long pdId;

    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    private String pdCode;

    /**
     * 产品名称
     */
    @ApiModelProperty("产品名称")
    private String pdCnName;

    /**
     * 计量单位名称
     */
    @ApiModelProperty("计量单位名称")
    private String meterUnitName;

    /**
     * 订单数量
     */
    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;

    /**
     * 发货数量（各 SKU 页签发货数量之和；拣配包装、销售出库与电商出库弹窗填充，出运计划直发即直发数量合计）
     */
    @ApiModelProperty("发货数量（各 SKU 页签发货数量之和）")
    private BigDecimal sendNum;

    /**
     * 拣配数量（各 SKU 页签非直发数量之和；出运计划直发来源无库存拣配为 0）
     */
    @ApiModelProperty("拣配数量（各 SKU 页签非直发数量之和）")
    private BigDecimal pickingQty;

    /**
     * 退货总数量（仅退货出库弹窗填充）
     */
    @ApiModelProperty("退货总数量")
    private BigDecimal returnNum;

    /**
     * 供应商名称（SKU 主数据一致时取值，不一致为空）
     */
    @ApiModelProperty("供应商名称（SKU 主数据一致时取值，不一致为空）")
    private String supplierName;

    /**
     * 分配合计（各 SKU 页签已分配数量之和）
     */
    @ApiModelProperty("分配合计（各 SKU 页签已分配数量之和）")
    private BigDecimal allocatedQty;

    /**
     * 待分配数量（需求数量减分配合计，不足取 0；无明确需求口径的出口为空）
     */
    @ApiModelProperty("待分配数量（需求数量减分配合计，不足取 0；无明确需求口径的出口为空）")
    private BigDecimal pendingAllocationQty;

    /**
     * 分配合计是否覆盖全部需求数量（待分配为 0；无明确需求口径的出口为空）
     */
    @ApiModelProperty("分配合计是否覆盖全部需求数量（待分配为 0；无明确需求口径的出口为空）")
    private Boolean allocationCompleteFlag;

    /**
     * SKU 页签列表，每页签携带该 SKU 的仓库仓位批次分配明细
     */
    @ApiModelProperty("SKU 页签列表，每页签携带该 SKU 的仓库仓位批次分配明细")
    private List<WmsAllocatedInventorySkuTabRespVo> skuTabs;
}
