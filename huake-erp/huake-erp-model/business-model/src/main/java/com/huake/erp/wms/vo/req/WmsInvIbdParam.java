package com.huake.erp.wms.vo.req;


import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 库存-入库参数
 *
 * @author wangkai
 * @since 2023-04-06
 */

@Data
@ApiModel(value = "wmsInvIbdParam", description = "库存-入库参数")
public class WmsInvIbdParam implements Serializable {

    @Serial
    private static final long serialVersionUID = 5332086473189167149L;
    /**
     * 产品ID: 必传
     */
    private Long pdId;

    /**
     * 产品skuPdId
     */
    private Long skuPdId;

    /**
     * 仓库ID: 必传
     */
    private Long warehouseId;

    /**
     * 仓位数量
     */
    private List<WmsInvPos> posList;

    /**
     * 入库单价
     */
    private BigDecimal unitPrice = BigDecimal.ZERO;

    /**
     * 入库成本
     */
    private BigDecimal cost;

    /**
     * 冻结数量
     */
    @ApiModelProperty(value = "冻结数量")
    private BigDecimal frzCount = BigDecimal.ZERO;

    public String getSkuUniqueKey() {
        return "" + this.warehouseId + NumberConstants.LONG_ZERO + this.skuPdId;
    }

    public String getSkuUniqueKey(Long posId) {
        return "" + this.warehouseId + posId + this.skuPdId;
    }

    public String getSkuInvRespKey() {
        return "" + this.skuPdId + this.warehouseId;
    }

    public BigDecimal getCount() {
        return this.posList.stream().map(pos -> pos.getCount()).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
