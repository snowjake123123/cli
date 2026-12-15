package com.huake.erp.hr.vo.resp.recruit;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.entity.recruit.RecruitPlanInterviewer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-06
 */
@Getter
@Setter
@ToString
@ApiModel("分页列表")
public class ResumeManagePageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -3136220812509265751L;

    @ApiModelProperty("简历管理id")
    private Long id;

    @ApiModelProperty("简历编号")
    private String code;

    @ApiModelProperty("岗位Id")
    private Long postId;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("求职状态")
    private Integer seekStatus;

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

    @ApiModelProperty("招聘计划id")
    private Long recruitPlanId;

    @ApiModelProperty("招聘计划编码")
    private String recruitPlanCode;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("附件关联id")
    private Long fileRelatedId;

    @ApiModelProperty(value = "修改时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("是否建档")
    private Boolean isFile;

    @ApiModelProperty("面试官信息")
    private List<RecruitPlanInterviewer> interviewerList;

    @ApiModelProperty("联系电话")
    private String phone;

    @ApiModelProperty("邮箱")
    private String email;

}
