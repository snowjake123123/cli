package com.huake.erp.business.vo.resp.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 可转推荐的合并普通卡。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "可转推荐的合并普通卡")
public class InqPurInquiryMergedRecommendCandidateRespVo {

    /**
     * 普通产品卡主键。
     */
    @ApiModelProperty(value = "普通产品卡主键")
    private Long productId;

    /**
     * 产品档案，可空。
     */
    @ApiModelProperty(value = "产品档案，可空")
    private Long pdId;

    /**
     * 产品编码。
     */
    @ApiModelProperty(value = "产品编码")
    private String pdCode;

    /**
     * 产品名称。
     */
    @ApiModelProperty(value = "产品名称")
    private String pdCnName;

    /**
     * 产品型号。
     */
    @ApiModelProperty(value = "产品型号")
    private String pdCnModel;

    /**
     * 中文规格。
     */
    @ApiModelProperty(value = "中文规格")
    private String specsCnName;

    /**
     * 计量单位。
     */
    @ApiModelProperty(value = "计量单位")
    private String meterUnitName;

    /**
     * 0未报价、1已报价。
     */
    @ApiModelProperty(value = "0未报价、1已报价")
    private Integer isQuoted;

    /**
     * 普通卡报价数量。
     */
    @ApiModelProperty(value = "普通卡报价数量")
    private Integer quotationCount;

    /**
     * 合并成果标记。
     */
    @ApiModelProperty(value = "合并成果标记")
    private Integer mergeFlag;

}
