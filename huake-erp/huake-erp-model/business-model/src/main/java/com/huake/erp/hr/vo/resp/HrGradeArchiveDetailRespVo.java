package com.huake.erp.hr.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 职级档案详情响应结果
 *
 * @author lwk
 * @since 2026-06-15
 */
@Getter
@Setter
@ApiModel(value = "HrGradeArchiveDetailRespVo", description = "职级档案详情响应结果")
public class HrGradeArchiveDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("档案ID")
    private Long archiveId;

    @ApiModelProperty("档案编号")
    private String archiveCode;

    @ApiModelProperty("员工ID")
    private Long employeeId;

    @ApiModelProperty("员工编号")
    private String employeeCode;

    @ApiModelProperty("员工工号")
    private String employeeJobNumber;

    @ApiModelProperty("员工姓名")
    private String employeeName;

    @ApiModelProperty("员工用户ID")
    private Long userId;

    @ApiModelProperty("入职日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @ApiModelProperty("司龄")
    private String serviceYears;

    @ApiModelProperty("所属部门id")
    private Long deptId;

    @ApiModelProperty("所属部门名称")
    private String deptName;

    @ApiModelProperty("岗位id")
    private Long postId;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("主职级名称")
    private String primaryLevelName;

    private Long createBy;

    @ApiModelProperty("职级关联的标准列表")
    private List<HrGradeArchiveLevelVo> levels;

    @ApiModelProperty("职级动态时间线")
    private List<HrGradeArchiveTimelineVo> timeline;
}
