package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-18
 */
@Getter
@Setter
@ApiModel(description = "销项发票确认开票入参")
public class FmsOutputInvoiceEditConfirmReqVo implements Serializable {

    @ApiModelProperty("基础信息")
    private FmsOutputInvoiceConfirmBaseVo base;

    @ApiModelProperty("变更了的销售订单ids")
    private List<Long> changedIds;

    @ApiModelProperty("开票内容")
    private List<FmsOutputInvoiceConfirmRelCardVo> relCards;

    @ApiModelProperty("新增的发票存根")
    private List<FmsOutputInvoiceStubConfirmVo> newStubs;

    @ApiModelProperty("修改的发票存根")
    private List<FmsOutputInvoiceStubConfirmUpdateVo> updateStubs;

}
