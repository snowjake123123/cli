package com.huake.erp.hr.vo.resp.interview;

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
 * @since 2024-12-03
 */
@Getter
@Setter
@ToString
@ApiModel("面试管理分页列表")
public class RecruitInterviewMgtPageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 4962183870349892714L;

    @ApiModelProperty("面试id")
    private Long id;

    @ApiModelProperty("面试编号")
    private String code;

    @ApiModelProperty("面试时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date interviewTime;

    @ApiModelProperty("面试状态")
    private Integer status;

    @ApiModelProperty("面试结果 0 通过，1 淘汰，2 取消， 3 待定，-1 空")
    private Integer interviewResult;

    @ApiModelProperty("面试类型")
    private Integer interviewType;

    @ApiModelProperty("面试官id")
    private Long interviewerId;

    @ApiModelProperty("面试官名字")
    private String interviewerName;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("姓名")
    private String name;

    @ApiModelProperty("性别")
    private Integer gender;

    @ApiModelProperty("出生日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date birthDate;

    @ApiModelProperty("学历")
    private Integer education;

    @ApiModelProperty("工作经验")
    private Double workExperience;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("更新人")
    private Long updateBy;

    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("更新人")
    private String updateName;

    @ApiModelProperty("简历id")
    private Long resumeId;

}
