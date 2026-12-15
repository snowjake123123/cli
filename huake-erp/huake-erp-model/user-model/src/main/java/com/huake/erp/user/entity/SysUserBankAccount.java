package com.huake.erp.user.entity;


import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;

/**
 * 用户银行账户信息
 *
 * @author xiaokang
 * @since 2024-10-26
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "sys_user_bank_account")
@ApiModel(value = "SysUserBankAccount", description = "用户银行账户信息-实体类")
public class SysUserBankAccount extends BaseModel {

    @Serial
    private static final long serialVersionUID = 819845978587226395L;
    /**
     * 账号ID
     */
    @ApiModelProperty("账号ID")
    @TableId
    private Long accountId;
    /**
     * 用户id
     */
    @ApiModelProperty("用户id")
    @NotNull(message = "{NotNull.SysUserBankAccount.userId}")
    private Long userId;
    /**
     * 银行名称
     */
    @ApiModelProperty("收款银行")
//    @NotNull(message = "收款银行不能为空")
    private String bankName;
    /**
     * 开户行
     */
    @ApiModelProperty("开户行")
//    @NotNull(message = "开户行不能为空")
    private String bankOfDeposit;
    /**
     * 银行账户名称
     */
    @ApiModelProperty("报销人收款名称")
//    @NotNull(message = "报销人收款名称不能为空")
    private String bankAccountName;
    /**
     * 银行账户账号
     */
    @ApiModelProperty("报销人收款账号")
//    @NotNull(message = "报销人收款账号不能为空")
    private String bankAccountNo;
    /**
     * 公司id
     */
    @ApiModelProperty("公司id")
    private Long orgId;
}


