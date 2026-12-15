package com.huake.erp.wms.vo.req;


import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.util.ArrayList;
import java.util.List;


/**
 * 库存-冻结参数
 *
 * @author wangkai
 * @since 2023-04-06
 */

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "wmsInvFrzReq", description = "库存-冻结参数")
public class WmsInvFrzReq extends WmsInvRelationParam {

    @Serial
    private static final long serialVersionUID = -8624649709396285107L;

    /**
     * 冻结明细
     */
    @ApiModelProperty(value = "产品冻结明细")
    private List<WmsInvFrzPdParam> skuPdList = new ArrayList<>();
    private List<Long> ibdRecordIds = new ArrayList<>();

    public WmsInvFrzReq(Integer orderType, Long orderId, String orderCode, Long orderCreateBy, String remark) {
        super(orderType, orderId, orderCode, orderCreateBy, remark);
    }

    public WmsInvFrzReq(Integer orderType, Long orderId, String orderCode, Long orderCreateBy) {
        super(orderType, orderId, orderCode, orderCreateBy);
    }

    /**
     * 添加产品明细
     *
     * @param skuPdId 产品skuPdId
     * @return WmsInvFrzReq
     */
    public WmsInvFrzPdParam addPd(Long skuPdId, Long warehouseId) {
        WmsInvFrzPdParam p = new WmsInvFrzPdParam();
        p.setSkuPdId(skuPdId);
        p.setWarehouseId(warehouseId);
        skuPdList.add(p);
        return p;
    }
}
