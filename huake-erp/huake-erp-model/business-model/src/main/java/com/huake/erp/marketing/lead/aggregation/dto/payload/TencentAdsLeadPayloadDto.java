package com.huake.erp.marketing.lead.aggregation.dto.payload;

import cn.hutool.core.annotation.Alias;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 腾讯广告线索原始Payload
 *
 * @author 杨海生
 * @since 2026-06-17
 */
@Getter
@Setter
@ToString
@ApiModel(value = "TencentAdsLeadPayloadDto", description = "腾讯广告线索原始Payload")
public class TencentAdsLeadPayloadDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 759926134039219540L;

    @ApiModelProperty("线索ID")
    @Alias("leads_id")
    private String leadsId;

    @ApiModelProperty("姓名")
    @Alias("leads_name")
    private String leadsName;

    @ApiModelProperty("电话")
    @Alias("leads_tel")
    private String leadsTel;

    @ApiModelProperty("邮箱")
    @Alias("leads_email")
    private String leadsEmail;

    @ApiModelProperty("动态表单字段")
    private String bundle;

    @ApiModelProperty("互动内容")
    @Alias("custom_qa")
    private String customQa;

    @ApiModelProperty("全部跟进记录")
    @Alias("all_follow_records")
    private String allFollowRecords;

    @ApiModelProperty("国籍")
    private String nationality;

    @ApiModelProperty("性别")
    @Alias("leads_gender")
    private String leadsGender;

    @ApiModelProperty("微信")
    @Alias("leads_wechat")
    private String leadsWechat;

    @ApiModelProperty("QQ")
    @Alias("leads_qq")
    private String leadsQq;

    @ApiModelProperty("职业")
    private String profession;

    @ApiModelProperty("所在地")
    @Alias("leads_area")
    private String leadsArea;

    @ApiModelProperty("电话归属地")
    @Alias("tel_location")
    private String telLocation;

    @ApiModelProperty("详细地址")
    private String address;

    @ApiModelProperty("页面名称")
    @Alias("page_name")
    private String pageName;

    @ApiModelProperty("组件名称")
    @Alias("component_name")
    private String componentName;

    @ApiModelProperty("广告名称")
    @Alias("ad_name")
    private String adName;

    @ApiModelProperty("广告组名称")
    @Alias("adgroup_name")
    private String adgroupName;

    @ApiModelProperty("广告计划名称")
    @Alias("campaign_name")
    private String campaignName;

    @ApiModelProperty("素材名称")
    @Alias("creative_name")
    private String creativeName;

    @ApiModelProperty("线索行为时间")
    @Alias("leads_action_time")
    private String leadsActionTime;

    @ApiModelProperty("线索创建时间")
    @Alias("leads_create_time")
    private String leadsCreateTime;
}
