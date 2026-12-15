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
 * 产品档案采购记录分页反参实体类
 *
 * @author jiangzc
 * @since 2023-03-23
 */
@Getter
@Setter
@ToString
@ApiModel(value = "产品档案采购记录分页反参实体类")
public class ProductPurchaseRecordRespVo {

    @ApiModelProperty(value = "采购订单号")
    private String orderCode;

    @ApiModelProperty(value = "订单日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty(value = "单据状态", notes = "1未完成 2执行中 3已完成 4已作废")
    private Integer orderStatus;

    @ApiModelProperty(value = "采购类型")
    private String purchaseType;

    @ApiModelProperty(value = "供货商编码")
    private String supplierCode;

    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    @ApiModelProperty(value = "订单数量")
    private BigDecimal purchaseNum;

    @ApiModelProperty(value = "计量单位")
    private String meterUnitName;

    @ApiModelProperty(value = "产品sku编码")
    private String skuPdCode;

    @ApiModelProperty(value = "单价")
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal orderPrice;

    @ApiModelProperty(value = "币别")
    private String currencyName;

    @ApiModelProperty(value = "制单人")
    private String createName;

    @ApiModelProperty(value = "备注")
    private String remark;
}
