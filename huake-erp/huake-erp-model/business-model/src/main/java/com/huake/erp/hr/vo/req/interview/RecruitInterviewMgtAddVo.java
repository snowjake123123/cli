package com.huake.erp.hr.vo.req.interview;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-12-03
 */
@Getter
@Setter
@ToString
@ApiModel("面试管理基本信息-新增")
public class RecruitInterviewMgtAddVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 5557825396447697225L;

    @ApiModelProperty("面试编号")
    private String code;

    @NotNull(message = "{NotNull.RecruitInterviewMgtAddVo.resumeId}")
    @ApiModelProperty("简历id")
    private Long resumeId;

    @NotNull(message = "{NotNull.RecruitInterviewMgtAddVo.interviewType}")
    @ApiModelProperty("面试类型")
    private Integer interviewType;

    @NotNull(message = "{NotNull.RecruitInterviewMgtAddVo.interviewerId}")
    @ApiModelProperty("面试官id")
    private Long interviewerId;

    @ApiModelProperty("面试官名字")
    private String interviewerName;

    @NotNull(message = "{NotNull.RecruitInterviewMgtAddVo.interviewTime}")
    @ApiModelProperty("面试时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date interviewTime;

}
