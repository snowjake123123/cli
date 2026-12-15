package com.huake.erp.model.workflow.vo.dto;

import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author wangkai
 * @since 2023-03-07
 */
@Getter
@Setter
@ToString
@ApiModel(value = "PcsFormStateVo", description = "流程模型详细信息")
public class PcsFormStateVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -41649225038028973L;

    @ApiModelProperty(value = "业务表单ID")
    private Long formId;

    /**
     * @see PcsFlowStateEnum
     */
    @ApiModelProperty(value = "流程状态代码")
    private Integer flowState;

    @ApiModelProperty(value = "流程状态文本")
    private String flowStateTxt;
}
