package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 拣配包装手工分配保存响应（产品行维度，SKU 页签各带保存后分配）。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Getter
@Setter
@ApiModel("拣配包装手工分配保存响应")
public class WmsPackingAllocationSaveRespVo {

    @ApiModelProperty("拣配包装单 ID")
    private Long packingId;

    @ApiModelProperty("拣配包装产品行 ID")
    private Long packingProductId;

    @ApiModelProperty("拣配数量（SKU 拣配量合计）")
    private BigDecimal pickingQty;

    @ApiModelProperty("已分配数量（SKU 未拣分配合计）")
    private BigDecimal allocatedQty;

    @ApiModelProperty("待分配数量（拣配数量减已分配，不足取 0）")
    private BigDecimal pendingAllocationQty;

    @ApiModelProperty("分配量是否等于拣配量")
    private Boolean allocationCompleteFlag;

    @ApiModelProperty("WMS 是否实际修改了库存分配数量或物理货源")
    private Boolean inventoryChangedFlag;

    @ApiModelProperty("WMS 是否修改了分配备注")
    private Boolean remarkChangedFlag;

    @ApiModelProperty("保存后各 SKU 页签及最新分配明细")
    private List<WmsPackingAllocationSkuTabRespVo> skuTabs;
}
