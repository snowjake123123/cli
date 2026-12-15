package com.huake.erp.wms.migration.model;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * ERP 历史迁移只读预演响应。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Getter
@Setter
@ApiModel(value = "MigrationDryRunResponse", description = "ERP历史迁移只读预演响应")
public class MigrationDryRunResponse {

    /**
     * 只读检查是否通过；适配器或任一阻断问题存在时为 false。
     */
    @ApiModelProperty("预演是否通过")
    private boolean passed;

    /**
     * 阻断问题编码的去重数量，不代表受影响旧库记录数。
     */
    @ApiModelProperty("阻断问题数量")
    private int blockingIssueCount;

    /**
     * 阻断问题影响的旧库记录总数，同一旧记录被不同规则命中时分别计数。
     */
    @ApiModelProperty("阻断问题影响记录数")
    private long blockingRecordCount;

    /**
     * 阻断问题编码集合。
     */
    @ApiModelProperty("阻断问题编码")
    private List<String> blockingIssueCodes;

    /**
     * 只读检查问题明细。
     */
    @ApiModelProperty("只读检查问题明细")
    private List<MigrationDryRunIssue> issues;

    /**
     * 阶段 0 按检查项聚合的候选数量。
     */
    @ApiModelProperty("阶段 0 聚合候选数量")
    private Map<String, Long> candidateCounts;

    /**
     * 各阻断编码对应的来源主键摘要，最多返回前 500 条。
     */
    @ApiModelProperty("阻断来源主键摘要")
    private Map<String, List<String>> blockingRecordIds;

    /**
     * 本次迁移来源的停写截止时间。
     */
    @ApiModelProperty("本次来源截止时间")
    private LocalDateTime sourceCutoffAt;

    /**
     * 是否创建了本地迁移批次；dry-run 固定为 false。
     */
    @ApiModelProperty("是否创建迁移批次")
    private boolean batchCreated;

    /**
     * 是否调用了 WMS；dry-run 固定为 false。
     */
    @ApiModelProperty("是否调用WMS")
    private boolean wmsCalled;

    /**
     * 创建空的只读预演响应。
     */
    public MigrationDryRunResponse() {
        this.batchCreated = false;
        this.wmsCalled = false;
    }
}

