package com.huake.erp.wms.migration.model;

import com.huake.erp.wms.api.dto.migration.InventoryRepairItemRespDto;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 一张单据的补修计划，只承载内存计算，不访问数据库。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Getter
@Setter
public class DocumentRepairPlan {
    /**
     * 对象审计，预检差异与真实修复分别记录。
     */
    private InventoryRepairItemRespDto item;
    /**
     * 独立对象检查的完整诊断或实际修订字段差异，正确跳过时为空。
     */
    private List<Map<String, Object>> issues = new ArrayList<>();
    /**
     * 写前来源证据，用于写后重新查询并比较。
     */
    private List<Map<String, Object>> evidence = new ArrayList<>();
    /**
     * 对象本地完整快照，不包含其他页数据。
     */
    private Map<String, List<Map<String, Object>>> local;
    /**
     * 稳定业务对象身份。
     */
    private Map<String, Object> target;
    /**
     * 新增退货批次行。
     */
    private List<Map<String, Object>> batchInserts = new ArrayList<>();
    /**
     * 已证明错误的SKU快照租户元数据，和业务来源及审计同事务修订。
     */
    private List<DocumentRepairChange> snapshotUpdates = new ArrayList<>();
    /**
     * 已存在退货批次的有证据纠正。
     */
    private List<DocumentRepairChange> batchUpdates = new ArrayList<>();
    /**
     * 下游退货入库产品行来源更新。
     */
    private List<DocumentRepairChange> productUpdates = new ArrayList<>();
    /**
     * 完成产品的逐批实收对应关系；真实关系仍以 WMS 原产品执行锚为准，审计保存本次核验结果。
     */
    private List<Map<String, Object>> completedProductSources = new ArrayList<>();
    /**
     * 原调拨行及旧拆分行更新，保留主键和 line_key。
     */
    private List<DocumentRepairChange> transferUpdates = new ArrayList<>();
    /**
     * 已完成历史调拨入库原行的来源批次补空，与出库货源同事务验后。
     */
    private List<DocumentRepairChange> transferInboundUpdates = new ArrayList<>();
    /**
     * 缺失的调拨批次拆分行。
     */
    private List<Map<String, Object>> transferInserts = new ArrayList<>();
    /**
     * 成功重建后可清理的下游未提交落位草稿快照。
     */
    private List<Map<String, Object>> drafts = new ArrayList<>();
}
