package com.huake.erp.wms.vo.resp;

import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.wms.entity.WmsReturnOutboundDelivery;
import com.huake.erp.wms.entity.WmsReturnOutboundDeliveryProduct;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 退货出库单详情
 *
 * @author lwk
 * @since 2025-10-15
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "WmsReturnOutboundDeliveryVo", description = "退货出库单详情 VO")
public class WmsReturnOutboundDeliveryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 4568469194022776012L;


    @ApiModelProperty("退货出库单基本信息")
    private WmsReturnOutboundDelivery returnOutboundDelivery;
    /**
     * 运输方案
     */
    @ApiModelProperty(value = "运输方案卡片")
    private BizOrderTransPlanCard transPlanCard;

    @ApiModelProperty("产品信息")
    private List<WmsReturnOutboundDeliveryProduct> products = Lists.newArrayList();

}
