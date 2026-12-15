package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 订单运输方案修改记录
 *
 * @author kimi
 * @since 2024-11-01
 **/
@Data
@EqualsAndHashCode
@TableName("biz_order_trans_plan_edit_record")
@ApiModel(value = "BizOrderTransPlanEditRecord", description = "订单运输方案修改记录")
public class BizOrderTransPlanEditRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "卡片id")
    private Long cardId;
    /**
     * 运输方案 0: 客户地址 1：国内货代 2:国内仓储 3:客户代理人 4:物流收货地址 5:退货地址
     */
    @ApiModelProperty(value = "运输方案 0: 客户地址 1：国内货代 2:国内仓储 3:客户代理人 4:物流收货地址 5:退货地址")
    @TableField("transportation_mode_id")
    private Integer transportationModeId;

    /**
     * 收件单位
     */
    @ApiModelProperty(value = "收件单位")
    @TableField("recipient")
    private String recipient;

    /**
     * 收件人
     */
    @ApiModelProperty(value = "收件人")
    @TableField("addressee")
    private String addressee;
    /**
     * 收件人邮箱
     */
    @ApiModelProperty(value = "收件人邮箱")
    @TableField("receiving_mail")
    private String receivingMail;

    /**
     * 收件人电话
     */
    @ApiModelProperty(value = "收件人电话")
    @TableField("receiving_number")
    private String receivingNumber;

    /**
     * 收件地址
     */
    @ApiModelProperty(value = "收件地址")
    @TableField("receiving_address")
    private String receivingAddress;

    /**
     * 邮编
     */
    @ApiModelProperty(value = "邮编")
    @TableField("postal_code")
    private String postalCode;

    /**
     * 运输单号
     */
    @ApiModelProperty(value = "运输单号")
    @TableField("tracking_number")
    private String trackingNumber;

    /**
     * 运输方式名称
     */
    @ApiModelProperty(value = "运输方式中文名称")
    @TableField("transport_name")
    private String transportName;

    /**
     * 运输方式英文名称
     */
    @ApiModelProperty(value = "运输方式英文名称")
    @TableField("transport_en_name")
    private String transportEnName;

    /**
     * 承运商名称
     */
    @ApiModelProperty(value = "承运商名称")
    @TableField("carrier_name")
    private String carrierName;

    /**
     * 联系人
     */
    @ApiModelProperty(value = "联系人")
    @TableField("contact_person")
    private String contactPerson;

    /**
     * 联系电话
     */
    @ApiModelProperty(value = "联系电话")
    @TableField("contact_number")
    private String contactNumber;

    /**
     * 入仓日期
     */
    @ApiModelProperty(value = "入仓日期")
    @TableField("warehousing_date")
    private Date warehousingDate;

    /**
     * 到港日期
     */
    @ApiModelProperty(value = "到港日期")
    @TableField("arrival_date")
    private Date arrivalDate;

    /**
     * 币别名称 (出库单需要)
     */
    @ApiModelProperty(value = "币别名称 (出库单需要)")
    @TableField("currency_name")
    private String currencyName;

    /**
     * 本位币结算金额
     */
    @ApiModelProperty(value = "本位币结算金额")
    @TableField("base_currency_amount")
    private BigDecimal baseCurrencyAmount;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    @TableField("remark")
    private String remark;


    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 结算方式名称
     */
    @ApiModelProperty(value = "结算类型名称 (出库单需要)  调基础资料结算类型")
    @TableField("settlement_method_name")
    private String settlementMethodName;

    /**
     * 费用项目名称 调基础资料-费用项目
     */
    @ApiModelProperty(value = "费用项目名称 (出库单需要) 调基础资料-费用项目")
    @TableField("cost_type_name")
    private String costTypeName;
    /**
     * 创建人
     */
    @ApiModelProperty(value = "创建人名称")
    @TableField("create_name")
    private String createName;

    /**
     * 创建时间
     */
    @ApiModelProperty(value = "创建时间")
    @TableField(value = "create_time")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
    /**
     * 费用金额
     */
    @ApiModelProperty(value = "费用金额 (出库单需要)")
    @TableField(value = "cost_amount", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal costAmount;

    @ApiModelProperty(value = "包裹")
    private String parcelStr;

    @ApiModelProperty(value = "操作人id")
    private Long operatorId;

    @ApiModelProperty(value = "操作人名称")
    private String operatorName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "操作时间")
    private Date operatorTime;

    @ApiModelProperty(value = "操作类型")
    private Integer operateType;
}
