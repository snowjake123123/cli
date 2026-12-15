package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 班次分页列表响应。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Getter
@Setter
@ApiModel("班次分页列表响应")
public class HrAttShiftPageRespVo {

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("班次名称")
    private String shiftName;

    @ApiModelProperty("日期类型：1工作日 2休息日")
    private Integer dateType;

    @ApiModelProperty("设置工作时段内休息：0否 1是")
    private Integer restInWorkFlag;

    @ApiModelProperty("晚走次日晚到：0否 1是")
    private Integer lateStayFlag;

    @ApiModelProperty("考勤时间摘要，多段以逗号拼接（跨日段带次日标识）")
    private String timeSummary;

    @ApiModelProperty("工作时长（分钟）")
    private Integer workMinutes;

    @ApiModelProperty("工作时长文案，格式「x小时x分钟」，如 8小时0分钟、10小时30分钟")
    private String workHours;

    @ApiModelProperty("是否系统初始化默认班次：0否 1是")
    private Integer defaultFlag;

    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建人姓名，系统初始化为「系统创建」（操作人 -1）")
    private String createName;

    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;
}
