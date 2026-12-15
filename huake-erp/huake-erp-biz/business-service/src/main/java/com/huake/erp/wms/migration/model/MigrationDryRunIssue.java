package com.huake.erp.wms.migration.model;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * ERP 历史迁移只读预演问题摘要。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Getter
@ApiModel(value = "MigrationDryRunIssue", description = "ERP历史迁移只读预演问题摘要")
@AllArgsConstructor
public class MigrationDryRunIssue {

    /**
     * 稳定问题编码。
     */
    @ApiModelProperty("问题编码")
    private String issueCode;

    /**
     * 发现问题的迁移阶段编码。
     */
    @ApiModelProperty("来源阶段")
    private String stageCode;

    /**
     * 严重级别：0 提示，1 警告，2 阻断。
     */
    @ApiModelProperty("严重级别: 0提示 1警告 2阻断")
    private Integer severity;

    /**
     * 受影响的旧库记录或候选数量。
     */
    @ApiModelProperty("受影响数量")
    private Long affectedCount;

    /**
     * 运维修复建议；不代表系统已自动修复。
     */
    @ApiModelProperty("修复建议")
    private String repairHint;
}

