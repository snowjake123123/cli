package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.validator.constraints.Length;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.Date;

/**
 * 计划表
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Getter
@Setter
@TableName("co_plan_manage")
@ApiModel(value = "CoPlanManage对象", description = "计划表")
public class CoPlanManage extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 计划id
     */
    @TableId(value = "plan_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("计划id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.CoPlanManage.planId}")
    private Long planId;

    /**
     * 计划编号
     */
    @ApiModelProperty("计划编号")
    private String planCode;

    /**
     * 计划标题
     */
    @ApiModelProperty("计划标题")
    @NotNull(message = "{NotNull.CoPlanManage.title}")
    private String title;

    /**
     * 计划内容
     */
    @ApiModelProperty("计划内容")
    @Length(max = 200000, message = "内容长度不能超过{max}")
    private String content;

    /**
     * 计划级别：1员工,2团队,3公司
     */
    @ApiModelProperty("计划级别：1员工,2团队,3公司")
    @NotNull(message = "{NotNull.CoPlanManage.planLevel}")
    private Integer planLevel;

    /**
     * 计划优先等级id
     */
    @ApiModelProperty("计划优先等级id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long priorityLevelId;

    /**
     * 计划状态，5未开始，6进行中，7已完成，9已取消
     */
    @ApiModelProperty("计划状态，5未开始，6进行中，7已完成，9已取消")
    private Integer state;

    /**
     * 父计划id
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @ApiModelProperty("父计划id")
    private Long parentPlanId;

    /**
     * 计划开始时间
     */
    @ApiModelProperty("计划开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date planBeginTime;

    /**
     * 计划结束时间
     */
    @ApiModelProperty("计划结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date planEndTime;

    /**
     * 计划实际开始时间
     */
    @ApiModelProperty("计划实际开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualStartTime;


    /**
     * 计划实际完成时间
     */
    @ApiModelProperty("计划实际完成时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date actualEndTime;

    /**
     * 计划进度
     */
    @ApiModelProperty("计划进度")
    private Integer progress;
    /**
     * 计划周期
     */
    @ApiModelProperty("计划周期类型，0：月度，1：第一季度，2：第二季度，3：第三季度，4：第四季度，5：年度")
    private Integer cycleType;
    /**
     * 计划周期开始时间
     */
    @ApiModelProperty("计划周期开始时间")
    private Date cycleTime;
    /**
     * 格式化后的计划周期
     */
    @ApiModelProperty("格式化后的计划周期")
    private String cycleTimeStr;

    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
}
