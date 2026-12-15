package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 采购订单及产品信息
 *
 * @author lwk
 * @date 2025/04/28
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("采购订单及产品信息")
public class BizPurchaseOrderAndProductVo extends BizPurchaseOrderBase {

    @Serial
    private static final long serialVersionUID = -5241398160067161461L;

    /**
     * 采购订单产品信息
     */
    private List<BizPurchaseOrderProduct> products;
}
