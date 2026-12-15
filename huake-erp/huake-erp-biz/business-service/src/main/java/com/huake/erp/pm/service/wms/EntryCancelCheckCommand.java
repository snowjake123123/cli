package com.huake.erp.pm.service.wms;

import java.util.Set;

/**
 * 入库作废前库存引用校验参数。
 *
 * @param sourceOrderIds 下游生产或委外订单 ID
 * @param cancelSourceBillType 发起作废的源头单据类型
 * @param cancelSourceBillId 发起作废的源头单据 ID
 */
public record EntryCancelCheckCommand(Set<Long> sourceOrderIds,
                                      Integer cancelSourceBillType,
                                      Long cancelSourceBillId) {
}
