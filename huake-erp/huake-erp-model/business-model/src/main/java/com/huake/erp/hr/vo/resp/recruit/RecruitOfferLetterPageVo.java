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

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-27
 */
@Getter
@Setter
@ToString
@ApiModel("录取通知分页列表")
public class RecruitOfferLetterPageVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -8882585048888554348L;

    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("人才档案id")
    private Long talentId;

    @ApiModelProperty("人才档案编号")
    private String talentCode;

    @ApiModelProperty("offer编号")
    private String code;

    @ApiModelProperty("offer状态")
    private Integer status;

    @ApiModelProperty("发送时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sendTime;

    @ApiModelProperty("岗位id")
    private Long postId;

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

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

}
