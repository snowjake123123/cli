package com.huake.erp.model.edm.vo.marketing.exhibition.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 我的展会服务商保存入参。
 *
 * @author 杨海生
 * @since 2026-07-07
 */
@Data
@ApiModel("我的展会服务商保存入参")
public class MarketingExhibitionMineProviderSaveReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 5642108944306446184L;

    @ApiModelProperty("服务商维护记录ID，编辑必填")
    private Long providerRelId;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("届次ID")
    private Long sessionId;

    @ApiModelProperty("服务商档案ID")
    private Long providerId;

    @ApiModelProperty("服务商编码")
    private String providerCode;

    @ApiModelProperty("服务商名称")
    private String providerName;

    @ApiModelProperty("联系人ID")
    private Long contactId;

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("联系邮箱")
    private String contactEmail;

    @ApiModelProperty("服务内容")
    private String serviceContent;

    @ApiModelProperty("报价金额")
    private BigDecimal quoteAmount;

    @ApiModelProperty("币别ID")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;
}
