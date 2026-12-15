package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 假期发放数量阶梯请求。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("假期发放数量阶梯请求")
public class HrAttLeaveGrantLadderReqVo {

    @NotNull(message = "{NotNull.HrAttLeaveGrantLadderReqVo.minYears}")
    @ApiModelProperty("区间起始年数，首行须为0")
    private Integer minYears;

    @ApiModelProperty("区间结束年数，空表示「及以上」")
    private Integer maxYears;

    @NotNull(message = "{NotNull.HrAttLeaveGrantLadderReqVo.qty}")
    @ApiModelProperty("该区间发放数量（跟随假期时长单位显示值），0~9999，步长0.5")
    private BigDecimal qty;

    @ApiModelProperty("排序号，按起点升序")
    private Integer sortNo;
}
