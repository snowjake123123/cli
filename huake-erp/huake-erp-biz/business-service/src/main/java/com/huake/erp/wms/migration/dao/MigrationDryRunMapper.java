package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.migration.model.LegacyInboundSourceRecord;
import com.huake.erp.wms.migration.model.LegacyInheritedBatchMapping;
import com.huake.erp.wms.migration.model.MigrationActionTraceSourceRecord;
import com.huake.erp.wms.migration.model.MigrationBatchInitializationSourceRecord;
import com.huake.erp.wms.migration.model.MigrationDocumentSourceRecord;
import com.huake.erp.wms.migration.model.MigrationLegacyActionRecord;
import com.huake.erp.wms.migration.model.MigrationOutboundLineCandidate;
import com.huake.erp.wms.migration.model.MigrationSourceScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * ERP 历史迁移只读预演聚合查询。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MigrationDryRunMapper {

    /**
     * 按本页冻结主键批量查询动作三层单据候选。
     */
    List<MigrationActionTraceSourceRecord> selectFreezeActionTraceCandidates(
            @Param("sourceIds") List<Long> sourceIds);

    /**
     * 按本页绑定主键批量查询动作三层单据候选。
     */
    List<MigrationActionTraceSourceRecord> selectBindActionTraceCandidates(
            @Param("sourceIds") List<Long> sourceIds);

    /**
     * 按本页 OBD 主键批量查询出库动作三层单据候选。
     */
    List<MigrationActionTraceSourceRecord> selectOutboundActionTraceCandidates(
            @Param("sourceIds") List<Long> sourceIds);

    /**
     * 按本页 OBD 主键批量查询拣货动作三层单据候选。
     */
    List<MigrationActionTraceSourceRecord> selectPickingActionTraceCandidates(
            @Param("sourceIds") List<Long> sourceIds);

    /**
     * 按本页已拣未发销售拣配 SKU 行批量查询动作三层单据候选。
     */
    List<MigrationActionTraceSourceRecord> selectUnshippedPickingActionTraceCandidates(
            @Param("sourceIds") List<Long> sourceIds);

    /**
     * 按本页委外已拣未发材料行批量查询动作三层单据候选。
     */
    List<MigrationActionTraceSourceRecord> selectOutsourcingUnshippedPickingActionTraceCandidates(
            @Param("sourceIds") List<Long> sourceIds);

    /**
     * 按本页 IBD 主键批量查询入库动作三层单据候选。
     */
    List<MigrationActionTraceSourceRecord> selectInboundActionTraceCandidates(
            @Param("sourceIds") List<Long> sourceIds);

    /**
     * 按本页在途来源主键批量查询形成动作三层单据候选。
     */
    List<MigrationActionTraceSourceRecord> selectInTransitActionTraceCandidates(
            @Param("sourceType") Integer sourceType, @Param("sourceIds") List<Long> sourceIds);

    /**
     * 按 ERP 历史批次初始化主键游标读取 WMS 批次来源。
     *
     * @param initializationNo 初始化编号
     * @param lastId           上一批最后主键
     * @param limit            批量大小
     * @return 历史批次来源
     */
    List<MigrationBatchInitializationSourceRecord> selectLegacyBatchInitializationSources(
            @Param("initializationNo") String initializationNo, @Param("lastId") Long lastId,
            @Param("limit") Integer limit);

    /**
     * 查询缺少唯一 IBD 来源的历史批次数量。
     */
    long countLegacyBatchInitializationMismatch(@Param("initializationNo") String initializationNo);

    /**
     * 按 IBD 游标读取采购在途候选。
     *
     * @param cutoffAt 来源截止时间
     * @param lastId   上一页最后 IBD 主键
     * @param limit    单页数量
     * @return 采购在途来源
     */
    List<MigrationDocumentSourceRecord> selectPurchaseInTransitSources(@Param("cutoffAt") LocalDateTime cutoffAt,
                                                                       @Param("lastId") Long lastId,
                                                                       @Param("limit") Integer limit);

    /**
     * 按 IBD 游标读取生产在途候选。
     *
     * @param cutoffAt 来源截止时间
     * @param lastId   上一页最后 IBD 主键
     * @param limit    单页数量
     * @return 生产在途来源
     */
    List<MigrationDocumentSourceRecord> selectProductionInTransitSources(@Param("cutoffAt") LocalDateTime cutoffAt,
                                                                         @Param("lastId") Long lastId,
                                                                         @Param("limit") Integer limit);

    /**
     * 按 IBD 游标读取委外在途候选。
     *
     * @param cutoffAt 来源截止时间
     * @param lastId   上一页最后 IBD 主键
     * @param limit    单页数量
     * @return 委外在途来源
     */
    List<MigrationDocumentSourceRecord> selectOutsourcingInTransitSources(@Param("cutoffAt") LocalDateTime cutoffAt,
                                                                          @Param("lastId") Long lastId,
                                                                          @Param("limit") Integer limit);

    /**
     * 按 IBD 游标读取调拨在途候选。
     *
     * @param cutoffAt 来源截止时间
     * @param lastId   上一页最后 IBD 主键
     * @param limit    单页数量
     * @return 调拨在途来源
     */
    List<MigrationDocumentSourceRecord> selectTransferInTransitSources(@Param("cutoffAt") LocalDateTime cutoffAt,
                                                                       @Param("lastId") Long lastId,
                                                                       @Param("limit") Integer limit);

    /**
     * 按订单产品行读取没有任何 IBD 的历史在途形成根，补齐未入库但已经形成在途的单据。
     *
     * @param sourceType 来源单据类型
     * @param cutoffAt   来源截止时间
     * @param lastId     上一页来源产品行主键
     * @param limit      单页数量
     * @return 未入库在途形成根
     */
    List<MigrationDocumentSourceRecord> selectInTransitFormationRoots(@Param("sourceType") Integer sourceType,
                                                                      @Param("cutoffAt") LocalDateTime cutoffAt,
                                                                      @Param("lastId") Long lastId,
                                                                      @Param("limit") Integer limit);

    /**
     * 按 IBD 主键游标读取货权候选。
     */
    List<MigrationDocumentSourceRecord> selectOwnershipSources(@Param("cutoffAt") LocalDateTime cutoffAt,
                                                               @Param("lastId") Long lastId,
                                                               @Param("limit") Integer limit);


    /**
     * 统计货权候选。
     */
    long countOwnershipSources(@Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 统计原始旧入库货权候选，不依赖历史批次准备结果。
     */
    long countOwnershipRawSources(@Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 查询未完成历史批次明细归属闭合的 IBD 数量。
     */
    long countOwnershipSourceMismatch(@Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 按余额主键游标读取旧库存余额来源。
     *
     * @param lastId 上一批最后主键
     * @param limit  批量大小
     * @return 余额来源投影
     */
    List<MigrationLegacyActionRecord> selectLegacyBalances(@Param("lastId") Long lastId,
                                                           @Param("limit") Integer limit);

    /**
     * 按冻结主键游标读取冻结及释放来源。
     *
     * @param cutoffAt 来源截止时间
     * @param lastId   上一批最后主键
     * @param limit    批量大小
     * @return 冻结来源投影
     */
    List<MigrationLegacyActionRecord> selectLegacyFreezeReleases(@Param("cutoffAt") LocalDateTime cutoffAt,
                                                                 @Param("lastId") Long lastId,
                                                                 @Param("limit") Integer limit);

    /**
     * 按绑定主键游标读取旧绑定来源。
     *
     * @param cutoffAt 来源截止时间
     * @param lastId   上一批最后主键
     * @param limit    批量大小
     * @return 绑定来源投影
     */
    List<MigrationLegacyActionRecord> selectLegacyBinds(@Param("cutoffAt") LocalDateTime cutoffAt,
                                                        @Param("lastId") Long lastId,
                                                        @Param("limit") Integer limit);

    /**
     * 按轻量分页键批量读取旧出库来源详情。
     *
     * @param cutoffAt  来源截止时间，用于保持接口参数与来源快照一致
     * @param sourceIds 当前页 OBD 主键
     * @return 出库来源投影
     */
    List<MigrationLegacyActionRecord> selectLegacyOutbounds(@Param("cutoffAt") LocalDateTime cutoffAt,
                                                            @Param("sourceIds") List<Long> sourceIds);

    /**
     * 先按 OBD 主键游标读取轻量分页键，避免复杂成本和绑定子查询参与分页扫描。
     *
     * @param cutoffAt 来源截止时间
     * @param lastId   上一批最后主键
     * @param limit    批量大小
     * @return 当前页 OBD 主键
     */
    List<Long> selectLegacyOutboundPageKeys(@Param("cutoffAt") LocalDateTime cutoffAt,
                                            @Param("lastId") Long lastId,
                                            @Param("limit") Integer limit);

    /**
     * 按 OBD 主键游标读取出库业务行闭合检查所需的最小字段。
     *
     * @param cutoffAt 来源截止时间
     * @param lastId   上一批最后主键
     * @param limit    批量大小
     * @return 出库业务行检查投影
     */
    List<MigrationLegacyActionRecord> selectLegacyOutboundLineChecks(
            @Param("cutoffAt") LocalDateTime cutoffAt,
            @Param("lastId") Long lastId,
            @Param("limit") Integer limit);

    /**
     * 批量查询历史 OBD 对应的 ERP 出库产品行候选。
     *
     * @param billType  出库业务单据类型
     * @param sourceIds OBD 来源主键集合
     * @return 产品行候选
     */
    List<MigrationOutboundLineCandidate> selectOutboundLineCandidates(
            @Param("billType") Integer billType, @Param("sourceIds") List<Long> sourceIds);

    /**
     * 查询余额来源数量。
     */
    long countLegacyBalances();

    /**
     * 查询冻结释放来源数量。
     */
    long countLegacyFreezeReleases(@Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 查询绑定来源数量。
     */
    long countLegacyBinds(@Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 查询出库来源数量。
     */
    long countLegacyOutbounds(@Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 查询存在正数实际出库事实、需要补建拣货的历史 OBD 数量。
     */
    long countLegacyPickingSources(@Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 按出库事实读取历史拣货证据。
     */
    List<MigrationLegacyActionRecord> selectLegacyPicking(@Param("cutoffAt") LocalDateTime cutoffAt,
                                                          @Param("lastId") Long lastId,
                                                          @Param("limit") Integer limit);

    /**
     * 按拣配 SKU 行游标读取已拣未发主体事实（拣配完成且出库单未提交）。
     */
    List<MigrationLegacyActionRecord> selectLegacyPickingUnshipped(@Param("cutoffAt") LocalDateTime cutoffAt,
                                                                   @Param("lastId") Long lastId,
                                                                   @Param("limit") Integer limit);

    /**
     * 查询委外发料单已拣未发的物料行。
     */
    List<MigrationLegacyActionRecord> selectLegacyOutsourcingPickingUnshipped(
            @Param("cutoffAt") LocalDateTime cutoffAt, @Param("lastId") Long lastId,
            @Param("limit") Integer limit);

    /**
     * 按本页已拣未发拣配 SKU 行读取拣配时点仍有效的分配记录（分摊候选，携带批次/仓库维度）。
     */
    List<MigrationLegacyActionRecord> selectLegacyPickingUnshippedAllocations(
            @Param("sourceIds") List<Long> sourceIds);

    /**
     * 查询委外发料单已拣未发的绑定分配候选。
     */
    List<MigrationLegacyActionRecord> selectLegacyOutsourcingPickingUnshippedAllocations(
            @Param("sourceIds") List<Long> sourceIds);

    /**
     * 读取当前有效操作保护来源。
     */
    List<MigrationLegacyActionRecord> selectOperationGuards();

    /**
     * 读取当前有效盘点保护来源。
     */
    List<MigrationLegacyActionRecord> selectStocktakeGuards();

    /**
     * 读取当前活动但无法闭合盘点单、仓库或锁定时间的锁 ID。
     */
    List<Long> selectStocktakeGuardMismatchIds();

    /**
     * 按 IBD 主键游标批量读取旧入库来源根。
     *
     * @param cutoffAt  来源截止时间
     * @param lastIbdId 上一批最后的 IBD ID
     * @param limit     批量大小
     * @return 入库来源根
     */
    List<LegacyInboundSourceRecord> selectLegacyInboundSources(@Param("cutoffAt") LocalDateTime cutoffAt,
                                                               @Param("lastIbdId") Long lastIbdId,
                                                               @Param("limit") Integer limit);

    /**
     * 按 IBD 主键游标读取销售退货、生产退料的轻量来源根。
     *
     * @param cutoffAt  来源截止时间
     * @param lastIbdId 上一批最后的 IBD ID
     * @param limit     批量大小
     * @return 退货、退料来源根
     */
    List<LegacyInboundSourceRecord> selectLegacyReturnSources(@Param("cutoffAt") LocalDateTime cutoffAt,
                                                              @Param("lastIbdId") Long lastIbdId,
                                                              @Param("limit") Integer limit);

    /**
     * 批量读取继承型入库已经封存的系统批次拆分映射。
     *
     * @param ibdIds 旧入库 IBD ID
     * @return 稳定排序的批次拆分映射
     */
    List<LegacyInheritedBatchMapping> selectLegacyInheritedBatchMappings(
            @Param("ibdIds") List<Long> ibdIds);

    /**
     * 查询切点内生产实际存在的旧入库单据类型范围。
     *
     * @param cutoffAt 来源截止时间
     * @return 旧入库范围及来源根数量
     */
    List<MigrationSourceScope> selectLegacyInboundScopes(@Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 查询冻结释放、绑定、出库和拣货阶段的生产单据类型分布。
     *
     * @param cutoffAt 来源截止时间
     * @return 按来源阶段和单据类型汇总的生产范围
     */
    List<MigrationSourceScope> selectLegacyActionScopes(@Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 查询切点内旧入库来源根数量。
     *
     * @param cutoffAt 来源截止时间
     * @return IBD 来源根数量
     */
    long countLegacyInboundRoots(@Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 查询无法闭合库存身份、关系单据、数量或生效时间的旧入库来源根数量。
     *
     * @param cutoffAt 来源截止时间
     * @return 来源闭合异常数量
     */
    long countLegacyInboundSourceMismatch(@Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 查询已冲回但缺少可靠冲回时间的旧入库来源数量。
     */
    long countLegacyInboundReversalMismatch(@Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 查询需要按原出库明细拆分的销售退货及生产、委外退料 IBD 数量。
     *
     * @param cutoffAt 来源截止时间
     * @return 退货退料来源根数量
     */
    long countReturnInboundCandidates(@Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 查询切点前同一冻结仍存在多条未冲回出库的数量。
     *
     * @param cutoffAt 来源截止时间
     * @return 异常冻结数量
     */
    long countDuplicateOutbound(@Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 查询切点前无法唯一落入绑定区间的出库记录数量。
     *
     * @param cutoffAt 来源截止时间
     * @return 绑定不唯一记录数量
     */
    long countOutboundBindingMismatch(@Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 查询当前操作保护来源无法唯一解析的库存数量。
     *
     * @return 操作保护来源异常数量
     */
    long countOperationGuardSourceMismatch();

    /**
     * 查询当前存在锁定数量或锁定入库实收的库存条数。
     *
     * @return 当前操作保护候选数量
     */
    long countOperationGuardCandidates();

    /**
     * 查询当前盘点锁无法唯一映射到活动盘点单的锁定记录数量。
     *
     * @return 盘点保护来源异常数量
     */
    long countStocktakeGuardSourceMismatch();

    /**
     * 查询当前存在锁定的盘点仓库数量。
     *
     * @return 盘点保护候选仓库数量
     */
    long countStocktakeGuardCandidates();

    /**
     * 查询同一仓库被多个活动盘点单同时锁定的数量。
     *
     * @return 多盘点单冲突仓库数量
     */
    long countMultipleActiveStocktakeWarehouses();
}
