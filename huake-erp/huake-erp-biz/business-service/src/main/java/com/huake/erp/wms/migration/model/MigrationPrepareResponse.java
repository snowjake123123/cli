package com.huake.erp.wms.migration.model;

import com.huake.erp.wms.migration.enums.MigrationPrepareMode;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * ERP 历史迁移准备响应。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Getter
@Setter
@ApiModel(value = "MigrationPrepareResponse", description = "ERP历史迁移准备响应")
public class MigrationPrepareResponse {

    @ApiModelProperty("ERP迁移批次ID")
    private Long batchId;

    @ApiModelProperty("稳定预检查操作号")
    private String precheckOperationId;

    @ApiModelProperty("批次状态")
    private Integer orchestrationStatus;

    @ApiModelProperty("来源状态")
    private Integer sourceStatus;

    @ApiModelProperty("创建时间")
    private LocalDateTime createTime;

    @ApiModelProperty("是否复用已有批次")
    private boolean reused;

    @ApiModelProperty("准备模式")
    private MigrationPrepareMode prepareMode;
}

