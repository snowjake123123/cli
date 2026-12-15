package com.huake.erp.product.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 产品详情其他信息返回
 *
 * @author heyangyang
 * @since 2023-09-07
 */
@Setter
@Getter
@ToString
@ApiModel(value = "ProductInfoOtherRespVo", description = "产品其他信息返回")
@NoArgsConstructor
public class ProductInfoOtherRespVo implements Serializable {

    /**
     * 包装信息
     */
    @ApiModelProperty(value = "包装信息")
    private List<ProductPackageVo> packs;

    /**
     * 库存信息 (产品页面其他信息)
     */
    @ApiModelProperty(value = "库存信息 (产品页面其他信息)")
    private PdInfoInventoryRespVo inventory;
}
