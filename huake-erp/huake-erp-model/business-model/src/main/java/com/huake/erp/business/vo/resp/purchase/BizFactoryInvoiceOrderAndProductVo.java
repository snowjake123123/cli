package com.huake.erp.business.vo.resp.purchase;

import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.entity.BizFactoryInvoiceProduct;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 工厂发货单+产品vo
 *
 * @author xiaokang
 * @since 2025-05-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("工厂发货单+产品vo")
public class BizFactoryInvoiceOrderAndProductVo extends BizFactoryInvoiceOrder {

    @Serial
    private static final long serialVersionUID = -5241398160067161461L;

    /**
     * 工厂发货单产品信息
     */
    private List<BizFactoryInvoiceProduct> products;
}
