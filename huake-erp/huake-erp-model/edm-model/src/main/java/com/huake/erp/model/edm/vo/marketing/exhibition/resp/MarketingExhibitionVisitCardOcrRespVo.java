package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 展会拜访名片 OCR 返参。
 *
 * @author Codex
 * @since 2026-07-07
 */
@Data
@ApiModel("展会拜访名片OCR返参")
public class MarketingExhibitionVisitCardOcrRespVo {

    @ApiModelProperty("名片文件ID")
    private Long cardFileId;

    @ApiModelProperty("OCR状态")
    private String ocrStatus;

    @ApiModelProperty("OCR供应商")
    private String provider;

    @ApiModelProperty("整体置信度")
    private BigDecimal confidence;

    @ApiModelProperty("公司名称")
    private String companyName;

    @ApiModelProperty("公司网址")
    private String companyWebsite;

    @ApiModelProperty("公司地址")
    private String companyAddress;

    @ApiModelProperty("OCR原始文本")
    private String rawText;

    @ApiModelProperty("联系人")
    private List<MarketingExhibitionVisitContactOcrRespVo> contactList;
}
