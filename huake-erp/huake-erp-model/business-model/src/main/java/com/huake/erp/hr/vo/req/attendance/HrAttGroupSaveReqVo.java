package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Null;
import javax.validation.constraints.Size;
import java.util.Date;
import java.util.List;

/**
 * 考勤组保存请求（新增/修改共用，按 InsertGroup/UpdateGroup 分组校验）。
 *
 * @author lwk
 * @since 2026-09-04
 */
@Getter
@Setter
@ApiModel("考勤组保存请求")
public class HrAttGroupSaveReqVo {

    @Null(groups = InsertGroup.class, message = "{Null.HrAttGroupSaveReqVo.id}")
    @NotNull(groups = UpdateGroup.class, message = "{NotNull.HrAttGroupSaveReqVo.id}")
    @ApiModelProperty("主键ID（修改时必填，新增不传）")
    private Long id;

    @ApiModelProperty("打开页面时的主表版本号，修改时用于并发校验")
    private Integer versionNo;

    @NotBlank(message = "{NotBlank.HrAttGroupSaveReqVo.groupName}")
    @Size(min = 1, max = 20, message = "{Size.HrAttGroupSaveReqVo.groupName}")
    @ApiModelProperty("考勤组名称")
    private String groupName;

    @NotNull(message = "{NotNull.HrAttGroupSaveReqVo.leaderUserId}")
    @ApiModelProperty("负责人用户ID")
    private Long leaderUserId;

    @NotNull(message = "{NotNull.HrAttGroupSaveReqVo.attType}")
    @ApiModelProperty("考勤类型：1固定班制 2排班制 3自由班制")
    private Integer attType;

    @ApiModelProperty("GPS打卡开关：0关闭 1开启（独立于Wi-Fi开关，关闭仅保留地点列表）")
    private Integer gpsPunchFlag;

    @ApiModelProperty("Wi-Fi打卡开关：0关闭 1开启（独立于GPS开关，关闭仅保留Wi-Fi列表）")
    private Integer wifiPunchFlag;

    @ApiModelProperty("快捷班次ID（hr_att_shift.id）")
    private Long quickShiftId;

    @ApiModelProperty("按法定节假日自动排休：0否 1是")
    private Integer autoHolidayRestFlag;

    @ApiModelProperty("允许外勤打卡：0否 1是")
    private Integer fieldPunchFlag;

    @ApiModelProperty("外勤打卡需审批：0否 1是")
    private Integer fieldApprovalFlag;

    @ApiModelProperty("外勤打卡需填写备注：0否 1是")
    private Integer fieldRemarkFlag;

    @ApiModelProperty("外勤打卡需拍照：0否 1是")
    private Integer fieldPhotoFlag;

    @ApiModelProperty("外出期间打卡方式：1无需打卡 2需上下班打卡 3需外出开始前或结束后打卡")
    private Integer outPunchMode;

    @ApiModelProperty("班次中间外出，开始前和结束后均需打卡：0否 1是")
    private Integer outMidShiftFlag;

    @ApiModelProperty("外出早走阈值（分钟）")
    private Integer outEarlyMinutes;

    @ApiModelProperty("外出早走缺卡阈值（分钟）")
    private Integer outEarlyAbsentMinutes;

    @ApiModelProperty("外出晚到阈值（分钟）")
    private Integer outLateMinutes;

    @ApiModelProperty("外出晚到缺卡阈值（分钟）")
    private Integer outLateAbsentMinutes;

    @ApiModelProperty("出差期间打卡方式：1无需打卡 2需上下班打卡 3需出差开始前或结束后打卡")
    private Integer travelPunchMode;

    @ApiModelProperty("出差早走阈值（分钟）")
    private Integer travelEarlyMinutes;

    @ApiModelProperty("出差早走缺卡阈值（分钟）")
    private Integer travelEarlyAbsentMinutes;

    @ApiModelProperty("出差晚到阈值（分钟）")
    private Integer travelLateMinutes;

    @ApiModelProperty("出差晚到缺卡阈值（分钟）")
    private Integer travelLateAbsentMinutes;

    @ApiModelProperty("请假期间打卡方式：1无需打卡 2需请假开始前或结束后打卡")
    private Integer leavePunchMode;

    @ApiModelProperty("班次中间请假，开始前和结束后均需打卡：0否 1是")
    private Integer leaveMidShiftFlag;

    @ApiModelProperty("请假早走阈值（分钟）")
    private Integer leaveEarlyMinutes;

    @ApiModelProperty("请假早走缺卡阈值（分钟）")
    private Integer leaveEarlyAbsentMinutes;

    @ApiModelProperty("请假晚到阈值（分钟）")
    private Integer leaveLateMinutes;

    @ApiModelProperty("请假晚到缺卡阈值（分钟）")
    private Integer leaveLateAbsentMinutes;

    @ApiModelProperty("休息日打卡需审批：0否 1是")
    private Integer restApprovalFlag;

    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("休息日打卡业务日起点（HH:mm）")
    private Date restDayStartTime;

    @ApiModelProperty("休息日普通打卡是否算出勤：0否 1是")
    private Integer restAttendanceFlag;

    @ApiModelProperty("允许补卡：0否 1是")
    private Integer patchAllowFlag;

    @ApiModelProperty("可补类型JSON数组：[1缺卡 2迟到 3早退 4正常]")
    private String patchType;

    @ApiModelProperty("限制补卡时间：0否 1是")
    private Integer patchDayLimitFlag;

    @ApiModelProperty("可申请过去N天内的补卡")
    private Integer patchLimitDays;

    @ApiModelProperty("迟到补卡限制时间（分钟）")
    private Integer latePatchLimitMinutes;

    @ApiModelProperty("早退补卡限制时间（分钟）")
    private Integer earlyPatchLimitMinutes;

    @ApiModelProperty("限制补卡次数：0否 1是")
    private Integer patchTimesLimitFlag;

    @ApiModelProperty("每人每自然月补卡次数上限")
    private Integer patchTimesPerMonth;

    @ApiModelProperty("入职日上班无需打卡：0否 1是")
    private Integer entryOnExemptFlag;

    @ApiModelProperty("入职日下班无需打卡：0否 1是")
    private Integer entryOffExemptFlag;

    @ApiModelProperty("离职日上班无需打卡：0否 1是")
    private Integer dimissionOnExemptFlag;

    @ApiModelProperty("离职日下班无需打卡：0否 1是")
    private Integer dimissionOffExemptFlag;

    @ApiModelProperty("允许员工查看个人考勤规则：0否 1是")
    private Integer viewRuleFlag;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("生效方式：1立即生效 2次日生效")
    @NotNull(message = "{NotNull.HrAttGroupSaveReqVo.effectiveType}")
    private Integer effectiveType;

    // ---------- 子表明细（@Valid 级联校验子 VO 上的 @NotNull 等约束） ----------

    @ApiModelProperty("需要打卡人员范围模式：1全部 2自定义范围 3无")
    private Integer needPunchScopeMode;

    @ApiModelProperty("无需打卡人员范围模式：1全部 2自定义范围 3无")
    private Integer noPunchScopeMode;

    @Valid
    @ApiModelProperty("需要打卡人员范围明细（自定义范围时非空）")
    private List<HrAttGroupScopeItemReqVo> needPunchScope;

    @Valid
    @ApiModelProperty("无需打卡人员范围明细（自定义范围时非空）")
    private List<HrAttGroupScopeItemReqVo> noPunchScope;

    /**
     * 周一至周日各一条工作周配置，休息日也需提交，工作日必须选择班次。
     */
    @ApiModelProperty("工作周配置：固定7条，周一至周日各1条；休息日也必须提交，工作日必须选择班次")
    @NotNull(message = "{NotNull.HrAttGroupSaveReqVo.workdays}")
    @Size(min = 7, max = 7, message = "{Size.HrAttGroupSaveReqVo.workdays}")
    private List<HrAttGroupWorkdayReqVo> workdays;

    @Valid
    @ApiModelProperty("特殊日期列表")
    private List<HrAttGroupSpecialDateReqVo> specialDates;

    @Valid
    @ApiModelProperty("地点引用列表")
    private List<HrAttGroupPlaceReqVo> places;

    @Valid
    @ApiModelProperty("Wi-Fi引用列表")
    private List<HrAttGroupWifiReqVo> wifis;

    @Valid
    @ApiModelProperty("冲突检测预览时回传的冲突组版本快照（保存时校验冲突组是否已被他人修改，无冲突时可不传）")
    private List<HrAttGroupVersionSnapshotVo> conflictSnapshots;
}
