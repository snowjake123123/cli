package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 电商出库单运输信息返回对象
 *
 * @author 杨海生
 * @since 2026-04-24
 */
@Getter
@Setter
@ToString
@ApiModel("电商出库单运输信息返回对象")
public class BizEcommerceOutboundTransportRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("运输信息id")
    private Long id;

    @ApiModelProperty("运输单号")
    private String trackingNumber;

    @ApiModelProperty("承运商名称")
    private String carrierName;

    @ApiModelProperty("承运商id")
    private Long carrierId;

    @ApiModelProperty("包裹数")
    private Integer parcelCount;

    @ApiModelProperty("币别id")
    private Long currencyId;

    @ApiModelProperty("币别名称")
    private String currencyName;

    @ApiModelProperty("运费")
    private BigDecimal freight;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("排序")
    private Integer sort;
}
