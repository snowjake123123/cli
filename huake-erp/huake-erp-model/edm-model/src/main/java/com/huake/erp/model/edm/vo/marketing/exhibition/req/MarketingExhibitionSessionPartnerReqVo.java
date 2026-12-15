package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 展会届次合作方入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会届次合作方入参")
public class MarketingExhibitionSessionPartnerReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5507560868118742922L;

    @ApiModelProperty("合作方ID")
    private Long partnerId;

    @ApiModelProperty("合作方名称")
    private String partnerName;

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("邮箱")
    private String contactEmail;
}
