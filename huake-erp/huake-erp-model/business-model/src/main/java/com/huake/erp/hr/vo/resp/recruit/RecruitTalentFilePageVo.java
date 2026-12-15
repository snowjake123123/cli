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
 * @since 2025-02-25
 */
@Getter
@Setter
@ToString
@ApiModel("人才档案分页列表")
public class RecruitTalentFilePageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -1094286437361033018L;

    @ApiModelProperty("人才档案id")
    private Long id;

    @ApiModelProperty("人才档案编号")
    private String code;

    @ApiModelProperty("人才等级")
    private Integer talentLevel;

    @ApiModelProperty("岗位名称")
    private String postName;

    @ApiModelProperty("姓名")
    private String name;

    @ApiModelProperty("性别")
    private Integer gender;

    @ApiModelProperty("出生日期")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    private Date birthDate;

    @ApiModelProperty("学历")
    private Integer education;

    @ApiModelProperty("联系电话")
    private String phone;

    @ApiModelProperty("邮箱")
    private String email;

    @ApiModelProperty("档案标签")
    private List<RecruitLabelRespVo> labels;

    @ApiModelProperty(value = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

}
