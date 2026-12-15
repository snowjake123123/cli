package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizPurchaseOrderBase;
import lombok.Getter;
import lombok.Setter;

/**
 * 打印信息
 *
 * @author heyangyang
 * @since 2024-06-17
 */
@Getter
@Setter
public class BizPurchaseOrderBasePrintRespVo extends BizPurchaseOrderBase {

    /**
     * 产品总金额大写
     */
    private String totalProductAmountInWords;
    /**
     * 订单金额大写
     */
    private String totalOrderAmountInWords;

    /**
     * 币别符号
     */
    private String currencySymbol;

}
