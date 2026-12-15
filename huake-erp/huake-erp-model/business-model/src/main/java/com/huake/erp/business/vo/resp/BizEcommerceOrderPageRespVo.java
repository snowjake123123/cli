package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 电商订单分页返回对象
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@ApiModel(value = "BizEcommerceOrderPageRespVo", description = "电商订单分页返回对象")
public class BizEcommerceOrderPageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键id")
    private Long orderId;

    @ApiModelProperty("单据编号")
    private String orderCode;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("单据日期")
    private Date orderDate;

    @ApiModelProperty("单据类型 135-跨境订单 136-在线订单")
    private Integer orderType;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("原始客户id")
    private Long originalCustomerId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("客户简称")
    private String customerShortName;

    @ApiModelProperty("客户国家")
    private String customerCountryName;

    @ApiModelProperty("客户城市")
    private String customerCity;

    @ApiModelProperty("联系人")
    private String customerUser;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("指定交货日期")
    private Date deliveryDate;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("订单备注")
    private String remark;

    @ApiModelProperty("订单金额")
    private BigDecimal totalOrderAmount;

    @ApiModelProperty("本位币订单金额")
    private BigDecimal baseCurrencyTotalOrderAmount;

    @ApiModelProperty("审核状态")
    private Integer flowStatus;

    @ApiModelProperty("单据状态")
    private Integer orderStatus;

    @ApiModelProperty("出库状态 0-未出库 1-部分出库 2-已出库")
    private Integer outboundStatus;

    @ApiModelProperty("收款状态")
    private Integer receiptStatus;

    @ApiModelProperty("电商出库单id")
    private Long outboundBillId;

    @ApiModelProperty("电商出库单编号")
    private String outboundBillCode;

    @ApiModelProperty("销售部门id")
    private Long saleDepartmentId;

    @ApiModelProperty("销售部门名称")
    private String saleDepartment;

    @ApiModelProperty("制单人")
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    private String preparedName;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("协作人")
    private Long cooperationBy;

    @ApiModelProperty("协作人名称")
    private String cooperationName;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("创建时间")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("提交时间")
    private Date submitDate;

    @ApiModelProperty("订单所有产品总数")
    private BigDecimal orderProductCount;

    @ApiModelProperty("待审核人")
    private String todoUser;
}
