package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 账户信息
 *
 * @author kimi
 * @since 2026-05-21
 **/
@Getter
@Setter
@ApiModel(value = "FmsAccountInfoRespVo", description = "账户信息")
public class FmsAccountInfoRespVo implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("银行账户名称")
    private String bankAccountName;

    @ApiModelProperty("银行账户账号")
    private String bankAccountNo;

    @ApiModelProperty("开户行")
    private String bankOfDeposit;
}
