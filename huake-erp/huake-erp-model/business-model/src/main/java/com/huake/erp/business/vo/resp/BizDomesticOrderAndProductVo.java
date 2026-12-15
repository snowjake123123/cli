package com.huake.erp.business.vo.resp;

import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 内销订单+产品vo
 *
 * @author xiaokang
 * @since 2025-05-14
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("内销订单+产品vo")
public class BizDomesticOrderAndProductVo extends BizDomesticOrderBase {

    @Serial
    private static final long serialVersionUID = -5241398160067161461L;

    /**
     * 内销订单产品信息
     */
    private List<BizDomesticOrderProduct> products;
}
