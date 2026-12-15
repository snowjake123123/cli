package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.entity.WmsInventoryCostLayer;
import com.huake.erp.wms.service.inv.model.InventoryCostLayerChange;
import com.huake.erp.wms.service.inv.model.InventoryCostDimension;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 库存成本层持久化映射
 *
 * @author 杨海生
 * @since 2026-08-10
 */
@Mapper
public interface WmsInventoryCostLayerMapper extends BaseMapper<WmsInventoryCostLayer> {

    /**
     * 查询成功补修审计明确绑定本实收需求及目标订单的公共FIFO拆转层。
     *
     * @param dimension 目标专项成本维度
     * @param movementId 物理实收流水
     * @param movementDetailId 物理实收流水明细
     * @param tenantId 当前租户
     * @param orgId 当前组织
     * @return 有完整补修关系的实际成本层ID
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> historicalScopeLayerIds(@Param("dimension") InventoryCostDimension dimension,
                                      @Param("movementId") Long movementId,
                                      @Param("movementDetailId") Long movementDetailId,
                                      @Param("tenantId") Long tenantId, @Param("orgId") Long orgId);

    /**
     * 使用原状态、原版本和原余额更新 FIFO 成本层。
     *
     * @param layer 新成本层余额和状态
     * @param oldRemainingQty 原剩余数量
     * @param oldRemainingAmount 原剩余金额
     * @param oldStatus 原状态
     * @param oldVersion 原版本
     * @return 更新行数
     */
    int updateBalanceByVersion(@Param("layer") WmsInventoryCostLayer layer,
                               @Param("oldRemainingQty") BigDecimal oldRemainingQty,
                               @Param("oldRemainingAmount") BigDecimal oldRemainingAmount,
                               @Param("oldStatus") Integer oldStatus,
                               @Param("oldVersion") Long oldVersion);

    /**
     * 批量使用原余额和原版本更新 FIFO 成本层。
     *
     * @param changes 成本层变更项
     * @param updateBy 更新人
     * @param orgId 组织 ID
     * @param tenantId 租户 ID
     * @return 更新行数
     */
    int updateBalanceBatchByVersion(@Param("changes") List<InventoryCostLayerChange> changes,
                                    @Param("updateBy") Long updateBy,
                                    @Param("orgId") Long orgId,
                                    @Param("tenantId") Long tenantId);
}
