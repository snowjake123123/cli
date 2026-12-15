package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤详情月历和月度汇总，不包含日申请。
 *
 * @author lwk
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("考勤详情月历和月度汇总，不包含日申请")
public class HrAttRecordMonthRespVo {

    /**
     * 员工基本摘要。
     */
    @ApiModelProperty("员工基本摘要")
    private HrAttRecordEmployeeRespVo employee;

    /**
     * 查询自然月yyyy-MM。
     */
    @ApiModelProperty("查询自然月yyyy-MM")
    private String month;

    /**
     * 完整自然月日期，无记录日期仅保留业务日期。
     */
    @ApiModelProperty("完整自然月日期，无记录日期仅保留业务日期")
    private List<HrAttRecordDaySummaryRespVo> days;

    /**
     * 该自然月已保存结果汇总。
     */
    @ApiModelProperty("该自然月已保存结果汇总")
    private HrAttRecordMonthSummaryRespVo summary;
}
