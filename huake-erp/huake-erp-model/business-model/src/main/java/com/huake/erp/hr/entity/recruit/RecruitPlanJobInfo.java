package com.huake.erp.hr.entity.recruit;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 招聘计划职位信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-26
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("recruit_plan_job_info")
@ApiModel("招聘计划职位信息表")
public class RecruitPlanJobInfo implements Serializable {
    @Serial
    private static final long serialVersionUID = -5154436243427733378L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("recruit_plan_id")
    @ApiModelProperty("招聘计划id")
    private Long recruitPlanId;

    @TableField("job_nature")
    @ApiModelProperty("职位性质")
    @NotNull(message = "{NotNull.RecruitPlanJobInfo.jobNature}")
    private Integer jobNature;

    @TableField("education")
    @ApiModelProperty("学历")
    @NotNull(message = "{NotNull.RecruitPlanJobInfo.education}")
    private Integer education;

    @TableField("work_year")
    @ApiModelProperty("工作年限")
    @NotNull(message = "{NotNull.RecruitPlanJobInfo.workYear}")
    private Integer workYear;

    @TableField(value = "min_salary", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("最低薪资")
    private String minSalary;

    @TableField(value = "max_salary", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("最高薪资")
    private String maxSalary;

    @TableField(value = "rank_name", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("职级")
    private String rankName;

    @TableField(value = "min_rank_range", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("最小职级范围")
    private Integer minRankRange;

    @TableField(value = "max_rank_range", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("最大职级范围")
    private Integer maxRankRange;

    @TableField(value = "work_place", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("工作地点")
    private String workPlace;

    @TableField(value = "job_description", updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("职位描述")
    private String jobDescription;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

}
