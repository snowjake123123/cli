package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.ProcessSubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.hibernate.validator.constraints.Length;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since  2025-12-25
 *
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("fms_other_receipt_base")
@ApiModel(value = "FmsOtherReceiptBase对象", description = "其他收款单")
public class FmsOtherReceiptBase extends BaseModel {


    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @NotNull(groups = {UpdateGroup.class}, message = "缺少主键信息")
    private Long id;

    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    @TableField("code")
    private String code;

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期")
    @TableField("document_date")
    @NotNull(message = "单据日期不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDate;

    /**
     * 单据状态: 1 未完成 2 已完成
     */
    @ApiModelProperty(value = "单据状态: 1 未完成 2 已完成")
    @TableField("document_status")
    private Integer documentStatus;

    // ---------------- 收款部门 ----------------

    /**
     * 收款部门id
     */
    @ApiModelProperty(value = "收款部门id")
    @TableField("receipt_dept_id")
    @NotNull(groups = {ProcessSubmitGroup.class}, message = "收款部门必填")
    private Long receiptDeptId;

    /**
     * 收款部门名称
     */
    @ApiModelProperty(value = "收款部门名称")
    @TableField("receipt_dept_name")
    @NotBlank(groups = {ProcessSubmitGroup.class}, message = "收款部门必填")
    private String receiptDeptName;

    // ---------------- 收款人 ----------------

    /**
     * 收款人id
     */
    @ApiModelProperty(value = "收款人id")
    @TableField("receiptor_id")
    @NotNull(groups = {ProcessSubmitGroup.class}, message = "收款人必填")
    private Long receiptorId;

    /**
     * 收款人名称
     */
    @ApiModelProperty(value = "收款人名称")
    @TableField("receiptor_name")
    @NotBlank(groups = {ProcessSubmitGroup.class}, message = "收款人必填")
    private String receiptorName;

    // ---------------- 金额与币种 ----------------

    /**
     * 收款金额
     */
    @ApiModelProperty(value = "收款金额")
    @TableField("amount")
    @NotNull(groups = {ProcessSubmitGroup.class}, message = "金额必填")
    private BigDecimal amount;

    /**
     * 已核销金额，与退税申报批次核销的累计金额，仅由核销流水维护
     */
    @ApiModelProperty(value = "已核销金额")
    private BigDecimal writtenOffAmount;

    /**
     * 本位币收款金额
     */
    @ApiModelProperty(value = "本位币收款金额")
    @TableField("base_currency_amount")
    private BigDecimal baseCurrencyAmount;

    /**
     * 币别Id
     */
    @ApiModelProperty(value = "币别Id")
    @TableField("currency_id")
    @NotNull(groups = {ProcessSubmitGroup.class}, message = "币别必填")
    private Long currencyId;

    /**
     * 币别名称
     */
    @ApiModelProperty(value = "币别名称")
    @TableField("currency_name")
    @NotBlank(groups = {ProcessSubmitGroup.class}, message = "币别必填")
    private String currencyName;

    // ---------------- 账户信息 ----------------

    /**
     * 账户
     */
    @ApiModelProperty(value = "账户")
    @TableField("account")
    @Length(max = 64, message = "账户最大长度{max}位")
    private String account;

    /**
     * 账号
     */
    @ApiModelProperty(value = "账号")
    @TableField("account_number")
    @Length(max = 64, message = "账号最大长度{max}位")
    private String accountNumber;

    /**
     * 开户行
     */
    @ApiModelProperty(value = "开户行")
    @TableField("bank_of_deposit")
    @Length(max = 255, message = "开户行最大长度{max}位")
    private String bankOfDeposit;

    // ---------------- 结算方式 ----------------

    /**
     * 结算方式id
     */
    @ApiModelProperty(value = "结算方式id")
    @TableField("settlement_method_id")
    @NotNull(groups = {ProcessSubmitGroup.class}, message = "结算方式必填")
    private Long settlementMethodId;

    /**
     * 结算方式
     */
    @ApiModelProperty(value = "结算方式")
    @TableField("settlement_method_name")
    @NotBlank(groups = {ProcessSubmitGroup.class}, message = "结算方式必填")
    private String settlementMethodName;

    /**
     * 结算方式-缩写
     */
    @ApiModelProperty(value = "结算方式-缩写")
    @TableField("abbreviation")
    private String abbreviation;

    // ---------------- 基础账户 ----------------

    /**
     * 基础账户id
     */
    @ApiModelProperty(value = "基础账户id")
    @TableField("basic_account_id")
    @NotNull(groups = {ProcessSubmitGroup.class}, message = "基础账户必填")
    private Long basicAccountId;

    /**
     * 基础账户
     */
    @ApiModelProperty(value = "基础账户")
    @TableField("basic_account_")
    @NotBlank(groups = {ProcessSubmitGroup.class}, message = "基础账户必填")
    private String basicAccount;

    /**
     * 基础账户名称
     */
    @ApiModelProperty(value = "基础账户名称")
    @TableField("basic_account_name")
    @NotBlank(groups = {ProcessSubmitGroup.class}, message = "基础账户名称必填")
    private String basicAccountName;

    /**
     * 基础账号
     */
    @ApiModelProperty(value = "基础账号")
    @TableField("basic_account_number")
    @NotBlank(groups = {ProcessSubmitGroup.class}, message = "基础账号必填")
    private String basicAccountNumber;

    // ---------------- 源单类型 ----------------

    /**
     * 源单类型（如：SALES_RETURN、ADVANCE 等；历史数据为 "0"）
     */
    @ApiModelProperty(value = "源单类型")
    @TableField("source_bill_type")
    private Integer sourceBillType;

    // ---------------- 其他 ----------------

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    @TableField("remark")
    @Length(max = 256, message = "备注最大长度{max}位")
    private String remark;

    /**
     * 创建人名称（继承 BaseModel，但显式声明便于 Swagger）11111111111111111111111111111111111
     */
    @ApiModelProperty(value = "创建人名称")
    @TableField("create_name")
    private String createName;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;

    // ---------------- 流程字段 ----------------

    /**
     * 流程实例ID
     */
    @ApiModelProperty("流程id")
    @TableField("instance_id")
    private Long instanceId;

    /**
     * 审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空
     */
    @ApiModelProperty("审核状态")
    @TableField("flow_state")
    private Integer flowState;

    /**
     * 收款日期
     */
    @ApiModelProperty("收款日期")
    @TableField("receipt_date")
    @NotNull(message = "{NotNull.FmsOtherReceiptBase.receiptDate}")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiptDate;
}
