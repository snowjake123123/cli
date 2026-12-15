package com.huake.erp.business.vo.req.supply;

import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 供货计划单冻结仓库库存
 *
 * @author heyangyang
 * @since 2026-05-20
 */

@Getter
@Setter
public class BizSupplyPlanPdCountReqVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 2885239519097419456L;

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
     * 数量
     */
    private BigDecimal count = BigDecimal.ZERO;

    /**
     * 仓位id
     */
    private Long warehouseId = 0L;

}
