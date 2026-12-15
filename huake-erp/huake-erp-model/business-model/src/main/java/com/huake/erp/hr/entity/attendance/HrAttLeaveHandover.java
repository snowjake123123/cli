package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 请假工作交接人。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@TableName(value = "hr_att_leave_handover", excludeProperty = {"deleteFlag", "createBy", "updateBy", "updateTime"})
@ApiModel("请假工作交接人")
public class HrAttLeaveHandover extends HrAttApplyBaseModel {

    @ApiModelProperty("申请ID")
    private Long applyId;

    @ApiModelProperty("交接人组织用户ID")
    private Long userId;

    @ApiModelProperty("交接人员工档案ID")
    private Long employeeId;

    @ApiModelProperty("交接人姓名快照")
    private String employeeName;

    @ApiModelProperty("排序号")
    private Integer sortNo;
}
