package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 到账业绩金额
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-12-27
 */
@Getter
@Setter
@ToString
@ApiModel("到账业绩金额")
public class BizReceivedPerformance implements Serializable {
    @Serial
    private static final long serialVersionUID = 9168242211957616794L;

    @ApiModelProperty("月份")
    private Integer month;

    @ApiModelProperty("到账业绩金额")
    private BigDecimal receivedAmount;

}
