package com.huake.erp.hr.vo.req.recruit;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-06
 */
@Getter
@Setter
@ToString
@ApiModel("简历基本信息")
public class RecruitResumeManageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -1222246379744770298L;

    @ApiModelProperty("简历编号")
    private String code;

    @ApiModelProperty("招聘计划id")
    private Long recruitPlanId;

    @ApiModelProperty("招聘计划编码")
    private String recruitPlanCode;

    @NotNull(message = "{NotNull.RecruitResumeManageVo.postId}")
    @ApiModelProperty("岗位id")
    private Long postId;

    @NotBlank(message = "{NotBlank.RecruitResumeManageVo.postName}")
    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("招聘职位")
    private String recruitPost;

    @NotBlank(message = "{NotBlank.RecruitResumeManageVo.name}")
    @ApiModelProperty("姓名")
    private String name;

    @NotNull(message = "{NotNull.RecruitResumeManageVo.gender}")
    @ApiModelProperty("性别")
    private Integer gender;

    @NotNull(message = "{NotNull.RecruitResumeManageVo.birthDate}")
    @ApiModelProperty("出生日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date birthDate;

    @ApiModelProperty("工作经验")
    private Double workExperience;

    @ApiModelProperty("学历")
    private Integer education;

    @ApiModelProperty("求职状态")
    private Integer seekStatus;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("是否建档")
    private Boolean isFile;

    @ApiModelProperty("联系电话")
    private String phone;

    @ApiModelProperty("邮箱")
    private String email;

    @ApiModelProperty("文件入参对象")
    @TableField(exist = false)
    private BizFileReq fileReq;

}
