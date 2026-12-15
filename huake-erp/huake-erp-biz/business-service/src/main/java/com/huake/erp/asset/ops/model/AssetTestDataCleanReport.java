package com.huake.erp.asset.ops.model;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 资产测试数据清理预览/执行报告（按组织）。
 *
 * @author mcf
 * @since 2026-12-10
 */
@Data
@ApiModel(value = "AssetTestDataCleanReport", description = "资产测试数据清理报告（按组织）")
public class AssetTestDataCleanReport {

    @ApiModelProperty("组织 ID")
    private Long orgId;

    @ApiModelProperty("组织名称")
    private String orgName;

    @ApiModelProperty("所属租户 ID（回显核对）")
    private Long tenantId;

    @ApiModelProperty("实际清理分界时间点（该时间点之前的数据被清理）")
    private LocalDateTime cutoff;

    @ApiModelProperty("是否仅预览")
    private Boolean dryRun;

    @ApiModelProperty("阻断项：存在时禁止执行删除")
    private java.util.List<String> blockers = new java.util.ArrayList<>();

    @ApiModelProperty("风险提示（不阻断执行）")
    private java.util.List<String> warnings = new java.util.ArrayList<>();

    @ApiModelProperty("各表预计/实际删除行数，按删除顺序排列")
    private Map<String, Integer> tableRows = new LinkedHashMap<>();

    @ApiModelProperty("预计/实际删除总行数")
    private Integer totalRows = 0;

    @ApiModelProperty("执行时逻辑删除的 sys_file 文件记录数（这些对象在事务提交后从 OSS/MinIO 物理删除，已排除仍被其他业务共享的文件）；仅执行模式返回")
    private Integer deletedFileRecords = 0;

    @ApiModelProperty("执行时间（仅执行模式返回）")
    private LocalDateTime executedAt;
}
