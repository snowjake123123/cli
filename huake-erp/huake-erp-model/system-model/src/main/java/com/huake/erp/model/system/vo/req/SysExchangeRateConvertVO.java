package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * @author jiangzc
 * @since 2025-05-12
 */

@Getter
@Setter
public class SysExchangeRateConvertVO {

    @ApiModelProperty("单据id")
    private Long orderId;

    @ApiModelProperty("币别英文名称")
    private String currencyEnName;

    @ApiModelProperty("待转换金额")
    private BigDecimal amount;

    @ApiModelProperty("提交日期")
    private Date submitDate;
}
