package com.huake.erp.wms.vo.req;


import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;


/**
 * 库存-自动冻结-冻结参数
 *
 * @author wangkai
 * @since 2023-04-06
 */

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "wmsInvFrzAutoReq", description = "库存-自动冻结-冻结参数")
public class WmsInvFrzAutoReq extends WmsInvRelationParam {

    @Serial
    private static final long serialVersionUID = -8624649709396285107L;

    /**
     * 冻结明细
     */
    @ApiModelProperty(value = "产品冻结明细")
    private List<WmsInvPdCount> pdList = new ArrayList<>();

    public WmsInvFrzAutoReq(Integer orderType, Long orderId, String orderCode, Long orderCreateBy, String remark) {
        super(orderType, orderId, orderCode, orderCreateBy, remark);
    }

    public WmsInvFrzAutoReq(Integer orderType, Long orderId, String orderCode, Long orderCreateBy) {
        super(orderType, orderId, orderCode, orderCreateBy);
    }

    /**
     * 添加产品明细，可指定标品赠品次品
     *
     * @param skuPdId 产品skuPdId
     */
    public void addSkuPd(Long skuPdId, BigDecimal count, Integer warehouseType) {
        WmsInvPdCount p = new WmsInvPdCount();
        p.setSkuPdId(skuPdId);
        p.setCount(count);
        p.setWarehouseType(warehouseType);
        pdList.add(p);
    }

    /**
     * 添加产品明细,仅标准库
     *
     * @param skuPdId 产品skuPdId
     */
    public void addSkuPd(Long skuPdId, BigDecimal count) {
        WmsInvPdCount p = new WmsInvPdCount();
        p.setSkuPdId(skuPdId);
        p.setCount(count);
        p.setWarehouseType(WarehouseTypeEnum.STANDARD.getValue());
        pdList.add(p);
    }

    /**
     * 增加仓库仓位冻结明细
     *
     * @param skuPdId     skuPdId
     * @param count       冻结数量
     * @param warehouseId 仓库id
     * @param positionId  仓位id
     */
    public void addSkuPdWarehouse(Long skuPdId, BigDecimal count, Long warehouseId, Long positionId) {
        WmsInvPdCount p = new WmsInvPdCount();
        p.setSkuPdId(skuPdId);
        p.setCount(count);
        p.setWarehouseType(WarehouseTypeEnum.STANDARD.getValue());
        p.setWarehouseId(warehouseId);
        p.setPositionId(positionId);
        pdList.add(p);
    }
}
