package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 拣配包装手工分配结果响应（产品行维度，详情与推荐共用，SKU 页签各带分配明细）。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("拣配包装手工分配结果响应")
public class WmsPackingAllocationResultRespVo {

    @ApiModelProperty("拣配包装单 ID")
    private Long packingId;

    @ApiModelProperty("拣配包装产品行 ID")
    private Long packingProductId;

    @ApiModelProperty("产品 ID")
    private Long pdId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品名称")
    private String pdCnName;

    @ApiModelProperty("供应商 ID（SKU 主数据一致时取值，不一致为空）")
    private Long supplierId;

    @ApiModelProperty("供应商名称（SKU 主数据一致时取值，不一致为空）")
    private String supplierName;

    @ApiModelProperty("订单数量")
    private BigDecimal orderQty;

    @ApiModelProperty("拣配数量（SKU 拣配量合计）")
    private BigDecimal pickingQty;

    @ApiModelProperty("分配合计，详情为当前已分配量，推荐为本次推荐量")
    private BigDecimal allocatedQty;

    @ApiModelProperty("待分配数量（拣配数量减分配合计，不足取 0，推荐场景即缺口）")
    private BigDecimal pendingAllocationQty;

    @ApiModelProperty("计量单位名称")
    private String meterUnitName;

    @ApiModelProperty("是否启用手动分配参数")
    private Boolean manualAllocationEnabled;

    @ApiModelProperty("分配合计是否覆盖全部拣配数量（待分配为 0）")
    private Boolean allocationCompleteFlag;

    @ApiModelProperty("组织配置的分配策略：0 先进先出、1 先到期先出，仅推荐返回")
    private Integer configuredStrategy;

    @ApiModelProperty("实际生效的分配策略（先到期先出需 SKU 启用效期，未启用降级为先进先出），仅推荐返回")
    private Integer effectiveStrategy;

    @ApiModelProperty("策略降级原因码（去重），仅推荐返回")
    private List<String> fallbackReasons;

    @ApiModelProperty("SKU 页签列表，每页签携带该 SKU 的分配明细")
    private List<WmsPackingAllocationSkuTabRespVo> skuTabs;
}
