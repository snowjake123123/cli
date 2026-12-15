package com.huake.erp.product.vo.resp;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.ProductCategory;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 产品列表返回数据
 *
 * @author heyangyang
 * @since 2023-02-08
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "ProductPageRespVo", description = "产品列表返回数据")
public class ProductPageRespVo extends PdInfoSpu {

    @Serial
    private static final long serialVersionUID = -7075486043801118272L;


    @ApiModelProperty("图集ID")
    private Long albumId;

    @ApiModelProperty("图集编码")
    private String albumCode;

    @ApiModelProperty("主图片ID")
    private String imgMainCode;

    @ApiModelProperty("主图片路径")
    private String imgMainPath;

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

    @ApiModelProperty(value = "产品sku")
    private List<PdSkuRespVo> skus;
    /**
     * 计量单位名称
     */
    @ApiModelProperty("计量单位名称")
    private String meterUnitName;

    @ApiModelProperty("行业应用")
    private String industryNames;


    public String getCategoryName() {
        return CollUtil.isNotEmpty(getCategorys()) ? getCategorys().stream().filter(Objects::nonNull).map(ProductCategory::getCategoryCnName)
                .collect(Collectors.joining(StrPool.COMMA)) : CharSequenceUtil.EMPTY;
    }
}
