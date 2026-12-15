package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

/**
 * 管理员按日结果ID读取考勤调整详情的查询。
 *
 * @author lwk
 * @since 2026-11-27
 */
@Getter
@Setter
@ApiModel("管理员按日结果ID读取考勤调整详情")
public class HrAttRecordAdjustDetailReqVo {

    /**
     * 待调整的人员日结果ID。
     */
    @NotNull
    @Positive
    @ApiModelProperty(value = "日结果ID", required = true)
    private Long id;
}
