package com.huake.erp.business.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 销售退货单-SPU产品行请求参数
 *
 * @author lwk
 * @since 2026-06-11
 */
@Data
@ApiModel(value = "BizSaleReturnSpuItemReq", description = "销售退货单-SPU产品行请求参数")
public class BizSaleReturnSpuItemReq {

    @ApiModelProperty(value = "源单ID（销售订单ID/售后服务单ID）")
    private Long sourceBillId;

    @ApiModelProperty(value = "源单类型 12-内销 13-外销 40-售后服务单")
    private Integer sourceBillType;

    @ApiModelProperty(value = "源单日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date sourceBillDate;

    @ApiModelProperty(value = "SPU快照ID")
    private Long spuSnapshotId;

    @ApiModelProperty(value = "订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty(value = "赠品数量")
    private BigDecimal giveawayCount;

    @ApiModelProperty(value = "实发总数（SPU下所有SKU实发数量汇总）")
    private BigDecimal sentCount;

    @ApiModelProperty(value = "质保截止日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date warrantyDeadline;

    @ApiModelProperty(value = "发货单ID")
    private Long invoiceId;

    @ApiModelProperty(value = "排序")
    private Integer sort;

    @ApiModelProperty(value = "SKU明细列表")
    private List<BizSaleReturnSkuItemReq> skuItemList;
}
