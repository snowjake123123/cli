package com.huake.erp.business.vo.resp.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 合并变化数量摘要。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "合并变化数量摘要")
public class InqMergeSummaryRespVo {

    /**
     * 新增产品数。
     */
    @ApiModelProperty(value = "新增产品数")
    private Integer addedProductCount;

    /**
     * 命中产品数。
     */
    @ApiModelProperty(value = "命中产品数")
    private Integer matchedProductCount;

    /**
     * 新增报价数。
     */
    @ApiModelProperty(value = "新增报价数")
    private Integer addedQuotationCount;

    /**
     * 覆盖报价数。
     */
    @ApiModelProperty(value = "覆盖报价数")
    private Integer overwrittenQuotationCount;

    /**
     * 合并去重报价数。
     */
    @ApiModelProperty(value = "合并去重报价数")
    private Integer deduplicatedQuotationCount;

    /**
     * 跳过空卡数。
     */
    @ApiModelProperty(value = "跳过空卡数")
    private Integer skippedEmptyCount;

    /**
     * 已发布报价变化数。
     */
    @ApiModelProperty(value = "已发布报价变化数")
    private Integer changedPublishedQuotationCount;
}
