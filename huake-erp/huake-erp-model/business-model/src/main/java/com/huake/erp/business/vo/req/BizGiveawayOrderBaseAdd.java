package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * 赠品订单基础信息新增实体类
 *
 * @author jiangzc
 * @since 2023-09-18
 */

@Getter
@Setter
@ToString
@ApiModel("赠品订单基础信息新增实体类")
public class BizGiveawayOrderBaseAdd {

    @ApiModelProperty(value = "主键id")
    @NotNull(groups = UpdateGroup.class, message = "{NotNull.BizGiveawayOrderBaseAdd.orderId}")
    private Long orderId;

    @ApiModelProperty(value = "单据编号")
    @NotBlank(message = "{NotBlank.BizGiveawayOrderBaseAdd.orderCode}")
    private String orderCode;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @NotNull(message = "{NotNull.BizGiveawayOrderBaseAdd.orderDate}")
    private Date orderDate;

    @ApiModelProperty(value = "单据状态", notes = "0已完成 1未完成 2执行中 3已作废")
    private Integer orderStatus;

    @ApiModelProperty(value = "审核流程id")
    private Long instanceId;

    @ApiModelProperty("审核状态")
    private Integer flowStatus;

    @ApiModelProperty(value = "客户id")
    @NotNull(message = "{NotNull.BizGiveawayOrderBaseAdd.customerId}")
    private Long customerId;

    @ApiModelProperty(value = "客户编码")
    @NotBlank(message = "{NotBlank.BizGiveawayOrderBaseAdd.customerCode}")
    private String customerCode;

    @ApiModelProperty(value = "客户名称")
    @NotBlank(message = "{NotBlank.BizGiveawayOrderBaseAdd.customerName}")
    private String customerName;

    @ApiModelProperty(value = "联系人Id")
    @NotNull(message = "{NotNull.BizGiveawayOrderBaseAdd.customerUserId}")
    private Long customerUserId;

    @ApiModelProperty(value = "联系人")
    @NotBlank(message = "{NotBlank.BizGiveawayOrderBaseAdd.customerUser}")
    private String customerUser;

    @ApiModelProperty(value = "联系电话")
    @NotBlank(message = "{NotBlank.BizGiveawayOrderBaseAdd.customerNumber}")
    private String customerNumber;

    @ApiModelProperty("主单id")
    @NotNull(message = "{NotNull.BizGiveawayOrderBaseAdd.saleOrderId}")
    private Long saleOrderId;

    @ApiModelProperty("主单编号")
    @NotBlank(message = "{NotBlank.BizGiveawayOrderBaseAdd.saleOrderCode}")
    private String saleOrderCode;

    @ApiModelProperty("主单类型")
    @NotNull(message = "{NotNull.BizGiveawayOrderBaseAdd.saleOrderType}")
    private Integer saleOrderType;

    @ApiModelProperty("打印模板id")
    private Long printTemplate;

    @ApiModelProperty("打印模板")
    private String printTemplateName;

    @ApiModelProperty(value = "币别id")
    @NotNull(message = "{NotNull.BizGiveawayOrderBaseAdd.currencyTypeId}")
    private Long currencyTypeId;

    @ApiModelProperty(value = "币别")
    @NotBlank(message = "{NotBlank.BizGiveawayOrderBaseAdd.currencyType}")
    private String currencyType;

    @ApiModelProperty("主单收款状态: 0 未收款 1 部分收款 2 已收款")
    private Integer saleOrderReceiptStatus;

    @ApiModelProperty(value = "订单备注")
    private String remark;

    @ApiModelProperty(name = "是否含税", notes = "0否 1 是")
    private Boolean isTax;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date shipmentDate;
}
