package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.enums.TaskStateEnum;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.InsertGroup;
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
 * 任务表
 *
 * @author lw
 * @since 2024-10-27
 */
@TableName("co_task_manage")
@ApiModel(value = "CoTaskManage对象", description = "任务表")
@Setter
@Getter
public class CoTaskManage extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务id
     */
    @TableId(value = "task_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("任务id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.CoTaskManage.taskId}")
    private Long taskId;

    /**
     * 任务编号
     */
    @ApiModelProperty("任务编号")
    private String taskCode;

    /**
     * 任务标题
     */
    @ApiModelProperty("任务标题")
    @NotNull(groups = {InsertGroup.class}, message = "{NotNull.CoTaskManage.title}")
    private String title;

    /**
     * 任务描述
     */
    @ApiModelProperty("任务描述")
    @Length(max = 200000, message = "内容长度不能超过{max}")
    private String content;

    /**
     * 任务类型 0常规,1标准
     */
    @ApiModelProperty("任务类型 0常规,1标准")
    @NotNull(groups = {InsertGroup.class}, message = "{NotNull.CoTaskManage.taskType}")
    private Integer taskType;

    /**
     * 任务等级：0员工,1团队,2公司
     */
    @ApiModelProperty("任务等级 0员工,1团队,2公司")
    @NotNull(groups = {InsertGroup.class}, message = "{NotNull.CoTaskManage.taskLevel}")
    private Integer taskLevel;

    /**
     * 任务优先等级id
     */
    @ApiModelProperty("任务优先等级id")
    @NotNull(groups = {InsertGroup.class}, message = "{NotNull.CoTaskManage.priorityLevelId}")
    private Long priorityLevelId;

    /**
     * 任务状态，参考 {@link TaskStateEnum }
     */
    @ApiModelProperty("任务状态 5待处理的 6进行中的 7已完成的 8已暂停的 9已关闭的")
    private Integer state;

    /**
     * 任务进度
     */
    @ApiModelProperty("任务进度")
    private Integer progress;

    /**
     * 模板id，默认0没有关联模板
     */
    @ApiModelProperty("模板id")
    private Long templateId;

    /**
     * 父任务id
     */
    @ApiModelProperty("父任务id")
    private Long parentTaskId;

    /**
     * 子任务个数
     */
    @ApiModelProperty("子任务个数")
    private Integer subTaskCount;

    /**
     * 计划开始时间
     */
    @ApiModelProperty("计划开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date planBeginTime;

    /**
     * 计划结束时间
     */
    @ApiModelProperty("计划结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date planEndTime;

    /**
     * 任务期望完成时间
     */
    @ApiModelProperty("任务期望完成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date expectedTime;


    /**
     * 任务实际开始时间
     */
    @ApiModelProperty("任务实际开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date actualStartTime;

    /**
     * 任务实际完成时间
     */
    @ApiModelProperty("任务实际完成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date actualEndTime;

    /**
     * 预计工时
     */
    @ApiModelProperty("预计工时")
    private Double planWorkHour;

    /**
     * 实际工时
     */
    @ApiModelProperty("实际工时")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Double actualWorkHour;

    /**
     * 计划开始时间负责人是否可修改
     */
    @ApiModelProperty("计划开始时间负责人是否可修改")
    private Boolean planBeginTimeUpdate;

    /**
     * 计划结束时间负责人是否可修改
     */
    @ApiModelProperty("计划结束时间负责人是否可修改")
    private Boolean planEndTimeUpdate;

    /**
     * 期望完成时间负责人是否可修改
     */
    @ApiModelProperty("期望完成时间负责人是否可修改")
    private Boolean expectedTimeUpdate;

    /**
     * 预计工时负责人是否可修改
     */
    @ApiModelProperty("预计工时负责人是否可修改")
    private Boolean planWorkHourUpdate;

    /**
     * 任务来源 0：新增，1下发生成
     */
    @ApiModelProperty("任务来源 0：新增，1下发生成")
    private Integer source;

    /**
     * 是否下发 0未下发，1已下发
     */
    @ApiModelProperty("是否下发 0未下发，1已下发")
    @TableField(value = "is_issue")
    private Boolean issue;

    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
}
