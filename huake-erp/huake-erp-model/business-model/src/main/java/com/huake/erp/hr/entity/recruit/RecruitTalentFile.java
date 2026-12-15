package com.huake.erp.hr.entity.recruit;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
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

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

import java.io.Serial;
import java.util.Date;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-25
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("recruit_talent_file")
@ApiModel("人才档案基本信息")
public class RecruitTalentFile extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1732120245961315791L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("人才档案id")
    private Long id;

    @TableField("code")
    @ApiModelProperty("人才档案编号")
    private String code;

    @TableField(value = "post_id", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("岗位ID")
    private Long postId;

    @TableField(value = "post_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("岗位名称")
    private String postName;

    @TableField("name")
    @ApiModelProperty("姓名")
    @NotBlank(message = "{NotBlank.RecruitTalentFile.name}")
    private String name;

    @TableField("gender")
    @ApiModelProperty("性别")
    @NotNull(message = "{NotNull.RecruitTalentFile.gender}")
    private Integer gender;

    @TableField("talent_level")
    @ApiModelProperty("人才等级")
    private Integer talentLevel;

    @TableField("birth_date")
    @ApiModelProperty("出生日期")
    @NotNull(message = "{NotNull.RecruitTalentFile.birthDate}")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    private Date birthDate;

    @TableField("first_work_date")
    @ApiModelProperty("首次参加工作时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    private Date firstWorkDate;

    @TableField("education")
    @ApiModelProperty("学历")
    private Integer education;

    @TableField("phone")
    @ApiModelProperty("联系电话")
    @NotBlank(message = "{NotBlank.RecruitTalentFile.phone}")
    @Size(max = 20, message = "{Size.RecruitTalentFile.phone}")
    private String phone;

    @TableField("email")
    @ApiModelProperty("邮箱")
    @NotBlank(message = "{NotBlank.RecruitTalentFile.email}")
    private String email;

    @TableField("id_number")
    @ApiModelProperty("身份证号")
    private String idNumber;

    @TableField("residential_address")
    @ApiModelProperty("居住地址")
    private String residentialAddress;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

}
