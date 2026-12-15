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
 * 抖音来客线索原始Payload
 *
 * @author 杨海生
 * @since 2026-06-17
 */
@Getter
@Setter
@ToString
@ApiModel(value = "DouyinLaikeLeadPayloadDto", description = "抖音来客线索原始Payload")
public class DouyinLaikeLeadPayloadDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 813080402931902369L;

    @ApiModelProperty("线索ID")
    @Alias("clue_id")
    private String clueId;

    @ApiModelProperty("姓名")
    private String name;

    @ApiModelProperty("性别：0未知 1男 2女")
    private Integer gender;

    @ApiModelProperty("手机号")
    private String telephone;

    @ApiModelProperty("加密手机号")
    @Alias("enc_telephone")
    private String encTelephone;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("线索意向")
    @Alias("clue_intention")
    private String clueIntention;

    @ApiModelProperty("咨询产品")
    @Alias("product_name")
    private String productName;

    @ApiModelProperty("投放计划")
    @Alias("promotion_name")
    private String promotionName;

    @ApiModelProperty("手机号归属地")
    @Alias("tel_addr")
    private String telAddr;

    @ApiModelProperty("线索创建时间")
    @Alias("create_time_detail")
    private String createTimeDetail;

    @ApiModelProperty("线索归属人")
    @Alias("clue_owner_name")
    private String clueOwnerName;

    @ApiModelProperty("员工昵称")
    @Alias("staff_nickname")
    private String staffNickname;

    @ApiModelProperty("区县，抖音字段命名与飞鱼保持一致")
    @Alias("country_name")
    private String countryName;

    @ApiModelProperty("省份")
    @Alias("province_name")
    private String provinceName;

    @ApiModelProperty("自动生成省份")
    @Alias("auto_province_name")
    private String autoProvinceName;

    @ApiModelProperty("城市")
    @Alias("city_name")
    private String cityName;

    @ApiModelProperty("自动生成城市")
    @Alias("auto_city_name")
    private String autoCityName;

    @ApiModelProperty("区县")
    @Alias("county_name")
    private String countyName;

    @ApiModelProperty("地址")
    private String address;
}
