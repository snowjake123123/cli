package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 不可变班次内容版本，生效日期由引用它的考勤组版本控制。
 *
 * @author lwk
 * @since 2026-10-19
 */
@Getter
@Setter
@TableName("hr_att_shift_version")
@ApiModel("行政考勤班次版本")
public class HrAttShiftVersion implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID。
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 稳定班次主档ID。
     */
    @ApiModelProperty("稳定班次ID")
    private Long shiftId;

    // ---------- 业务字段（参与操作日志 diff） ----------

    /**
     * 日期类型：1工作日 2休息日。
     */
    @FieldName("日期类型")
    @HrAttLogValue(options = {"1=工作日", "2=休息日"})
    @ApiModelProperty("日期类型：1工作日 2休息日")
    private Integer dateType;

    /**
     * 班次类型：1固定时间班次 2弹性时间班次。
     */
    @FieldName("班次类型")
    @HrAttLogValue(options = {"1=固定时间班次", "2=弹性时间班次"})
    @ApiModelProperty("班次类型：1固定时间班次 2弹性时间班次")
    private Integer shiftType;

    /**
     * 设置工作时段内休息：0否 1是，随主表回显供前端联动休息时段子表。
     */
    @FieldName("设置工作时段内休息")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("设置工作时段内休息：0否 1是，随主表回显供前端联动休息时段子表")
    private Integer restInWorkFlag;

    /**
     * 晚走次日晚到：0否 1是，随主表回显供前端联动晚走晚到规则子表。
     */
    @FieldName("晚走次日晚到")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("晚走次日晚到：0否 1是，随主表回显供前端联动晚走晚到规则子表")
    private Integer lateStayFlag;

    /**
     * 工作时长（分钟），各上班时段合计－不计入工作时长的休息。
     */
    @FieldName("工作时长")
    @ApiModelProperty("工作时长（分钟），各上班时段合计－不计入工作时长的休息")
    private Integer workMinutes;

    /**
     * 时间段摘要，格式如 09:00-18:00，由保存/修改时组装，列表直接读取。
     */
    @FieldName("时间段摘要")
    @ApiModelProperty("时间段摘要，格式如 09:00-18:00，由保存/修改时组装，列表直接读取")
    private String timeSummary;

    /**
     * 启用严重迟到：0否 1是。
     */
    @FieldName("启用严重迟到")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("启用严重迟到：0否 1是")
    private Integer severeLateFlag;

    /**
     * 严重迟到阈值（分钟），1~240。
     */
    @FieldName("严重迟到阈值")
    @ApiModelProperty("严重迟到阈值（分钟），1~240")
    private Integer severeLateMinutes;

    /**
     * 启用旷工迟到：0否 1是。
     */
    @FieldName("启用旷工迟到")
    @HrAttLogValue(options = {"0=否", "1=是"})
    @ApiModelProperty("启用旷工迟到：0否 1是")
    private Integer absentLateFlag;

    /**
     * 旷工迟到阈值（分钟），1~360。
     */
    @FieldName("旷工迟到阈值")
    @ApiModelProperty("旷工迟到阈值（分钟），1~360")
    private Integer absentLateMinutes;

    /**
     * 弹性：上班最多可晚到（分钟），0~480，弹性班次专用。
     */
    @FieldName("弹性上班最多可晚到")
    @ApiModelProperty("弹性：上班最多可晚到（分钟），0~480，弹性班次专用")
    private Integer flexLateMinutes;

    /**
     * 弹性：下班最多可早走（分钟），0~480，弹性班次专用。
     */
    @FieldName("弹性下班最多可早走")
    @ApiModelProperty("弹性：下班最多可早走（分钟），0~480，弹性班次专用")
    private Integer flexEarlyMinutes;

    // ---------- 版本与系统字段（不参与 diff） ----------

    /**
     * 班次内单调递增内容修订，不作为主档保存CAS。
     */
    @ApiModelProperty("班次内容版本号")
    private Long shiftVersionNo;

    // ---------- 审计与隔离 ----------

    /**
     * 创建人ID。
     */
    @ApiModelProperty("创建人ID")
    private Long createBy;

    /**
     * 创建时间。
     */
    @ApiModelProperty("创建时间")
    private Date createTime;

    /**
     * 修改人ID。
     */
    @ApiModelProperty("修改人ID")
    private Long updateBy;

    /**
     * 修改时间。
     */
    @ApiModelProperty("修改时间")
    private Date updateTime;

    /**
     * 组织ID。
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 租户ID。
     */
    @ApiModelProperty("租户ID")
    private Long tenantId;
}
