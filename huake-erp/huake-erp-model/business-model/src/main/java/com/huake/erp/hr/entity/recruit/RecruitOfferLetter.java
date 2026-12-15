package com.huake.erp.hr.entity.recruit;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-27
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("recruit_offer_letter")
@ApiModel("录取通知基本信息表")
public class RecruitOfferLetter extends BaseModel {

    @Serial
    private static final long serialVersionUID = -8214674519830177636L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("talent_id")
    @ApiModelProperty("人才档案id")
    private Long talentId;

    @TableField("talent_code")
    @ApiModelProperty("人才档案编号")
    private String talentCode;

    @TableField("code")
    @ApiModelProperty("offer编号")
    private String code;

    @TableField("status")
    @ApiModelProperty("offer状态")
    private Integer status;

    @TableField("name")
    @ApiModelProperty("姓名")
    private String name;

    @TableField("post_id")
    @ApiModelProperty("岗位id")
    private Long postId;

    @TableField("post_name")
    @ApiModelProperty("岗位名称")
    private String postName;

    @TableField("dept_id")
    @ApiModelProperty("部门id")
    private Long deptId;

    @TableField("dept_name")
    @ApiModelProperty("部门名称")
    private String deptName;

    @TableField("gender")
    @ApiModelProperty("性别")
    private Integer gender;

    @TableField("birth_date")
    @ApiModelProperty("出生日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date birthDate;

    @TableField("first_work_date")
    @ApiModelProperty("首次参加工作时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date firstWorkDate;

    @TableField("education")
    @ApiModelProperty("学历")
    private Integer education;

    @TableField("phone")
    @ApiModelProperty("联系电话")
    private String phone;

    @TableField("email")
    @ApiModelProperty("邮箱")
    private String email;

    @TableField("id_number")
    @ApiModelProperty("身份证号")
    private String idNumber;

    @TableField("offer_content")
    @ApiModelProperty("offer信息")
    private String offerContent;

    @TableField("send_time")
    @ApiModelProperty("发送时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sendTime;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

    @TableField(exist = false)
    @ApiModelProperty(value = "文件信息", hidden = true)
    private List<BizFileResp> fileResp;


}
