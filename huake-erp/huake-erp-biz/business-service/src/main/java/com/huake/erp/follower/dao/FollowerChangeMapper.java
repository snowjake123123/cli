package com.huake.erp.follower.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.follower.vo.req.SaleOrderFollowerItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 变更跟单员Mapper
 * 批量修改销售订单及下游单据的跟单员字段
 * 使用临时表 tmp_follower_pairs（MEMORY引擎）存储 (saleOrderId, originalFollowerId) 对，
 * 避免每次UPDATE都构建UNION ALL派生表，大幅提升批量性能。
 * MEMORY引擎使用HASH索引，等值查找O(1)，比InnoDB B-tree更快。
 * <p>
 * 会话级批量优化：在批量UPDATE期间关闭 unique_checks 和 foreign_key_checks，
 * 减少InnoDB的二级索引检查和外键约束检查开销，UPDATE完成后恢复。
 *
 * @author system
 * @since 2026-05-06
 */
@Mapper
public interface FollowerChangeMapper {

    // ==================== 临时表管理 ====================

    /**
     * 创建临时表 tmp_follower_pairs（如果已存在则先删除）
     * 使用MEMORY引擎 + HASH索引，比InnoDB临时表更快
     * 跳过租户拦截器（临时表无 tenant_id 列）
     */
    @InterceptorIgnore(tenantLine = "1", blockAttack = "1")
    void createTempFollowerPairsTable();

    /**
     * 批量写入 (saleOrderId, originalFollowerId) 对到临时表
     * 跳过租户拦截器（临时表无 tenant_id 列）
     */
    @InterceptorIgnore(tenantLine = "1")
    void batchInsertFollowerPairs(@Param("saleOrderItems") List<SaleOrderFollowerItem> saleOrderItems);

    /**
     * 删除临时表 tmp_follower_pairs
     * 跳过租户拦截器
     */
    @InterceptorIgnore(tenantLine = "1", blockAttack = "1")
    void dropTempFollowerPairsTable();

    // ==================== 会话级批量优化 ====================

    /**
     * 开启批量优化模式：关闭 unique_checks 和 foreign_key_checks
     * 减少InnoDB二级索引检查和外键约束检查开销，提升批量UPDATE性能
     * 注意：仅在单事务内使用，事务结束后必须调用 setBulkOptimizationsOff 恢复
     */
    @InterceptorIgnore(tenantLine = "1", blockAttack = "1")
    void setBulkOptimizationsOn();

    /**
     * 关闭批量优化模式：恢复 unique_checks 和 foreign_key_checks
     */
    @InterceptorIgnore(tenantLine = "1", blockAttack = "1")
    void setBulkOptimizationsOff();

    // ==================== 销售订单（始终更新，不匹配原跟单员） ====================

    /**
     * 修改内销订单跟单员
     */
    int updateDomesticOrderFollower(@Param("newFollowerId") Long newFollowerId);

    /**
     * 修改出口订单跟单员
     */
    int updateExportOrderFollower(@Param("newFollowerId") Long newFollowerId);

    // ==================== 下游单据（matchOriginal时配对匹配原跟单员） ====================

    /**
     * 修改供货计划单跟单员
     */
    int updateSupplyPlanFollower(@Param("sourceOrderType") Integer sourceOrderType,
                                 @Param("newFollowerId") Long newFollowerId,
                                 @Param("matchOriginal") boolean matchOriginal);

    /**
     * 修改采购订单跟单员
     */
    int updatePurchaseOrderFollower(@Param("newFollowerId") Long newFollowerId,
                                    @Param("matchOriginal") boolean matchOriginal);

    /**
     * 修改入库提醒单跟单员（通过采购订单关联）
     */
    int updateInventoryReminderFollower(@Param("sourceOrderType") Integer sourceOrderType,
                                        @Param("newFollowerId") Long newFollowerId,
                                        @Param("matchOriginal") boolean matchOriginal);

    /**
     * 修改工厂发货单跟单员（通过采购订单关联）
     */
    int updateFactoryInvoiceFollower(@Param("sourceOrderType") Integer sourceOrderType,
                                     @Param("newFollowerId") Long newFollowerId,
                                     @Param("matchOriginal") boolean matchOriginal);

    /**
     * 修改采购入库单跟单员
     */
    int updateEntryFollower(@Param("newFollowerId") Long newFollowerId,
                            @Param("matchOriginal") boolean matchOriginal);

    /**
     * 修改出运计划单跟单员
     */
    int updateInvoiceFollower(@Param("saleOrderType") Integer saleOrderType,
                              @Param("newFollowerId") Long newFollowerId,
                              @Param("matchOriginal") boolean matchOriginal);

    /**
     * 修改报关单证跟单员
     */
    int updateDeclarationDocumentsFollower(@Param("newFollowerId") Long newFollowerId,
                                           @Param("matchOriginal") boolean matchOriginal);

    /**
     * 修改拣配包装单跟单员
     */
    int updatePackingFollower(@Param("saleOrderType") Integer saleOrderType,
                              @Param("newFollowerId") Long newFollowerId,
                              @Param("matchOriginal") boolean matchOriginal);

    /**
     * 修改销售出库单跟单员
     */
    int updateOutboundFollower(@Param("saleOrderType") Integer saleOrderType,
                               @Param("newFollowerId") Long newFollowerId,
                               @Param("matchOriginal") boolean matchOriginal);

    /**
     * 修改物流结算单跟单员
     */
    int updateSettlementFollower(@Param("saleOrderType") Integer saleOrderType,
                                 @Param("newFollowerId") Long newFollowerId,
                                 @Param("matchOriginal") boolean matchOriginal);
}
