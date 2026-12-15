package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.migration.model.LegacyBatchDetailWriteRow;
import com.huake.erp.wms.migration.model.LegacyBatchInitializationCandidate;
import com.huake.erp.wms.migration.model.LegacyBatchWriteBackRow;
import com.huake.erp.wms.migration.model.LegacyInboundSourceRecord;
import com.huake.erp.wms.migration.model.LegacyOutboundBatchSource;
import com.huake.erp.wms.migration.model.LegacySystemBatchWriteRow;
import com.huake.erp.wms.migration.model.TransferInboundSplitEvidence;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * ERP 历史系统批次初始化持久化映射。
 *
 * <p>历史批次初始化按停写切点扫描全租户、全组织的旧入库事实，SQL 内部已显式闭合
 * {@code tenant_id/org_id} 关联，不能叠加当前登录租户条件，因此整个接口显式豁免租户拦截器。</p>
 *
 * @author kimi0614
 * @since 2026-08-26
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface LegacyBatchInitializationMapper {

    /**
     * 撤销指定初始化编号写入的采购入库业务批次字段。
     *
     * @param initializationNo 初始化编号
     * @return 更新的记录数
     */
    int resetPurchaseBusinessBatchData(@Param("initializationNo") String initializationNo);

    /**
     * 撤销指定初始化编号写入的生产入库业务批次字段。
     *
     * @param initializationNo 初始化编号
     * @return 更新的记录数
     */
    int resetProductionBusinessBatchData(@Param("initializationNo") String initializationNo);

    /**
     * 撤销指定初始化编号写入的委外入库业务批次字段。
     *
     * @param initializationNo 初始化编号
     * @return 更新的记录数
     */
    int resetOutsourcingBusinessBatchData(@Param("initializationNo") String initializationNo);

    /**
     * 撤销指定初始化编号写入的其他入库业务批次字段。
     *
     * @param initializationNo 初始化编号
     * @return 更新的记录数
     */
    int resetOtherBusinessBatchData(@Param("initializationNo") String initializationNo);

    /**
     * 删除指定初始化编号的历史批次明细和批次头。
     *
     * @param initializationNo 初始化编号
     * @return 删除的记录数
     */
    int deleteLegacyBatchDetails(@Param("initializationNo") String initializationNo);

    int deleteLegacySystemBatches(@Param("initializationNo") String initializationNo);

    /**
     * 读取需要新建父批次的旧入库候选。
     *
     * @param cutoffAt     停写切点
     * @param fallbackDate 缺失业务日期时使用的初始化日期
     * @return 稳定排序后的初始化候选
     */
    List<LegacyBatchInitializationCandidate> selectNewBatchCandidates(
            @Param("cutoffAt") LocalDateTime cutoffAt, @Param("fallbackDate") LocalDate fallbackDate,
            @Param("limit") Integer limit);

    /**
     * 读取必须继承原系统批次的旧入库根。
     *
     * @param cutoffAt 停写切点
     * @return 按生效时间稳定排序的旧入库根
     */
    List<LegacyInboundSourceRecord> selectInheritedBatchCandidates(@Param("cutoffAt") LocalDateTime cutoffAt,
                                                                   @Param("limit") Integer limit);

    /**
     * 按 IBD 主键批量补齐继承型入库父链。
     *
     * @param cutoffAt 停写切点
     * @param ibdIds   待补齐的旧入库记录 ID
     * @return 属于继承型入库的来源根
     */
    List<LegacyInboundSourceRecord> selectInheritedBatchCandidatesByIbdIds(
            @Param("cutoffAt") LocalDateTime cutoffAt, @Param("ibdIds") List<Long> ibdIds);

    /**
     * 读取调拨入库对应的原调拨实际出库证据。
     *
     * @param cutoffAt 停写切点
     * @return 调拨入库拆分证据
     */
    List<TransferInboundSplitEvidence> selectTransferInboundSplitEvidence(
            @Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 读取指定原入库 IBD 后续发生的全部实际出库，用于还原跨批次消费顺序。
     *
     * @param sourceInboundLineIds 原入库 IBD ID
     * @return 按原入库、出库时间和 OBD ID 排序的实际出库
     */
    List<LegacyOutboundBatchSource> selectOutboundBatchSources(
            @Param("sourceInboundLineIds") List<Long> sourceInboundLineIds,
            @Param("cutoffAt") LocalDateTime cutoffAt);

    /**
     * 批量写入系统批次头。
     */
    int insertSystemBatches(@Param("rows") List<LegacySystemBatchWriteRow> rows);

    /**
     * 批量写入批次来源明细。
     */
    int insertBatchDetails(@Param("rows") List<LegacyBatchDetailWriteRow> rows);

    /**
     * 按初始化明细 ID 读取本批次确定的回填目标和系统批次值。
     */
    List<Long> selectWriteBackDetailIds(@Param("initializationNo") String initializationNo,
                                        @Param("targetBatchTable") String targetBatchTable,
                                        @Param("lastDetailId") Long lastDetailId,
                                        @Param("limit") int limit);

    /**
     * 读取一页明细对应的定点回填数据。
     *
     * @param detailIds 初始化明细 ID
     * @return 回填目标和批次值
     */
    List<LegacyBatchWriteBackRow> selectWriteBackRows(@Param("detailIds") List<Long> detailIds);

    int writeBackPurchaseProducts(@Param("rows") List<LegacyBatchWriteBackRow> rows);

    int writeBackPurchasePositions(@Param("rows") List<LegacyBatchWriteBackRow> rows);

    int writeBackProductionProducts(@Param("rows") List<LegacyBatchWriteBackRow> rows);

    int writeBackProductionPositions(@Param("rows") List<LegacyBatchWriteBackRow> rows);

    int writeBackOutsourcingProducts(@Param("rows") List<LegacyBatchWriteBackRow> rows);

    int writeBackOutsourcingPositions(@Param("rows") List<LegacyBatchWriteBackRow> rows);

    int writeBackOtherProducts(@Param("rows") List<LegacyBatchWriteBackRow> rows);

    int writeBackOtherPositions(@Param("rows") List<LegacyBatchWriteBackRow> rows);

    /**
     * 统计业务产品行或仓位行与初始化批次不一致的记录。
     *
     * @param initializationNo 初始化编号
     * @return 缺失或批次字段不一致的记录数
     */
    long countWriteBackMismatches(@Param("initializationNo") String initializationNo);

    /**
     * 标记已经完成业务字段回填的来源明细。
     */
    int markWriteBackCompleted(@Param("initializationNo") String initializationNo);

    /**
     * 校验当前初始化是否存在未回填或来源不完整记录。
     */
    long countUnclosedDetails(@Param("initializationNo") String initializationNo);

    /**
     * 封存初始化明细。
     */
    int sealDetails(@Param("initializationNo") String initializationNo,
                    @Param("sealedAt") LocalDateTime sealedAt);

    /**
     * 封存初始化批次头。
     */
    int sealBatches(@Param("initializationNo") String initializationNo,
                    @Param("sealedAt") LocalDateTime sealedAt);

    /**
     * 计算已封存初始化结果的确定性摘要来源串。
     */
    List<String> selectSealedDigestParts(@Param("initializationNo") String initializationNo);

    /**
     * 使用原状态更新迁移批次中的初始化摘要。
     */
    int updateBatchInitializationDigest(@Param("batchId") Long batchId,
                                        @Param("digest") String digest,
                                        @Param("operatorId") Long operatorId);
}

