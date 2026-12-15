package com.huake.erp.model.edm.vo.umail.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 邮件营销-数值区间 VO
 *
 * @author lwk
 * @since 2026-03-17
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailNumberRange", description = "数值区间")
public class EdmUmailNumberRange implements Serializable {
    @Serial
    private static final long serialVersionUID = -6335175058587109492L;

    @ApiModelProperty("最小值")
    private BigDecimal min;

    @ApiModelProperty("最大值")
    private BigDecimal max;
}
