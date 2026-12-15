package com.huake.erp.business.vo.req.inq;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

import lombok.Getter;
import lombok.Setter;

/**
 * 本单合并产品推荐候选。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "本单合并产品推荐候选")
public class InqPurInquiryMergedRecommendPageReqVo extends PageVO {

    /**
     * 当前正式采购单。
     */
    @ApiModelProperty(value = "当前正式采购单")
    @NotNull
    @Positive
    private Long inquiryId;

    /**
     * 本次推荐母卡。
     */
    @ApiModelProperty(value = "本次推荐母卡")
    @NotNull
    @Positive
    private Long parentProductId;
}
