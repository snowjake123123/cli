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
 * 产品档案销售记录分页反参实体类
 *
 * @author jiangzc
 * @since 2023-03-23
 */
@Getter
@Setter
@ToString
@ApiModel(value = "产品档案销售记录分页反参实体类")
public class ProductSalesRecordRespVo {

    @ApiModelProperty(value = "销售订单号")
    private String orderCode;

    @ApiModelProperty(value = "订单日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty(value = "单据状态", notes = "状态 请查看枚举 BizOrderStatusEnum")
    private Integer orderStatus;

    @ApiModelProperty(value = "单据类型")
    private Integer orderType;

    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    @ApiModelProperty(value = "国家")
    private String customerCity;

    @ApiModelProperty(value = "单价")
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "订单数量")
    private BigDecimal count;

    @ApiModelProperty(value = "计量单位")
    private String meterUnitName;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "币别")
    private String currencyType;

    @ApiModelProperty(value = "销售部门")
    private String saleDepartment;

    @ApiModelProperty(value = "制单人")
    private String preparedName;

    @ApiModelProperty(value = "备注")
    private String remark;
}
