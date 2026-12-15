package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * APP 当前人员考勤规则响应。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("APP当前人员考勤规则响应")
public class HrAttPunchRuleRespVo {

    /**
     * 当前规则适用的业务日期。
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("规则适用业务日期")
    private Date applicableDate;

    /**
     * 当前业务日期类型。
     */
    @ApiModelProperty("日期类型：1工作日 2休息日 3节假日")
    private Integer dateType;

    /**
     * 当前节点或人员日采用的考勤组版本主键，不是稳定组主档ID。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

    /**
     * 当前考勤组名称。
     */
    @ApiModelProperty("考勤组名称")
    private String groupName;

    /**
     * 当前考勤组负责人姓名。
     */
    @ApiModelProperty("考勤组负责人姓名")
    private String leaderName;

    /**
     * 与考勤组列表一致的工作日/班次摘要。
     */
    @ApiModelProperty("工作日/班次摘要，取值与考勤组列表workdayShifts一致")
    private List<String> workdayShifts;

    /**
     * 当前考勤组时区。
     */
    @ApiModelProperty("考勤组时区")
    private String timezone;

    /**
     * 当前业务日期班次ID。
     */
    @ApiModelProperty("班次ID")
    private Long shiftId;

    /**
     * 当前业务日期班次名称。
     */
    @ApiModelProperty("班次名称")
    private String shiftName;

    /**
     * 当前班次全部工作时段摘要。
     */
    @ApiModelProperty("班次时段摘要")
    private String timeSummary;

    /**
     * 当前班次工作时长，单位分钟。
     */
    @ApiModelProperty("班次工作时长（分钟）")
    private Integer workMinutes;

    /**
     * 是否启用严重迟到判定。
     */
    @ApiModelProperty("启用严重迟到：0否 1是")
    private Integer severeLateFlag;

    /**
     * 严重迟到阈值，单位分钟。
     */
    @ApiModelProperty("严重迟到阈值（分钟）")
    private Integer severeLateMinutes;

    /**
     * 是否启用旷工迟到判定。
     */
    @ApiModelProperty("启用旷工迟到：0否 1是")
    private Integer absentLateFlag;

    /**
     * 旷工迟到阈值，单位分钟。
     */
    @ApiModelProperty("旷工迟到阈值（分钟）")
    private Integer absentLateMinutes;

    /**
     * 当前班次工作时段，休息时段挂在对应工作段的 rests 集合中。
     */
    @ApiModelProperty("当天班次工作时段，最多三段；休息时段放在对应工作段rests集合")
    private List<HrAttPunchRuleTimeRespVo> timeSegments;

    /**
     * 是否开启GPS打卡。
     */
    @ApiModelProperty("GPS打卡开关：0关闭 1开启")
    private Integer gpsPunchFlag;

    /**
     * 是否开启Wi-Fi打卡。
     */
    @ApiModelProperty("Wi-Fi打卡开关：0关闭 1开启")
    private Integer wifiPunchFlag;

    /**
     * 是否允许外勤打卡。
     */
    @ApiModelProperty("允许外勤打卡：0否 1是")
    private Integer fieldPunchFlag;

    /**
     * 外勤打卡是否要求填写备注。
     */
    @ApiModelProperty("外勤需填写备注：0否 1是")
    private Integer fieldRemarkFlag;

    /**
     * 外勤打卡是否要求现场拍照。
     */
    @ApiModelProperty("外勤需现场拍照：0否 1是")
    private Integer fieldPhotoFlag;

    /**
     * 外勤打卡是否需要审批。
     */
    @ApiModelProperty("外勤需审批：0否 1是")
    private Integer fieldApprovalFlag;

    /**
     * 当前考勤组完整地点配置。
     */
    @ApiModelProperty("考勤地点，仅返回名称、详细地址和有效范围")
    private List<HrAttPunchRulePlaceRespVo> places;

    /**
     * 当前考勤组Wi-Fi名称，不包含BSSID。
     */
    @ApiModelProperty("考勤Wi-Fi名称，不返回BSSID")
    private List<String> wifis;

    /**
     * 外出期间打卡方式。
     */
    @ApiModelProperty("外出期间打卡方式：1无需打卡 2需上下班打卡 3需外出开始前或结束后打卡")
    private Integer outPunchMode;

    /**
     * 班次中间外出是否要求边界打卡。
     */
    @ApiModelProperty("班次中间外出开始前和结束后均需打卡：0否 1是")
    private Integer outMidShiftFlag;

    /**
     * 出差期间打卡方式。
     */
    @ApiModelProperty("出差期间打卡方式：1无需打卡 2需上下班打卡 3需出差开始前或结束后打卡")
    private Integer travelPunchMode;

    /**
     * 请假期间打卡方式。
     */
    @ApiModelProperty("请假期间打卡方式：1无需打卡 2需请假开始前或结束后打卡")
    private Integer leavePunchMode;

    /**
     * 班次中间请假是否要求边界打卡。
     */
    @ApiModelProperty("班次中间请假开始前和结束后均需打卡：0否 1是")
    private Integer leaveMidShiftFlag;

    /**
     * 是否允许补卡。
     */
    @ApiModelProperty("允许补卡：0否 1是")
    private Integer patchAllowFlag;

    /**
     * 允许补卡的节点结果类型。
     */
    @ApiModelProperty("可补类型，逗号分隔：1缺卡 2迟到 3早退 4正常")
    private String patchType;

    /**
     * 可申请补卡的过去自然日范围。
     */
    @ApiModelProperty("可申请过去N个自然日内补卡，0表示仅当天")
    private Integer patchLimitDays;

    /**
     * 是否限制每自然月补卡次数。
     */
    @ApiModelProperty("限制每自然月补卡次数：0否 1是")
    private Integer patchTimesLimitFlag;

    /**
     * 每人每自然月补卡次数上限。
     */
    @ApiModelProperty("每人每自然月补卡次数上限")
    private Integer patchTimesPerMonth;
}
