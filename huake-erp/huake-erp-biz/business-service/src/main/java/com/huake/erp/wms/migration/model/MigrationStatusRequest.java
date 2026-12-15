package com.huake.erp.wms.migration.model;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;


/**
 * ERP 历史迁移状态查询请求。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Getter
@Setter
@ApiModel(value = "MigrationStatusRequest", description = "ERP历史迁移状态查询请求")
public class MigrationStatusRequest {

    @NotNull
    @ApiModelProperty(value = "迁移批次ID", required = true)
    private Long batchId;

}

