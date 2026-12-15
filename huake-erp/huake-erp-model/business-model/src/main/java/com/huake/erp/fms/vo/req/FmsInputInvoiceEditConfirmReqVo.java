package com.huake.erp.fms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 进项发票确认核销入参
 * （对应销项 FmsOutputInvoiceEditConfirmReqVo）
 *
 * @author jiangzc
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel("进项发票确认核销入参")
public class FmsInputInvoiceEditConfirmReqVo implements Serializable {

    @ApiModelProperty("收票信息")
    private FmsInputInvoiceConfirmBaseVo base;

    @ApiModelProperty("源单发生变更/撤回的进项发票ids")
    private List<Long> changedIds;

    @ApiModelProperty("开票内容（卡片集合）")
    private List<FmsInputInvoiceConfirmRelCardVo> sourceCardList;

    @ApiModelProperty("新增的发票存根")
    private List<FmsInputInvoiceStubConfirmVo> newStubs;

    @ApiModelProperty("修改的发票存根（核销明细有增删）")
    private List<FmsInputInvoiceStubConfirmUpdateVo> updateStubs;
}
