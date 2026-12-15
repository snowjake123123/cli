package com.huake.erp.hr.vo.req.rule;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 绩效设置方案调整
 *
 * @author heyangyang
 * @since 2026-08-07
 */

@Getter
@Setter
public class PerfExaminationRuleSchemeVo implements Serializable {

    @ApiModelProperty(value = "允许被考核对象，在同一考核周期内，有多个考核方案")
    private Boolean allowObjectMultipleOption = false;

    @ApiModelProperty(value = "考核方案提交截止日期 是否开启")
    private Boolean isOpenDeadline = false;

    @ApiModelProperty(value = "考核方案提交截止日")
    private Integer deadline = 5;

    @ApiModelProperty(value = "考核方案逾期提交扣减(分)")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal deadlineDeductionScore = new BigDecimal(0.25);

}
