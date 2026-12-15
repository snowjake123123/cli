package com.huake.erp.wms.vo.resp.inv;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * 直发数量获取
 *
 * @author heyangyang
 * @since 2025-01-23
 */
@Getter
@Setter
@ToString
public class WmsInvoiceProductFactoryDirectVo {

    /**
     * 发货单id
     */
    private Long invoiceId;

    /**
     * skuId 信息
     */
    private Long skuPdId;

    /**
     * 工厂直发数量
     */
    private BigDecimal directDeliveryNum;

    /**
     * 获取唯一标识
     *
     * @return 唯一标识
     */
    public String invoiceIdSkuPdId() {
        return invoiceId + "_" + skuPdId;
    }

}
