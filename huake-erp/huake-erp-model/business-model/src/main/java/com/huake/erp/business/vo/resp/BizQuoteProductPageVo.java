package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 客户销售报价记录按产品查看vo
 *
 * @author kimi
 * @since 2023-04-13
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "BizQuoteProductPageVo", description = "客户销售报价记录按产品查看vo")
public class BizQuoteProductPageVo {
    /**
     * 产品档案id
     */
    @ApiModelProperty("产品档案id")
    private Long pdId;
    /**
     * 产品名称
     */
    @ApiModelProperty("产品名称")
    private String pdCnName;
    /**
     * 产品编码
     */
    @ApiModelProperty("产品编码")
    private String pdCode;
    /**
     * 产品缩略图
     */
    @ApiModelProperty("产品缩略图")
    private String productImg;
    /**
     * 产品中文型号
     */
    @ApiModelProperty("产品中文型号")
    private String pdCnModel;
    /**
     * 产品中文规格
     */
    @ApiModelProperty("产品中文规格")
    private String specsCnName;
    /**
     * 计量单位
     */
    @ApiModelProperty("计量单位")
    private String meterUnitName;
    /**
     * 产品单价
     */
    @ApiModelProperty("产品单价")
    private BigDecimal unitPrice;
    /**
     * 报价数量
     */
    @ApiModelProperty("报价数量")
    private BigDecimal count;
    /**
     * 报价次数
     */
    @ApiModelProperty("报价次数")
    private Integer times;
    /**
     * 报价时间
     */
    @ApiModelProperty("最近报价时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date quoteDate;

}
