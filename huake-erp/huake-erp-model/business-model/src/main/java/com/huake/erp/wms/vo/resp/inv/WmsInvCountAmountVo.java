package com.huake.erp.wms.vo.resp.inv;

import com.huake.erp.model.base.constants.NumberConstants;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author kimi
 * @since 2024-04-16
 **/
@Data
public class WmsInvCountAmountVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -836147972110750898L;
    /**
     * 产品ID
     */
    private Long pdId;
    private Long skuPdId;
    /**
     * 仓库ID
     */
    private Long warehouseId = NumberConstants.LONG_ZERO;

    /**
     * 库存数量
     */
    private BigDecimal invCount = BigDecimal.ZERO;

    /**
     * 库存金额
     */
    private BigDecimal amount = BigDecimal.ZERO;
    /**
     * 单价
     */
    private BigDecimal unitPrice = BigDecimal.ZERO;


    public String groupBySkuPdWhs() {
        return "" + this.skuPdId + this.warehouseId;
    }
}
