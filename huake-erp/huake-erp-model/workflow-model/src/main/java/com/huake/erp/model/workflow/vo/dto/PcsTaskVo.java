package com.huake.erp.model.workflow.vo.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * @author wangkai
 * @since 2023-03-08
 */
@Getter
@Setter
@ToString
@ApiModel(value = "PcsTaskVo", description = "流程运行节点信息")
public class PcsTaskVo {

    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "bpmnId")
    private String bpmnId;

    @ApiModelProperty(value = "业务表单ID")
    private Long formId;

    @ApiModelProperty(value = "流程实例ID")
    private Long instId;

    @ApiModelProperty(value = "节点实例ID")
    private Long taskId;

    @ApiModelProperty(value = "流程运行实例ID")
    private Long executionId;

    @ApiModelProperty(value = "节点状态，0-未完成，1-已完成")
    private Integer taskState;

    @ApiModelProperty(value = "节点状态，0-未完成，1-已完成")
    private String displayName;

    @ApiModelProperty(value = "审核结果 0-待处理，1-审核通过，2-审核驳回")
    private Integer approveResult;

    @ApiModelProperty(value = "是否有效，false-无效，true-有效")
    private Boolean isEnabled;

    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    @ApiModelProperty(value = "完成时间")
    private Date approveTime;
    
    @ApiModelProperty(value = " 是否被系统自动异常转交")
    private Boolean isAutoTransfer;
}
