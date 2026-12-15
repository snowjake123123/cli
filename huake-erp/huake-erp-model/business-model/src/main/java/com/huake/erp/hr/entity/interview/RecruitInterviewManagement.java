package com.huake.erp.hr.entity.interview;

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
 * @since 2024-12-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("recruit_interview_management")
@ApiModel("面试管理信息表")
public class RecruitInterviewManagement extends BaseModel {

    @Serial
    private static final long serialVersionUID = -5775282008247205547L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("面试id")
    private Long id;

    @TableField("code")
    @ApiModelProperty("面试编号")
    private String code;

    @TableField("interview_time")
    @ApiModelProperty("面试时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date interviewTime;

    @TableField("status")
    @ApiModelProperty("面试状态")
    private Integer status;

    @TableField("interview_result")
    @ApiModelProperty("面试结果 0 通过，1 淘汰，2 取消， 3 待定，-1 空")
    private Integer interviewResult;

    @TableField("interview_type")
    @ApiModelProperty("面试类型")
    private Integer interviewType;

    @TableField("interviewer_id")
    @ApiModelProperty("面试官id")
    private Long interviewerId;

    @TableField("interviewer_name")
    @ApiModelProperty("面试官名字")
    private String interviewerName;

    @TableField("rate")
    @ApiModelProperty("面试评级")
    private Integer rate;

    @TableField("resume_id")
    @ApiModelProperty("简历id")
    private Long resumeId;

    @TableField("other_appraise")
    @ApiModelProperty("其他评价")
    private String otherAppraise;

    @TableField("is_file")
    @ApiModelProperty("是否建档")
    private Boolean isFile;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

    @TableField("update_name")
    @ApiModelProperty("更新人姓名")
    private String updateName;


}
