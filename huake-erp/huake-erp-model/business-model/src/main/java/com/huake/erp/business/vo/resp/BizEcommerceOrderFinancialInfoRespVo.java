package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 电商订单财务信息返回对象
 *
 * @author 杨海生
 * @since 2026-04-20
 */
@Getter
@Setter
@ToString
@ApiModel("电商订单财务信息返回对象")
public class BizEcommerceOrderFinancialInfoRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("账户ID")
    private Long accountId;

    @ApiModelProperty("收款账户")
    private String bankAccountType;

    @ApiModelProperty("账户名称")
    private String accountName;

    @ApiModelProperty("银行账户")
    private String bankAccount;

    @ApiModelProperty("开户行")
    private String bankOfDeposit;
}
