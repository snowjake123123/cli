package com.huake.erp.co.vo.resp.plan;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 计划管理详情返回数据
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoPlanManageDetailRespVo", description = "计划管理详情返回数据")
public class CoPlanManageVo implements Serializable {

    /**
     * 计划id
     */
    @TableId(value = "plan_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("计划id")
    private Long planId;

    /**
     * 计划所属部门id
     */
    @ApiModelProperty("计划所属部门id")
    private Long deptId;

    /**
     * 计划编号
     */
    @ApiModelProperty("计划编号")
    private String number;

    /**
     * 计划类型id
     */
    @ApiModelProperty("计划类型id")
    private Long typeId;

    /**
     * 计划类型名称
     */
    @ApiModelProperty("计划类型名称")
    private String typeName;

    /**
     * 计划优先等级id
     */
    @ApiModelProperty("计划优先等级id")
    private Long priorityLevelId;

    /**
     * 计划优先等级名称
     */
    @ApiModelProperty("计划优先等级名称")
    private String priorityLevelName;

    /**
     * 计划负责人id
     */
    @ApiModelProperty("计划负责人id")
    private Long managerId;

    /**
     * 计划负责人名称
     */
    @ApiModelProperty("计划负责人名称")
    private String managerName;

    /**
     * 参与人id集合
     */
    @ApiModelProperty("参与人id集合")
    private List<Long> participantsIds;

    /**
     * 参与人id集合
     */
    @ApiModelProperty("参与人id集合")
    private List<String> participantsNames;

    /**
     * 计划状态
     */
    @ApiModelProperty("计划状态")
    private Integer state;

    /**
     * 计划名称
     */
    @ApiModelProperty("计划名称")
    private String stateName;


    /**
     * 父计划id
     */
    @ApiModelProperty("父计划id")
    private Long parentPlanId;

    /**
     * 计划类别id
     */
    @ApiModelProperty("计划类别id")
    private Long categoryId;

    /**
     * 计划类别名称
     */
    @ApiModelProperty("计划类别名称")
    private String categoryName;

    /**
     * 计划周期年份
     */
    @ApiModelProperty("计划周期年份")
    private String cycle;

    /**
     * 计划标签id
     */
    @ApiModelProperty("计划标签id")
    private Long tagId;

    /**
     * 计划开始时间
     */
    @ApiModelProperty("计划开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date beginTime;

    /**
     * 计划结束时间
     */
    @ApiModelProperty("计划结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    /**
     * 计划期望完成时间
     */
    @ApiModelProperty("计划期望完成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date expectedCompletionTime;


    /**
     * 计划实际开始时间
     */
    @ApiModelProperty("计划实际开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date actualStartTime;


    /**
     * 计划实际完成时间
     */
    @ApiModelProperty("计划实际完成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date actualEndTime;

    /**
     * 预计工时
     */
    @ApiModelProperty("预计工时")
    private Double estimatedWorkHour;

    /**
     * 实际工时
     */
    @ApiModelProperty("实际工时")
    private Double actualWorkHour;

    /**
     * 计划主题
     */
    @ApiModelProperty("计划主题")
    private String theme;

    /**
     * 计划内容
     */
    @ApiModelProperty("计划内容")
    private String content;


}
