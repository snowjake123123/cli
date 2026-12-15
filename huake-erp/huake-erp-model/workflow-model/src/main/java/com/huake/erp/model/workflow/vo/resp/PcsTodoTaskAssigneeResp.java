package com.huake.erp.model.workflow.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serializable;

/**
 * @author wangkai
 * @since 2023-06-27
 */
@Data
@ToString
@ApiModel(value = "PcsTodoTaskAssigneeResp", description = "待办节点用户列表")
public class PcsTodoTaskAssigneeResp implements Serializable {
    private static final long serialVersionUID = -32055971170286748L;

    @ApiModelProperty(value = "流程执行实例ID")
    private Long executionId;

    @ApiModelProperty(value = "业务单据ID")
    private Long formId;

    @ApiModelProperty(value = "业务单据编码")
    private String formCode;

    @ApiModelProperty(value = "单据名称")
    private String billName;

    @ApiModelProperty(value = "待办节点ID")
    private Long todoTaskId;

    @ApiModelProperty(value = "待办节点名称")
    private String todoTaskName;

    @ApiModelProperty(value = "待办用户ID")
    private Long todoUserId;

    @ApiModelProperty(value = "待办用户名称")
    private String todoUserName;
}
