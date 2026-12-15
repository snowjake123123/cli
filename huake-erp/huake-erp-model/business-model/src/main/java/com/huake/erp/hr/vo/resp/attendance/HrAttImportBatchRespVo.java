package com.huake.erp.hr.vo.resp.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 考勤导入批次响应。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@ApiModel("考勤导入批次响应")
public class HrAttImportBatchRespVo {
    /**
     * 导入批次ID，后续映射、确认、轮询及报告下载使用此值。
     */
    @ApiModelProperty(value = "导入批次ID，后续映射、确认、轮询及报告下载使用此值")
    private Long id;

    /**
     * 导入批次编号。
     */
    @ApiModelProperty(value = "导入批次编号")
    private String batchNo;

    /**
     * 导入来源：1钉钉、2久火模板（历史批次）；本次上传仅支持钉钉。
     */
    @ApiModelProperty(value = "导入来源：1钉钉、2久火模板（历史批次）；本次上传仅支持钉钉", allowableValues = "1,2")
    private Integer sourceType;

    /**
     * 本批考勤类型：1每日统计、2请假、3加班、4出差、5外出。
     */
    @ApiModelProperty(value = "本批考勤类型：1每日统计、2请假、3加班、4出差、5外出", allowableValues = "1,2,3,4,5")
    private Integer attendanceType;

    /**
     * 导入批次状态：1解析中、2待映射、3待确认、4导入中、5成功、6部分成功、7失败。
     */
    @ApiModelProperty(value = "导入批次状态：1解析中、2待映射、3待确认、4导入中、5成功、6部分成功、7失败", allowableValues = "1,2,3,4,5,6,7")
    private Integer status;

    /**
     * 本批上传文件数量，单位：个。
     */
    @ApiModelProperty(value = "本批上传文件数量，单位：个")
    private Integer fileCount;

    /**
     * 本批解析的来源行总数，单位：行。
     */
    @ApiModelProperty(value = "本批解析的来源行总数，单位：行")
    private Integer totalRows;

    /**
     * 当前符合导入条件且尚未产生最终结果的来源行数，单位：行。
     */
    @ApiModelProperty(value = "当前符合导入条件且尚未产生最终结果的来源行数，单位：行")
    private Integer plannedRows;

    /**
     * 人工选择人员忽略的来源行数，单位：行；不含无账号等自动规则忽略。
     */
    @ApiModelProperty(value = "人工选择人员忽略的来源行数，单位：行；不含无账号等自动规则忽略")
    private Integer personnelIgnoredRows;

    /**
     * 人工选择冲突忽略的来源行数，单位：行；为总忽略行数的子集。
     */
    @ApiModelProperty(value = "人工选择冲突忽略的来源行数，单位：行；为总忽略行数的子集")
    private Integer conflictIgnoreRows;

    /**
     * 当前选择覆盖且尚未产生最终结果的来源行数，单位：行。
     */
    @ApiModelProperty(value = "当前选择覆盖且尚未产生最终结果的来源行数，单位：行")
    private Integer overwriteRows;

    /**
     * 最终结果为成功的来源行数，单位：行。
     */
    @ApiModelProperty(value = "最终结果为成功的来源行数，单位：行")
    private Integer successRows;

    /**
     * 最终结果为失败的来源行数，单位：行。
     */
    @ApiModelProperty(value = "最终结果为失败的来源行数，单位：行")
    private Integer failedRows;

    /**
     * 最终结果为异常的来源行数，单位：行。
     */
    @ApiModelProperty(value = "最终结果为异常的来源行数，单位：行")
    private Integer exceptionRows;

    /**
     * 最终结果为忽略的来源行总数，含自动规则及人工忽略，单位：行。
     */
    @ApiModelProperty(value = "最终结果为忽略的来源行总数，含自动规则及人工忽略，单位：行")
    private Integer ignoredRows;

    /**
     * 导入操作用户ID，上传时记上传人，确认后为实际确认人。
     */
    @ApiModelProperty(value = "导入操作用户ID，上传时记上传人，确认后为实际确认人")
    private Long importBy;

    /**
     * 确认导入的操作人姓名，确认接口取登录人姓名；批次分页、结果及详情查询用户姓名，不可查询时为空。
     */
    @ApiModelProperty("确认导入的操作人姓名，确认接口取登录人姓名；批次分页、结果及详情查询用户姓名，不可查询时为空")
    private String importByName;

    /**
     * 确认导入时间，格式yyyy-MM-dd HH:mm:ss，时区GMT+8；尚未确认时可为空。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "确认导入时间，格式yyyy-MM-dd HH:mm:ss，时区GMT+8；尚未确认时可为空")
    private Date importTime;

    /**
     * 本批导入完成时间，格式yyyy-MM-dd HH:mm:ss，时区GMT+8；未完成时可为空。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "本批导入完成时间，格式yyyy-MM-dd HH:mm:ss，时区GMT+8；未完成时可为空")
    private Date completeTime;

    /**
     * 创建导入批次的时间，格式yyyy-MM-dd HH:mm:ss，时区GMT+8。
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "创建导入批次的时间，格式yyyy-MM-dd HH:mm:ss，时区GMT+8")
    private Date createTime;
}
