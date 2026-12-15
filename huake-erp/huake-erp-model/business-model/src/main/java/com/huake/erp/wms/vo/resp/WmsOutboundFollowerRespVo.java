package com.huake.erp.wms.vo.resp;

import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 出库单
 *
 * @author kimi
 * @since 2023-04-03
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "WmsOutboundFollowerRespVo", description = "WmsOutboundFollowerRespVo")
public class WmsOutboundFollowerRespVo extends WmsOutboundDeliveryBase {
    private static final long serialVersionUID = -45986676781473421L;

    @ApiModelProperty(value = "销售订单跟单员")
    private Long saleFollowerId;

    @ApiModelProperty(value = "销售订单跟单员")
    private String saleFollowerName;

}
