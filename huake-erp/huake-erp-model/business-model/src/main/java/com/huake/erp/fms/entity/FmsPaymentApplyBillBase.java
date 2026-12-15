package com.huake.erp.fms.entity;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrPool;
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
import org.apache.commons.lang3.StringUtils;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 付款申请单基础信息表
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-25
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel("付款申请单基础信息表")
@TableName("fms_payment_apply_bill_base")
public class FmsPaymentApplyBillBase extends BaseModel {
    @Serial
    private static final long serialVersionUID = 1494096119865103238L;

    @TableId(value = "bill_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("付款申请单id")
    private Long billId;

    @TableField("bill_code")
    @ApiModelProperty("单据编号")
    private String billCode;

    @TableField("bill_date")
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @TableField("bill_status")
    @ApiModelProperty("单据状态")
    private Integer billStatus;

    @TableField("flow_state")
    @ApiModelProperty("审核状态")
    private Integer flowState;

    @TableField("instance_id")
    @ApiModelProperty("流程实例ID")
    private Long instanceId;

    @TableField("dept_id")
    @ApiModelProperty("部门id")
    private Long deptId;

    @TableField("dept_name")
    @ApiModelProperty("部门名称")
    private String deptName;

    @TableField("total_amount")
    @ApiModelProperty("申请总额")
    private BigDecimal totalAmount;

    @TableField("currency_id")
    @ApiModelProperty("币别id")
    private Long currencyId;

    @TableField("currency_name")
    @ApiModelProperty("币别名称")
    private String currencyName;

    @TableField("expect_date")
    @ApiModelProperty("期望付款日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectDate;

    @TableField("account_id")
    @ApiModelProperty("银行账户id（收款账户）")
    private Long accountId;

    @TableField("account_name")
    @ApiModelProperty("银行账户名称（收款账户）")
    private String accountName;

    @TableField("bank_account")
    @ApiModelProperty("银行账户卡号（收款账号）")
    private String bankAccount;

    @TableField("bank_of_deposit")
    @ApiModelProperty("开户行")
    private String bankOfDeposit;

    @TableField("payment_status")
    @ApiModelProperty("付款状态（仅在列表展示）")
    private Integer paymentStatus;

    @TableField("remark")
    @ApiModelProperty("备注（付款事由）")
    private String remark;

    @TableField("source_bill_type")
    @ApiModelProperty("来源单据类型")
    private Integer sourceBillType;

    @TableField("is_tax")
    @ApiModelProperty("是否含税")
    private Boolean tax;

    @TableField("is_save_payment_info")
    @ApiModelProperty("是否保存付款信息")
    private Boolean savePaymentInfo;

    @TableField("base_currency_amount")
    @ApiModelProperty("本位币金额")
    private BigDecimal baseCurrencyAmount;

    @TableField("create_name")
    @ApiModelProperty("创建人（申请人）")
    private String createName;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("order_freeze_status")
    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    @TableField("cancel_time")
    @ApiModelProperty("作废时间")
    private Date cancelTime;

    @TableField("submit_date")
    @ApiModelProperty("提交日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    @ApiModelProperty("关联订单ID")
    @TableField(exist = false)
    private Long relationOrderId;

    /**
     * 获取币别和汇率
     *
     * @return 币别和汇率
     */
    public String getCurrencyNameDate() {
        if (currencyName == null || submitDate == null) {
            return StringUtils.EMPTY;
        }
        return String.join(StrPool.DASHED, currencyName, DateUtil.format(submitDate, DatePattern.NORM_DATE_PATTERN));
    }
}
