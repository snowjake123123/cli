package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 其他收款单生成类
 *
 * @author heyangyang
 * @since 2023-08-22
 */
@Setter
@Getter
public class FmsOtherPaymentReceiptVo implements Serializable {

    /**
     * 收支项目id
     */
    @ApiModelProperty(value = "收支项目id")
    private Long incomeId;

    /**
     * 收支项目名称
     */
    @ApiModelProperty(value = "收支项目名称")
    private String incomeName;

    /**
     * 所属部门id
     */
    @ApiModelProperty(value = "所属部门id")
    private Long deptId;

    /**
     * 所属部门名称
     */
    @ApiModelProperty(value = "所属部门名称")
    private String deptName;

    /**
     * 负责人id
     */
    @ApiModelProperty(value = "负责人id")
    private Long headId;

    /**
     * 负责人名称
     */
    @ApiModelProperty(value = "负责人名称")
    private String headName;

    /**
     * 收/付款金额
     */
    @ApiModelProperty(value = "收/付款金额")
    private BigDecimal amount;

    /**
     * 本位币收/付款金额
     */
    @ApiModelProperty(value = "本位币收/付款金额")
    private BigDecimal baseCurrencyAmount;

    /**
     * 币别Id
     */
    @ApiModelProperty(value = "币别Id")
    private Long currencyId;

    /**
     * 币别名称
     */
    @ApiModelProperty(value = "币别名称")
    private String currencyName;

    /**
     * 账户
     */
    @ApiModelProperty(value = "账户")
    private String account;

    /**
     * 账号
     */
    @ApiModelProperty(value = "账号")
    private String accountNumber;

    /**
     * 开户行
     */
    @ApiModelProperty(value = "开户行")
    private String bankOfDeposit;

    /**
     * 结算方式id
     */
    @ApiModelProperty(value = "结算方式id")
    private Long settlementMethodId;

    /**
     * 结算方式
     */
    @ApiModelProperty(value = "结算方式")
    private String settlementMethodName;

    /**
     * 基础账户id
     */
    @ApiModelProperty(value = "基础账户id")
    private Long basicAccountId;

    /**
     * 基础账户
     */
    @ApiModelProperty(value = "基础账户")
    private String basicAccount;

    /**
     * 基础账户名称
     */
    @ApiModelProperty(value = "基础账户名称")
    private String basicAccountName;

    /**
     * 基础账号
     */
    @ApiModelProperty(value = "基础账号")
    private String basicAccountNumber;

    /**
     * 创建人id
     */
    @ApiModelProperty(value = "创建人", hidden = true)
    private Long createBy;

    /**
     * 创建人名称
     */
    @ApiModelProperty(value = "创建人名称")
    private String createName;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    private Long tenantId;

}
