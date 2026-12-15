package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.annotation.attendance.HrAttLogValue;
import com.huake.erp.model.base.annotation.FieldName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 加班规则详情响应（含适用范围、三类日期规则、额度规则）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@ApiModel("加班规则详情响应")
public class HrAttOvertimeRuleDetailRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("版本号（并发 CAS 防覆盖凭据，修改时回传）")
    private Integer versionNo;

    @FieldName("规则名称")
    @ApiModelProperty("规则名称")
    private String ruleName;

    @FieldName("负责人")
    @ApiModelProperty("负责人用户ID")
    private Long ownerUserId;

    @FieldName("可提交最早时间")
    @HrAttLogValue(options = {"1=不限制", "2=最早需在开始前N天内"})
    @ApiModelProperty("可提交最早时间：1不限制 2最早需在开始前N天内")
    private Integer applyEarliestType;

    @FieldName("最早提交天数N")
    @ApiModelProperty("最早提交天数N")
    @HrAttLogValue(unit = "天")
    private Integer applyEarliestDays;

    @FieldName("可提交最晚时间")
    @HrAttLogValue(options = {"1=不限制", "2=开始前N天前", "3=结束后N天内"})
    @ApiModelProperty("可提交最晚时间：1不限制 2开始前N天前 3结束后N天内")
    private Integer applyLatestType;

    @FieldName("最晚提交天数N")
    @ApiModelProperty("最晚提交天数N")
    @HrAttLogValue(unit = "天")
    private Integer applyLatestDays;

    @FieldName("最大跨天（天）")
    @ApiModelProperty("最大跨天（天）")
    @HrAttLogValue(unit = "天")
    private Integer maxSpanDays;

    @FieldName("最大跨时（小时）")
    @ApiModelProperty("最大跨时（小时），0.5~168，步长 0.5，默认 24")
    @HrAttLogValue(unit = "小时")
    private BigDecimal maxSpanHours;

    @FieldName("全公司默认规则")
    @HrAttLogValue(options = {"1=是", "2=否"})
    @ApiModelProperty("是否全公司默认规则：1是 2否")
    private Integer isDefault;

    @FieldName("适用范围列表")
    @ApiModelProperty("适用范围列表")
    private List<ScopeRespVo> scopes;

    @FieldName("日期类型规则")
    @ApiModelProperty("日期类型规则列表（3条）")
    private List<DateRuleRespVo> dateRules;

    @FieldName("额度规则列表")
    @ApiModelProperty("额度规则列表")
    private List<QuotaRespVo> quotas;

    /**
     * 适用范围响应（对象名称由查询时实时关联带出，不落快照）。
     */
    @Getter
    @Setter
    @ApiModel("加班规则适用范围响应")
    public static class ScopeRespVo {
        @FieldName("对象类型")
        @HrAttLogValue(options = {"1=部门", "2=人员"})
        @ApiModelProperty("对象类型：1部门 2人员")
        private Integer objectType;
        @FieldName("适用对象")
        @ApiModelProperty("对象ID：部门存部门ID，人员存员工档案ID")
        private Long objectId;
        @FieldName("对象名称")
        @ApiModelProperty("对象名称（联查 sys_dept / sys_user 实时返回，不存快照）")
        private String objectName;
    }

    /**
     * 日期类型规则响应。
     */
    @Getter
    @Setter
    @ApiModel("加班日期类型规则响应")
    public static class DateRuleRespVo {
        @FieldName("日期类型")
        @HrAttLogValue(options = {"1=工作日", "2=休息日", "3=节假日"})
        @ApiModelProperty("日期类型：1工作日 2休息日 3节假日")
        private Integer dateType;
        @FieldName("是否允许加班")
        @HrAttLogValue(options = {"0=否", "1=是"})
        @ApiModelProperty("是否允许加班：0否 1是")
        private Integer allowFlag;
        @FieldName("计算方式")
        @HrAttLogValue(options = {"1=按申请时长", "2=按打卡和申请时段交集", "3=按打卡时长"})
        @ApiModelProperty("计算方式：1按申请时长 2按打卡和申请时段交集 3按打卡时长")
        private Integer calcType;
        @FieldName("允许上班前时段")
        @HrAttLogValue(options = {"0=否", "1=是"})
        @ApiModelProperty("允许上班前时段")
        private Integer allowBeforeWorkFlag;
        @FieldName("允许班次内休息时段")
        @HrAttLogValue(options = {"0=否", "1=是"})
        @ApiModelProperty("允许班次内休息时段")
        private Integer allowRestSegmentFlag;
        @FieldName("允许下班后时段")
        @HrAttLogValue(options = {"0=否", "1=是"})
        @ApiModelProperty("允许下班后时段")
        private Integer allowAfterWorkFlag;
        @FieldName("上班前N分钟不计加班")
        @ApiModelProperty("上班前N分钟不计加班")
        @HrAttLogValue(unit = "分钟")
        private Integer beforeWorkIgnoreMinutes;
        @FieldName("下班后N分钟不计加班")
        @ApiModelProperty("下班后N分钟不计加班")
        @HrAttLogValue(unit = "分钟")
        private Integer afterWorkIgnoreMinutes;
        @FieldName("取整方式")
        @HrAttLogValue(options = {"1=向下", "2=向上", "3=四舍五入"})
        @ApiModelProperty("取整方式：1向下 2向上 3四舍五入")
        private Integer roundMode;
        @FieldName("加班时长单位")
        @HrAttLogValue(options = {"1=天", "3=小时"})
        @ApiModelProperty("加班时长单位：1天（按1天取整）3小时（按0.5小时取整）")
        private Integer durationUnit;
        @FieldName("班次日时长（小时）")
        @ApiModelProperty("班次日时长（小时），1~24，步长 0.5")
        @HrAttLogValue(unit = "小时")
        private BigDecimal dayHours;
        @FieldName("最小加班时长限制")
        @HrAttLogValue(options = {"0=否", "1=是"})
        @ApiModelProperty("最小加班时长限制")
        private Integer minLimitFlag;
        @FieldName("上班前段最小值（小时）")
        @ApiModelProperty("上班前段最小值（小时），0.5~24，步长 0.5")
        @HrAttLogValue(unit = "小时")
        private BigDecimal minBeforeWorkHours;
        @FieldName("班次内休息段最小值（小时）")
        @ApiModelProperty("班次内休息段最小值（小时），0.5~24，步长 0.5")
        @HrAttLogValue(unit = "小时")
        private BigDecimal minRestHours;
        @FieldName("下班后段最小值（小时）")
        @ApiModelProperty("下班后段最小值（小时），0.5~24，步长 0.5")
        @HrAttLogValue(unit = "小时")
        private BigDecimal minAfterWorkHours;
        @FieldName("单日总最小值（小时）")
        @ApiModelProperty("单日总最小值（小时），0.5~24，步长 0.5")
        @HrAttLogValue(unit = "小时")
        private BigDecimal minTotalHours;
        @FieldName("扣除休息时间")
        @HrAttLogValue(options = {"1=不扣除", "2=固定休息时段"})
        @ApiModelProperty("扣除休息时间：1不扣除 2固定休息时段")
        private Integer restDeductType;
        @FieldName("结算方式")
        @HrAttLogValue(options = {"1=加班费", "2=转调休", "3=员工选择", "4=仅记录"})
        @ApiModelProperty("结算方式：1加班费 2转调休 3员工选择 4仅记录")
        private Integer settleType;
        @FieldName("转调休假期")
        @ApiModelProperty("转调休目标假期类型ID（hr_att_leave_type.id）")
        private Long compLeaveTypeId;
        @FieldName("换算比例")
        @ApiModelProperty("换算比例")
        @HrAttLogValue(unit = "倍")
        private BigDecimal compRatio;
        @FieldName("固定休息时段列表")
        @ApiModelProperty("固定休息时段列表")
        private List<RestRespVo> rests;
    }

    /**
     * 固定休息时段响应。
     */
    @Getter
    @Setter
    @ApiModel("加班固定休息时段响应")
    public static class RestRespVo {
        @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
        @FieldName("休息开始时间")
        @ApiModelProperty("休息开始时间")
        private Date startTime;
        @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
        @FieldName("休息结束时间")
        @ApiModelProperty("休息结束时间")
        private Date endTime;
        @FieldName("结束跨日")
        @HrAttLogValue(options = {"0=否", "1=是"})
        @ApiModelProperty("结束跨日：0否 1是")
        private Integer endNextDayFlag;
    }

    /**
     * 额度规则响应。
     */
    @Getter
    @Setter
    @ApiModel("加班额度规则响应")
    public static class QuotaRespVo {
        @FieldName("适用日期类型")
        @HrAttLogValue(options = {"1=工作日", "2=休息日", "3=节假日"}, collection = true)
        @ApiModelProperty("适用日期类型，逗号分隔")
        private String dateType;
        @FieldName("累计周期")
        @HrAttLogValue(options = {"1=每日", "2=每周", "3=每月"})
        @ApiModelProperty("累计周期：1每日 2每周 3每月")
        private Integer period;
        @FieldName("上限（小时）")
        @ApiModelProperty("上限（小时），0.5~240，步长 0.5")
        @HrAttLogValue(unit = "小时")
        private BigDecimal limitHours;
        @FieldName("超额处理")
        @HrAttLogValue(options = {"1=不计入", "2=不可申请", "3=管理员提示"})
        @ApiModelProperty("超额处理：1不计入 2不可申请 3管理员提示")
        private Integer overHandle;
    }
}
