package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;

import lombok.Getter;
import lombok.Setter;

/**
 * 采购询价合并确认。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
@ApiModel(description = "采购询价合并确认")
public class InqPurInquiryMergeExecuteReqVo {

    /**
     * 迁入的手动新增单。
     */
    @ApiModelProperty(value = "迁入的手动新增单")
    @NotNull
    @Positive
    private Long sourceInquiryId;

    /**
     * 合并保留单。
     */
    @ApiModelProperty(value = "合并保留单")
    @NotNull
    @Positive
    private Long targetInquiryId;

}
