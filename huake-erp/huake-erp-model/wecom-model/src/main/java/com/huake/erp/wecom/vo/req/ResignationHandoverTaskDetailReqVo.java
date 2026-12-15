package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 查询企微离职客户继承任务详情请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ResignationHandoverTaskDetailReqVo {

    /**
     * ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.ResignationHandoverTaskDetailReqVo.orgBindId}")
    private Long orgBindId;

    /**
     * 离职继承任务ID。
     */
    @ApiModelProperty(value = "离职继承任务ID", required = true)
    @NotNull(message = "{NotNull.ResignationHandoverTaskDetailReqVo.handoverTaskId}")
    private Long handoverTaskId;
}
