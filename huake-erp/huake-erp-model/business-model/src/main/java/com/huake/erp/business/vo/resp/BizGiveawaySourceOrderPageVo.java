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
 * 赠品单查询源销售订单响应实体类
 *
 * @author jiangzc
 * @since 2023-09-20
 */

@Getter
@Setter
@ToString
@ApiModel("赠品单查询源销售订单响应实体类")
public class BizGiveawaySourceOrderPageVo {

    @ApiModelProperty(value = "主键id")
    private Long orderId;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    @ApiModelProperty(value = "单据编号")
    private String orderCode;

    @ApiModelProperty(value = "单据类型")
    private String orderTypeName;

    @ApiModelProperty(value = "单据状态", notes = "1未完成 2执行中 3已完成 4 已作废")
    private Integer orderStatus;

    @ApiModelProperty(value = "客户Id")
    private String customerId;

    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    @ApiModelProperty(value = "客户名称")
    private String customerName;

    @ApiModelProperty(value = "国家")
    private String countryName;

    @ApiModelProperty(value = "销售部门")
    private String saleDepartment;

    @ApiModelProperty(value = "制单人名称")
    private String preparedName;

    @ApiModelProperty(value = "币别")
    private String currencyType;

    @ApiModelProperty(value = "订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty(value = "主单收款状态")
    private Integer receiptStatus;

    @ApiModelProperty(value = "入库状态")
    private Integer warehousingStatus;

    @ApiModelProperty(value = "出运状态")
    private Integer shipmentStatus;

}
