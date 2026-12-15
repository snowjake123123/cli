package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 查询组织最近一次企微同步任务请求。
 *
 * @author sunxk
 * @since 2026-08-05
 */
@Data
public class SyncTaskLatestReqVo {

    /**
     * ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.SyncTaskLatestReqVo.orgBindId}")
    private Long orgBindId;
}
