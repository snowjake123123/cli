package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

/**
 * 本人考勤日历日期。
 *
 * @author lwk
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel("本人考勤日历日期")
public class HrAttMyCalendarDayRespVo {

    /**
     * 业务日期。
     */
    @ApiModelProperty("业务日期")
    private LocalDate attendanceDate;

    /**
     * 日期类型：1工作日 2休息日 3节假日；无依据为空。
     */
    @ApiModelProperty("日期类型：1工作日 2休息日 3节假日；无依据为空")
    private Integer dateType;

    /**
     * 公共日历性质：1节假日 2调休上班日 3休息日。
     */
    @ApiModelProperty("公共日历性质：1节假日 2调休上班日 3休息日")
    private Integer calendarDateKind;

    /**
     * 节假日名称，历史有冻结记录时使用冻结值。
     */
    @ApiModelProperty("节假日名称，历史有冻结记录时使用冻结值")
    private String calendarHolidayName;

    /**
     * 已保存日结果；无结果及未来日期为空。
     */
    @ApiModelProperty("已保存日结果；无结果及未来日期为空")
    private HrAttMyDayResultRespVo result;
}
