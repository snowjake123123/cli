package com.huake.erp.fms.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 进项发票(FmsInputInvoice)实体类
 *
 * @author jiangzc
 * @since 2023-06-19
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "fms_input_invoice")
@ApiModel(value = "FmsInputInvoice", description = "进项发票-实体类")
public class FmsInputInvoiceOld extends BaseModel {

    @Serial
    private static final long serialVersionUID = -50402824211141067L;
    /**
     * 主键id
     */
    @TableId(value = "invoice_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long invoiceId;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String billCode;
    /**
     * 流程id
     */
    @ApiModelProperty("流程id")
    private Long instanceId;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;
    /**
     * 单据状态: 1 未完成 2 执行中 3 已完成
     */
    @ApiModelProperty("单据状态: 1 未完成 2 执行中 3 已完成")
    private Integer billStatus;
    @TableField("flow_state")
    @ApiModelProperty("审核状态")
    private Integer flowState;

    @ApiModelProperty("上游单据id")
    private Long sourceOrderId;

    @ApiModelProperty("上游单据类型")
    private Integer sourceOrderType;
    /**
     * 源单类型
     */
    @ApiModelProperty("关联单据")
    private Integer relationOrderType;
    /**
     * 发票类型 0增值税普通发票 1增值税专用发票
     */
    @ApiModelProperty("发票类型 0增值税普通发票 1增值税专用发票")
    private Integer billType;
    /**
     * 收票金额
     */
    @ApiModelProperty("收票金额")
    private BigDecimal receiptAmount;

    /**
     * 本位币收票金额
     */
    @ApiModelProperty("本位币收票金额")
    private BigDecimal baseCurrencyReceiptAmount;
    /**
     * 未开票金额
     */
    @ApiModelProperty("未开票金额")
    private BigDecimal totalPendingAmount;
    /**
     * 业务伙伴
     */
    @ApiModelProperty("业务伙伴")
    private String businessPartner;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remark;

    /**
     * 创建人名称
     */
    @ApiModelProperty("创建人名称")
    private String createName;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("冻结状态")
    private Boolean orderFreezeStatus;

    /**
     * 冲红源单
     */
    @ApiModelProperty("冲红源单id")
    private Long flushingSourceId;

    /**
     * 冲红源单
     */
    @ApiModelProperty("冲红源单编码")
    private String flushingSourceCode;

    /**
     * 冲红源单
     */
    @ApiModelProperty("冲红关联订单id")
    private Long flushingRelationId;


    /**
     * 是否红单
     */
    @ApiModelProperty(value = "是否红单")
    private Boolean isRedBill;

    @ApiModelProperty(value = "冻结次数")
    private Integer freezeFrequency;

    @ApiModelProperty("待收票总额合计 (关联订单待收票金额之和)")
    private BigDecimal pendingAmountSum;

    @ApiModelProperty("费用总额")
    private BigDecimal costAmountSum;

    @ApiModelProperty("价税总计 (发票内容所有价税合计之和)")
    private BigDecimal totalPriceTax;

    @ApiModelProperty("税额 (发票内容所有税额之和)")
    private BigDecimal taxAmountSum;

    @ApiModelProperty("价税总额 (价税总计)")
    private BigDecimal totalPriceCostTax;

    @ApiModelProperty("是否已被红冲")
    @TableField("is_redReverse")
    private Boolean isRedReverse = Boolean.FALSE;

    @ApiModelProperty("是否是异常单据")
    @TableField("is_abnormal")
    private Boolean isAbnormal = Boolean.FALSE;


}
