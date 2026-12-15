package com.huake.erp.system.api.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 品牌签名信息DTO
 *
 * @author 杨海生
 * @since 2025-7-25
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@ApiModel(value = "BrandSignInfoDto", description = "品牌签名信息DTO")
public class BrandSignInfoDto implements Serializable {

    @ApiModelProperty("品牌网址")
    private String brandSite;

    @ApiModelProperty("品牌中文名称")
    private String brandNameCn;

    @ApiModelProperty("品牌英文名称")
    private String brandNameEn;

    @ApiModelProperty("品牌LOGO")
    private String brandLogoId;

    @ApiModelProperty("品牌固定电话")
    private String telephone;

    @ApiModelProperty("品牌经营地址")
    private String businessAddress;

    @ApiModelProperty("品牌经营英文地址")
    private String businessAddressEn;

    @ApiModelProperty("品牌邮政编码")
    private String brandPostCode;
}