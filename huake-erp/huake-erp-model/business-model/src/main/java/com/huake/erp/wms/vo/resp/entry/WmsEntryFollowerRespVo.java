package com.huake.erp.wms.vo.resp.entry;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 入库单
 *
 * @author kimi
 * @since 2023-04-03
 **/
@Setter
@Getter
@ToString
@ApiModel(value = "WmsEntryFollowerRespVo", description = "WmsEntryFollowerRespVo")
public class WmsEntryFollowerRespVo extends WmsEntryPageVo {

    @Serial
    private static final long serialVersionUID = -45986676781473421L;

    @ApiModelProperty(value = "销售订单跟单员")
    private Long saleFollowerId;

    @ApiModelProperty(value = "销售订单跟单员")
    private String saleFollowerName;

}
