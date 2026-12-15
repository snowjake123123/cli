package com.huake.erp.wms.util;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author wangkai
 * @since 2023-09-19
 */
public final class WmsOrderTraceUtil {
    private WmsOrderTraceUtil() {
    }

    /**
     * 递归筛选所有前置订单
     *
     * @param orderId     订单ID
     * @param traceMap    订单溯源集合
     * @param preOrderIds 返回集合
     * @return 返回集合
     */
    public static Set<Long> getPreOrderIds(Long orderId, Map<Long, List<com.huake.erp.wms.entity.WmsOrderTrace>> traceMap, Set<Long> preOrderIds) {
        if (orderId == null || orderId == 0L) {
            return preOrderIds;
        }
        if (!traceMap.containsKey(orderId)) {
            return preOrderIds;
        }
        List<Long> preIds = traceMap.get(orderId)
                .stream().map(com.huake.erp.wms.entity.WmsOrderTrace::getPreOrderId).toList();

        Set<Long> rsList = new HashSet<>();
        for (Long preId : preIds) {
            preOrderIds.add(preId);
            rsList.addAll(getPreOrderIds(preId, traceMap, preOrderIds));
        }
        return rsList;
    }
}
