package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 物流结算单-基本信息(WmsSettlementBase)
 *
 * @author wangkai
 * @since 2023-05-25
 */

@Data
@TableName(value = "wms_settlement_base")
@ApiModel(value = "WmsSettlementBase", description = "物流结算单-基本信息")
public class WmsSettlementBase implements Serializable {
    @Serial
    private static final long serialVersionUID = -83964808648115266L;

    @TableId(value = "settlement_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "settlement_id")
    private Long settlementId;
    private Long planId;

    @ApiModelProperty(value = "单据编号")
    private String billCode;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty(value = "单据状态 1-未完成 3-已完成")
    private Integer billStatus;

    @ApiModelProperty(value = "删除标志;0未刪除 1已刪除")
    private Integer deleteFlag;

    @ApiModelProperty(value = "制单人ID")
    private Long createBy;

    @ApiModelProperty(value = "制单人名称")
    private String createName;

    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    @ApiModelProperty(value = "币别id")
    @TableField(value = "currency_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long currencyId;

    @ApiModelProperty(value = "币别名称")
    @TableField(value = "currency_name", updateStrategy = FieldStrategy.ALWAYS)
    private String currencyName;

    @ApiModelProperty("单据来源 1：新增，2：上游生成")
    private Integer applySource;

    @ApiModelProperty(value = "源单类型 9-出库单 11-入库单 25-快递运输单")
    private Integer sourceBillType;

    @ApiModelProperty(value = "源单类型名称")
    private String sourceBillTypeName;

    @ApiModelProperty(value = "源单业务类型 出库:12/13-销售出库 42-采购退货出库 43-生产退货出库 入库:3-采购入库 7-生产入库 41-销售退货入库")
    @TableField(exist = false)
    private Integer sourceBizType;

    @ApiModelProperty(value = "源单id")
    private Long sourceBillId;

    @ApiModelProperty(value = "源单编号")
    private String sourceBillCode;

    @ApiModelProperty(value = "承运商id")
    private Long carrierId;

    @ApiModelProperty(value = "承运商名称")
    private String carrierName;

    @ApiModelProperty(value = "源制单人ID")
    private Long sourceCreateBy;

    @ApiModelProperty(value = "源制单人名称")
    private String sourceCreateName;

    @ApiModelProperty(value = "结算类型id 调基础资料结算类型")
    @TableField(value = "settlement_method_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long settlementMethodId;

    @ApiModelProperty(value = "结算类型名称 调基础资料结算类型")
    @TableField(value = "settlement_method_name", updateStrategy = FieldStrategy.ALWAYS)
    private String settlementMethodName;

    @ApiModelProperty(value = "费用金额")
    private BigDecimal costAmount;

    @ApiModelProperty(value = "费用金额-本位币")
    private BigDecimal bcCostAmount;

    @ApiModelProperty(value = "承运单号")
    private String trackingNumber;

    @ApiModelProperty(value = "联系人")
    private String contactPerson;

    @ApiModelProperty(value = "联系电话")
    private String contactNumber;

    @ApiModelProperty(value = "付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(value = "payment_date", updateStrategy = FieldStrategy.ALWAYS)
    private Date paymentDate;

    @ApiModelProperty(value = "是否开票 true是 false否")
    @TableField(value = "is_invoice", updateStrategy = FieldStrategy.ALWAYS)
    private Boolean isInvoice;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "收票状态 1-未收票 2-部分收票 3-已收票")
    private Integer invoicingStatus;

    @ApiModelProperty(value = "付款状态 1-已付款 3-未付款")
    private Integer paymentStatus;

    @ApiModelProperty(value = "更新人ID")
    private Long updateBy;

    @ApiModelProperty(value = "更新人名称")
    private String updateName;

    @ApiModelProperty(value = "更新时间")
    private Date updateTime;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    @ApiModelProperty(value = "单据生成状态 0-未生成 1-生成付款申请单 2-生成费用报销单")
    private Integer generatedOrderStatus;

    @ApiModelProperty(value = "销售订单编号集合")
    @TableField(exist = false)
    private List<String> saleOrderCodes;

    @ApiModelProperty("是否工厂直发")
    private Boolean isFactoryDirect = false;

    @ApiModelProperty(value = "提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    @ApiModelProperty(value = "付款申请单id")
    @TableField(exist = false)
    private Long paymentApplyOrderId;

    @ApiModelProperty(value = "付款申请单编号")
    @TableField(exist = false)
    private String paymentApplyOrderCode;

    @TableField("order_freeze_status")
    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    @ApiModelProperty(value = "结算金额合计")
    @TableField("total_settlement_amount")
    private BigDecimal totalSettlementAmount;

    @ApiModelProperty("跟单员id")
    @TableField(value = "follower_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long followerId;

    @ApiModelProperty("跟单员名称")
    @TableField(exist = false)
    private String followerName;
}
