package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 客户-销售记录列表 按产品响应
 *
 * @author jiangzc
 * @since 2023-04-13
 */

@Setter
@Getter
@ToString
@ApiModel(description = "客户-销售记录列表 按产品响应")
public class SaleClassifyWithProductPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1273245158298448511L;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("产品编号")
    private String pdCode;

    @ApiModelProperty("缩略图")
    private String pdMainPath;

    @ApiModelProperty("中文名称")
    private String pdCnName;

    @ApiModelProperty("中文型号")
    private String pdCnModel;

    @ApiModelProperty("中文规格")
    private String specsCnName;

    @ApiModelProperty("总销量")
    private BigDecimal totalSales;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("购买次数")
    private Integer purchasesNum;

    @ApiModelProperty("总金额")
    private BigDecimal totalAmount;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("最近一次购买时间")
    private Date lastPurchaseDate;

}
