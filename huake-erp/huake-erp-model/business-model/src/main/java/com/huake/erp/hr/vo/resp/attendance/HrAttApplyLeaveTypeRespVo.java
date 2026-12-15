package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 当前申请人适用的假期类型。
 *
 * @author xiaokang
 * @since 2026-09-22
 */
@Getter
@Setter
@ApiModel("适用假期类型")
public class HrAttApplyLeaveTypeRespVo {

    @ApiModelProperty("假期类型ID")
    private Long leaveTypeId;

    @ApiModelProperty("假期使用规则版本号")
    private Integer versionNo;

    @ApiModelProperty("假期名称")
    private String leaveName;

    @ApiModelProperty("假期模板类型：1普通假 2年假 3产假 4产检假 5调休假")
    private Integer templateType;

    @ApiModelProperty("请假时长单位：1天 2半天 3小时")
    private Integer durationUnit;

    @ApiModelProperty("一天换算分钟数")
    private Integer unitMinutes;

    @ApiModelProperty("是否限额：0否 1是")
    private Integer limitFlag;

    @ApiModelProperty("最短请假时长（单位跟随假期时长单位）")
    private BigDecimal minDuration;

    @ApiModelProperty("最长请假时长（单位跟随假期时长单位）")
    private BigDecimal maxDuration;

    @ApiModelProperty("是否需要上传证明：1无需上传 2必须上传")
    private Integer proofRequired;

    @ApiModelProperty("计入请假的日期类型，逗号分隔：1工作日 2休息日 3节假日")
    private String countDateType;

    @ApiModelProperty("单次最小时长模式：1不限制 2固定额度")
    private Integer minDurationMode;

    @ApiModelProperty("单次最大时长模式：1不限制 2固定额度")
    private Integer maxDurationMode;

    @ApiModelProperty("累计时长限制：0不限制 1限制")
    private Integer cumulativeLimitFlag;

    @ApiModelProperty("累计周期：1每年 2每月")
    private Integer cumulativePeriod;

    @ApiModelProperty("累计上限（天）")
    private Integer cumulativeDays;

    @ApiModelProperty("提交时限类型：1不限制 2开始前N天 3结束后N天")
    private Integer submitLimitType;

    @ApiModelProperty("提交时限天数")
    private Integer submitLimitDays;

    @ApiModelProperty("资格限制：1在职即可申请 2入职满3个月 3转正后可申请")
    private Integer qualification;

    @ApiModelProperty("适用范围：1全部人员 2自定义范围")
    private Integer scopeType;

    @ApiModelProperty("是否要求工作交接人：1是")
    private Integer handoverRequired;
}
