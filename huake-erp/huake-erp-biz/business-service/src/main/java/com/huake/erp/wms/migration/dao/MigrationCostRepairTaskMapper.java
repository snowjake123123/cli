package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.vo.req.InventoryRepairSubmitReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 专项成本与历史证据专用补修，禁止复用迁移终态 upsert。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MigrationCostRepairTaskMapper {
    /**
     * 按本页真实出库原OBD读取调出单、待收单及全部实收候选，不预先排除异常状态。
     *
     * @param task 认证租户组织
     * @param obdIds 本页真实出库映射的原OBD
     * @return 保留重复、删除和已实收候选的调拨证据
     */
    List<Map<String, Object>> pendingTransfers(@Param("task") InventoryRepairTask task, @Param("obdIds") List<Long> obdIds);

    /**
     * 读取请求范围内本页 SKU 的完整成本事实。
     *
     * @param task     任务认证身份
     * @param skuPdIds 非空SKU集合
     * @return 原始事实
     */
    List<Map<String, Object>> layers(@Param("task") InventoryRepairTask task, @Param("skuPdIds") List<Long> skuPdIds);

    /**
     * 读取请求范围内本页 SKU 的完整成本事实。
     *
     * @param task     任务认证身份
     * @param skuPdIds 非空SKU集合
     * @return 原始事实
     */
    List<Map<String, Object>> pools(@Param("task") InventoryRepairTask task, @Param("skuPdIds") List<Long> skuPdIds);

    /**
     * 历史计价专用读取各层当前固定单位成本，不改变旧阶段完整快照。
     *
     * @param task 原任务认证范围
     * @param skuPdIds 页内非空SKU集合
     * @return 层ID及原单位成本
     */
    List<Map<String, Object>> layerValuations(@Param("task") InventoryRepairTask task, @Param("skuPdIds") List<Long> skuPdIds);

    /**
     * 读取逻辑删除但仍占用范围唯一键的池，禁止预检漏判后重复插入。
     *
     * @param task 原任务认证范围
     * @param skuPdIds 页内非空SKU集合
     * @return 原始占位范围，保留全部重复行
     */
    List<Map<String, Object>> deletedPools(@Param("task") InventoryRepairTask task, @Param("skuPdIds") List<Long> skuPdIds);

    /**
     * 读取原调拨入库与调出来源完整关系；重复候选保留交由计划器拒绝。
     *
     * @param task 认证租户组织
     * @param ibdIds 本页调拨实收原IBD
     * @return 原完成单、明细、量及来源身份
     */
    List<Map<String, Object>> transferPairs(@Param("task") InventoryRepairTask task, @Param("ibdIds") List<Long> ibdIds);

    /**
     * 读取请求范围内本页 SKU 的完整成本事实。
     *
     * @param task     任务认证身份
     * @param skuPdIds 非空SKU集合
     * @return 原始事实
     */
    List<Map<String, Object>> settlements(@Param("task") InventoryRepairTask task, @Param("skuPdIds") List<Long> skuPdIds);

    /**
     * 从已确认冻结分片批量读取真实迁移事实，使用业务scope租户组织。
     *
     * @param task     任务身份
     * @param skuPdIds 非空SKU集合
     * @return 不可变真实事实
     */
    List<Map<String, Object>> frozenFacts(@Param("task") InventoryRepairTask task,
                                          @Param("skuPdIds") List<Long> skuPdIds);

    /**
     * 读取本页结转的唯一同代原封存结果及原文摘要校验，不按事实分片的scope过滤全局结果。
     *
     * @param task 认证业务范围
     * @param ids 本页非空结转主键
     * @return 原结果与分片证据，重复行完整保留
     */
    List<Map<String, Object>> frozenResults(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 用批次普通索引定位本页分片，兼容旧版MySQL并保留原SQL完整转换和校验。
     *
     * @param task 认证业务范围
     * @param ids  本页非空结转主键
     * @return 原结果与分片证据，保留重复行及原文摘要校验
     */
    List<Map<String, Object>> indexedFrozenResults(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 为类型6整组校验展开原封存结果；保留全部重复来源及原文摘要校验。
     *
     * @param task 认证业务范围
     * @param ids 页内完整账组的结转主键
     * @return 原结果及所属分片，逐条原文与类型7取证一致
     */
    List<Map<String, Object>> valuationFrozenResults(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 按结转ID有界扫描迁移历史证据。
     *
     * @param task  任务身份和游标
     * @param scope 显式范围
     * @return 最多100个结转
     */
    List<Map<String, Object>> evidencePage(@Param("task") InventoryRepairTask task,
                                           @Param("scope") InventoryRepairSubmitReqVo scope);

    /**
     * 批量写入已预检且使用原值和版本条件的补修计划。
     *
     * @param task 任务身份
     * @param rows 非空计划
     * @return 更新行数
     */
    int insertLayers(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);

    /**
     * 批量写入已预检且使用原值和版本条件的补修计划。
     *
     * @param task 任务身份
     * @param rows 非空计划
     * @return 更新行数
     */
    int insertPools(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);

    /**
     * 批量写入已预检且使用原值和版本条件的补修计划。
     *
     * @param task 任务身份
     * @param rows 非空计划
     * @return 更新行数
     */
    int updateLayers(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);

    /**
     * 批量写入已预检且使用原值和版本条件的补修计划。
     *
     * @param task 任务身份
     * @param rows 非空计划
     * @return 更新行数
     */
    int updatePools(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);

    /**
     * 批量写入已预检且使用原值和版本条件的补修计划。
     *
     * @param task 任务身份
     * @param rows 非空计划
     * @return 更新行数
     */
    int updateEvidence(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);

    /**
     * 同事务按原量额、原载荷和原版本批量订正已证明算法金额。
     *
     * @param task 认证范围
     * @param rows 完整原值及订正结果
     * @return 精确命中行数
     */
    int updateAlgorithmAmounts(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);

    /**
     * 原像和纠正证明逐字段绑定后订正算法金额，原业务金额及价差不变。
     *
     * @param task 认证范围
     * @param rows 携带cas原像的非空批量计划
     * @return 精确命中行数
     */
    int updateProvenAmounts(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);

    /**
     * 完整组证明后纠正层终态，保留原始入库量额和固定单位成本。
     *
     * @param task 认证范围
     * @param rows 携带cas原像的非空批量计划
     * @return 精确命中行数
     */
    int updateProvenLayers(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);

    /**
     * 完整组证明后按原身份、量额和均价CAS纠正池终态。
     *
     * @param task 认证范围
     * @param rows 携带cas原像的非空批量计划
     * @return 精确命中行数
     */
    int updateProvenPools(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);

    /**
     * 已证明不存在专项池时按公共来源原像创建，冲突使整页回滚。
     *
     * @param task 认证范围
     * @param rows 携带cas原像的非空批量计划
     * @return 精确插入行数
     */
    int insertProvenPools(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);

    /**
     * 已证金额及价差逐字段不变时，只写结转范围、追加证据及乐观版本。
     *
     * @param task 认证范围
     * @param rows 完整原值和已证范围
     * @return 精确命中行数
     */
    int updateSettlementScopes(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);

    /**
     * 原始量额、剩余金额和固定单价保持原值，只纠正已证层范围及数量。
     *
     * @param task 认证范围
     * @param rows 完整原值和已证终态
     * @return 精确命中行数
     */
    int updateLayerScopes(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);

    /**
     * 池金额及平均单价保持原值，只纠正已证明且兼容原单位成本的数量。
     *
     * @param task 认证范围
     * @param rows 完整原值和已证终态
     * @return 精确命中行数
     */
    int updatePoolQuantities(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);

    /**
     * 仅创建缺失的零量、零额、零单价专项池，不扣减或复制来源池量额。
     *
     * @param task 认证范围
     * @param rows 缺失范围及原公共池版本
     * @return 插入行数
     */
    int insertEmptyPools(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);

    /**
     * 核查待排除历史出库的全部有效直接逆向引用，保留未引用的目标ID。
     *
     * @param task 认证范围
     * @param ids  本页结转主键
     * @return 直接引用及缺失标志
     */
    List<Map<String, Object>> historicalReferences(@Param("task") InventoryRepairTask task, @Param("ids") List<Long> ids);

    /**
     * 原值CAS补齐已证迁移成本层来源引用，不修改库存、层量额或结转载荷。
     *
     * @param task 认证范围
     * @param rows 已证原值及来源
     * @return 实际命中行数
     */
    int updateLayerSources(@Param("task") InventoryRepairTask task, @Param("rows") List<Map<String, Object>> rows);
    /**
     * 原出库及冻结来源批量取证；不以当前分配身份代替原始来源。
     *
     * @param task 认证范围
     * @param skuPdIds 页内完整SKU组
     * @return 原OBD、原IBD和冻结锚，缺失关联保留空值
     */
    List<Map<String, Object>> historicalOutboundSources(@Param("task") InventoryRepairTask task,
                                                       @Param("skuPdIds") List<Long> skuPdIds);
}
