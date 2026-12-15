package com.huake.erp.fms.vo.req;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 开票通知单更新插入入参
 *
 * @author jiangzc
 * @since 2026-08-30
 */
@Setter
@Getter
@ToString
@NoArgsConstructor
@ApiModel(value = "FmsInvoiceNotificationUpsertVo", description = "开票通知单更新插入入参")
public class FmsInvoiceNotificationUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -20484939104278656L;

    @ApiModelProperty("开票通知单基础信息")
    @Valid
    @NotNull(message = "{NotNull.FmsInvoiceNotificationUpsertVo.invoiceNotification}")
    private FmsInvoiceNotificationVo invoiceNotification;

    @ApiModelProperty("开票内容块集合（关联单据+源单卡片+产品/费用+开票明细）")
    @Valid
    @NotEmpty(message = "{NotEmpty.FmsInvoiceNotificationUpsertVo.relateList}")
    private List<FmsInvoiceNotificationRelCardAddVo> relCardAddVos;

}
