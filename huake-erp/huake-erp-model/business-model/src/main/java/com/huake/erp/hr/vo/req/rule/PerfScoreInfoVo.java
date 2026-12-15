package com.huake.erp.hr.vo.req.rule;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 评分设置其他设置
 *
 * @author heyangyang
 * @since 2024-12-17
 */
@Getter
@Setter
@ToString
public class PerfScoreInfoVo implements Serializable {

    @ApiModelProperty("自评开关")
    @NotNull(message = "{NotNull.PerfScoreInfoVo.enableSelfEvaluation}")
    private Boolean enableSelfEvaluation = true;

    @ApiModelProperty("每月评分日")
    @NotNull(message = "{NotNull.PerfScoreInfoVo.scoreDay}")
    private Integer scoreDay;

}
