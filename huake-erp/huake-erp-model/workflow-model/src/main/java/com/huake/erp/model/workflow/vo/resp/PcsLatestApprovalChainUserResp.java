package com.huake.erp.model.workflow.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 审批链路参与人
 *
 * @author lwk
 * @since 2026-05-20
 */
@Data
@ToString
@ApiModel(value = "PcsLatestApprovalChainUserResp", description = "审批链路参与人")
public class PcsLatestApprovalChainUserResp implements Serializable {

    @Serial
    private static final long serialVersionUID = -3025130887506179464L;

    @ApiModelProperty(value = "用户ID")
    private Long userId;

    @ApiModelProperty(value = "用户名称")
    private String userName;

    @ApiModelProperty(value = "头像地址")
    private String avatarPath;
}
