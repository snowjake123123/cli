package com.huake.erp.product.vo.resp;

import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.ProductCategory;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 添加供货商时选择产品页面返回数据调整
 *
 * @author heyangyang
 * @since 2023-02-14
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "ProductExternalRespVo", description = "添加供货商时选择产品页面返回数据调整")
public class ProductExternalRespVo extends PdInfoSpu implements Serializable {

    /**
     * 主供货商信息
     */
    @ApiModelProperty(value = "主供货商信息")
    private PdSkuPageVo supplier;

    /**
     * 创建人
     */
    @ApiModelProperty(value = "创建人")
    private String createUser;

    /**
     * 产品分类
     */
    @ApiModelProperty(value = "产品分类")
    private List<ProductCategory> categorys;

}
