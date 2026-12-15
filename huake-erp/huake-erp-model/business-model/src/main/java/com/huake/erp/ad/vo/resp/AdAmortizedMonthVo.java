package com.huake.erp.ad.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 月度均摊消耗响应VO（从广告台账按月汇总）
 *
 * @author 苗朝府
 * @since 2026-07-31
 */
@Getter
@Setter
@ToString
@ApiModel("月度均摊消耗")
public class AdAmortizedMonthVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("月份（1-12）")
    private Integer statMonth;

    @ApiModelProperty("均摊消耗金额（本位币）")
    private BigDecimal amortizedAmount;
}
