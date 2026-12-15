package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 电商订单物流信息
 *
 * @author 杨海生
 * @since 2026-04-20
 */
@Getter
@Setter
@ToString
@ApiModel("电商订单物流信息")
public class BizEcommerceOrderLogisticsInfoVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("地址标签id")
    private Long addressLabelId;

    @ApiModelProperty("地址标签")
    private String addressLabel;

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

    @ApiModelProperty("运输单号")
    private String logisticsTrackingNo;

    @ApiModelProperty("承运商")
    private String logisticsCarrier;

    @ApiModelProperty("包裹数")
    private Integer parcelCount;

    @ApiModelProperty("运费")
    private BigDecimal freight;

    @ApiModelProperty("物流备注")
    private String logisticsRemark;
}
