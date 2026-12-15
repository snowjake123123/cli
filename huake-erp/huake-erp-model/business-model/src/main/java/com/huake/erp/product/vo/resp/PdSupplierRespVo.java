package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 产品重复返回数据
 *
 * @author heyangyang
 * @since 2023-11-10
 */
@Getter
@Setter
@ApiModel(value = "PdSupplierRespVo", description = "产品数据调整")
public class PdSupplierRespVo implements Serializable {

    /**
     * 产品id
     */
    @ApiModelProperty(value = "产品id")
    private Long pdId;

    /**
     * 产品编码
     */
    @ApiModelProperty(value = "产品编码")
    private String pdCode;

}
