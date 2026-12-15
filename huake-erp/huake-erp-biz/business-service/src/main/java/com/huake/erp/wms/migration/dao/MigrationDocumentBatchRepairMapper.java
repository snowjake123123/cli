package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.migration.model.DocumentRepairChange;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 退货和调拨补修专用访问，全部 SQL 显式限定租户组织。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MigrationDocumentBatchRepairMapper {
    /**
     * 游标扫描范围内业务对象。
     *
     * @param task  任务租户组织
     * @param scope 明确范围
     * @return 有序主键页
     */
    List<Long> pageCompleted(@Param("task") InventoryRepairTask task, @Param("scope") InventoryRepairSubmitReqVo scope);

    /**
     * 游标扫描范围内业务对象。
     *
     * @param task  任务租户组织
     * @param scope 明确范围
     * @return 有序主键页
     */
    List<Long> pagePending(@Param("task") InventoryRepairTask task, @Param("scope") InventoryRepairSubmitReqVo scope);

    /**
     * 游标扫描范围内业务对象。
     *
     * @param task  任务租户组织
     * @param scope 明确范围
     * @return 有序主键页
     */
    List<Long> pageTransfer(@Param("task") InventoryRepairTask task, @Param("scope") InventoryRepairSubmitReqVo scope);

    /**
     * 批量装载对象及其完整身份，不依赖租户拦截。
     *
     * @param task 任务租户组织
     * @param ids  对象主键
     * @return 有序业务快照
     */
    List<Map<String, Object>> completedTargets(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 批量装载对象及其完整身份，不依赖租户拦截。
     *
     * @param task 任务租户组织
     * @param ids  对象主键
     * @return 有序业务快照
     */
    List<Map<String, Object>> pendingTargets(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 批量装载对象及其完整身份，不依赖租户拦截。
     *
     * @param task 任务租户组织
     * @param ids  对象主键
     * @return 有序业务快照
     */
    List<Map<String, Object>> transferTargets(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 批量装载对象及其完整身份，不依赖租户拦截。
     *
     * @param task 任务租户组织
     * @param ids  对象主键
     * @return 有序业务快照
     */
    List<Map<String, Object>> returnEntries(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 仅对确需空批次键规范化的入库单批量核查提交历史，任意Saga状态均保留。
     *
     * @param task 任务租户组织
     * @param ids  有界入库单主键
     * @return 状态、持久化操作号及提交历史存在性
     */
    List<Map<String, Object>> returnAliasGuards(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 批量装载对象及其完整身份，不依赖租户拦截。
     *
     * @param task 任务租户组织
     * @param ids  对象主键
     * @return 有序业务快照
     */
    List<Map<String, Object>> returnProducts(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 批量装载对象及其完整身份，不依赖租户拦截。
     *
     * @param task 任务租户组织
     * @param ids  对象主键
     * @return 有序业务快照
     */
    List<Map<String, Object>> returnSkus(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 批量装载对象及其完整身份，不依赖租户拦截。
     *
     * @param task 任务租户组织
     * @param ids  对象主键
     * @return 有序业务快照
     */
    List<Map<String, Object>> returnBatches(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 批量装载对象及其完整身份，不依赖租户拦截。
     *
     * @param task 任务租户组织
     * @param ids  对象主键
     * @return 有序业务快照
     */
    List<Map<String, Object>> transferDetails(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 批量装载对象及其完整身份，不依赖租户拦截。
     *
     * @param task 任务租户组织
     * @param ids  对象主键
     * @return 有序业务快照
     */
    List<Map<String, Object>> transferDownstream(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 批量读取完成下游的全部原行和前像，不能只读取未提交草稿。
     *
     * @param task 任务租户组织
     * @param ids  原出库单主键
     * @return 下游原行来源、目标仓位和数量
     */
    List<Map<String, Object>> transferInboundDetails(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 完成调拨仅按完整前像补来源批次号，与原货源更新同事务。
     *
     * @param task 任务租户组织
     * @param rows 已证完整历史链的原行变更
     * @return 实际命中行数
     */
    int updateTransferInbounds(@Param("task") InventoryRepairTask task, @Param("rows") List<DocumentRepairChange> rows);

    /**
     * 批量装载对象及其完整身份，不依赖租户拦截。
     *
     * @param task 任务租户组织
     * @param ids  对象主键
     * @return 有序业务快照
     */
    List<Map<String, Object>> transferDrafts(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 批量装载对象及其完整身份，不依赖租户拦截。
     *
     * @param task 任务租户组织
     * @param ids  对象主键
     * @return 有序业务快照
     */
    List<Map<String, Object>> saleScopes(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 批量读取同销售主体其他已完成退货的批次选择，防止待入库量重复占用。
     *
     * @param task 任务范围
     * @param ids  本页退货单
     * @return 当前单之外的有效选择证据
     */
    List<Map<String, Object>> returnClaims(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 批量按原值比较并交换业务字段。
     *
     * @param task 任务租户组织
     * @param rows 非空变更集合
     * @return 实际影响行数
     */
    int updateBatches(@Param("task") InventoryRepairTask task, @Param("rows") List<DocumentRepairChange> rows);

    /**
     * 批量按原值比较并交换业务字段。
     *
     * @param task 任务租户组织
     * @param rows 非空变更集合
     * @return 实际影响行数
     */
    int updateProducts(@Param("task") InventoryRepairTask task, @Param("rows") List<DocumentRepairChange> rows);

    /**
     * 批量按原值比较并交换业务字段。
     *
     * @param task 任务租户组织
     * @param rows 非空变更集合
     * @return 实际影响行数
     */
    int updateTransfers(@Param("task") InventoryRepairTask task, @Param("rows") List<DocumentRepairChange> rows);

    /**
     * 批量保存或清理已证明可修的数据。
     *
     * @param task 任务租户组织
     * @param rows 非空变更集合
     * @return 实际影响行数
     */
    int insertBatches(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);

    /**
     * 批量保存或清理已证明可修的数据。
     *
     * @param task 任务租户组织
     * @param rows 非空变更集合
     * @return 实际影响行数
     */
    int insertTransfers(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);

    /**
     * 批量保存或清理已证明可修的数据。
     *
     * @param task 任务租户组织
     * @param rows 非空变更集合
     * @return 实际影响行数
     */
    int deleteDrafts(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);
}
