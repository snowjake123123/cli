package com.huake.erp.co.vo.resp.task;

import com.huake.erp.co.entity.CoTaskManage;
import com.huake.erp.co.entity.CoTaskParticipant;
import com.huake.erp.co.vo.req.task.CoTaskTagReferenceVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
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
 * @author lw
 * @date 2024/10/30
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoTaskManageVo", description = "任务管理Vo")
public class CoTaskManageVo extends CoTaskManage implements Serializable {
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
     * 父任务编码
     */
    @ApiModelProperty("父任务编码")
    private String parentTaskCode;

    /**
     * 任务标签
     */
    @ApiModelProperty("任务标签列表")
    private List<CoTaskTagReferenceVo> taskTags;

    /**
     * 任务参与人列表
     */
    @ApiModelProperty("任务参与人列表")
    private List<CoTaskParticipant> taskParticipants;

    @ApiModelProperty(value = "附件")
    private List<BizFileResp> fileResps;

}
