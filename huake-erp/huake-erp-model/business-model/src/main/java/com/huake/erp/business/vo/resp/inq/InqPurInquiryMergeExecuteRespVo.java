package com.huake.erp.business.vo.resp.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 采购询价合并结果。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "采购询价合并结果")
public class InqPurInquiryMergeExecuteRespVo {

    /**
     * 保留单。
     */
    @ApiModelProperty(value = "保留单")
    private Long targetInquiryId;

    /**
     * 保留单编号。
     */
    @ApiModelProperty(value = "保留单编号")
    private String targetSheetCode;

}
