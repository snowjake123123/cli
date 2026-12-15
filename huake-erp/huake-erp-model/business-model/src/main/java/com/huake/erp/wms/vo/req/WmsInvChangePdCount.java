package com.huake.erp.wms.vo.req;


import io.swagger.annotations.ApiModel;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * 库存-产品数量
 *
 * @author wangkai
 * @since 2023-04-06
 */

@Data
@ApiModel(value = "WmsInvChangePdCount", description = "库存-产品数量")
public class WmsInvChangePdCount implements Serializable {

    @Serial
    private static final long serialVersionUID = -2035242331906543227L;
    /**
     * 销售订单id
     */
    private Long saleId;
    /**
     * 产品ID: 必传
     */
    private Long skuPdId;

    /**
     * 数量
     */
    private BigDecimal newCount;
    private BigDecimal oldCount;

    public void setNewCount(BigDecimal newCount) {
        this.newCount = Objects.isNull(newCount) ? BigDecimal.ZERO : newCount;
    }

    public void setOldCount(BigDecimal oldCount) {
        this.oldCount = Objects.isNull(oldCount) ? BigDecimal.ZERO : oldCount;
    }


    public String groupBySaleSkuPd() {
        return "" + saleId + skuPdId;
    }

}
