package com.huake.erp.wms.migration.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.huake.erp.wms.api.dto.migration.MigrationTableWatermarkDto;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

/**
 * ERP 主数据来源分片准备请求。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Getter
@Setter
public class MigrationMasterDataPrepareRequest {

    @NotNull
    @ApiModelProperty(value = "系统返回的迁移总批次 ID", required = true)
    private Long batchId;

    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Long orgId;

    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private LocalDateTime sourceCutoffAt;

    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private List<MigrationTableWatermarkDto> tableWatermarks;
}

