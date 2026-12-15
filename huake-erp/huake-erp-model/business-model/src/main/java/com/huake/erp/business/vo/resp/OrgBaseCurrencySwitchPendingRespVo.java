package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 当前组织唯一待执行的本位币切换信息。
 *
 * @author 杨海生
 * @since 2026-10-19
 */
@Getter
@Setter
@ApiModel(value = "OrgBaseCurrencySwitchPendingRespVo", description = "待执行本位币切换信息")
public class OrgBaseCurrencySwitchPendingRespVo {

    /**
     * 切换记录 ID。
     */
    @ApiModelProperty("切换记录ID")
    private Long switchId;

    /**
     * 当前本位币主数据 ID。
     */
    @ApiModelProperty("当前本位币ID")
    private Long currentCurrencyId;

    /**
     * 当前本位币代码。
     */
    @ApiModelProperty("当前本位币代码")
    private String currentCurrency;

    /**
     * 目标本位币代码。
     */
    @ApiModelProperty("目标本位币代码")
    private String toCurrency;

    /**
     * 计划执行时间，北京时间，精度到秒。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("计划执行时间，北京时间")
    private Date scheduledTime;
}
