package com.huake.erp.product.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 返回指导价信息
 *
 * @author heyangyang
 * @since 2024-03-22
 */
@Getter
@Setter
public class PdGuidePriceRespVo implements Serializable {

    /**
     * 销售单价(CNY)
     */
    private BigDecimal saleUnitPrice;


    /**
     * 采购单价(CNY)
     */
    private BigDecimal purchaseUnitPrice;

}
