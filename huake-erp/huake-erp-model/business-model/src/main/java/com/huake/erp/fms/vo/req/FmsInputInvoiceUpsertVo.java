package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.Valid;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-27
 */

@Getter
@Setter
@ApiModel("")
public class FmsInputInvoiceUpsertVo implements Serializable {

    @ApiModelProperty("开票信息")
    @Valid
    @NotNull(message = "{NotNull.FmsInputInvoiceInsertVo.invoiceAddBaseVo}")
    private FmsInputInvoiceUpsertBaseVo base;

    @ApiModelProperty("发票内容")
    @Valid
    @NotEmpty(message = "{NotEmpty.FmsInputInvoiceInsertVo.invoiceRelCardAddVos}")
    private List<FmsInputRelCardAddVo> sourceCardList;

}
