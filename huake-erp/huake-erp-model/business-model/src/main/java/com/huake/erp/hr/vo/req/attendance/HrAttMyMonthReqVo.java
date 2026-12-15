package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;

/**
 * 本人考勤月份查询。
 *
 * @author lwk
 * @since 2026-10-20
 */
@Getter
@Setter
@ApiModel("本人考勤月份查询")
public class HrAttMyMonthReqVo {

    /**
     * 自然月，格式yyyy-MM。
     */
    @ApiModelProperty("自然月，格式yyyy-MM")
    @NotBlank
    @Pattern(regexp = "[0-9]{4}-(0[1-9]|1[0-2])")
    private String month;
}
