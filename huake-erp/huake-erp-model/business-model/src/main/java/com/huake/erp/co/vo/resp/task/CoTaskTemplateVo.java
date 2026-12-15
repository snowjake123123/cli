package com.huake.erp.co.vo.resp.task;

import com.huake.erp.co.entity.CoTaskTemplate;
import com.huake.erp.co.entity.CoTaskTemplateParticipant;
import com.huake.erp.co.entity.CoTaskTemplateVisible;
import com.huake.erp.co.vo.req.task.CoTaskTagReferenceVo;
import com.huake.erp.model.system.entity.SysScheduleRule;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 任务模板保存入参
 *
 * @author lw
 * @date 2024/10/29
 */
@EqualsAndHashCode(callSuper = true)
@Data
@ApiModel(value = "CoTaskTemplateEditVo", description = "任务模板保存入参")
public class CoTaskTemplateVo extends CoTaskTemplate {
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
     * 任务标签
     */
    @ApiModelProperty("任务标签列表")
    private List<CoTaskTagReferenceVo> taskTags;

    /**
     * 任务参与人列表
     */
    @ApiModelProperty("任务参与人列表")
    private List<CoTaskTemplateParticipant> templateParticipants;
    /**
     * 可见范围列表
     */
    @ApiModelProperty("可见范围列表")
    private List<CoTaskTemplateVisible> templateVisibles;

    /**
     * 周期组件
     */
    @ApiModelProperty("周期组件")
    private SysScheduleRule scheduleRule;

    /**
     * 文件信息
     */
    @ApiModelProperty("文件信息")
    private List<BizFileReq> fileReq;
}
