package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 销售退货单-SKU明细行响应VO
 *
 * @author lwk
 * @since 2026-06-10
 */
@Data
@ApiModel(value = "BizSaleReturnProductSkuRespVo", description = "销售退货单-SKU明细行响应VO")
public class BizSaleReturnProductSkuRespVo {

    @ApiModelProperty(value = "主键ID")
    private Long id;

    @ApiModelProperty(value = "销售退货单ID")
    private Long billId;

    @ApiModelProperty(value = "销售退货SPU产品行ID")
    private Long billProductSpuId;

    @ApiModelProperty(value = "SKU快照ID")
    private Long skuSnapshotId;

    @ApiModelProperty(value = "SKU产品ID")
    private Long skuPdId;

    @ApiModelProperty(value = "SKU编码")
    private String skuPdCode;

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
    private List<BizSaleReturnBatchItemResp> batchItems;
}
