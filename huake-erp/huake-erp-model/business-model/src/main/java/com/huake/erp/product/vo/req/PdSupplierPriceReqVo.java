package com.huake.erp.product.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.product.entity.PdPriceSku;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 产品供货商指导价-入参
 *
 * @author xiaokang
 * @since 2025-02-20
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PdSupplierPriceReqVo", description = "产品供货商指导价-入参")
public class PdSupplierPriceReqVo extends PageVO {
    @Serial
    private static final long serialVersionUID = 4262653594211311062L;

    @ApiModelProperty("产品skuPdId")
    private Long skuPdId;

    @ApiModelProperty("指导价")
    private List<PdPriceSku> priceList;

}

