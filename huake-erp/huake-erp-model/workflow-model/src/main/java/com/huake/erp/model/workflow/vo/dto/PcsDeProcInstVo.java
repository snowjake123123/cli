package com.huake.erp.model.workflow.vo.dto;

import com.huake.erp.model.workflow.entity.PcsDeProcInst;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * @author wangkai
 * @since 2023-03-03
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode(callSuper = true)
public class PcsDeProcInstVo extends PcsDeProcInst {

    @ApiModelProperty(value = "流程内容, BPMN")
    private byte[] bpmn;
}
