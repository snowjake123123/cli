package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤申请关联人员响应。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("考勤申请关联人员响应")
public class HrAttApplyPersonRespVo {

    @ApiModelProperty("组织用户ID")
    private Long userId;

    @ApiModelProperty("员工档案ID")
    private Long employeeId;

    @ApiModelProperty("员工姓名快照")
    private String employeeName;

    @ApiModelProperty("排序号")
    private Integer sortNo;
}
