package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * @author jiangzc
 * @since 2026-08-12
 */
@Getter
@Setter
@ApiModel(description = "出库单编辑详情")
public class FmsOutputInvoiceEditDetailResp {

    @ApiModelProperty("基础信息")
    private FmsOutputInvoiceEditBaseVo base;

    @ApiModelProperty("变更了的销售订单ids")
    private List<Long> changedIds;

    @ApiModelProperty("开票内容")
    private List<FmsOutputInvoiceRelCardEditVo> relCards;

    @ApiModelProperty("选择发票总数")
    private Integer invoiceStubCount;

    @ApiModelProperty("发票存根列表")
    private List<FmsOutputInvoiceStubEditVo> invoiceStubList = new ArrayList<>();

    @ApiModelProperty("相关单据总数")
    private Integer relatedDocsCount;

    @ApiModelProperty("相关单据展示")
    private List<FmsOutputRelatedDocsEditVo> relatedDocs = new ArrayList<>();
}
