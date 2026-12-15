package com.huake.erp.wms.migration.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;


/**
 * ERP 历史迁移只读预演请求。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Getter
@Setter
@ApiModel(value = "MigrationDryRunRequest", description = "ERP历史迁移只读预演请求")
public class MigrationDryRunRequest {
    // 以下字段仅供 Controller/Service 内部生成，Swagger 隐藏且不作为运维入参。
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private String cutoverId;
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private LocalDateTime sourceCutoffAt;
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private String sourceSchemaVersion;
}

