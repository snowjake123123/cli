package com.huake.erp.product.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author huixiao.song
 * @date 2024-10-14
 * @desc
 */
@Data
@ApiModel("产品销量分析报表列表数据对象")
public class ProductSalesAnalysisRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4671952575159293408L;

    @ApiModelProperty("产品ID")
    private Long pdId;

    @ApiModelProperty("产品编码")
    private String pdCode;

    @ApiModelProperty("产品中文名称")
    private String pdCnName;

    @ApiModelProperty("品牌中文名称")
    private String brandNameCn;

    @ApiModelProperty("产品中文型号")
    private String pdCnModel;

    @ApiModelProperty("中文规格名称")
    private String specsCnName;

    @ApiModelProperty("销售次数")
    private Integer saleNumber;

    @ApiModelProperty("销售数量")
    private BigDecimal saleQuantity;

    @ApiModelProperty("销售金额")
    private BigDecimal saleAmount;

    @ApiModelProperty("销售客户数")
    private Integer saleCustomerNumber;

    @ApiModelProperty("平均销售单价")
    private BigDecimal averageSalePrice;

    @ApiModelProperty("平均销售数量")
    private BigDecimal averageSaleQuantity;

    @ApiModelProperty("报价次数")
    private Integer quoteNumber;

    @ApiModelProperty("报价数量")
    private BigDecimal quoteQuantity;

    @ApiModelProperty("报价金额")
    private BigDecimal quoteAmount;

    @ApiModelProperty("报价客户数")
    private Integer quoteCustomerNumber;

    @ApiModelProperty("报价转换率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal quoteConversionRate;

    @ApiModelProperty("出库总成本")
    private BigDecimal totalCost;

    @ApiModelProperty("利润率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal profitRate;

}
