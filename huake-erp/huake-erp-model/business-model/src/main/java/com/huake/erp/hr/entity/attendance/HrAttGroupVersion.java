package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.hr.typehandler.HrAttLocalTimeTypeHandler;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Date;

/**
 * 考勤组按日期生效的不可变完整配置，包含当前、历史和未来版本。
 *
 * @author lwk
 * @since 2026-10-14
 */
@Getter
@Setter
@TableName(value = "hr_att_group_version", autoResultMap = true)
@ApiModel("考勤组已生效配置快照")
public class HrAttGroupVersion implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 组生效快照雪花主键，被引用时字段名为 group_version_id。
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("组生效快照雪花主键")
    private Long id;

    /**
     * 稳定考勤组ID，不随物理行变化，不改成快照ID。
     */
    @ApiModelProperty("稳定考勤组ID")
    private Long groupId;

    /**
     * 组内单调递增生效修订号。
     *
     * <p>与主档保存 CAS {@code hr_att_group.version_no}、结果乐观锁
     * {@code hr_att_day_result.version} 三者互不等义（方案 3.0）。</p>
     */
    @ApiModelProperty("组内单调递增生效修订号")
    private Long groupVersionNo;

    /**
     * 生效业务日期（Asia/Shanghai），当天立即生效覆盖整个业务日。
     */
    @ApiModelProperty("生效业务日期，Asia/Shanghai，按整业务日生效")
    private LocalDate effectiveBusinessDate;


    /**
     * 负责人用户ID，仅一人。
     */
    @ApiModelProperty("负责人用户ID，仅一人")
    private Long leaderUserId;

    /**
     * 关联用户表查询的负责人当前姓名，仅用于展示，不属于版本持久化配置。
     */
    @ApiModelProperty("负责人当前姓名，非持久化展示字段")
    @TableField(exist = false)
    private String leaderName;

    /**
     * 考勤类型：1固定班制 2排班制 3自由班制。
     */
    @ApiModelProperty("考勤类型：1固定班制 2排班制 3自由班制")
    private Integer attType;

    /**
     * 允许外勤打卡：0否 1是。
     */
    @ApiModelProperty("允许外勤打卡：0否 1是")
    private Integer fieldPunchFlag;

    /**
     * 外勤打卡需审批：0否 1是。
     */
    @ApiModelProperty("外勤打卡需审批：0否 1是")
    private Integer fieldApprovalFlag;

    /**
     * 外勤打卡需填写备注：0否 1是。
     */
    @ApiModelProperty("外勤打卡需填写备注：0否 1是")
    private Integer fieldRemarkFlag;

    /**
     * 外勤打卡需拍照：0否 1是，开启后只允许现场拍摄1~9张。
     */
    @ApiModelProperty("外勤打卡需拍照：0否 1是，开启后只允许现场拍摄1~9张")
    private Integer fieldPhotoFlag;

    /**
     * 外出期间打卡方式：1无需打卡 2需上下班打卡 3需外出开始前或结束后打卡。
     */
    @ApiModelProperty("外出期间打卡方式：1无需打卡 2需上下班打卡 3需外出开始前或结束后打卡")
    private Integer outPunchMode;

    /**
     * 外出早走阈值（分钟），0表示早于审批开始即记早退。
     */
    @ApiModelProperty("外出早走阈值（分钟），0表示早于审批开始即记早退")
    private Integer outEarlyMinutes;

    /**
     * 出差期间打卡方式：1无需打卡 2需上下班打卡 3需出差开始前或结束后打卡。
     */
    @ApiModelProperty("出差期间打卡方式：1无需打卡 2需上下班打卡 3需出差开始前或结束后打卡")
    private Integer travelPunchMode;

    /**
     * 请假期间打卡方式：1无需打卡 2需请假开始前或结束后打卡。
     */
    @ApiModelProperty("请假期间打卡方式：1无需打卡 2需请假开始前或结束后打卡")
    private Integer leavePunchMode;

    /**
     * 允许补卡：0否 1是。
     */
    @ApiModelProperty("允许补卡：0否 1是")
    private Integer patchAllowFlag;

    /**
     * 可补类型，逗号分隔：[1缺卡 2迟到 3早退 4正常]，默认全选。
     */
    @ApiModelProperty("可补类型，逗号分隔：[1缺卡 2迟到 3早退 4正常]，默认全选")
    private String patchType;

    /**
     * 可申请过去N天内的补卡，0~180，0表示仅当天。
     */
    @ApiModelProperty("可申请过去N天内的补卡，0~180，0表示仅当天")
    private Integer patchLimitDays;

    /**
     * 每人每自然月补卡次数上限，1~31，每月1日00:00重置。
     */
    @ApiModelProperty("每人每自然月补卡次数上限，1~31，每月1日00:00重置")
    private Integer patchTimesPerMonth;

    /**
     * 入职日上班无需打卡：0否 1是。
     */
    @ApiModelProperty("入职日上班无需打卡：0否 1是")
    private Integer entryOnExemptFlag;

    /**
     * 离职日下班无需打卡：0否 1是。
     */
    @ApiModelProperty("离职日下班无需打卡：0否 1是")
    private Integer dimissionOffExemptFlag;

    /**
     * 允许员工查看个人考勤规则：0否 1是。
     */
    @ApiModelProperty("允许员工查看个人考勤规则：0否 1是")
    private Integer viewRuleFlag;

    /**
     * 需要打卡人员范围模式：1全部 2自定义范围 3无。
     */
    @ApiModelProperty("需要打卡人员范围模式：1全部 2自定义范围 3无")
    private Integer needPunchScopeMode;

    /**
     * 无需打卡人员范围模式：1全部 2自定义范围 3无。
     */
    @ApiModelProperty("无需打卡人员范围模式：1全部 2自定义范围 3无")
    private Integer noPunchScopeMode;

    /**
     * 备注。
     */
    @ApiModelProperty("备注")
    private String remark;

    /**
     * 时区，固定 UTC+8 只读。
     */
    @ApiModelProperty("时区，固定 UTC+8 只读")
    private String timezone;

    /**
     * 按法定节假日自动排休：0否 1是。
     */
    @ApiModelProperty("按法定节假日自动排休：0否 1是")
    private Integer autoHolidayRestFlag;

    /**
     * 班次中间外出，开始前和结束后均需打卡：0否 1是。
     */
    @ApiModelProperty("班次中间外出，开始前和结束后均需打卡：0否 1是")
    private Integer outMidShiftFlag;

    /**
     * 外出早走缺卡阈值（分钟），须≥早走阈值。
     */
    @ApiModelProperty("外出早走缺卡阈值（分钟），须≥早走阈值")
    private Integer outEarlyAbsentMinutes;

    /**
     * 外出晚到阈值（分钟），0表示晚于审批结束即记迟到。
     */
    @ApiModelProperty("外出晚到阈值（分钟），0表示晚于审批结束即记迟到")
    private Integer outLateMinutes;

    /**
     * 外出晚到缺卡阈值（分钟），须≥晚到阈值。
     */
    @ApiModelProperty("外出晚到缺卡阈值（分钟），须≥晚到阈值")
    private Integer outLateAbsentMinutes;

    /**
     * 出差早走阈值（分钟）。
     */
    @ApiModelProperty("出差早走阈值（分钟）")
    private Integer travelEarlyMinutes;

    /**
     * 出差早走缺卡阈值（分钟）。
     */
    @ApiModelProperty("出差早走缺卡阈值（分钟）")
    private Integer travelEarlyAbsentMinutes;

    /**
     * 出差晚到阈值（分钟）。
     */
    @ApiModelProperty("出差晚到阈值（分钟）")
    private Integer travelLateMinutes;

    /**
     * 出差晚到缺卡阈值（分钟）。
     */
    @ApiModelProperty("出差晚到缺卡阈值（分钟）")
    private Integer travelLateAbsentMinutes;

    /**
     * 班次中间请假，开始前和结束后均需打卡：0否 1是。
     */
    @ApiModelProperty("班次中间请假，开始前和结束后均需打卡：0否 1是")
    private Integer leaveMidShiftFlag;

    /**
     * 请假早走阈值（分钟）。
     */
    @ApiModelProperty("请假早走阈值（分钟）")
    private Integer leaveEarlyMinutes;

    /**
     * 请假早走缺卡阈值（分钟）。
     */
    @ApiModelProperty("请假早走缺卡阈值（分钟）")
    private Integer leaveEarlyAbsentMinutes;

    /**
     * 请假晚到阈值（分钟）。
     */
    @ApiModelProperty("请假晚到阈值（分钟）")
    private Integer leaveLateMinutes;

    /**
     * 请假晚到缺卡阈值（分钟）。
     */
    @ApiModelProperty("请假晚到缺卡阈值（分钟）")
    private Integer leaveLateAbsentMinutes;

    /**
     * 休息日打卡需审批：0否 1是。
     */
    @ApiModelProperty("休息日打卡需审批：0否 1是")
    private Integer restApprovalFlag;

    /**
     * 休息日打卡业务日起点（HH:mm），早于该时间的打卡归入前一业务日。
     */
    @ApiModelProperty("休息日打卡业务日起点（HH:mm），早于该时间的打卡归入前一业务日")
    @TableField(typeHandler = HrAttLocalTimeTypeHandler.class)
    private Date restDayStartTime;

    /**
     * 休息日普通打卡是否算出勤：0否 1是。
     */
    @ApiModelProperty("休息日普通打卡是否算出勤：0否 1是")
    private Integer restAttendanceFlag;

    /**
     * 限制补卡时间：0否 1是。
     */
    @ApiModelProperty("限制补卡时间：0否 1是")
    private Integer patchDayLimitFlag;

    /**
     * 迟到补卡限制时间（分钟），实际迟到时长≤该值才可补，1~480。
     */
    @ApiModelProperty("迟到补卡限制时间（分钟），实际迟到时长≤该值才可补，1~480")
    private Integer latePatchLimitMinutes;

    /**
     * 早退补卡限制时间（分钟），实际早退时长≤该值才可补，1~480。
     */
    @ApiModelProperty("早退补卡限制时间（分钟），实际早退时长≤该值才可补，1~480")
    private Integer earlyPatchLimitMinutes;

    /**
     * 限制补卡次数：0否 1是。
     */
    @ApiModelProperty("限制补卡次数：0否 1是")
    private Integer patchTimesLimitFlag;

    /**
     * 入职日下班无需打卡：0否 1是。
     */
    @ApiModelProperty("入职日下班无需打卡：0否 1是")
    private Integer entryOffExemptFlag;

    /**
     * 离职日上班无需打卡：0否 1是。
     */
    @ApiModelProperty("离职日上班无需打卡：0否 1是")
    private Integer dimissionOnExemptFlag;

    /**
     * 需要打卡人数（冗余统计列，支持列表排序，由归属裁决回写）。
     */
    @ApiModelProperty("需要打卡人数（冗余统计列，支持列表排序，由归属裁决回写）")
    private Integer needPunchCount;

    /**
     * 无需打卡人数（冗余统计列，支持列表漏斗与排序，由归属裁决回写）。
     */
    @ApiModelProperty("无需打卡人数（冗余统计列，支持列表漏斗与排序，由归属裁决回写）")
    private Integer noPunchCount;

    /**
     * GPS打卡开关：0关闭 1开启（独立于Wi-Fi开关，关闭仅保留地点列表）。
     */
    @ApiModelProperty("GPS打卡开关：0关闭 1开启（独立于Wi-Fi开关，关闭仅保留地点列表）")
    private Integer gpsPunchFlag;

    /**
     * Wi-Fi打卡开关：0关闭 1开启（独立于GPS开关，关闭仅保留Wi-Fi列表）。
     */
    @ApiModelProperty("Wi-Fi打卡开关：0关闭 1开启（独立于GPS开关，关闭仅保留Wi-Fi列表）")
    private Integer wifiPunchFlag;

    /**
     * 考勤方式（冗余列，支持列表漏斗与排序）：0未配置 1地点 2Wi-Fi 3地点+Wi-Fi。
     */
    @ApiModelProperty("考勤方式（冗余列，支持列表漏斗与排序）：0未配置 1地点 2Wi-Fi 3地点+Wi-Fi")
    private Integer punchMode;

    /**
     * 调休工作日兜底的明确班次版本。
     */
    @ApiModelProperty("快捷班次版本ID")
    private Long quickShiftVersionId;

    /**
     * 取消标志：0正常，1取消；取消不删除版本内容。
     */
    @ApiModelProperty("取消标志：0正常 1取消")
    private Integer cancelFlag;

    /**
     * 删除标志：0保留，1删除；历史生效行不执行普通删除。
     */
    @ApiModelProperty("删除标志：0保留，1删除；历史生效行不普通删除")
    private Integer deleteFlag;

    /**
     * 创建人用户ID。
     */
    @ApiModelProperty("创建人用户ID")
    private Long createBy;

    /**
     * 创建时间。
     */
    @ApiModelProperty("创建时间")
    private Date createTime;

    /**
     * 最近维护人用户ID。
     */
    @ApiModelProperty("最近维护人用户ID")
    private Long updateBy;

    /**
     * 最近维护时间。
     */
    @ApiModelProperty("最近维护时间")
    private Date updateTime;

    /**
     * 所属组织ID。
     */
    @ApiModelProperty("所属组织ID")
    private Long orgId;

    /**
     * 所属租户ID。
     */
    @ApiModelProperty("所属租户ID")
    private Long tenantId;
    /**
     * 本次只读资格查询命中的用途，不持久化在组版本。
     */
    @TableField(exist = false)
    @ApiModelProperty(value = "本次查询人员用途", hidden = true)
    private Integer userScopeUsage;
}
