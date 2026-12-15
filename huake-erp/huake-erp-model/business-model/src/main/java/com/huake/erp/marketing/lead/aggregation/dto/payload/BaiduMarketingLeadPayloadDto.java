package com.huake.erp.marketing.lead.aggregation.dto.payload;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 百度营销线索原始Payload
 *
 * @author 杨海生
 * @since 2026-06-17
 */
@Getter
@Setter
@ToString
@ApiModel(value = "BaiduMarketingLeadPayloadDto", description = "百度营销线索原始Payload")
public class BaiduMarketingLeadPayloadDto implements Serializable {

    @Serial
    private static final long serialVersionUID = -2943040983717425051L;

    @ApiModelProperty("线索ID")
    private String clueId;

    @ApiModelProperty("网民百度账户")
    private String userName;

    @ApiModelProperty("手机号")
    private String cluePhoneNumber;

    @ApiModelProperty("邮箱")
    private String emailAccount;

    @ApiModelProperty("微信")
    private String wechatAccount;

    @ApiModelProperty("咨询会话或表单内容")
    private String formDetail;

    @ApiModelProperty("线索附加内容")
    private String additionalContent;

    @ApiModelProperty("省份")
    private String areaProvince;

    @ApiModelProperty("城市")
    private String area;
}
