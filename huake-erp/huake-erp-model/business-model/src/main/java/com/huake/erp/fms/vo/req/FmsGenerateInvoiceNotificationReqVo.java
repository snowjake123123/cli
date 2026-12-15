package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import java.io.Serializable;
import java.util.List;

/**
 * 进项发票生成开票通知单入参
 *
 * @author jiangzc
 * @since 2026-11-02
 */
@Getter
@Setter
@ApiModel("进项发票生成开票通知单入参")
public class FmsGenerateInvoiceNotificationReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotEmpty(message = "进项发票id不能为空")
    @ApiModelProperty("进项发票id列表")
    private List<Long> invoiceIds;

    @ApiModelProperty("是否确认报关状态不一致仍合并生成（前置校验二次确认框点击确定后传true）")
    private Boolean ignoreDeclareCustomsInconsistent;
}
