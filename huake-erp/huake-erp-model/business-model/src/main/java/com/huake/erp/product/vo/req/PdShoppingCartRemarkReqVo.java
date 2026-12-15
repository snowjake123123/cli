package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 购物车商品备注编辑请求VO
 *
 * @author erp
 * @since 2024-03-09
 */
@Getter
@Setter
@ApiModel(value = "PdShoppingCartRemarkReqVo", description = "购物车商品备注编辑请求")
public class PdShoppingCartRemarkReqVo {

    /**
     * 购物车ID
     */
    @ApiModelProperty(value = "购物车ID", required = true, example = "1001")
    @NotNull(message = "购物车ID不能为空")
    private Long cartId;

    /**
     * 备注信息（最多300字）
     */
    @ApiModelProperty(value = "备注信息（最多300字）", example = "需要加急处理")
    @Size(max = 300, message = "备注长度不能超过300字")
    private String remark;

}
