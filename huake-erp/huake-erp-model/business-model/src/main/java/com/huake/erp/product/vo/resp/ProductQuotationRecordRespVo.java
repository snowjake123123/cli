package com.huake.erp.product.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 产品档案报价记录分页反参实体类
 *
 * @author jiangzc
 * @since 2023-03-23
 */
@Getter
@Setter
@ToString
@ApiModel(value = "产品档案报价记录分页反参实体类")
public class ProductQuotationRecordRespVo {

    @ApiModelProperty(value = "报价单编号")
    private String sheetCode;

    @ApiModelProperty(value = "报价日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sheetTime;

    @ApiModelProperty(value = "单据状态", notes = "1未完成 2执行中 3已完成 4已作废")
    private Integer sheetStatus;

    @ApiModelProperty(value = "报价类型", notes = " 0 出口报价， 1 内销报价")
    private String quotationType;

    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    @ApiModelProperty(value = "国家")
    private String countryName;

    @ApiModelProperty(value = "报价部门")
    private String quotationDeptName;

    @ApiModelProperty(value = "报价人")
    private String createName;

    @ApiModelProperty(value = "报价数量")
    private BigDecimal pdNum;

    @ApiModelProperty(value = "计量单位")
    private String meterUnitName;

    @ApiModelProperty(value = "单价")
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderPrice;

    @ApiModelProperty(value = "币别")
    private String currencyName;

    @ApiModelProperty(value = "有效期至")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date quotationValidity;

    @ApiModelProperty(value = "备注")
    private String remark;

}
