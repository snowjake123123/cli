package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import java.util.List;

/**
 * 本人月历与月统计。
 *
 * @author lwk
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel("本人月历与月统计")
public class HrAttMyMonthRespVo {

    /**
     * 自然月完整日期；包含公共节假日及调休标记。
     */
    @ApiModelProperty("自然月完整日期；包含公共节假日及调休标记")
    private List<HrAttMyCalendarDayRespVo> days;

    /**
     * Web和App相同口径的月统计。
     */
    @ApiModelProperty("Web和App相同口径的月统计")
    private HrAttMyMonthSummaryRespVo summary;
}
