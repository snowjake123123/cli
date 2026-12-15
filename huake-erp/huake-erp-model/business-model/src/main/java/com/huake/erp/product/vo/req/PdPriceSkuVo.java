package com.huake.erp.product.vo.req;


import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 产品指导价信息表(PdPriceSpu)更新类
 *
 * @author kimi
 * @since 2023-02-06
 */
@Setter
@Getter
@ToString(callSuper = true)
@ApiModel(value = "PdPriceSkuVo", description = "PdPriceSkuVo-更新类")
public class PdPriceSkuVo {
    /**
     * 价格id
     */
    @ApiModelProperty("价格id，新增不填，修改必填")
    private Long skuPriceId;
    /**
     * 产品id
     */
    @ApiModelProperty("产品id")
    private Long skuPdId;
    /**
     * 产品价格类型 0:样品 1:小批量 2：大批量
     */
    @ApiModelProperty("产品价格类型 :样品价格 ,小批量价,大批量价，字典取值pd_price_spu_type")
    @NotNull(message = "{NotNull.PdPriceSkuVo.priceType}")
    private String priceType;
    /**
     * 计量单位
     */
    @ApiModelProperty("计量单位")
    private String meterUnitName;
    /**
     * 最大数量
     */
    @ApiModelProperty("最大数量")
    private String maxCount;
    /**
     * 最小数量
     */
    @ApiModelProperty("最小数量")
    private String minCount;
    /**
     * 采购单价(CNY)
     */
    @ApiModelProperty("采购单价(CNY)")
    private BigDecimal purchaseUnitPrice;
    /**
     * 销售单价(CNY)
     */
    @ApiModelProperty("销售单价(CNY)")
    private BigDecimal saleUnitPrice;
    /**
     * 毛利率
     */
    @ApiModelProperty("毛利率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal grossMargin;
    /**
     * 报价有效期
     */
    @ApiModelProperty(value = "报价有效期")
    private Date quotationValidity;
    /**
     * 交货周期(天)
     */
    @ApiModelProperty(value = "交货周期(天)")
    private Integer deliveryCycle;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    @Size(message = "{Size.PdPriceSkuVo.remarks}", max = 255)
    private String remarks;
}

