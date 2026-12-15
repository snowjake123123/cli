package com.huake.erp.wms.migration.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.wms.migration.enums.MigrationPrepareMode;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * ERP 历史迁移准备请求。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Getter
@Setter
@ApiModel(value = "MigrationPrepareRequest", description = "ERP历史迁移准备请求")
public class MigrationPrepareRequest {

    @ApiModelProperty(value = "准备模式；生产必须使用 FULL", allowableValues = "FULL,SMOKE,SAMPLE,SOURCE_ONLY")
    private MigrationPrepareMode prepareMode = MigrationPrepareMode.FULL;

    // 以下字段仅供 Controller/Service 内部生成，Swagger 隐藏且不作为运维入参。
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Integer migrationType;
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private String releaseId;
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private String cutoverId;
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private String initializationNo;
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private LocalDate initializationBusinessDate;
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private LocalDateTime sourceCutoffAt;
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private String sourceSnapshotRef;
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private String sourceSchemaVersion;
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private String legacyBatchInitializationDigest;

    @NotNull
    @ApiModelProperty(value = "复核人 ID；运维审批时填写", required = true)
    private Long reviewerId;

    @NotBlank
    @ApiModelProperty(value = "迁移工单号；运维填写", required = true)
    private String ticketNo;

    @ApiModelProperty(value = "迁移原因；不填写时使用默认说明")
    private String reasonRemark;
}

