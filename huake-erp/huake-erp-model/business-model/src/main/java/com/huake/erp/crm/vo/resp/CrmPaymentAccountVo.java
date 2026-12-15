package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 客户付款信息返回
 *
 * @author kimi
 * @since 2026-05-07
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "CrmPaymentAccountVo", description = "客户付款信息返回")
public class CrmPaymentAccountVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 243543563657657L;
    /**
     * 付款名称
     */
    @ApiModelProperty("付款名称")
    private String paymentName;
    /**
     * 付款国家id
     */
    @ApiModelProperty("付款国家id")
    private Long paymentCountry;
    /**
     * 付款账号id
     */
    @ApiModelProperty("付款账户id")
    private Long paymentAccountId;
    /**
     * 付款国家名称
     */
    @ApiModelProperty("付款国家名称")
    private String paymentCountryName;
    /**
     * 付款账号
     */
    @ApiModelProperty("付款账号")
    private String paymentAccount;
    /**
     * 付款银行
     */
    @ApiModelProperty("付款银行")
    private String paymentBank;

}
