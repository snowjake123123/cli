package com.huake.erp.marketing.lead.aggregation.dto.payload;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 官网线索原始Payload
 *
 * @author 杨海生
 * @since 2026-06-17
 */
@Getter
@Setter
@ToString
@ApiModel(value = "WebsiteLeadPayloadDto", description = "官网线索原始Payload")
public class WebsiteLeadPayloadDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 6876577231209254809L;

    @ApiModelProperty("官网提交唯一ID")
    private String leadId;

    @ApiModelProperty("姓名")
    private String name;

    @ApiModelProperty("手机号")
    private String phone;

    @ApiModelProperty("邮箱")
    private String email;

    @ApiModelProperty("公司")
    private String company;

    @ApiModelProperty("留言")
    private String message;
}
