package com.huake.erp.product.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 新增/修改产品明细信息
 *
 * @author heyangyang
 * @since 2023-02-06
 */
@Setter
@Getter
@ToString
@ApiModel(value = "ProductDetailUpsertVo", description = "新增/修改产品明细信息")
public class ProductDetailUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4708516981777440741L;

    @ApiModelProperty(value = "海关编码ID")
    private Long hsId;

    /**
     * 海关中文名称
     */
    @ApiModelProperty(value = "海关中文名称")
    @Size(max = 255, message = "{Size.ProductDetailUpsertVo.customsCnName}")
    private String customsCnName;

    /**
     * 海关英文名称
     */
    @ApiModelProperty(value = "海关英文名称")
    @Size(max = 255, message = "{Size.ProductDetailUpsertVo.customsEnName}")
    private String customsEnName;

    /**
     * 海关编码
     */
    @ApiModelProperty(value = "海关编码")
    @Size(max = 255, message = "{Size.ProductDetailUpsertVo.customsCode}")
    private String customsCode;

    /**
     * 增值税率 -调用辅助资料
     */
    @ApiModelProperty(value = "增值税率 -调用辅助资料 数值类型")
    private BigDecimal valueAddedTax;

    /**
     * 退税率 -调用辅助资料
     */
    @ApiModelProperty(value = "退税率 -调用辅助资料 数值类型")
    private BigDecimal taxRefundRate;

    /**
     * 原产国家
     */
    @ApiModelProperty(value = "原产国家")
    private Long countryId;

    /**
     * 原产地 手动输入
     */
    @ApiModelProperty(value = "原产地 手动输入")
    @Size(max = 255, message = "{Size.ProductDetailUpsertVo.placeOrigin}")
    private String placeOrigin;

    /**
     * 计量单位
     */
    @ApiModelProperty(value = "计量单位")
    @NotNull(message = "{NotNull.ProductDetailUpsertVo.meterUnitName}")
    private String meterUnitName;

    @ApiModelProperty(value = "计量单位ID")
    private Long meterUnitId;

    @ApiModelProperty(value = "计量单位英文名称")
    private String meterUnitEnName;

    @ApiModelProperty(value = "计量单位符号")
    private String meterUnitSymbol;

    /**
     * 海关计量单位
     */
    @ApiModelProperty(value = "海关计量单位")
    private String customsUnitName;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    @Size(max = 512, message = "{Size.ProductDetailUpsertVo.remark}")
    private String remark;

    /**
     * 主营行业id集合
     */
    @Size(max = 5, message = "{Size.ProductDetailUpsertVo.industryIds}")
    @ApiModelProperty(value = "主营行业集合")
    private List<Long> industryIds;

    @ApiModelProperty(value = "产品主图id")
    private Long fileId;
}
