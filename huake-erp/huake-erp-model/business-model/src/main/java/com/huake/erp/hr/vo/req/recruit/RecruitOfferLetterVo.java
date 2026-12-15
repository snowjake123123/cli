package com.huake.erp.hr.vo.req.recruit;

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
 * 录取通知详情实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-27
 */
@Getter
@Setter
@ToString
@ApiModel("录取通知详情实体类")
public class RecruitOfferLetterVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -7574941055014149754L;

    @ApiModelProperty("人才档案id")
    private Long talentId;

    @ApiModelProperty("人才档案编号")
    private String talentCode;

    @ApiModelProperty("offer编号")
    private String code;

    @ApiModelProperty("offer状态")
    private Integer status;

    @ApiModelProperty("姓名")
    private String name;

    @ApiModelProperty("岗位id")
    @NotNull(message = "{NotNull.RecruitOfferLetterVo.postId}")
    private Long postId;

    @ApiModelProperty("岗位名称")
    @NotBlank(message = "{NotBlank.RecruitOfferLetterVo.postName}")
    private String postName;

    @ApiModelProperty("部门id")
//    @NotNull(message = "{NotNull.RecruitOfferLetterVo.deptId}")
    private Long deptId;

    @ApiModelProperty("部门名称")
//    @NotBlank(message = "{NotBlank.RecruitOfferLetterVo.deptName}")
    private String deptName;

    @ApiModelProperty("性别")
    private Integer gender;

    @ApiModelProperty("出生日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date birthDate;

    @ApiModelProperty("首次参加工作时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date firstWorkDate;

    @ApiModelProperty("学历")
    private Integer education;

    @ApiModelProperty("联系电话")
    private String phone;

    @ApiModelProperty("邮箱")
    private String email;

    @ApiModelProperty("身份证号")
    private String idNumber;

    @ApiModelProperty("offer信息")
    private String offerContent;

    @ApiModelProperty("发送时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sendTime;

    @ApiModelProperty("附件信息")
    private BizFileReq fileReq;

}
