package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 扫码添加商品到购物车请求VO
 *
 * @author erp
 * @since 2024-03-09
 */
@Getter
@Setter
@ApiModel(value = "PdShoppingCartAddReqVo", description = "扫码添加商品到购物车请求")
public class PdShoppingCartAddReqVo {

    /**
     * 扫码内容（条码/二维码内容）
     * 格式：租户ID-组织ID-SPU ID 或 SKU编码
     */
    @ApiModelProperty(value = "扫码内容（条码/二维码内容）", required = true, example = "1-1-1001")
    @NotNull(message = "扫码内容不能为空")
    private String scanCode;

}
