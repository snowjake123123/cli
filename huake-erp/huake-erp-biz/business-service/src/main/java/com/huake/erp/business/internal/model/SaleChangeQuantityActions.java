package com.huake.erp.business.internal.model;

import com.huake.erp.wms.api.dto.AllocationCancelReqDto;
import com.huake.erp.wms.api.dto.PickCancelReqDto;
import com.huake.erp.wms.api.dto.SalesInventoryCommitmentAdjustReqDto;
import java.util.List;

/**
 * 销售减量需要调用的普通库存撤拣、取消分配和释放占用请求，不包含出库冲销或直发冲销。
 *
 * @author 杨海生
 * @since 2026-11-05
 * @param picks 按原拣货记录确定的待撤销数量
 * @param allocations 各条原分配明细ID及需要取消的数量
 * @param commitment 普通库存占用的最终数量及指定入库实收明细；无需调整时为空
 */
public record SaleChangeQuantityActions(List<PickCancelReqDto> picks, List<AllocationCancelReqDto> allocations,
                                        SalesInventoryCommitmentAdjustReqDto commitment) {
}
