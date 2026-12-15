package com.huake.erp.system.api.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 管理端租户清理指令，不接收表名、SQL 或执行器清理范围。
 *
 * @author sunxk
 * @since 2026-11-26
 */
@Data
public class TenantRemoveCommandDto {

    @ApiModelProperty("目标租户 ID，默认租户不允许清理")
    private Long tenantId;

    @ApiModelProperty("全局任务 ID；按租户查询进度时可为空")
    private String taskId;

    @ApiModelProperty("管理端认证后的操作人 ID，仅用于审计")
    private Long operatorId;
}
