package com.huake.erp.hr.vo.req.rule;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 绩效设置-增减分项
 *
 * @author heyangyang
 * @since 2024-08-08
 */
@Getter
@Setter
@ToString
public class PerfAddSubtractScoreVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -4625765271996795099L;

    @ApiModelProperty("增分项")
    @NotNull(message = "{NotNull.PerfAddSubtractScoreVo.addScore}")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal addScore;

    @ApiModelProperty("减分项")
    @NotNull(message = "{NotNull.PerfAddSubtractScoreVo.subtractScore}")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal subtractScore;

}
