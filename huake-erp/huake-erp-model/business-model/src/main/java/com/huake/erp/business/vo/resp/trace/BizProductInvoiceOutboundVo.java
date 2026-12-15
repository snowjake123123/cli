package com.huake.erp.business.vo.resp.trace;


import com.huake.erp.business.entity.BizOrderTransPlanCard;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 销售订单-备货出库跟踪vo
 *
 * @author xiaokang
 * @since 2025-03-05
 */
@Setter
@Getter
@ToString
@ApiModel(value = "BizProductInvoiceOutboundVo", description = "销售订单-物流出库跟踪vo")
public class BizProductInvoiceOutboundVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -68554760349208693L;

    @ApiModelProperty("产品信息")
    private List<BizProductOutboundTraceVo> productVo;

    @ApiModelProperty("运输方案")
    private List<BizOrderTransPlanCard> transPlanVo;

}

