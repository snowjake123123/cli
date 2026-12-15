package com.huake.erp.model.workflow.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author wangkai
 * @since 2023-03-08
 */
@Getter
@Setter
@ToString
@ApiModel(value = "PcsOperationVo", description = "流程操作权限")
public class PcsOperationVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -32055971170286748L;

    @ApiModelProperty(value = "审核权限")
    private Integer approval;

    @ApiModelProperty(value = "审核权限-无权限原因")
    private String approvalReason;

    @ApiModelProperty(value = "反审核权限")
    private Integer revocable;

    @ApiModelProperty(value = "反审核权限-无权限原因")
    private String revocableReason;

    @ApiModelProperty(value = "取消流程权限")
    private Integer cancelable;

    @ApiModelProperty(value = "取消流程权限-无权限原因")
    private String cancelableReason;

    @ApiModelProperty(value = "任务ID")
    private Long taskId;

    @ApiModelProperty(value = "提示信息")
    private String prompt;
}
