package com.huake.erp.fms.vo.resp;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 出库对账统计产品入库单价信息
 *
 * @author kimi
 * @since 2024-04-16
 **/
@Data
public class FmsPdEntryRespVo {
    private Long pdId;
    private Long skuPdId;
    private Long supplyId;
    private Long saleId;
    private BigDecimal entryUnitPrice;
    private BigDecimal count;

    public String groupSupplyPd() {
        return "" + pdId + supplyId;
    }

    public String groupSkuSupplyPd() {
        return "" + skuPdId + supplyId;
    }

    public String groupSalePd() {
        return "" + saleId + pdId;
    }
}
