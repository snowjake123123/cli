package com.huake.erp.fms.vo.resp;


import com.huake.erp.fms.vo.req.FmsInvoiceNotificationVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * 开票通知单详情页反参
 *
 * @author jiangzc
 * @since 2026-08-30
 */
@Setter
@Getter
@ToString
@NoArgsConstructor
@ApiModel(value = "FmsInvoiceNotificationDetailVo", description = "开票通知单详情页反参")
public class FmsInvoiceNotificationDetailVo implements Serializable {
    private static final long serialVersionUID = -20484939104278656L;

    @ApiModelProperty("开票通知单基础信息")
    @NotNull(message = "{NotNull.FmsInvoiceNotificationDetailVo.invoiceNotification}")
    private FmsInvoiceNotificationVo invoiceNotification;

    @ApiModelProperty("开票内容列表（块内嵌产品/费用/开票明细）")
    private List<FmsInvoiceNotificationRelCardVo> relCardList;
}
