package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 拣配包装分配 SKU 页签（含本 SKU 拣配量与分配合计，明细行复用物理货源明细）。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("拣配包装分配 SKU 页签")
public class WmsPackingAllocationSkuTabRespVo {

    @ApiModelProperty("SKU 产品 ID")
    private Long skuPdId;

    @ApiModelProperty("SKU 产品编码")
    private String skuPdCode;

    @ApiModelProperty("当前 SKU 拣配数量")
    private BigDecimal pickingQty;

    @ApiModelProperty("分配合计，详情为当前已分配量，推荐为本次推荐量")
    private BigDecimal allocatedQty;

    @ApiModelProperty("待分配数量（拣配数量减分配合计，不足取 0，推荐场景即缺口）")
    private BigDecimal pendingAllocationQty;

    @ApiModelProperty("分配合计是否覆盖当前 SKU 全部拣配数量（待分配为 0）")
    private Boolean allocationCompleteFlag;

    @ApiModelProperty("当前 SKU 的仓库仓位批次分配明细")
    private List<WmsPackingAllocationItemRespVo> allocationItems;
}
