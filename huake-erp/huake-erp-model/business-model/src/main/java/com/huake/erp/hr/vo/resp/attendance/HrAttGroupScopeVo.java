package com.huake.erp.hr.vo.resp.attendance;

import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤组范围声明行VO（含对象名称）。
 *
 * @author lwk
 * @since 2026-09-18
 */
@Getter
@Setter
@ApiModel("考勤组范围声明行VO（含对象名称）")
public class HrAttGroupScopeVo {

    @ApiModelProperty("声明行ID")
    private Long id;

    @ApiModelProperty("考勤组ID（hr_att_group.id）")
    private Long groupId;

    @FieldName("范围用途")
    @HrAttLogValue(options = {"1=需要打卡人员", "2=无需打卡人员"})
    @ApiModelProperty("范围用途：1需要打卡人员 2无需打卡人员")
    private Integer scopeUsage;

    @FieldName("对象类型")
    @HrAttLogValue(options = {"1=部门", "2=人员（组织用户）", "3=全部"})
    @ApiModelProperty("对象类型：1部门 2人员（组织用户） 3全部")
    private Integer objectType;

    @FieldName("适用对象")
    @ApiModelProperty("对象ID（部门ID或组织用户ID）")
    private Long objectId;

    @FieldName("对象名称")
    @ApiModelProperty("对象名称（联查 sys_dept / sys_user 返回，不存快照）")
    private String objectName;

    @ApiModelProperty("对象状态")
    private Integer objectStatus;
    /**
     * 范围声明所属版本。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;
}
