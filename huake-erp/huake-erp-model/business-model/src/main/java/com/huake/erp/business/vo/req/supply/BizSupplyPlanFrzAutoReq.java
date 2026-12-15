package com.huake.erp.business.vo.req.supply;

import com.huake.erp.wms.vo.req.WmsInvRelationParam;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 供货计划单-自动冻结-冻结参数
 *
 * @author heyangyang
 * @since 2026-05-20
 */

@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizSupplyPlanFrzAutoReq", description = "供货计划单库存-自动冻结-冻结参数")
public class BizSupplyPlanFrzAutoReq extends WmsInvRelationParam implements Serializable {
    @Serial
    private static final long serialVersionUID = 826101091970966292L;

    /**
     * 产品冻结明细
     */
    private List<BizSupplyPlanPdCountReqVo> pdList;

    /**
     * 添加产品明细，可指定标品赠品次品
     *
     * @param skuPdId 产品skuPdId
     */
    public void addSkuPd(Long skuPdId, BigDecimal count, Integer warehouseType) {
        BizSupplyPlanPdCountReqVo p = new BizSupplyPlanPdCountReqVo();
        p.setSkuPdId(skuPdId);
        p.setCount(count);
        p.setWarehouseType(warehouseType);
        pdList.add(p);
    }

}
