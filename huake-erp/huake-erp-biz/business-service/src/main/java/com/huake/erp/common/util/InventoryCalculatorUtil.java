package com.huake.erp.common.util;

import cn.hutool.core.map.MapUtil;
import com.huake.erp.business.vo.req.OrderQuantityTransmissionVo;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 出入库数量校验工具类
 *
 * @author heyangyang
 * @since 2026-08-20
 */

public class InventoryCalculatorUtil {

    /**
     * 累计产品数量映射
     *
     * @param pdNumList 产品数量列表
     * @param normal    {@code true} 累计标品数量，{@code false} 累计赠品数量
     * @return 产品ID -> 累计数量
     */
    public static Map<Long, BigDecimal> accumulateQuantityMap(List<OrderQuantityTransmissionVo.PdNum> pdNumList, boolean normal) {
        Map<Long, BigDecimal> result = MapUtil.newHashMap();
        for (OrderQuantityTransmissionVo.PdNum pdNum : pdNumList) {
            BigDecimal quantity = normal ? pdNum.getNormalQuantity() : pdNum.getGiveawayQuantity();
            if (quantity == null) {
                quantity = BigDecimal.ZERO;
            }
            result.merge(pdNum.getPdId(), quantity, BigDecimal::add);
        }
        return result;
    }

}
