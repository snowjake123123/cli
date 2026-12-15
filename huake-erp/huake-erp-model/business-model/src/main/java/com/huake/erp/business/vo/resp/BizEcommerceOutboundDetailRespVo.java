package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 电商出库单详情返回对象
 *
 * @author 杨海生
 * @since 2026-04-22
 */
@Getter
@Setter
@ToString
@ApiModel("电商出库单详情返回对象")
public class BizEcommerceOutboundDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("基本信息")
    private BizEcommerceOutboundBaseDetailRespVo outboundBase;

    @ApiModelProperty("产品信息")
    private List<BizEcommerceOutboundProductRespVo> productList;

    @ApiModelProperty("物流信息")
    private BizEcommerceOutboundLogisticsInfoRespVo logisticsInfo;

    @ApiModelProperty("运输信息")
    private List<BizEcommerceOutboundTransportRespVo> transportList;
}
