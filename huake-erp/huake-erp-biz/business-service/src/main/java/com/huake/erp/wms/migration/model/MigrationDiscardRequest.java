package com.huake.erp.wms.migration.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * ERP 历史迁移废弃请求。
 *
 * @author kimi0614
 * @since 2026-08-24
 */
@Getter
@Setter
@ApiModel(value = "MigrationDiscardRequest", description = "全局历史迁移废弃请求")
public class MigrationDiscardRequest {

    @ApiModelProperty(value = "系统返回的迁移总批次 ID；为空时清理全部失败/阻断批次")
    private Long batchId;
    @JsonIgnore
    @ApiModelProperty(hidden = true)
    private Long orgId;
    @ApiModelProperty(value = "废弃原因编码；运维审批时填写", required = true)
    private Integer discardReasonCode;
    @ApiModelProperty(value = "迁移工单号；运维填写", required = true)
    private String ticketNo;
    @ApiModelProperty(value = "废弃原因说明")
    private String reasonRemark;
    @ApiModelProperty(value = "复核人 ID；运维填写", required = true)
    private Long reviewerId;
}

