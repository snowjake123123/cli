package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 查询企微同步任务详情请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class SyncTaskDetailReqVo {

    @ApiModelProperty(value = "同步任务ID", required = true)
    @NotNull(message = "{NotNull.SyncTaskDetailReqVo.syncTaskId}")
    private Long syncTaskId;
}
