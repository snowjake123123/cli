package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 购物车商品数量编辑请求 VO
 *
 * @author erp
 * @since 2024-03-09
 */
@Getter
@Setter
@ApiModel(value = "PdShoppingCartQuantityReqVo", description = "购物车商品数量编辑请求")
public class PdShoppingCartQuantityReqVo {

    /**
     * 购物车 ID
     */
    @ApiModelProperty(value = "购物车 ID", required = true, example = "1001")
    @NotNull(message = "购物车 ID 不能为空")
    private Long cartId;

    /**
     * 购买数量
     */
    @ApiModelProperty(value = "购买数量", example = "10")
    private BigDecimal quantity;

}
