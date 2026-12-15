package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import javax.validation.constraints.NotNull;

/**
 * 本人考勤业务日查询。
 *
 * @author lwk
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel("本人考勤业务日查询")
public class HrAttMyDayReqVo {

    /**
     * 业务日期，格式yyyy-MM-dd。
     */
    @ApiModelProperty("业务日期，格式yyyy-MM-dd")
    @NotNull
    private LocalDate attendanceDate;
}
