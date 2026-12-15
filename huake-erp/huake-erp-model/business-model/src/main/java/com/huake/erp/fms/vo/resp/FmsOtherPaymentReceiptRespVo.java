package com.huake.erp.fms.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.PrintModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 其他收款单打印信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-01-02
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel("其他收款单打印信息响应实体类")
public class FmsOtherPaymentReceiptRespVo extends PrintModel {
    @Serial
    private static final long serialVersionUID = 6210202208035004765L;

    private Long id;

    /**
     * 单据类型 56 其他收款单 57 其他付款单
     */
    @ApiModelProperty(value = "单据类型 56 其他收款单 57 其他付款单")
    private Integer billType;

    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    private String code;

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date documentDate;

    /**
     * 单据状态: 1 未完成 3 已完成
     */
    @ApiModelProperty(value = "单据状态: 1 未完成 3 已完成")
    private Integer documentStatus;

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
     * 结算方式-缩写
     */
    @ApiModelProperty(value = "结算方式-缩写")
    private String abbreviation;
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
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remark;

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

}
