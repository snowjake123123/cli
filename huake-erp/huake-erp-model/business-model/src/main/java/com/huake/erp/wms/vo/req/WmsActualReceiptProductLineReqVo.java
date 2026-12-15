package com.huake.erp.wms.vo.req;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * WMS 实际入库查询产品行。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Getter
@Setter
public class WmsActualReceiptProductLineReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 产品行 ID。 */
    private Long productId;

    /** 产品 ID。 */
    private Long pdId;

    /** SKU 产品 ID。 */
    private Long skuPdId;

    /** 查询行 ID；超量拆分行使用确认冻结报文中的合成行 ID，null 时按产品行 ID 查询。 */
    private Long queryLineId;

    /**
     * 创建产品行查询参数。
     */
    public static WmsActualReceiptProductLineReqVo of(Long productId, Long pdId, Long skuPdId) {
        WmsActualReceiptProductLineReqVo line = new WmsActualReceiptProductLineReqVo();
        line.setProductId(productId);
        line.setPdId(pdId);
        line.setSkuPdId(skuPdId);
        return line;
    }

    /**
     * 创建指定查询行 ID 的产品行查询参数；查询结果仍按 productId 归并。
     */
    public static WmsActualReceiptProductLineReqVo of(Long productId, Long pdId, Long skuPdId, Long queryLineId) {
        WmsActualReceiptProductLineReqVo line = of(productId, pdId, skuPdId);
        line.setQueryLineId(queryLineId);
        return line;
    }
}
