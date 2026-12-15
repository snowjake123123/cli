package com.huake.erp.marketing.lead.aggregation.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * 线索聚合标准线索DTO
 *
 * @author 杨海生
 * @since 2026-06-12
 */
@Getter
@Setter
@ToString
@ApiModel(value = "MarketingLeadAggregationStandardLeadDto", description = "线索聚合标准线索DTO")
public class MarketingLeadAggregationStandardLeadDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 7986549034864242622L;

    @ApiModelProperty("来源配置ID")
    private Long sourceId;

    @ApiModelProperty("来源平台")
    private Integer sourcePlatform;

    @ApiModelProperty("平台线索ID")
    private String platformLeadId;

    @ApiModelProperty("线索或客户名称")
    private String leadName;

    @ApiModelProperty("客户名称")
    private String customerName;

    @ApiModelProperty("联系人姓名")
    private String contactName;

    @ApiModelProperty("联系电话")
    private String phone;

    @ApiModelProperty("邮箱")
    private String email;

    @ApiModelProperty("性别：0男 1女 2未知")
    private Integer gender;

    @ApiModelProperty("微信")
    private String wechat;

    @ApiModelProperty("QQ")
    private String qq;

    @ApiModelProperty("WhatsApp")
    private String whatsapp;

    @ApiModelProperty("职务")
    private String duty;

    @ApiModelProperty("公司名称")
    private String companyName;

    @ApiModelProperty("留言或线索内容")
    private String message;

    @ApiModelProperty("联系人备注")
    private String contactRemarks;

    @ApiModelProperty("国家")
    private String countryName;

    @ApiModelProperty("省份")
    private String provinceName;

    @ApiModelProperty("城市")
    private String cityName;

    @ApiModelProperty("大洲名称")
    private String regionName;

    @ApiModelProperty("区县名称")
    private String countyName;

    @ApiModelProperty("详细地址")
    private String detailAddress;

    @ApiModelProperty("原始字段映射")
    private Map<String, Object> rawFieldMap;
}
