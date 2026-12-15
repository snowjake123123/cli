package com.huake.erp.fms.vo.req;

import com.huake.erp.model.base.vo.PermissionParamVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 进项发票相关单据查询入参
 *
 * @author jiangzc
 * @since 2026-08-29
 */
@Getter
@Setter
@ApiModel("进项发票相关单据查询入参")
public class FmsInputRelatedDocsQueryVo extends PermissionParamVo implements Serializable {

    @ApiModelProperty("当前选中的单据类型：3采购订单/24物流结算单/26付款申请单/44费用报销单/45差旅报销单")
    private Integer relOrderType;

    @ApiModelProperty("业务伙伴id")
    private Long businessPartnerId;

    @ApiModelProperty("业务伙伴类型：1供货商 2承运商 3收款账户名 4无")
    private Integer businessPartnerType;

    @ApiModelProperty("业务伙伴名称（费用/差旅报销单按收款账户名匹配时使用）")
    private String businessPartnerName;

    @ApiModelProperty("已选中的单据id列表")
    private List<Long> selectedRelOrderIds;

    @ApiModelProperty("组织id")
    private Long orgId;


    @ApiModelProperty(value = "单据状态")
    private List<Integer> billStatus;

    @ApiModelProperty(value = "订单币别")
    private List<String> orderCurrency;

    @ApiModelProperty(value = "订单币别")
    private List<Long> relOrderCurrency;

//    @ApiModelProperty(value = "付款状态：")
//    private List<Integer> receiptStatus;

    @ApiModelProperty(value = "开票状态：0未开票 1部分开票 2已开票（内存过滤）")
    private List<Integer> invoicedStatus;

    @ApiModelProperty(value = "是否报关")
    private List<Boolean> isCustoms;

    @ApiModelProperty(value = "源单类型")
    private List<Integer> sourceOrderType;

    // ---------------- 4个排序字段 ----------------
    @ApiModelProperty(value = "排序字段：bill_date / rel_order_amount / rel_base_currency_amount /  unInvoicedAmount")
    private String sortField;

    @ApiModelProperty(value = "排序方向：asc / desc")
    private String sortOrder;

}
