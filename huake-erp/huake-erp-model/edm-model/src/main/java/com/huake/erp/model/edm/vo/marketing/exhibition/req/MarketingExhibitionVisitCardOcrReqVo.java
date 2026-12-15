package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 展会拜访名片 OCR 入参。
 *
 * @author Codex
 * @since 2026-07-07
 */
@Data
@ApiModel("展会拜访名片OCR入参")
public class MarketingExhibitionVisitCardOcrReqVo {

    @ApiModelProperty("名片文件ID")
    private Long cardFileId;

    @ApiModelProperty("参展计划ID")
    private Long planId;
}
