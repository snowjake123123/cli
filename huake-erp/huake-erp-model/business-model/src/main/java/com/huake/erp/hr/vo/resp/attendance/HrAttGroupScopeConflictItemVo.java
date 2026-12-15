package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤组人员范围冲突明细（一条 = 一个与本组同级的声明重叠对象）。
 *
 * @author lwk
 * @since 2026-09-15
 */
@Getter
@Setter
@ApiModel("考勤组人员范围冲突明细")
public class HrAttGroupScopeConflictItemVo {

    @ApiModelProperty("对方考勤组ID")
    private Long groupId;

    @ApiModelProperty("对方考勤组名称")
    private String groupName;

    @ApiModelProperty("冲突级别：1全部 2部门 3人员")
    private Integer conflictLevel;

    @ApiModelProperty("本组命中用途：1需要打卡人员 2无需打卡人员")
    private Integer scopeUsage;

    @ApiModelProperty("对方命中用途：1需要打卡人员 2无需打卡人员")
    private Integer otherScopeUsage;

    @ApiModelProperty("冲突对象类型：1部门 2人员；级别为1全部时为空")
    private Integer objectType;

    @ApiModelProperty("冲突对象ID；级别为1全部时为空")
    private Long objectId;

    @ApiModelProperty("本组侧声明描述，如「研发部（含下级）」「张三」「全部」")
    private String selfDeclare;

    @ApiModelProperty("对方侧声明描述")
    private String otherDeclare;
}
