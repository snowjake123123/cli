package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 采购订单产品打印数据调整
 *
 * @author heyangyang
 * @since 2024-06-17
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
public class BizPurchaseOrderProductPrintRespVo extends BizPurchaseOrderProduct {

    @Serial
    private static final long serialVersionUID = -1582927694753315230L;

    /**
     * 产品金额大写
     */
    private String orderPriceInWords;

    @ApiModelProperty("采购数量字符")
    private String purchaseNumStr;
}
