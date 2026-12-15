package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 售后服务单(BizAfterSalesOrder)表实体类
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Data
@TableName(value = "biz_after_sales_order")
@ApiModel(value = "BizAfterSalesOrder", description = "售后服务单")
public class BizAfterSalesOrder extends BaseModel implements Serializable {

    @Serial
    private static final long serialVersionUID = -14479646988159122L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "单据编号")
    private String billCode;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty(value = "单据状态: 1-未完成 3-已完成")
    private Integer billStatus;

    @TableField(value = "instance_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("审核流程id")
    private Long instanceId;

    @ApiModelProperty(value = "审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空")
    private Integer flowState;

    @ApiModelProperty(value = "源单ID")
    @NotNull(message = "{NotNull.BizAfterSales.saleId}")
    private Long sourceBillId;

    @ApiModelProperty(value = "源单编号")
    private String sourceBillCode;

    @ApiModelProperty(value = "源单类型 12-内销订单 13-出口订单")
    @NotNull(message = "{NotNull.BizAfterSales.saleType}")
    private Integer sourceBillType;

    @ApiModelProperty(value = "销售类型")
    private Integer saleType;

    @ApiModelProperty(value = "源单类型名称")
    private String sourceBillTypeName;

    @ApiModelProperty(value = "源制单人ID")
    private Long sourceCreateBy;

    @ApiModelProperty(value = "源制单人名称")
    private String sourceCreateName;

    @ApiModelProperty(value = "源单单据时间")
    private Date sourceBillDate;

    @ApiModelProperty(value = "源单币别Id")
    private Long currencyId;

    @ApiModelProperty(value = "源单币别")
    private String currencyName;

    @ApiModelProperty(value = "源单金额")
    @TableField(exist = false)
    private BigDecimal sourceOrderAmount;

    @ApiModelProperty(value = "源单出运日期")
    @TableField(exist = false)
    private Date sourceShipmentDate;

    @ApiModelProperty(value = "源单交货日期")
    @TableField(exist = false)
    private Date sourceDeliveryDate;

    @ApiModelProperty(value = "源单国家")
    @TableField(exist = false)
    private String sourceCustomerCountryName;

    @ApiModelProperty(value = "源单收款金额")
    @TableField(exist = false)
    private BigDecimal sourceReceivedAmount;

    @ApiModelProperty(value = "客户ID")
    private Long customerId;

    @ApiModelProperty(value = "原始客户ID")
    private Long originalCustomerId;

    @ApiModelProperty(value = "客户名称")
    private String customerName;

    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    @ApiModelProperty(value = "联系人ID")
    private Long contactId;

    @ApiModelProperty(value = "联系人名称")
    private String contactName;

    @ApiModelProperty(value = "工程师ID集合，多个以','分割")
    @NotBlank(message = "{NotBlank.BizAfterSales.engineerIds}")
    private String engineerIds;

    @ApiModelProperty(value = "工程师名称集合，多个以','分割")
    private String engineerNames;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "待收款总金额")
    private BigDecimal totalWaitReceiveAmount;

    @ApiModelProperty(value = "制单人名称")
    private String createName;

    @ApiModelProperty(value = "更新人名称")
    private String updateName;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "发货状态: 0 空 1 未生成 2 未发货 3 部分发货 4 已发货")
    private Integer shippingStatus;

    @ApiModelProperty(value = "退货状态: 0 空 1 未生成 2 未入库 3 部分入库 4 已入库")
    private Integer returnStatus;

    @ApiModelProperty(value = "退款状态: 0 空 1 未生成 2 未付款 4 已付款 ")
    private Integer refundStatus;

    @ApiModelProperty(value = "收款状态: 0 未收款 1 部分收款 2 已收款")
    private Integer receiptStatus;

    @ApiModelProperty(value = "收款金额")
    private BigDecimal receiptAmount;
}
