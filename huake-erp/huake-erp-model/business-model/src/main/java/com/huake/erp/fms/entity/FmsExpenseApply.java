package com.huake.erp.fms.entity;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrPool;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.fms.vo.resp.FmsExpenseApplySourceRespVo;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.apache.commons.lang3.StringUtils;

import javax.validation.constraints.NotEmpty;
import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 费用报销申请单(FmsExpenseApply)实体类
 *
 * @author sunxk
 * @since 2023-06-10
 */

@Getter
@Setter
@ToString(callSuper = true)
@TableName(value = "fms_expense_apply")
@ApiModel(value = "FmsExpenseApply", description = "费用报销申请单")
public class FmsExpenseApply extends BaseModel {

    @Serial
    private static final long serialVersionUID = -26592435381641512L;


    @ApiModelProperty("费用报销单id")
    @TableId
    private Long applyId;

    @ApiModelProperty("单据编号")
    private String applyCode;

    /**
     * @see BizOrderStatusEnum
     */
    @ApiModelProperty("单据状态 1：未完成，2：执行中，3：已完成，4：已作废")
    private Integer applyStatus;

    @ApiModelProperty("单据来源 1：新增，2：上游生成 默认新增")
    private Integer applySource = 1;

    @ApiModelProperty("单据类型 44:费用报销单,45:差旅报销单")
    private Integer billType;

    @ApiModelProperty("申请人部门id")
    private Long deptId;

    @ApiModelProperty("申请人部门名称")
    private String deptName;

    @ApiModelProperty("费用所属部门id")
    private Long expenseDeptId;

    @ApiModelProperty("费用所属部门名称")
    private String expenseDeptName;

    @ApiModelProperty("申请人岗位id")
    private Long postId;

    @ApiModelProperty("申请人岗位名称")
    private String postName;

    @ApiModelProperty("源单类型")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer sourceBillType;

    @ApiModelProperty("源单id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long sourceBillId;

    @ApiModelProperty("源单编号")
    private String sourceBillCode;

    @ApiModelProperty("源单编号集合")
    @TableField(exist = false)
    private List<FmsExpenseApplySourceRespVo> sourceBillCodeList;

    @ApiModelProperty("源制单人id")
    private Long sourceBillCreatorId;

    @ApiModelProperty("源制单人名称")
    private String sourceBillCreatorName;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("银行名称")
    private String bankName;

    @ApiModelProperty("开户行")
    @NotEmpty(message = "{NotEmpty.FmsExpenseApply.bankOfDeposit}")
    private String bankOfDeposit;

    @ApiModelProperty("银行账户名称")
    @NotEmpty(message = "{NotEmpty.FmsExpenseApply.bankAccountName}")
    private String bankAccountName;

    @ApiModelProperty("银行账户账号")
    @NotEmpty(message = "{NotEmpty.FmsExpenseApply.bankAccountNo}")
    private String bankAccountNo;

    @ApiModelProperty("应付总额")
    private BigDecimal applyAmount;

    @ApiModelProperty(value = "应付总额本位币结算金额")
    private BigDecimal baseCurrencyAmount;

    @ApiModelProperty("报销合计")
    private BigDecimal totalReimbursement;

    @ApiModelProperty(value = "报销合计本位币结算金额")
    private BigDecimal totalBaseCurrencyAmount = BigDecimal.ZERO;

    @ApiModelProperty("冲销借款总额")
    private BigDecimal totalLoanWriteOffAmount = BigDecimal.ZERO;

    @ApiModelProperty("冲销借款总额本位币结算金额")
    private BigDecimal totalLoanWriteOffCurrencyAmount = BigDecimal.ZERO;

    @ApiModelProperty("报销合计大写（打印用，不落库）")
    @TableField(exist = false)
    private String totalReimbursementUpper;

    // ---------------------------------------------------------------------
    // 差旅报销单打印专用：把第一个行程的关键信息拍平到单头，供表头区域取值
    // （travelList 是数组，表头不在循环内，无法直接取数组内字段）
    // ---------------------------------------------------------------------

    @ApiModelProperty("出发城市（打印用，取第一个行程）")
    @TableField(exist = false)
    private String travelFromCity;

    @ApiModelProperty("到达城市（打印用，取第一个行程）")
    @TableField(exist = false)
    private String travelToCity;

    @ApiModelProperty("出差天数（打印用，取第一个行程）")
    @TableField(exist = false)
    @NoFormatBigDecimal
    private BigDecimal travelCycleForPrint;

    @ApiModelProperty("行程日期区间（打印用，如 2026-10-01至2026-10-19）")
    @TableField(exist = false)
    private String travelDateRange;

    @ApiModelProperty("审核流程id")
    private Long instanceId;

    @ApiModelProperty("申请事由")
    private String applyReason;

    @ApiModelProperty("出差审批单号")
    private String travelApprovalNo;

    @ApiModelProperty("创建人名称")
    private String createName;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty(name = "付款状态 1已付款 2部分付款 3 未付款")
    private Integer paymentStatus;

    @ApiModelProperty("审核状态")
    private Integer approvalStatus;

    @TableField("order_freeze_status")
    @ApiModelProperty("冻结状态 false 未冻结，true 冻结")
    private Boolean orderFreezeStatus;

    @TableField("cancel_time")
    @ApiModelProperty("作废时间")
    private Date cancelTime;

    @ApiModelProperty("提交时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date submitDate;

    /**
     * 获取币别和汇率
     *
     * @return 币别和汇率
     */
    public String getCurrencyNameDate() {
        if (currencyName == null || getCreateTime() == null) {
            return StringUtils.EMPTY;
        }
        return String.join(StrPool.DASHED, currencyName, DateUtil.format(getCreateTime(), DatePattern.NORM_DATE_PATTERN));
    }
}

