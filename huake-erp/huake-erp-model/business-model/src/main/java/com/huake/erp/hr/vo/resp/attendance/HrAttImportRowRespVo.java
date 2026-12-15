package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 导入行处理响应。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@ApiModel("导入行处理响应")
public class HrAttImportRowRespVo {
    /**
     * 导入来源行ID，保存冲突选择时作为rowId回传。
     */
    @ApiModelProperty(value = "导入来源行ID，保存冲突选择时作为rowId回传")
    private Long id;

    /**
     * 来源附件ID，对应files中的id，不是文件下载关联ID。
     */
    @ApiModelProperty("来源附件ID，对应files中的id，不是文件下载关联ID")
    private Long importFileId;

    /**
     * 上传时的原始文件名，与sourceRowNo一起定位Excel问题行。
     */
    @ApiModelProperty("上传时的原始文件名，与sourceRowNo一起定位Excel问题行")
    private String fileName;

    /**
     * 来源Excel物理行号，从1开始，包含表头行；前端直接展示，不再偏移。
     */
    @ApiModelProperty(value = "来源Excel物理行号，从1开始，包含表头行；前端直接展示，不再偏移")
    private Integer sourceRowNo;

    /**
     * 来源文件中的员工姓名。
     */
    @ApiModelProperty(value = "来源文件中的员工姓名")
    private String externalEmployeeName;

    /**
     * 来源文件中的外部工号，仅展示。
     */
    @ApiModelProperty(value = "来源文件中的外部工号，仅展示")
    private String externalJobNumber;

    /**
     * 本批匹配的当前组织员工档案ID，不是外部工号。
     */
    @ApiModelProperty(value = "本批匹配的当前组织员工档案ID，不是外部工号")
    private Long employeeId;

    /**
     * 匹配员工的系统姓名快照。
     */
    @ApiModelProperty(value = "匹配员工的系统姓名快照")
    private String employeeName;

    /**
     * 每日统计的考勤业务日期，格式yyyy-MM-dd，时区GMT+8；申请行可为空。
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty(value = "每日统计的考勤业务日期，格式yyyy-MM-dd，时区GMT+8；申请行可为空")
    private Date businessDate;

    /**
     * 申请起始时间，格式yyyy-MM-dd HH:mm:ss，时区GMT+8；每日统计行可为空。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "申请起始时间，格式yyyy-MM-dd HH:mm:ss，时区GMT+8；每日统计行可为空")
    private Date startTime;

    /**
     * 申请结束时间，格式yyyy-MM-dd HH:mm:ss，时区GMT+8；每日统计行可为空。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "申请结束时间，格式yyyy-MM-dd HH:mm:ss，时区GMT+8；每日统计行可为空")
    private Date endTime;

    /**
     * 是否为批次内重复来源行：0否、1是。
     */
    @ApiModelProperty(value = "是否为批次内重复来源行：0否、1是", allowableValues = "0,1")
    private Integer duplicateFlag;

    /**
     * 人员处理动作：1匹配、2忽略；尚未选择时可为空。
     */
    @ApiModelProperty(value = "人员处理动作：1匹配、2忽略；尚未选择时可为空", allowableValues = "1,2")
    private Integer personnelAction;

    /**
     * 行处理状态：1已解析、2待映射、3待确认、4待导入、5处理中、6已完成。
     */
    @ApiModelProperty(value = "行处理状态：1已解析、2待映射、3待确认、4待导入、5处理中、6已完成", allowableValues = "1,2,3,4,5,6")
    private Integer rowStatus;

    /**
     * 最终结果：1成功、2失败、3异常、4忽略；未产生结果时为空。
     */
    @ApiModelProperty(value = "最终结果：1成功、2失败、3异常、4忽略；未产生结果时为空", allowableValues = "1,2,3,4")
    private Integer resultType;

    /**
     * 来源行的失败、异常或忽略原因说明。
     */
    @ApiModelProperty(value = "来源行的失败、异常或忽略原因说明")
    private String resultReason;
}
