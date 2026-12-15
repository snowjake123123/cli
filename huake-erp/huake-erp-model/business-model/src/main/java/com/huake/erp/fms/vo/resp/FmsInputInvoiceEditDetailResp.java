package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 进项发票编辑详情(收票详情)反参
 *
 * @author jiangzc
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel(description = "进项发票编辑详情")
public class FmsInputInvoiceEditDetailResp {

    @ApiModelProperty("收票信息")
    private FmsInputInvoiceEditBaseVo base;

    @ApiModelProperty("源单发生变更/撤回的发票关联单据ids")
    private List<Long> changedRelOrderIds;

    @ApiModelProperty("开票内容")
    private List<FmsInputInvoiceRelCardEditVo> sourceCardList;

    @ApiModelProperty("选择发票总数")
    private Integer invoiceStubCount;

    @ApiModelProperty("发票存根列表")
    private List<FmsInputInvoiceStubEditVo> invoiceStubList = new ArrayList<>();

    @ApiModelProperty("相关单据总数")
    private Integer relatedDocsCount;

    @ApiModelProperty("相关单据展示")
    private List<FmsInputRelatedDocsEditVo> relatedDocs = new ArrayList<>();
}
