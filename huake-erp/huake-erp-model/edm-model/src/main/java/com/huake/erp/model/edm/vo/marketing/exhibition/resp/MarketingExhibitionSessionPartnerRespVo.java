package com.huake.erp.model.edm.vo.marketing.exhibition.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 展会届次合作方返参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("展会届次合作方返参")
public class MarketingExhibitionSessionPartnerRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -6722061385989161366L;

    @ApiModelProperty("合作方ID")
    private Long partnerId;

    @ApiModelProperty("合作方类型")
    private Integer partnerType;

    @ApiModelProperty("合作方名称")
    private String partnerName;

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("邮箱")
    private String contactEmail;
}
