package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * PC 考勤统计异常分页行。
 *
 * @author sunxk
 * @since 2026-10-12
 */
@Getter
@Setter
@ApiModel("PC考勤统计异常行")
public class HrAttStatAbnormalPageRespVo {
    @ApiModelProperty("用户ID")
    private Long userId;
    @ApiModelProperty("员工工号")
    private String employeeNo;
    @ApiModelProperty("员工姓名")
    private String employeeName;

    @ApiModelProperty("员工头像")
    private String profilePhoto;
    @ApiModelProperty("历史部门ID")
    private Long deptId;
    @ApiModelProperty("历史部门名称")
    private String deptName;
    @ApiModelProperty("业务日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date attendanceDate;
    @ApiModelProperty("来源")
    private Integer source;
    @ApiModelProperty("考勤状态：2异常；迟到、严重迟到、旷工迟到、早退和缺卡统一归入异常")
    private Integer attendanceStatus;
    @ApiModelProperty("迟到节点数")
    private Integer lateCount;
    @ApiModelProperty("严重迟到节点数")
    private Integer severeLateCount;
    @ApiModelProperty("旷工迟到节点数")
    private Integer absentLateCount;
    @ApiModelProperty("早退节点数")
    private Integer earlyLeaveCount;
    @ApiModelProperty("缺卡节点数")
    private Integer missingCount;
}
