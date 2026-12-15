package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.Date;
import java.util.List;

/**
 * 考勤组详情响应（含子表明细）。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@ApiModel(value = "HrAttGroupDetailRespVo", description = "考勤组详情响应（含子表明细）")
public class HrAttGroupDetailRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @FieldName("考勤组名称")
    @ApiModelProperty("考勤组名称")
    private String groupName;

    @FieldName("负责人")
    @ApiModelProperty("负责人用户ID")
    private Long leaderUserId;

    /**
     * 按负责人用户ID关联查询的当前姓名。
     */
    @ApiModelProperty("负责人当前姓名")
    private String leaderName;

    @FieldName("时区")
    @ApiModelProperty("时区")
    private String timezone;

    @FieldName("考勤类型")
    @HrAttLogValue(options = {"1=固定班制", "2=排班制", "3=自由班制"})
    @ApiModelProperty("考勤类型：1固定班制 2排班制 3自由班制")
    private Integer attType;

    @ApiModelProperty("快捷班次ID（hr_att_shift.id）")
    private Long quickShiftId;

    @FieldName("快捷班次")
    @ApiModelProperty("快捷班次信息（名称、摘要）")
    private HrAttQuickShiftVo quickShift;

    @FieldName("按法定节假日自动排休")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("按法定节假日自动排休：0否 1是")
    private Integer autoHolidayRestFlag;

    @FieldName("允许外勤打卡")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("允许外勤打卡：0否 1是")
    private Integer fieldPunchFlag;

    @FieldName("外勤打卡需审批")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("外勤打卡需审批：0否 1是")
    private Integer fieldApprovalFlag;

    @FieldName("外勤打卡需填写备注")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("外勤打卡需填写备注：0否 1是")
    private Integer fieldRemarkFlag;

    @FieldName("外勤打卡需拍照")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("外勤打卡需拍照：0否 1是")
    private Integer fieldPhotoFlag;

    @FieldName("外出期间打卡方式")
    @HrAttLogValue(options = {"1=无需打卡", "2=需上下班打卡", "3=需外出开始前或结束后打卡"})
    @ApiModelProperty("外出期间打卡方式：1无需打卡 2需上下班打卡 3需外出开始前或结束后打卡")
    private Integer outPunchMode;

    @FieldName("班次中间外出")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("班次中间外出，开始前和结束后均需打卡：0否 1是")
    private Integer outMidShiftFlag;

    @FieldName("外出早走阈值（分钟）")
    @ApiModelProperty("外出早走阈值（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer outEarlyMinutes;

    @FieldName("外出早走缺卡阈值（分钟）")
    @ApiModelProperty("外出早走缺卡阈值（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer outEarlyAbsentMinutes;

    @FieldName("外出晚到阈值（分钟）")
    @ApiModelProperty("外出晚到阈值（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer outLateMinutes;

    @FieldName("外出晚到缺卡阈值（分钟）")
    @ApiModelProperty("外出晚到缺卡阈值（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer outLateAbsentMinutes;

    @FieldName("出差期间打卡方式")
    @HrAttLogValue(options = {"1=无需打卡", "2=需上下班打卡", "3=需出差开始前或结束后打卡"})
    @ApiModelProperty("出差期间打卡方式：1无需打卡 2需上下班打卡 3需出差开始前或结束后打卡")
    private Integer travelPunchMode;

    @FieldName("出差早走阈值（分钟）")
    @ApiModelProperty("出差早走阈值（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer travelEarlyMinutes;

    @FieldName("出差早走缺卡阈值（分钟）")
    @ApiModelProperty("出差早走缺卡阈值（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer travelEarlyAbsentMinutes;

    @FieldName("出差晚到阈值（分钟）")
    @ApiModelProperty("出差晚到阈值（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer travelLateMinutes;

    @FieldName("出差晚到缺卡阈值（分钟）")
    @ApiModelProperty("出差晚到缺卡阈值（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer travelLateAbsentMinutes;

    @FieldName("请假期间打卡方式")
    @HrAttLogValue(options = {"1=无需打卡", "2=需请假开始前或结束后打卡"})
    @ApiModelProperty("请假期间打卡方式：1无需打卡 2需请假开始前或结束后打卡")
    private Integer leavePunchMode;

    @FieldName("班次中间请假")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("班次中间请假，开始前和结束后均需打卡：0否 1是")
    private Integer leaveMidShiftFlag;

    @FieldName("请假早走阈值（分钟）")
    @ApiModelProperty("请假早走阈值（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer leaveEarlyMinutes;

    @FieldName("请假早走缺卡阈值（分钟）")
    @ApiModelProperty("请假早走缺卡阈值（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer leaveEarlyAbsentMinutes;

    @FieldName("请假晚到阈值（分钟）")
    @ApiModelProperty("请假晚到阈值（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer leaveLateMinutes;

    @FieldName("请假晚到缺卡阈值（分钟）")
    @ApiModelProperty("请假晚到缺卡阈值（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer leaveLateAbsentMinutes;

    @FieldName("休息日打卡需审批")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("休息日打卡需审批：0否 1是")
    private Integer restApprovalFlag;

    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @FieldName("休息日打卡业务日起点（HH:mm）")
    @ApiModelProperty("休息日打卡业务日起点（HH:mm）")
    private Date restDayStartTime;

    @FieldName("休息日普通打卡是否算出勤")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("休息日普通打卡是否算出勤：0否 1是")
    private Integer restAttendanceFlag;

    @FieldName("允许补卡")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("允许补卡：0否 1是")
    private Integer patchAllowFlag;

    @FieldName("可补类型JSON数组")
    @HrAttLogValue(options = {"1=缺卡", "2=迟到", "3=早退", "4=正常"}, collection = true)
    @ApiModelProperty("可补类型JSON数组")
    private String patchType;

    @FieldName("限制补卡时间")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("限制补卡时间：0否 1是")
    private Integer patchDayLimitFlag;

    @FieldName("可申请过去N天内的补卡")
    @ApiModelProperty("可申请过去N天内的补卡")
    @HrAttLogValue(unit = "天")
    private Integer patchLimitDays;

    @FieldName("迟到补卡限制时间（分钟）")
    @ApiModelProperty("迟到补卡限制时间（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer latePatchLimitMinutes;

    @FieldName("早退补卡限制时间（分钟）")
    @ApiModelProperty("早退补卡限制时间（分钟）")
    @HrAttLogValue(unit = "分钟")
    private Integer earlyPatchLimitMinutes;

    @FieldName("限制补卡次数")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("限制补卡次数：0否 1是")
    private Integer patchTimesLimitFlag;

    @FieldName("每人每自然月补卡次数上限")
    @ApiModelProperty("每人每自然月补卡次数上限")
    @HrAttLogValue(unit = "次")
    private Integer patchTimesPerMonth;

    @FieldName("入职日上班无需打卡")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("入职日上班无需打卡：0否 1是")
    private Integer entryOnExemptFlag;

    @FieldName("入职日下班无需打卡")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("入职日下班无需打卡：0否 1是")
    private Integer entryOffExemptFlag;

    @FieldName("离职日上班无需打卡")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("离职日上班无需打卡：0否 1是")
    private Integer dimissionOnExemptFlag;

    @FieldName("离职日下班无需打卡")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("离职日下班无需打卡：0否 1是")
    private Integer dimissionOffExemptFlag;

    @FieldName("允许员工查看个人考勤规则")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("允许员工查看个人考勤规则：0否 1是")
    private Integer viewRuleFlag;

    @FieldName("GPS打卡开关")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("GPS打卡开关：0关闭 1开启")
    private Integer gpsPunchFlag;

    @FieldName("Wi-Fi打卡开关")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("Wi-Fi打卡开关：0关闭 1开启")
    private Integer wifiPunchFlag;

    @ApiModelProperty("当前版本号")
    private Integer versionNo;

    @ApiModelProperty("删除标志：0正常 1已删除")
    private Integer deleteFlag;

    @FieldName("备注")
    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("修改时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    // ---------- 子表明细 ----------

    @FieldName("需要打卡人员范围模式")
    @HrAttLogValue(options = {"1=全部", "2=自定义范围", "3=无"})
    @ApiModelProperty("需要打卡人员范围模式：1全部 2自定义范围 3无")
    private Integer needPunchScopeMode;

    @FieldName("无需打卡人员范围模式")
    @HrAttLogValue(options = {"1=全部", "2=自定义范围", "3=无"})
    @ApiModelProperty("无需打卡人员范围模式：1全部 2自定义范围 3无")
    private Integer noPunchScopeMode;

    @FieldName("需要打卡人员范围")
    @ApiModelProperty("需要打卡人员范围明细（自定义范围时非空）")
    private List<HrAttGroupScopeVo> needPunchScope;

    @FieldName("无需打卡人员范围")
    @ApiModelProperty("无需打卡人员范围明细（自定义范围时非空）")
    private List<HrAttGroupScopeVo> noPunchScope;


    @FieldName("工作周列表")
    @ApiModelProperty("工作周列表")
    private List<HrAttGroupWorkdayRespVo> workdays;

    @FieldName("特殊日期列表")
    @ApiModelProperty("特殊日期列表")
    private List<HrAttGroupSpecialDateRespVo> specialDates;

    @FieldName("考勤地点")
    @ApiModelProperty("地点引用列表")
    private List<HrAttGroupPlaceRespVo> places;

    @FieldName("Wi-Fi")
    @ApiModelProperty("Wi-Fi引用列表")
    private List<HrAttGroupWifiRespVo> wifis;
    /**
     * 本次管理视图的不可变组版本，不作为稳定主档ID。
     */
    @ApiModelProperty("管理视图组版本ID")
    private Long groupVersionId;

    /**
     * 组内内容修订号。
     */
    @ApiModelProperty("组内容版本号")
    private Long groupVersionNo;

    /**
     * 管理视图的生效日期，可能是次日，不代表今天运行版本。
     */
    @ApiModelProperty("本配置生效业务日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private LocalDate effectiveBusinessDate;

    /**
     * 是否存在尚未生效的次日配置；按上海业务日期判断，到达生效日自动为false。
     */
    @FieldName("生效方式")
    @HrAttLogValue(options = {"true=次日生效", "false=立即生效"})
    @ApiModelProperty("是否含有尚未生效的次日配置：true是 false否")
    private Boolean hasNextDayConfig;
}
