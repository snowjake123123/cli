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
 * 飞鱼CRM线索原始Payload
 *
 * @author 杨海生
 * @since 2026-06-17
 */
@Getter
@Setter
@ToString
@ApiModel(value = "FeiyuCrmLeadPayloadDto", description = "飞鱼CRM线索原始Payload")
public class FeiyuCrmLeadPayloadDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 4275573361583411198L;

    @ApiModelProperty("线索ID")
    private String id;

    @ApiModelProperty("客户ID")
    @Alias("adv_id")
    private String advId;

    @ApiModelProperty("姓名")
    private String name;

    @ApiModelProperty("电话")
    private String telphone;

    @ApiModelProperty("性别：0未知 1男 2女，也可能为男/女/未知")
    private String gender;

    @ApiModelProperty("微信")
    private String weixin;

    @ApiModelProperty("QQ")
    private String qq;

    @ApiModelProperty("邮箱")
    private String email;

    @ApiModelProperty("客户名称")
    @Alias("adv_name")
    private String advName;

    @ApiModelProperty("用户备注留言")
    private String remark;

    @ApiModelProperty("表单备注")
    @Alias("form_remark")
    private String formRemark;

    @ApiModelProperty("广告计划名称")
    @Alias("ad_name")
    private String adName;

    @ApiModelProperty("组件名称")
    @Alias("module_name")
    private String moduleName;

    @ApiModelProperty("应用名称")
    @Alias("app_name")
    private String appName;

    @ApiModelProperty("线索转化状态")
    @Alias("clue_convert_status")
    private String clueConvertStatus;

    @ApiModelProperty("线索渠道详情")
    @Alias("clue_data_source_detail")
    private String clueDataSourceDetail;

    @ApiModelProperty("省份")
    @Alias("province_name")
    private String provinceName;

    @ApiModelProperty("城市")
    @Alias("city_name")
    private String cityName;

    @ApiModelProperty("区")
    @Alias("county_name")
    private String countyName;

    @ApiModelProperty("详细地址")
    private String address;
}
