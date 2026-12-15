package com.huake.erp.wms.vo.req;


import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import io.swagger.annotations.ApiModel;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 库存-产品数量
 *
 * @author wangkai
 * @since 2023-04-06
 */

@Data
@ApiModel(value = "wmsInvPdCount", description = "库存-产品数量")
public class WmsInvPdCount implements Serializable {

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
     * 仓库类型 1-标准 2-赠品 3-次品 详见WarehouseTypeEnum， 默认标准
     */
    private Integer warehouseType = WarehouseTypeEnum.STANDARD.getValue();

    /**
     * 仓库id
     */
    private Long warehouseId;

    /**
     * 仓位id
     */
    private Long positionId;


    /**
     * 数量
     */
    private BigDecimal count = BigDecimal.ZERO;

    public String groupBySaleSkuPd() {
        return "" + saleId + skuPdId;
    }

    public String groupByWarehouseSkuPd() {
        return "" + warehouseType + skuPdId;
    }

    public String groupBySkuPdWhsPos() {
        return "" + this.skuPdId + this.warehouseId + this.positionId;
    }

}
