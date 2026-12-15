package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

/**
 * 指定一张出运计划和对应作废Saga的恢复请求。
 *
 * @author kimi0614
 * @since 2026-10-18
 */
@Getter
@Setter
@ApiModel("出运计划作废恢复请求")
public class InvoiceRevokeRecoveryReq {

    /**
     * 接受单据操作权限校验的根出运计划ID。
     */
    @ApiModelProperty("根出运计划ID")
    @NotNull
    @Positive
    private Long invoiceId;

    /**
     * 待查询或重建的SagaID。
     */
    @ApiModelProperty("待查询或重建的SagaID")
    @NotNull
    @Positive
    private Long sagaId;
}
