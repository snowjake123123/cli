package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

/**
 * 指定员工自然月的考勤概览查询。
 *
 * @author lwk
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("指定员工自然月的考勤概览查询")
public class HrAttRecordMonthReqVo {

    /**
     * 当前组织员工档案ID。
     */
    @ApiModelProperty("当前组织员工档案ID")
    @NotNull
    @Positive
    private Long employeeId;

    /**
     * 自然月，格式yyyy-MM。
     */
    @ApiModelProperty("自然月，格式yyyy-MM")
    @NotBlank
    @Pattern(regexp = "[0-9]{4}-(0[1-9]|1[0-2])")
    private String month;
}
