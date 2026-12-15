package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 考勤确认数据修订记录。
 *
 * @author sunxk
 * @since 2026-10-15
 */
@Getter
@Setter
@ApiModel("考勤确认数据修订记录")
public class HrAttConfirmRevisionRespVo {
    @ApiModelProperty("修订明细ID")
    private Long id;
    @ApiModelProperty("修订批次ID")
    private Long revisionId;
    @ApiModelProperty("人员确认单ID")
    private Long confirmEmployeeId;
    @ApiModelProperty("员工姓名")
    private String employeeName;
    @ApiModelProperty("业务日期；月度汇总修订时为空")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date bizDate;
    @ApiModelProperty("修订字段编码")
    private String itemCode;
    @ApiModelProperty("修订字段国际化名称")
    private String itemName;
    @ApiModelProperty("系统原值，时间字段已转为小时")
    private String oldValue;
    @ApiModelProperty("确认值，时间字段已转为小时")
    private String newValue;
    @ApiModelProperty("值单位：hour表示小时；其他字段为空")
    private String unit;
    @ApiModelProperty("修订说明")
    private String revisionReason;
    @ApiModelProperty("修订批次状态：1校验中 2待确认 3已生效 4失败 5作废")
    private Integer batchStatus;
    @ApiModelProperty("是否当前生效修订批次：0否 1是")
    private Integer currentFlag;
    @ApiModelProperty("修订时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
    @ApiModelProperty("修订时操作人姓名，历史未留存为空")
    private String operatorName;
}

