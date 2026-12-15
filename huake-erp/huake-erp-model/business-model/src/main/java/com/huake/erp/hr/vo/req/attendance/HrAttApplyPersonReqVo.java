package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤申请关联人员保存参数。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("考勤申请关联人员保存参数")
public class HrAttApplyPersonReqVo {

    @ApiModelProperty("员工档案ID")
    private Long employeeId;

    @ApiModelProperty("组织用户ID；未传时由员工档案ID反查")
    private Long userId;

    @ApiModelProperty("姓名快照")
    private String employeeName;

    @ApiModelProperty("排序号")
    private Integer sortNo;
}
