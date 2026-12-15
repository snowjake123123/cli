package com.huake.erp.model.workflow.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 定义-流程模型 保存入参
 *
 * @author wangkai
 * @since 2023-02-23
 */

@Setter
@Getter
@ToString
public class PcsReModelSaveV2 implements Serializable {
    private static final long serialVersionUID = -41649225038028973L;

    @ApiModelProperty(value = "id")
    private Long id;

    @ApiModelProperty(value = "系统单据ID")
    @NotNull(message = "{NotNull.PcsReModelSaveV2.billId}")
    private Long billId;

    @ApiModelProperty(value = "系统单据名称")
    private String billName;

    @ApiModelProperty(value = "系统单据操作场景")
    private Integer billOperationScenario;

    @ApiModelProperty(value = "流程名称")
    @NotEmpty(message = "{NotEmpty.PcsReModelSaveV2.name}")
    private String name;

    @ApiModelProperty(value = "流程内容")
    @NotEmpty(message = "{NotEmpty.PcsReModelSaveV2.bpmn}")
    private String bpmn;

    @ApiModelProperty(value = "描述")
    private String description;

    @ApiModelProperty(value = "触发器ID，流程通过的自动执行任务，多个以,分割")
    private String agreeTrigger;

    @ApiModelProperty(value = "触发器ID，流程驳回的自动执行任务，多个以,分割")
    private String rejectTrigger;

    @ApiModelProperty(value = "触发器ID，流程拒绝的自动执行任务，多个以,分割")
    private String returnTrigger;

    @ApiModelProperty(value = "触发器ID，取消流程的自动执行任务，多个以,分割")
    private String cancelTrigger;
}
