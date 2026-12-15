package com.huake.erp.model.workflow.vo.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.model.workflow.entity.PcsReModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author wangkai
 * @since 2023-03-03
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PcsReModelVo", description = "流程模型详细信息")
public class PcsReModelVo extends PcsReModel {

    @Serial
    private static final long serialVersionUID = -2023595489732205071L;

    @ApiModelProperty(value = "流程内容, BPMN")
    @JsonIgnore
    private byte[] bpmn;

    @ApiModelProperty(value = "流程内容, BPMN")
    private String bpmnStr;

    @ApiModelProperty(value = "创建人名称")
    private String createName;

    @ApiModelProperty(value = "最后修改人名称")
    private String updateName;
}
