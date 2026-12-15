package com.huake.erp.hr.entity.recruit;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 招聘计划面试官信息关联
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-26
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("recruit_plan_interviewer")
@ApiModel("招聘计划面试官信息关联表")
public class RecruitPlanInterviewer implements Serializable {

    @Serial
    private static final long serialVersionUID = -4653127474018867573L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("recruit_plan_id")
    @ApiModelProperty("招聘计划id")
    private Long recruitPlanId;

    @TableField("number")
    @ApiModelProperty("面试官编号")
    private Integer number;

    @TableField("user_id")
    @ApiModelProperty("面试官id")
    private Long userId;

    @TableField("user_name")
    @ApiModelProperty("面试官姓名")
    private String userName;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

}
