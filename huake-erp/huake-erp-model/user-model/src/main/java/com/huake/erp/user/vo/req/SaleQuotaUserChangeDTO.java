package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 销售目标用户变更DTO
 *
 * @author lwk
 * @since 2026-08-18
 */
@Data
@ApiModel("销售目标用户变更DTO")
public class SaleQuotaUserChangeDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("操作类型：1-禁用，2-调岗，3-启用")
    private Integer actionType;

    @ApiModelProperty("操作时间")
    private LocalDateTime actionTime;

    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("操作人ID")
    private Long operatorId;

    @ApiModelProperty("变更明细项列表")
    private List<SaleQuotaUserChangeItem> items;
}
