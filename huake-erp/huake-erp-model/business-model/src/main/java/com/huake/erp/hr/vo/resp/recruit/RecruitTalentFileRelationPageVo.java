package com.huake.erp.hr.vo.resp.recruit;

import com.fasterxml.jackson.annotation.JsonFormat;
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
 * @since 2025-02-26
 */
@Getter
@Setter
@ToString
@ApiModel("人才档案关联信息响应实体类")
public class RecruitTalentFileRelationPageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -2619270392295763427L;

    @ApiModelProperty("简历管理id")
    private Long id;

    @ApiModelProperty("简历编号")
    private String code;

    @ApiModelProperty("岗位名称id")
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

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("联系电话")
    private String phone;

    @ApiModelProperty("邮箱")
    private String email;

    @ApiModelProperty("关联面试记录")
    private List<RecruitTalentFileRelationInterviewPageVo> interviewPageVos;

}
