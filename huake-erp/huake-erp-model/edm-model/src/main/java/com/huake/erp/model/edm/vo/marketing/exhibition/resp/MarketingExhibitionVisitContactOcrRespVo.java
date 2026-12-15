package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 展会拜访名片 OCR 联系人返参。
 *
 * @author Codex
 * @since 2026-07-07
 */
@Data
@ApiModel("展会拜访名片OCR联系人返参")
public class MarketingExhibitionVisitContactOcrRespVo {

    @ApiModelProperty("联系人姓名")
    private String contactName;

    @ApiModelProperty("性别，OCR不自动推断")
    private Integer gender;

    @ApiModelProperty("职务")
    private String positionName;

    @ApiModelProperty("固定座机")
    private String telephone;

    @ApiModelProperty("联系电话")
    private String mobile;

    @ApiModelProperty("工作电话")
    private String workPhone;

    @ApiModelProperty("联系邮箱")
    private String email;

    @ApiModelProperty("主联系人")
    private Integer primaryFlag;

    @ApiModelProperty("排序")
    private Integer sort;
}
