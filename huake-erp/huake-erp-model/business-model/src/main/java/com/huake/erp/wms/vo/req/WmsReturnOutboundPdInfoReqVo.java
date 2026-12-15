package com.huake.erp.wms.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 退货出库单产品仓库仓位信息查询请求类
 *
 * @author 杨海生
 * @since 2026-08-26
 */
@Getter
@Setter
@ApiModel(value = "WmsReturnOutboundPdInfoReqVo", description = "退货出库单产品仓库仓位信息查询请求类")
public class WmsReturnOutboundPdInfoReqVo implements Serializable {

    /**
     * 退货出库单 ID
     */
    @ApiModelProperty(value = "退货出库单 ID")
    private Long billId;

    /**
     * 退货出库产品行 ID
     */
    @ApiModelProperty(value = "退货出库产品行 ID")
    private Long outboundProductId;
}
