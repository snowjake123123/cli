package com.huake.erp.wms.migration.model;

import com.huake.erp.wms.migration.enums.MigrationPrepareMode;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * ERP 历史迁移状态查询响应。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Getter
@Setter
@ApiModel(value = "MigrationStatusResponse", description = "ERP历史迁移状态查询响应")
public class MigrationStatusResponse {

    @ApiModelProperty("迁移批次ID")
    private Long batchId;

    @ApiModelProperty("迁移类型")
    private Integer migrationType;

    @ApiModelProperty("准备模式")
    private MigrationPrepareMode prepareMode;

    @ApiModelProperty("发布ID")
    private String releaseId;

    @ApiModelProperty("生产切点ID")
    private String cutoverId;

    @ApiModelProperty("来源状态")
    private Integer sourceStatus;

    @ApiModelProperty("总体编排状态")
    private Integer orchestrationStatus;

    @ApiModelProperty("当前处理阶段")
    private String currentStageCode;

    @ApiModelProperty("最后成功检查点")
    private String checkpoint;

    @ApiModelProperty("来源分片数量")
    private Long sourceFragmentCount;

    @ApiModelProperty("WMS迁移批次ID")
    private Long wmsMigrationBatchId;

    @ApiModelProperty("WMS迁移批次状态")
    private Integer wmsStatus;

    @ApiModelProperty("WMS当前检查点")
    private Integer wmsCheckpoint;

    @ApiModelProperty("WMS当前检查点阶段")
    private String wmsCheckpointStageCode;

    @ApiModelProperty("WMS已处理记录数")
    private Long wmsProcessedCount;

    @ApiModelProperty("WMS问题数")
    private Long wmsIssueCount;

    @ApiModelProperty("WMS阻断问题数")
    private Long wmsBlockingIssueCount;

    @ApiModelProperty("WMS是否允许技术续跑")
    private Boolean wmsRetryableFlag;

    @ApiModelProperty("WMS是否仍处于PONR前可废弃状态")
    private Boolean wmsRollbackEligibleFlag;

    @ApiModelProperty("WMS成本事实摘要")
    private String wmsCostFactDigest;

    @ApiModelProperty("WMS成本结果摘要")
    private String wmsCostResultDigest;

    @ApiModelProperty("是否允许继续迁移")
    private Boolean continueAllowed;

    @ApiModelProperty("是否允许废弃")
    private Boolean discardAllowed;

    @ApiModelProperty("是否允许回迁")
    private Boolean fallbackAllowed;

    @ApiModelProperty("最后错误码")
    private String lastErrorCode;

    @ApiModelProperty("最后错误信息")
    private String lastErrorMessage;

    @ApiModelProperty("开始时间")
    private LocalDateTime startedAt;

    @ApiModelProperty("完成时间")
    private LocalDateTime completedAt;

    @ApiModelProperty("更新时间")
    private LocalDateTime updateTime;
}

