package com.huake.erp.business.entity.supply;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("biz_supply_plan_base")
@ApiModel("供货计划单基本信息表")
public class BizSupplyPlanBase extends BaseModel {
    @Serial
    private static final long serialVersionUID = 8921074411392924579L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("供货计划单id")
    private Long id;

    @TableField("code")
    @ApiModelProperty("供货计划单编码")
    private String code;

    @TableField("bill_date")
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @TableField("status")
    @ApiModelProperty("单据状态")
    private Integer status;

    @TableField("flow_status")
    @ApiModelProperty("审批状态")
    private Integer flowStatus;

    @TableField("instance_id")
    @ApiModelProperty("流程id")
    private Long instanceId;

    @TableField("sale_type")
    @ApiModelProperty("销售类型")
    private Integer saleType;

    @TableField("customer_id")
    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty(value = "原始客户id")
    @TableField("original_customer_id")
    private Long originalCustomerId;

    @TableField("customer_code")
    @ApiModelProperty("客户编码")
    private String customerCode;

    @TableField("customer_name")
    @ApiModelProperty("客户名称")
    private String customerName;

    @TableField("customer_country")
    @ApiModelProperty("客户国家")
    private String customerCountry;

    @TableField("currency_id")
    @ApiModelProperty("币别Id")
    private Long currencyId;

    @TableField("currency_name")
    @ApiModelProperty("币别名称")
    private String currencyName;

    @TableField("delivery_date")
    @ApiModelProperty("交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deliveryDate;

    @TableField("shipment_date")
    @ApiModelProperty("出运日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date shipmentDate;

    @TableField("source_order_id")
    @ApiModelProperty("来源单据id")
    private Long sourceOrderId;

    @TableField("source_order_code")
    @ApiModelProperty("源单编号")
    private String sourceOrderCode;

    @TableField("source_order_type")
    @ApiModelProperty("源单类型")
    private Integer sourceOrderType;

    @TableField("source_order_by")
    @ApiModelProperty("源制单人id")
    private Long sourceOrderBy;

    @TableField("source_order_by_name")
    @ApiModelProperty("源制单人姓名")
    private String sourceOrderByName;

    @TableField("sale_order_id")
    @ApiModelProperty("销售订单ID")
    private Long saleOrderId;

    @TableField("sale_order_code")
    @ApiModelProperty("销售订单编号")
    private String saleOrderCode;

    @TableField("sale_order_type")
    @ApiModelProperty("销售订单类型")
    private Integer saleOrderType;

    @TableField("sale_order_by")
    @ApiModelProperty("销售订单客户ID")
    private Long saleOrderBy;

    @TableField("sale_order_by_name")
    @ApiModelProperty("销售订单客户名称")
    private String saleOrderByName;

    @TableField("submit_date")
    @ApiModelProperty("提交时间")
    private Date submitDate;

    @TableField(value = "remark", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("备注")
    private String remark;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("订单冻结状态")
    @TableField("order_freeze_status")
    private Boolean orderFreezeStatus;

    @ApiModelProperty("协作人ID")
    @TableField("cooperation_by")
    private Long cooperationBy;

    @ApiModelProperty("协作人名称")
    @TableField(exist = false)
    private String cooperationName;

    @ApiModelProperty("制单人id")
    @TableField("prepared_by")
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    @TableField("prepared_name")
    private String preparedName;

    @ApiModelProperty("跟单员id")
    @TableField(value = "follower_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long followerId;

    @ApiModelProperty("跟单员名称")
    @TableField(exist = false)
    private String followerName;

    @ApiModelProperty("销售询价单主键id")
    private Long saleInquiryId;

    @ApiModelProperty("销售询价单号")
    private String saleSheetCode;

    @ApiModelProperty("采购询价单主键id")
    private Long purInquiryId;

    @ApiModelProperty("采购询价单编号")
    private String purSheetCode;
}
