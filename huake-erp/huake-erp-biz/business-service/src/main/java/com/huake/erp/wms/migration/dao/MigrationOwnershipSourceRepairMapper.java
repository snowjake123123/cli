package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.api.dto.migration.InventoryRepairBatchReqDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 原 IBD 专项标记与真实订单行的有界只读取证。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MigrationOwnershipSourceRepairMapper {
    /**
     * 查询当前组织内指定原 IBD 的全部来源候选，不折叠冲突。
     *
     * @param request 内部批次范围
     * @param ibdIds  原 IBD 主键，非空且最多1000项
     * @return 全部状态数量、标记、订单和产品行候选
     */
    List<Map<String, Object>> sources(@Param("request") InventoryRepairBatchReqDto request,
                                      @Param("ibdIds") List<Long> ibdIds);

    /**
     * 按WMS直接证明的入库及冲销明细读取全部当前双账，保留迁移代桥接供严格核对。
     *
     * @param request     已认证组织范围
     * @param movementIds 有界直接明细ID
     * @return 成本双账及原方法、数量、金额证据
     */
    List<Map<String, Object>> receiptCosts(@Param("request") InventoryRepairBatchReqDto request,
                                           @Param("movementIds") List<Long> movementIds);

    /**
     * 读取原实收精确来源成本层，不以同SKU其他层抵补已冲销来源。
     *
     * @param request     已认证组织范围
     * @param movementIds 有界原创建明细ID
     * @return 原来源全部成本层余量
     */
    List<Map<String, Object>> receiptLayers(@Param("request") InventoryRepairBatchReqDto request,
                                            @Param("movementIds") List<Long> movementIds);

    /**
     * 读取已冲销FIFO切片直接引用的当前来源结转，重复或缺失交由取证规则拒绝。
     *
     * @param request 已认证组织范围
     * @param settlementIds 有界来源结转主键
     * @return 当前原入库来源及其迁移代
     */
    List<Map<String, Object>> receiptSliceSources(@Param("request") InventoryRepairBatchReqDto request,
                                                 @Param("settlementIds") List<Long> settlementIds);
}
