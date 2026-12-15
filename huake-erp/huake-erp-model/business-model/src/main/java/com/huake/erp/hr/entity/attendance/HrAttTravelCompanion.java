package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 出差同行人。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@TableName(value = "hr_att_travel_companion", excludeProperty = {"deleteFlag", "createBy", "updateBy", "updateTime"})
@ApiModel("出差同行人")
public class HrAttTravelCompanion extends HrAttApplyBaseModel {

    @ApiModelProperty("申请ID")
    private Long applyId;

    @ApiModelProperty("同行人组织用户ID")
    private Long userId;

    @ApiModelProperty("同行人员工档案ID")
    private Long employeeId;

    @ApiModelProperty("同行人姓名快照")
    private String employeeName;

    @ApiModelProperty("排序号")
    private Integer sortNo;
}
