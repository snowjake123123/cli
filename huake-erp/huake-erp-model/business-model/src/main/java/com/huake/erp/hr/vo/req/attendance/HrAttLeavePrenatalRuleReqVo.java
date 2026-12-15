package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 产检假月份规则请求。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("产检假月份规则请求")
public class HrAttLeavePrenatalRuleReqVo {

    @NotNull(message = "{NotNull.HrAttLeavePrenatalRuleReqVo.fromMonth}")
    @ApiModelProperty("起始怀孕月份（含）")
    private Integer fromMonth;

    @ApiModelProperty("结束怀孕月份（不含），空表示「及以上」")
    private Integer toMonth;

    @NotNull(message = "{NotNull.HrAttLeavePrenatalRuleReqVo.entitledDays}")
    @ApiModelProperty("该区间可享天数")
    private Integer entitledDays;

    @ApiModelProperty("其中计入产假的天数，0至可享天数，未填按0保存")
    private Integer intoMaternityDays;

    @ApiModelProperty("排序号，按起始月份升序")
    private Integer sortNo;
}
