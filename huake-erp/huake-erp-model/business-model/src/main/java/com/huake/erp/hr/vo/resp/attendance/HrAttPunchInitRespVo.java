package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * APP 当前打卡页面响应。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("APP当前打卡页面响应")
public class HrAttPunchInitRespVo {

    @ApiModelProperty("页面状态：1正常 2未加入考勤组 3归属待确认 4无需打卡 5未配置打卡方式")
    private Integer pageStatus;

    @ApiModelProperty("服务端时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date serverTime;

    @ApiModelProperty("当前业务日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date attendanceDate;

    @ApiModelProperty("员工档案ID")
    private Long employeeId;

    @ApiModelProperty("员工姓名")
    private String employeeName;

    @ApiModelProperty("部门ID")
    private Long deptId;

    @ApiModelProperty("部门名称")
    private String deptName;

    /**
     * 当前节点或人员日采用的考勤组版本主键，不是稳定组主档ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

    @ApiModelProperty("考勤组名称")
    private String groupName;

    @ApiModelProperty("班次ID")
    private Long shiftId;

    @ApiModelProperty("班次名称")
    private String shiftName;

    @ApiModelProperty("允许查看规则：0否 1是")
    private Integer viewRuleFlag;

    @ApiModelProperty("当前设备自动打卡开关：0关闭 1开启")
    private Integer autoPunchFlag;

    @ApiModelProperty("可用打卡方式")
    private List<Integer> availableMethods;

    @ApiModelProperty("默认节点ID")
    private Long defaultNodeId;

    @ApiModelProperty("今日及昨日跨日仍开放的节点")
    private List<HrAttPunchNodeRespVo> nodes;

    /**
     * 当前业务日已通过且仍生效的请假、外出、出差、加班，逐单返回，无申请为空集合。
     */
    @ApiModelProperty("当前业务日已通过且仍生效的逐单申请，不包含补卡")
    private List<HrAttPunchApplicationRespVo> applications;

    @ApiModelProperty("地点引用列表")
    private List<HrAttGroupPlaceRespVo> places;

    @ApiModelProperty("Wi-Fi引用列表")
    private List<HrAttGroupWifiRespVo> wifis;

    @ApiModelProperty("允许外勤打卡：0否 1是")
    private Integer fieldPunchFlag;

    @ApiModelProperty("外勤需填写备注：0否 1是")
    private Integer fieldRemarkFlag;

    @ApiModelProperty("外勤需现场拍照：0否 1是")
    private Integer fieldPhotoFlag;

    @ApiModelProperty("外勤需审批：0否 1是")
    private Integer fieldApprovalFlag;

}
