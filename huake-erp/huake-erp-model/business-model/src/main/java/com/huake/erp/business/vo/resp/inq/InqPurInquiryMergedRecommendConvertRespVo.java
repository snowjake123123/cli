package com.huake.erp.business.vo.resp.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

import java.util.List;

import lombok.Getter;
import lombok.Setter;

/**
 * 合并普通卡转推荐结果。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "合并普通卡转推荐结果")
public class InqPurInquiryMergedRecommendConvertRespVo {

    /**
     * 当前采购单。
     */
    @ApiModelProperty(value = "当前采购单")
    private Long inquiryId;

    /**
     * 新推荐子卡。
     */
    @ApiModelProperty(value = "新推荐子卡")
    private Long newRecommendId;

    /**
     * 被移除的普通卡。
     */
    @ApiModelProperty(value = "被移除的普通卡")
    private Long removedProductId;

    /**
     * 新的普通母卡。
     */
    @ApiModelProperty(value = "新的普通母卡")
    private Long parentProductId;

    /**
     * 保留原主键并改挂的报价。
     */
    @ApiModelProperty(value = "保留原主键并改挂的报价")
    private List<Long> movedQuotationIds;

    /**
     * 平移成同级的原推荐子卡。
     */
    @ApiModelProperty(value = "平移成同级的原推荐子卡")
    private List<Long> reparentedRecommendIds;

    /**
     * 有效询价产品数。
     */
    @ApiModelProperty(value = "有效询价产品数")
    private Integer productCount;

    /**
     * 已报价产品数。
     */
    @ApiModelProperty(value = "已报价产品数")
    private Integer quotedProductCount;

    /**
     * 报价状态。
     */
    @ApiModelProperty(value = "报价状态")
    private Integer quotationStatus;

}
