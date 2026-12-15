package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 电商订单基础信息入参
 *
 * @author 杨海生
 * @since 2026-04-20
 */
@Getter
@Setter
@ToString
@ApiModel("电商订单基础信息入参")
public class BizEcommerceOrderBaseAdd implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键id")
    private Long orderId;

    @ApiModelProperty("单据编号")
    private String orderCode;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("单据日期")
    private Date orderDate;

    @NotNull(message = "{NotNull.BizEcommerceOrderBaseAdd.orderType}")
    @ApiModelProperty("单据类型 135-跨境订单 136-在线订单")
    private Integer orderType;

    @ApiModelProperty("客户建档状态")
    private Integer customerProfileStatus;

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("联系人id")
    private Long customerUserId;

    @ApiModelProperty("联系人")
    private String customerUser;

    @ApiModelProperty("联系电话")
    private String customerNumber;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("订单有效期")
    private Date validityPeriod;

    @ApiModelProperty(value = "交货日期类型", notes = "0:指定日期 1:预付款到账后 2:全款到账后")
    private Integer deliveryDateType;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("指定交货日期")
    private Date deliveryDate;

    @ApiModelProperty("账款到账后自然日")
    private Integer day;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("销售公司id")
    private Long saleCompanyId;

    @ApiModelProperty("销售公司名称")
    private String saleCompany;

    @ApiModelProperty("销售部门id")
    private Long saleDepartmentId;

    @ApiModelProperty("销售部门名称")
    private String saleDepartment;

    @ApiModelProperty("运输方式id")
    private Long shippingTypeId;

    @ApiModelProperty("运输方式名称")
    private String shippingTypeName;

    @ApiModelProperty("制单人")
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    private String preparedName;

    @ApiModelProperty("协作人")
    private Long cooperationBy;

    @ApiModelProperty("协作人名称")
    private String cooperationName;

    @ApiModelProperty("订单备注")
    private String remark;
}
