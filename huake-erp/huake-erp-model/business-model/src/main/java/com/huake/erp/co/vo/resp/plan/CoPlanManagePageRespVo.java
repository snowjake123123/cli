package com.huake.erp.co.vo.resp.plan;

import com.huake.erp.co.entity.CoPlanManage;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 计划管理列表返回数据
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoPlanManagePageRespVo", description = "计划管理列表返回数据")
public class CoPlanManagePageRespVo extends CoPlanManage implements Serializable {

    /**
     * 任务等级名称
     */
    @ApiModelProperty("任务等级名称")
    private String taskLevelName;
    /**
     * 任务优先等级名称
     */
    @ApiModelProperty("任务优先等级名称")
    private String priorityLevelName;

    /**
     * 任务状态名称
     */
    @ApiModelProperty("任务状态名称")
    private String stateName;

    /**
     * 任务负责人id
     */
    @ApiModelProperty("任务负责人id")
    private Long mainId;

    /**
     * 任务负责人名称
     */
    @ApiModelProperty("任务负责人名称")
    private String mainName;

    @ApiModelProperty("参与人id")
    private List<Long> joinId;
    /**
     * 任务参与人名称
     */
    @ApiModelProperty("参与人名称")
    private List<String> joinName;

    @ApiModelProperty("抄送人id")
    private List<Long> remindId;
    /**
     * 抄送人人名称
     */
    @ApiModelProperty("抄送人名称")
    private List<String> remindName;

    /**
     * 计划逾期天数
     */
    @ApiModelProperty("计划逾期天数")
    private Long overdueDays;

    @ApiModelProperty("是否含有子计划")
    private Boolean hasSubPlan;
}
