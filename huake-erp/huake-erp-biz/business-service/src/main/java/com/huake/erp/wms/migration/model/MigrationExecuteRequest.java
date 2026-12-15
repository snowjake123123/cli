package com.huake.erp.wms.migration.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * ERP 历史迁移执行受理请求。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Getter
@Setter
@ApiModel(value = "MigrationExecuteRequest", description = "全局历史迁移执行请求")
public class MigrationExecuteRequest implements Serializable {

    @ApiModelProperty(value = "系统返回的迁移总批次 ID", required = true)
    private Long batchId;
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Long orgId;
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Long reviewerId;
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private String ticketNo;
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private String reasonRemark;
}

