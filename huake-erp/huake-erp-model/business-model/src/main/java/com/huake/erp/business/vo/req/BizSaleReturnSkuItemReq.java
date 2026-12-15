package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 销售退货单-SKU明细行请求参数
 *
 * @author lwk
 * @since 2026-06-11
 */
@Data
@ApiModel(value = "BizSaleReturnSkuItemReq", description = "销售退货单-SKU明细行请求参数")
public class BizSaleReturnSkuItemReq {

    @ApiModelProperty(value = "SKU快照ID")
    private Long skuSnapshotId;

    @ApiModelProperty(value = "发货单ID")
    private Long invoiceId;

    @ApiModelProperty(value = "实发数量（当前销售订单下该SKU的出运数量合计）")
    private BigDecimal outSendNum;

    @ApiModelProperty(value = "退货数量")
    private BigDecimal returnsCount;

    @ApiModelProperty(value = "已退货数量")
    private BigDecimal returnedCount;

    @ApiModelProperty(value = "售后服务类型ID")
    private Long afterSalesTypeId;

    @ApiModelProperty(value = "售后服务类型名")
    private String afterSalesType;

    @ApiModelProperty(value = "售后原因ID")
    private Long afterSalesReasonId;

    @ApiModelProperty(value = "售后原因名")
    private String afterSalesReason;

    @ApiModelProperty(value = "赠品数量")
    private BigDecimal giveawayCount;

    @ApiModelProperty(value = "退货原因ID（必填）")
    private Long returnReasonId;

    @ApiModelProperty(value = "退货原因（必填）")
    private String returnReason;

    @ApiModelProperty(value = "备注（非必填）")
    private String remark;

    @ApiModelProperty(value = "排序")
    private Integer sort;

    @ApiModelProperty(value = "退货原实际出库批次选择")
    private List<BizSaleReturnBatchItemReq> batchItems;
}
