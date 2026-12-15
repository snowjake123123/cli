package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 电商出库单物流地址信息返回对象
 *
 * @author 杨海生
 * @since 2026-04-24
 */
@Getter
@Setter
@ToString
@ApiModel("电商出库单物流地址信息返回对象")
public class BizEcommerceOutboundLogisticsInfoRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("物流国家id")
    private Long countryId;

    @ApiModelProperty("物流国家")
    private String countryName;

    @ApiModelProperty("物流省/州id")
    private Long provinceId;

    @ApiModelProperty("物流省/州")
    private String provinceName;

    @ApiModelProperty("物流城市id")
    private Long cityId;

    @ApiModelProperty("物流城市")
    private String cityName;

    @ApiModelProperty("物流详细地址")
    private String detailAddress;
}
