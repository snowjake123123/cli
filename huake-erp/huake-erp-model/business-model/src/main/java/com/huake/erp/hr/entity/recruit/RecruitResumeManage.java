package com.huake.erp.hr.entity.recruit;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-06
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("recruit_resume_manage")
@ApiModel("简历管理信息表")
public class RecruitResumeManage extends BaseModel {
    @Serial
    private static final long serialVersionUID = 4339757084183893735L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("简历管理id")
    private Long id;

    @TableField("code")
    @ApiModelProperty("简历编号")
    private String code;

    @TableField("recruit_plan_id")
    @ApiModelProperty("招聘计划id")
    private Long recruitPlanId;

    @TableField("recruit_plan_code")
    @ApiModelProperty("招聘计划编码")
    private String recruitPlanCode;

    @TableField("post_id")
    @ApiModelProperty("岗位id")
    private Long postId;

    @TableField("post_name")
    @ApiModelProperty("岗位名称")
    private String postName;

    @TableField("recruit_post")
    @ApiModelProperty("招聘职位")
    private String recruitPost;

    @TableField("name")
    @ApiModelProperty("姓名")
    private String name;

    @TableField("gender")
    @ApiModelProperty("性别")
    private Integer gender;

    @TableField("birth_date")
    @ApiModelProperty("出生日期")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    private Date birthDate;

    @TableField("work_experience")
    @ApiModelProperty("工作经验")
    private Double workExperience;

    @TableField("education")
    @ApiModelProperty("学历")
    private Integer education;

    @TableField("seek_status")
    @ApiModelProperty("求职状态")
    private Integer seekStatus;

    @TableField("remark")
    @ApiModelProperty("备注")
    private String remark;

    @TableField("file_related_id")
    @ApiModelProperty("附件关联id")
    private Long fileRelatedId;

    @TableField("is_file")
    @ApiModelProperty("是否建档")
    private Boolean isFile;

    @TableField("phone")
    @ApiModelProperty("联系电话")
    private String phone;

    @TableField("email")
    @ApiModelProperty("邮箱")
    private String email;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

}
