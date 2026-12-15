package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.time.LocalDate;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

/**
 * 指定员工业务日的考勤详情查询。
 *
 * @author lwk
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("指定员工业务日的考勤详情查询")
public class HrAttRecordDayReqVo {

    /**
     * 当前组织员工档案ID。
     */
    @ApiModelProperty("当前组织员工档案ID")
    @NotNull
    @Positive
    private Long employeeId;

    /**
     * 业务日期，格式yyyy-MM-dd。
     */
    @ApiModelProperty("业务日期，格式yyyy-MM-dd")
    @NotNull
    private LocalDate attendanceDate;
}
