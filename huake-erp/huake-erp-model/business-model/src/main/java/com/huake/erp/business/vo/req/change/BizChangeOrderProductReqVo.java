package com.huake.erp.business.vo.req.change;

import com.huake.erp.business.enums.BizPdStockUpEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 产品信息
 *
 * @author heyangyang
 * @since 2026-03-12
 */

@Getter
@Setter
public class BizChangeOrderProductReqVo implements Serializable {

    @ApiModelProperty(value = "产品Id")
    private Long pdId;

    @ApiModelProperty(value = "产品skuPdId")
    private Long skuPdId;

    @ApiModelProperty(value = "备货方式;0-库存 1-采购 2-生产 5-委外")
    private Integer stockUp;

    @ApiModelProperty(value = "改变的标品数量")
    private BigDecimal normalQuantity;

    @ApiModelProperty(value = "改变的赠品数量")
    private BigDecimal giveawayQuantity;

    @ApiModelProperty("改变的产品价格")
    private BigDecimal pdPrice;

    /**
     * 确定行的唯一标识
     *
     * @return
     */
    public String getSkuStockUpKey() {
        // 键口径必须与 WmsInvoiceProductSku#getSkuStockUpKey 一致：备货方式精确区分，
        // 采购/生产/委外合并成同一个键会丢失桶身份，出运计划单侧按该键配对变更明细
        return this.getSkuPdId() + "_" + (stockUp == null ? BizPdStockUpEnum.REPERTORY.getStockUp() : stockUp);
    }

}
