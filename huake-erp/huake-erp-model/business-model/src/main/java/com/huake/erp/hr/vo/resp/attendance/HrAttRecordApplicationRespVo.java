package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import java.math.BigDecimal;
import java.util.Date;
import lombok.Getter;
import lombok.Setter;

/**
 * 指定业务日申请查询行，仅供Mapper和服务端分组换算，不作为接口明细返回。
 *
 * @author lwk
 * @since 2026-10-16
 */
@Getter
@Setter
@ApiModel("考勤日申请内部查询行")
public class HrAttRecordApplicationRespVo {

    /**
     * 申请ID。
     */
    @ApiModelProperty("申请ID")
    private Long applyId;

    /**
     * 申请类型：1请假 2外出 3出差 4加班。
     */
    @ApiModelProperty("申请类型：1请假 2外出 3出差 4加班")
    private Integer applyType;

    /**
     * 申请实际开始时间，上海时区。
     */
    @ApiModelProperty("申请实际开始时间，上海时区")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    /**
     * 申请实际结束时间，上海时区。
     */
    @ApiModelProperty("申请实际结束时间，上海时区")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    /**
     * 请假假期类型ID，其他类型为空。
     */
    @ApiModelProperty("请假假期类型ID，其他类型为空")
    private Long leaveTypeId;

    /**
     * 申请保存的假期名称快照。
     */
    @ApiModelProperty("申请保存的假期名称快照")
    private String leaveTypeName;

    /**
     * 该业务日申请贡献分钟数，缺少可靠依据时为空。
     */
    @ApiModelProperty("该业务日申请贡献分钟数，缺少可靠依据时为空")
    private Integer durationMinutes;

    /**
     * 按单位快照换算的该日请假天数或按行程片段计算的该日出差天数。
     */
    @ApiModelProperty("该日请假或出差天数，小时制或依据不全时为空")
    private BigDecimal durationDays;

    /**
     * 提交时请假单位快照，仅供换算。
     */
    @ApiModelProperty("提交时请假单位快照，仅供换算")
    @JsonIgnore
    private Integer durationUnit;

    /**
     * 提交时一天分钟快照，仅供换算。
     */
    @ApiModelProperty("提交时一天分钟快照，仅供换算")
    @JsonIgnore
    private Integer unitMinutes;

    /**
     * 固化有效加班分钟，仅供单业务日显示。
     */
    @ApiModelProperty("固化有效加班分钟，仅供单业务日显示")
    @JsonIgnore
    private Integer approvedMinutes;
    /**
     * 申请来源，仅用于阻止导入历史进入原生日时长计算。
     */
    @JsonIgnore
    private Integer source;
    /**
     * 外部整单时长原文，不按当前班次重新换算。
     */
    @JsonIgnore
    private String sourceDurationText;
}
