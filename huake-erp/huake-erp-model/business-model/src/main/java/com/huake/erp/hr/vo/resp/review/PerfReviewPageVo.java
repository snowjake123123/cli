package com.huake.erp.hr.vo.resp.review;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-21
 */
@Getter
@Setter
@ToString
@ApiModel("绩效复审-分页列表")
public class PerfReviewPageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -381696584201192431L;

    @ApiModelProperty("复审单id")
    private Long id;

    @ApiModelProperty("复审编号")
    private String code;

    @ApiModelProperty("考核标题")
    private String assessTitle;

    @ApiModelProperty("复审状态")
    private Integer status;

    @ApiModelProperty("复审类型")
    private Integer reviewType;

    @ApiModelProperty("申诉时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date appealTime;

    @ApiModelProperty("申诉人id")
    private Long createBy;

    @ApiModelProperty("申诉人姓名")
    private String createName;

    @ApiModelProperty("所属部门名称")
    private String deptName;

    @ApiModelProperty("所属岗位名称")
    private String postName;

    @ApiModelProperty("截止时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date deadline;

    @ApiModelProperty("复审人id")
    private Long reviewBy;

    @ApiModelProperty("复审人姓名")
    private String reexamineName;

    @ApiModelProperty(value = "初审人姓名", hidden = true)
    private String firstInstanceName;

    @ApiModelProperty(value = "终审人姓名", hidden = true)
    private String finalAdjudicatorName;

    @ApiModelProperty("绩效评估id")
    private Long assessId;

    @ApiModelProperty("复审结果")
    private Boolean reviewResult;

    @ApiModelProperty("申诉评分")
    private String appealScore;

    @ApiModelProperty("最终评分")
    private String finalScore;
}
