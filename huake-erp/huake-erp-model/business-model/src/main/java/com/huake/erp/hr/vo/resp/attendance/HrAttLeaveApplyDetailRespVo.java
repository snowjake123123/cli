package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 请假申请差异详情响应。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel(value = "HrAttLeaveApplyDetailRespVo", description = "请假申请差异详情响应")
public class HrAttLeaveApplyDetailRespVo {

    @ApiModelProperty("假期类型ID")
    private Long leaveTypeId;

    @ApiModelProperty("选择假期类型时读取的规则版本号")
    private Integer versionNo;

    @ApiModelProperty("假期名称快照")
    private String leaveTypeName;

    @ApiModelProperty("假期模板类型：1普通假 2年假 3产假 4产检假 5调休假")
    private Integer templateType;

    @ApiModelProperty("一天换算分钟数")
    private Integer unitMinutes;

    @ApiModelProperty("时长单位：1天 2半天 3小时")
    private Integer durationUnit;

    @ApiModelProperty("请假时长展示快照；半天制按天显示，例如2天、0.5天或4小时")
    private String durationText;

    @ApiModelProperty("半天制开始时段：1上午 2下午；天制/小时制为空")
    private Integer startTimeType;

    @ApiModelProperty("半天制结束时段：1上午 2下午；天制/小时制为空")
    private Integer endTimeType;

    @ApiModelProperty("生育情况")
    private Integer fertilityStatus;

    @ApiModelProperty("预产期，仅产假正常生产场景必填，产检假不要求")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectedDeliveryDate;

    @ApiModelProperty("实际生产日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualDeliveryDate;

    @ApiModelProperty("是否难产")
    private Integer dystociaFlag;

    @ApiModelProperty("胎儿数量")
    private Integer babyCount;

    @ApiModelProperty("是否满4个月流产 1是 0否")
    private Integer miscarriage4monthFlag;

    @ApiModelProperty("怀孕月份（正整数），产检假由前端填写并保存")
    private Integer pregnancyMonth;

    @ApiModelProperty("工作交接人")
    private List<HrAttApplyPersonRespVo> handovers;

    @ApiModelProperty("工作时段覆盖快照")
    private List<HrAttLeaveCoverRespVo> covers;
}
