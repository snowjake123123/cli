package com.huake.erp.system.api.dto;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * 租户清理公开进度，不返回执行器凭证或资源定位信息。
 *
 * @author sunxk
 * @since 2026-11-26
 */
@Data
public class TenantRemoveProgressDto {

    @ApiModelProperty("全局任务 ID")
    private String taskId;

    @ApiModelProperty("租户 ID，字符串避免长整型精度丢失")
    private String tenantId;

    @ApiModelProperty("任务状态")
    private String status;

    @ApiModelProperty("当前清理阶段")
    private String stage;

    @ApiModelProperty("失败诊断，仅清理管理员可见")
    private String message;

    @ApiModelProperty("实际完成进度，范围为 0-100")
    private int percentage;

    @ApiModelProperty("尚待完成的资源类型")
    private List<String> pendingResources;
}
