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
public class PcsReModelUpdate implements Serializable {
    private static final long serialVersionUID = -41649225038028973L;

    @ApiModelProperty(value = "id")
    @NotNull(message = "{NotNull.PcsReModelUpdate.id}")
    private Long id;

    @ApiModelProperty(value = "流程名称")
    @NotEmpty(message = "{NotEmpty.PcsReModelUpdate.name}")
    private String name;

    @ApiModelProperty(value = "系统单据ID")
    @NotNull(message = "{NotNull.PcsReModelUpdate.billId}")
    private Long billId;

    @ApiModelProperty(value = "系统单据名称")
    private String billName;

    @ApiModelProperty(value = "流程内容")
    @NotEmpty(message = "{NotEmpty.PcsReModelUpdate.bpmn}")
    private String bpmn;

    @ApiModelProperty(value = "描述")
    private String description;
}
