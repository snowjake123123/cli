package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 调拨入库落位数量按来源货源键汇总
 *
 * @author sunxk
 * @since 2026-08-10
 */
@Getter
@Setter
@ToString
@ApiModel(value = "WmsTransferInSourceLinePlacementQtyVo", description = "调拨入库落位数量按来源货源键汇总")
public class WmsTransferInSourceLinePlacementQtyVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("来源调拨出库货源稳定键")
    private String sourceLineKey;

    @ApiModelProperty("该来源键已保存落位数量合计")
    private BigDecimal placementQty;

}
