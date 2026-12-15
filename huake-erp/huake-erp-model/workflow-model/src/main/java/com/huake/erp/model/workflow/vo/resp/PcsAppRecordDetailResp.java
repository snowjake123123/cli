package com.huake.erp.model.workflow.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * 审核记录内部详情
 *
 * @author 杨海生
 * @since 2026-05-11
 */
@Data
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "PcsAppRecordDetailResp", description = "审核记录内部详情")
public class PcsAppRecordDetailResp extends PcsAppRecordResp {
    private static final long serialVersionUID = 6908025122873040957L;

    @ApiModelProperty(value = "审核结果编码", hidden = true)
    private Integer approveResultCode;

    @ApiModelProperty(value = "流程执行ID", hidden = true)
    private Long executionId;

    @ApiModelProperty(value = "节点ID", hidden = true)
    private Long taskId;

    @ApiModelProperty(value = "运行节点ID", hidden = true)
    private Long rTaskId;
}
