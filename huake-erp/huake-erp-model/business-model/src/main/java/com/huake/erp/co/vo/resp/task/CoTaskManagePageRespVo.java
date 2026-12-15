package com.huake.erp.co.vo.resp.task;

import com.huake.erp.co.entity.CoTaskManage;
import com.huake.erp.co.vo.req.task.CoTaskTagReferenceVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 任务管理详情返回数据
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoTaskManagePageRespVo", description = "任务管理分页返回数据")
public class CoTaskManagePageRespVo extends CoTaskManage implements Serializable {

    /**
     * 任务类型名称 0常规,1标准
     */
    @ApiModelProperty("任务类型名称 0常规,1标准")
    private String typeName;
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
     * 是否已读
     */
    @ApiModelProperty("是否已读")
    private Boolean isRead;
    /**
     * 任务标签
     */
    @ApiModelProperty("任务标签")
    private List<CoTaskTagReferenceVo> taskTags;

    @ApiModelProperty("是否含有子任务")
    private Boolean hasSubTask;
}
