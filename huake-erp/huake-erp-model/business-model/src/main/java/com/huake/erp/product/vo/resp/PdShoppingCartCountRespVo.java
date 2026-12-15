package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 购物车数量响应VO
 *
 * @author erp
 * @since 2024-03-09
 */
@Getter
@Setter
@ApiModel(value = "PdShoppingCartCountRespVo", description = "购物车数量响应")
public class PdShoppingCartCountRespVo {

    /**
     * 购物车商品数量
     */
    @ApiModelProperty(value = "购物车商品数量", example = "10")
    private Integer count;

    /**
     * 是否达到上限：0-未达上限，1-已达上限
     */
    @ApiModelProperty(value = "是否达到上限：0-未达上限，1-已达上限", example = "0")
    private Integer isMaxLimit;

    /**
     * 最大限制数量
     */
    @ApiModelProperty(value = "最大限制数量", example = "500")
    private Integer maxLimit;

    public PdShoppingCartCountRespVo() {
        this.maxLimit = 500;
    }

    public PdShoppingCartCountRespVo(Integer count) {
        this();
        this.count = count;
        this.isMaxLimit = count >= maxLimit ? 1 : 0;
    }

}
