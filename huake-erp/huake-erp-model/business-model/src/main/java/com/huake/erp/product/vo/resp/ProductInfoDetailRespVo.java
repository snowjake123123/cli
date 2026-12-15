package com.huake.erp.product.vo.resp;

import com.google.common.collect.Lists;
import com.huake.erp.product.entity.PdInfoDetail;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Size;
import java.util.List;

/**
 * 返回产品详情数据信息
 *
 * @author heyangyang
 * @since 2023-02-16
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "ProductInfoDetailRespVo", description = "返回产品详情数据信息")
public class ProductInfoDetailRespVo extends PdInfoDetail {

    private static final long serialVersionUID = -9066104512784870381L;

    /**
     * 主营行业id集合
     */
    @Size(max = 5, message = "{Size.ProductInfoDetailRespVo.industryList}")
    @ApiModelProperty(value = "主营行业集合")
    private List<ProductIndustryDownListVo> industryList = Lists.newArrayList();

    /**
     * 增值税
     */
    @ApiModelProperty(value = "增值税")
    private String valueAddedTaxName;

    /**
     * 退税率
     */
    @ApiModelProperty(value = "退税率")
    private String taxRefundRateName;

    /**
     * 原产国家
     */
    @ApiModelProperty(value = "原产国家")
    private String countryName;

    /**
     * 计量单位
     */
    @ApiModelProperty(value = "计量单位")
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    @ApiModelProperty(value = "计量单位符号")
    private String meterUnitSymbol;

    @ApiModelProperty(value = "海关计量单位")
    private String customsUnitName;

    /**
     * 新增主营行业
     *
     * @param industry 主营行业
     */
    public void addIndustrys(ProductIndustryDownListVo industry) {
        industryList.add(industry);
    }

}
