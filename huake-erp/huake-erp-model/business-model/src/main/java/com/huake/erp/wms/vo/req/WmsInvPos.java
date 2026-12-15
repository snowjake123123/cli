package com.huake.erp.wms.vo.req;


import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 库存-仓位信息
 *
 * @author wangkai
 * @since 2023-04-06
 */

@Data
@ApiModel(value = "wmsInvInboundPosParam", description = "库存-仓位信息")
public class WmsInvPos implements Serializable {

    @Serial
    private static final long serialVersionUID = 1582458109539167735L;
    /**
     * 仓位ID
     */
    private Long positionId = NumberConstants.LONG_ZERO;

    /**
     * 数量
     */
    private BigDecimal count = BigDecimal.ZERO;
}
