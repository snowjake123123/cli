package com.huake.erp.asset.ops.service;

import com.huake.erp.asset.ops.model.AssetTestDataCleanReport;
import com.huake.erp.asset.ops.model.AssetTestDataCleanRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.web.server.ResponseStatusException;

import javax.annotation.Resource;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 资产测试数据清理服务（按组织）。
 *
 * <p>按组织物理删除资产六大菜单（档案/采购/入库/领用/归还/处置）在指定日期之前产生的测试数据。
 * 全部 SQL 走裸 {@link NamedParameterJdbcTemplate}，不经过 MyBatis-Plus 租户拦截器，
 * 每条删除语句都显式携带 {@code org_id} 条件，避免跨组织误删。</p>
 *
 * <p>日期口径：资产档案按 {@code create_time}（含时分秒，取分界日次日零点之前），
 * 五类单据按 {@code bill_date}（含当天），明细/子表随主单、附件/分类关系随宿主删除。
 * 基础资料（资产分类、标准规格物）、编码取号流水、导入批次、财务单据、审批历史不在清理范围。</p>
 *
 * @author mcf
 * @since 2026-12-10
 */
@Slf4j
@Service
public class AssetTestDataCleanService {

    /**
     * 单据/档案主键物理删除分批大小，规避 IN 列表与单事务过大。
     */
    private static final int BATCH_SIZE = 1000;

    /**
     * 采购单来源单据类型，见 BizSourceBillTypeEnum.ASSET_PURCHASE_ORDER。
     */
    private static final int BILL_TYPE_PURCHASE = 212;

    /**
     * 附件对象类型，见 FileObjTypeEnum。
     */
    private static final int OBJ_ASSET_IMAGE = 204;
    private static final int OBJ_PURCHASE_CONTRACT = 205;
    private static final int OBJ_ENTRY_FILE = 206;
    private static final int OBJ_ASSET_CONTRACT = 207;
    private static final int OBJ_DISPOSE_FILE = 208;

    @Resource
    private NamedParameterJdbcTemplate jdbc;

    @Resource
    private com.huake.erp.file.service.SysFileService sysFileService;

    /**
     * 预览清理范围，不删除任何数据。
     */
    public AssetTestDataCleanReport preview(AssetTestDataCleanRequest request) {
        Plan plan = buildPlan(request, false);
        return plan.report;
    }

    /**
     * 执行物理删除。必须回填与 orgId 一致的 confirmOrgId 二次确认。
     * 存在阻断项时默认整体回滚；request.force=true 时跳过阻断强制执行（悬挂数据由调用方承担）。
     */
    @Transactional(rollbackFor = Exception.class)
    public AssetTestDataCleanReport execute(AssetTestDataCleanRequest request) {
        Plan plan = buildPlan(request, true);
        if (!plan.report.getBlockers().isEmpty() && !plan.force) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "存在阻断项，已取消删除：" + String.join("；", plan.report.getBlockers())
                            + "。如确认全部为测试数据，可传 force=true 强制执行。");
        }
        if (plan.force && !plan.report.getBlockers().isEmpty()) {
            log.warn("资产清理强制执行，跳过阻断项 组织={} 阻断={}", plan.orgId, plan.report.getBlockers());
        }
        long started = System.currentTimeMillis();
        deletePlan(plan);
        plan.report.setExecutedAt(LocalDateTime.now());
        plan.report.setDeletedFileRecords(plan.deletedFileRecords);
        log.info("资产测试数据清理完成 组织={}({}) 租户={} 分界={} 总行数={} 文件记录={} 耗时={}ms",
                plan.orgName, plan.orgId, plan.tenantId, plan.cutoffDate,
                plan.report.getTotalRows(), plan.deletedFileRecords, System.currentTimeMillis() - started);
        return plan.report;
    }

    // ============================ 计划构建（预览/执行共用） ============================

    private Plan buildPlan(AssetTestDataCleanRequest request, boolean executing) {
        validate(request, executing);
        Plan plan = new Plan();
        plan.executing = executing;
        plan.orgId = request.getOrgId();
        plan.force = Boolean.TRUE.equals(request.getForce());
        plan.cutoffDate = request.getBeforeDate().plusDays(1);
        plan.cutoffTs = plan.cutoffDate.atStartOfDay();
        plan.includeApproval = !Boolean.FALSE.equals(request.getIncludeApproval());

        resolveOrg(plan);

        // 五类单据（严格按单据日期圈定，force 不扩大范围）
        plan.purchaseIds = selectBillIds("asset_purchase_order", "purchase_order_id", plan);
        plan.entryIds = selectBillIds("asset_entry_order", "entry_id", plan);
        plan.receiveIds = selectBillIds("asset_receive_order", "receive_order_id", plan);
        plan.returnIds = selectBillIds("asset_return_order", "return_order_id", plan);
        plan.disposeIds = selectBillIds("asset_dispose_order", "dispose_order_id", plan);

        // 资产档案（按创建时间，含时分秒，取分界日次日零点之前）
        plan.assetIds = queryLongs(
                "SELECT asset_id FROM asset_info WHERE org_id = :org "
                        + "AND delete_flag = 0 AND create_time < :cutoff",
                plan.baseParams().addValue("cutoff", Timestamp.valueOf(plan.cutoffTs)));

        // 明细主键（供分类关系宿主匹配）
        plan.purchaseDetailIds = selectDetailIds("asset_purchase_detail", "purchase_detail_id",
                "purchase_order_id", plan.purchaseIds, plan);
        plan.entryDetailIds = selectDetailIds("asset_entry_detail", "entry_detail_id",
                "entry_id", plan.entryIds, plan);
        plan.receiveDetailIds = selectDetailIds("asset_receive_detail", "receive_detail_id",
                "receive_order_id", plan.receiveIds, plan);
        plan.returnDetailIds = selectDetailIds("asset_return_detail", "return_detail_id",
                "return_order_id", plan.returnIds, plan);
        plan.disposeDetailIds = selectDetailIds("asset_dispose_detail", "dispose_detail_id",
                "dispose_order_id", plan.disposeIds, plan);

        detectBlockers(plan);
        countRows(plan);
        return plan;
    }

    private void validate(AssetTestDataCleanRequest request, boolean executing) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "请求体不能为空");
        }
        if (request.getOrgId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "组织 ID orgId 不能为空");
        }
        if (request.getBeforeDate() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "截止日期 beforeDate 不能为空");
        }
        if (request.getBeforeDate().isAfter(LocalDate.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "截止日期不能晚于今天，防止误删全量");
        }
        if (executing && !request.getOrgId().equals(request.getConfirmOrgId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "二次确认失败：confirmOrgId 必须与 orgId 完全一致");
        }
    }

    private void resolveOrg(Plan plan) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT org_id, org_name, tenant_id FROM sys_organization WHERE org_id = :id",
                new MapSqlParameterSource("id", plan.orgId));
        if (rows.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "组织不存在：orgId=" + plan.orgId);
        }
        Map<String, Object> row = rows.get(0);
        plan.orgName = (String) row.get("org_name");
        Object tenantId = row.get("tenant_id");
        plan.tenantId = tenantId == null ? null : ((Number) tenantId).longValue();
        plan.report.setOrgId(plan.orgId);
        plan.report.setOrgName(plan.orgName);
        plan.report.setTenantId(plan.tenantId);
        plan.report.setCutoff(plan.cutoffTs);
        plan.report.setDryRun(!plan.executing);
    }

    private List<Long> selectBillIds(String table, String pk, Plan plan) {
        String sql = "SELECT " + pk + " FROM " + table + " WHERE org_id = :org "
                + "AND delete_flag = 0 AND bill_date < :cutoff";
        return queryLongs(sql, plan.baseParams().addValue("cutoff", java.sql.Date.valueOf(plan.cutoffDate)));
    }

    private List<Long> selectDetailIds(String table, String pk, String fk, Collection<Long> billIds, Plan plan) {
        if (CollectionUtils.isEmpty(billIds)) {
            return new ArrayList<>();
        }
        String sql = "SELECT " + pk + " FROM " + table + " WHERE org_id = :org AND " + fk + " IN (:ids)";
        return queryLongs(sql, plan.baseParams().addValue("ids", billIds));
    }

    /**
     * 跨边界引用阻断检查：宁可阻断交人工确认，也不留下孤儿数据。
     */
    private void detectBlockers(Plan plan) {
        // 日期边界类阻断始终计算（preview 用于展示）；execute 时是否放行由 force 决定
        dateBoundaryBlockers(plan);

        // 4. 待删处置单已生成其他收款单（财务域不在本次清理范围）
        if (!plan.disposeIds.isEmpty()) {
            List<Map<String, Object>> receipts = jdbc.queryForList(
                    "SELECT DISTINCT b.id, b.code FROM fms_other_receipt_particulars p "
                            + "INNER JOIN fms_other_receipt_base b ON b.id = p.receipt_base_id "
                            + "WHERE p.org_id = :org AND p.source_bill_id IN (:ids) LIMIT 20",
                    plan.baseParams().addValue("ids", plan.disposeIds));
            if (!receipts.isEmpty()) {
                List<String> codes = new ArrayList<>();
                for (Map<String, Object> receipt : receipts) {
                    codes.add(String.valueOf(receipt.get("code")));
                }
                plan.report.getBlockers().add("待删处置单已关联 " + receipts.size()
                        + " 张其他收款单（财务数据不在清理范围，force=true 可跳过并保留），单号示例："
                        + String.join("、", codes));
            }
        }

        // 编码取号与导入批次为流水/配置类数据，保留不删
        plan.report.getWarnings().add("编码取号流水(sys_code_rule_history)、导入批次(biz_import_batch*)保留，未清理");
        plan.report.getWarnings().add("资产分类、标准规格物等基础资料保留；审批历史(pcs_hi_*)保留");
        if (plan.force) {
            plan.report.getWarnings().add("强制执行：已跳过阻断项，仍只删除截止日期之前的数据；日期之后保留的单据可能出现悬挂引用");
        }
        if (!plan.includeApproval) {
            plan.report.getWarnings().add("已关闭审批运行时待办清理(includeApproval=false)，可能残留指向已删单据的待办");
        }
    }

    /**
     * 日期边界类阻断：仅在按日期清理时检查（全量模式不存在保留侧，整组织数据同批删除）。
     */
    private void dateBoundaryBlockers(Plan plan) {
        // 1. 待删档案被保留范围的领用/归还/处置明细引用
        referencedAssetBlocker(plan, "asset_receive_detail", "receive_order_id",
                plan.receiveIds, "领用");
        referencedAssetBlocker(plan, "asset_return_detail", "return_order_id",
                plan.returnIds, "归还");
        referencedAssetBlocker(plan, "asset_dispose_detail", "dispose_order_id",
                plan.disposeIds, "处置");

        // 2. 待删采购单被保留范围入库单引用
        if (!plan.purchaseIds.isEmpty()) {
            int count = countSql(
                    "SELECT COUNT(*) FROM asset_entry_order WHERE org_id = :org "
                            + "AND source_bill_type = :btype AND source_bill_id IN (:ids) AND entry_id NOT IN (:keep)",
                    plan.baseParams()
                            .addValue("btype", BILL_TYPE_PURCHASE)
                            .addValue("ids", plan.purchaseIds)
                            .addValue("keep", orSelf(plan.entryIds)));
            if (count > 0) {
                plan.report.getBlockers().add(count + " 张保留范围的入库单引用了待删采购单，请先处理这些入库单");
            }
        }

        // 3. 待删采购/入库单已生成不在删除范围的档案
        if (!plan.purchaseIds.isEmpty() || !plan.entryIds.isEmpty()) {
            MapSqlParameterSource params = plan.baseParams();
            StringBuilder sql = new StringBuilder(
                    "SELECT COUNT(*) FROM asset_info WHERE org_id = :org "
                            + "AND delete_flag = 0 AND asset_id NOT IN (:keep) AND (");
            List<String> ors = new ArrayList<>();
            if (!plan.purchaseIds.isEmpty()) {
                ors.add("purchase_order_id IN (:purchaseIds)");
                params.addValue("purchaseIds", plan.purchaseIds);
            }
            if (!plan.entryIds.isEmpty()) {
                ors.add("entry_id IN (:entryIds)");
                params.addValue("entryIds", plan.entryIds);
            }
            sql.append(String.join(" OR ", ors)).append(")");
            params.addValue("keep", orSelf(plan.assetIds));
            int count = countSql(sql.toString(), params);
            if (count > 0) {
                plan.report.getBlockers().add(count + " 个保留范围的资产档案由待删采购/入库单生成，请扩大档案日期范围或先处理");
            }
        }

        // 3.1 反向：待删档案由保留范围的采购/入库单生成，删除会使保留单据悬挂
        if (!plan.assetIds.isEmpty()) {
            MapSqlParameterSource params = plan.baseParams().addValue("assetIds", plan.assetIds);
            StringBuilder sql = new StringBuilder(
                    "SELECT COUNT(*) FROM asset_info WHERE org_id = :org "
                            + "AND delete_flag = 0 AND asset_id IN (:assetIds) AND (");
            List<String> ors = new ArrayList<>();
            if (!plan.purchaseIds.isEmpty()) {
                ors.add("purchase_order_id IS NOT NULL AND purchase_order_id NOT IN (:purchaseIds)");
                params.addValue("purchaseIds", orSelf(plan.purchaseIds));
            } else {
                ors.add("purchase_order_id IS NOT NULL");
            }
            if (!plan.entryIds.isEmpty()) {
                ors.add("entry_id IS NOT NULL AND entry_id NOT IN (:entryIds)");
                params.addValue("entryIds", orSelf(plan.entryIds));
            } else {
                ors.add("entry_id IS NOT NULL");
            }
            sql.append(String.join(" OR ", ors)).append(")");
            int count = countSql(sql.toString(), params);
            if (count > 0) {
                plan.report.getBlockers().add(count + " 个待删档案由保留范围的采购/入库单生成，请扩大单据日期范围或先处理");
            }
        }
    }

    private void referencedAssetBlocker(Plan plan, String detailTable, String fk,
                                        Collection<Long> keepBillIds, String billLabel) {
        if (plan.assetIds.isEmpty()) {
            return;
        }
        int count = countSql(
                "SELECT COUNT(*) FROM " + detailTable + " WHERE org_id = :org "
                        + "AND asset_id IN (:assetIds) AND " + fk + " NOT IN (:keepBills)",
                plan.baseParams()
                        .addValue("assetIds", plan.assetIds)
                        .addValue("keepBills", orSelf(keepBillIds)));
        if (count > 0) {
            plan.report.getBlockers().add(count + " 条保留范围的" + billLabel
                    + "单明细引用了待删资产档案，请扩大" + billLabel + "单日期范围或先处理");
        }
    }

    // ============================ 行统计（预览口径 = 删除条件口径） ============================

    private void countRows(Plan plan) {
        Map<String, Integer> rows = plan.report.getTableRows();

        addCount(rows, "asset_return_detail", countDetail("asset_return_detail",
                "return_order_id", plan.returnIds, plan));
        addCount(rows, "asset_return_order", plan.returnIds.size());
        addCount(rows, "asset_receive_detail", countDetail("asset_receive_detail",
                "receive_order_id", plan.receiveIds, plan));
        addCount(rows, "asset_receive_order", plan.receiveIds.size());
        addCount(rows, "asset_dispose_detail", countDetail("asset_dispose_detail",
                "dispose_order_id", plan.disposeIds, plan));
        addCount(rows, "asset_dispose_order", plan.disposeIds.size());

        addCount(rows, "asset_entry_sn", countDetail("asset_entry_sn", "entry_id", plan.entryIds, plan));
        addCount(rows, "asset_entry_detail", plan.entryDetailIds.size());
        addCount(rows, "asset_entry_order", plan.entryIds.size());

        addCount(rows, "asset_purchase_detail", plan.purchaseDetailIds.size());
        addCount(rows, "asset_purchase_order", plan.purchaseIds.size());

        addCount(rows, "asset_info_finance", countDetail("asset_info_finance", "asset_id", plan.assetIds, plan));
        addCount(rows, "asset_info_purchase", countDetail("asset_info_purchase", "asset_id", plan.assetIds, plan));
        addCount(rows, "asset_info_mgr", countDetail("asset_info_mgr", "asset_id", plan.assetIds, plan));
        addCount(rows, "asset_info", plan.assetIds.size());

        Set<Long> relHosts = new HashSet<>();
        relHosts.addAll(plan.assetIds);
        relHosts.addAll(plan.purchaseDetailIds);
        relHosts.addAll(plan.entryDetailIds);
        relHosts.addAll(plan.receiveDetailIds);
        relHosts.addAll(plan.returnDetailIds);
        relHosts.addAll(plan.disposeDetailIds);
        plan.relHostIds = relHosts;
        addCount(rows, "asset_category_rel", countByOrgAndId("asset_category_rel",
                "host_id", relHosts, plan));

        addCount(rows, "sys_file_related", countFileRelated(plan));

        if (plan.includeApproval) {
            Set<Long> allBills = new HashSet<>();
            allBills.addAll(plan.purchaseIds);
            allBills.addAll(plan.entryIds);
            allBills.addAll(plan.receiveIds);
            allBills.addAll(plan.returnIds);
            allBills.addAll(plan.disposeIds);
            plan.allBillIds = allBills;
            plan.instanceIds = selectInstanceIds(plan);
            addCount(rows, "pcs_ru_task", countByFormId("pcs_ru_task", allBills));
            addCount(rows, "pcs_ru_assignee", countByFormId("pcs_ru_assignee", allBills));
            addCount(rows, "pcs_ru_revoke",
                    countSql("SELECT COUNT(*) FROM pcs_ru_revoke WHERE inst_id IN (:ids)",
                            new MapSqlParameterSource("ids", orSelf(plan.instanceIds))));
        }

        int total = rows.values().stream().mapToInt(Integer::intValue).sum();
        plan.report.setTotalRows(total);
    }

    private int countDetail(String table, String fk, Collection<Long> billIds, Plan plan) {
        if (CollectionUtils.isEmpty(billIds)) {
            return 0;
        }
        return countSql("SELECT COUNT(*) FROM " + table + " WHERE org_id = :org AND "
                + fk + " IN (:ids)", plan.baseParams().addValue("ids", billIds));
    }

    private int countByOrgAndId(String table, String idCol, Collection<Long> ids, Plan plan) {
        if (CollectionUtils.isEmpty(ids)) {
            return 0;
        }
        return countSql("SELECT COUNT(*) FROM " + table + " WHERE org_id = :org AND " + idCol + " IN (:ids)",
                plan.baseParams().addValue("ids", ids));
    }

    private int countFileRelated(Plan plan) {
        int total = 0;
        total += countFile(OBJ_ASSET_IMAGE, plan.assetIds, plan);
        total += countFile(OBJ_ASSET_CONTRACT, plan.assetIds, plan);
        total += countFile(OBJ_PURCHASE_CONTRACT, plan.purchaseIds, plan);
        total += countFile(OBJ_ENTRY_FILE, plan.entryIds, plan);
        total += countFile(OBJ_DISPOSE_FILE, plan.disposeIds, plan);
        return total;
    }

    private int countFile(int objType, Collection<Long> objIds, Plan plan) {
        if (CollectionUtils.isEmpty(objIds)) {
            return 0;
        }
        return countSql(
                "SELECT COUNT(*) FROM sys_file_related WHERE org_id = :org AND obj_type = :objType "
                        + "AND obj_id IN (:ids)",
                plan.baseParams().addValue("objType", objType).addValue("ids", objIds));
    }

    private int countByFormId(String table, Collection<Long> formIds) {
        if (CollectionUtils.isEmpty(formIds)) {
            return 0;
        }
        return countSql("SELECT COUNT(*) FROM " + table + " WHERE form_id IN (:ids)",
                new MapSqlParameterSource("ids", formIds));
    }

    private List<Long> selectInstanceIds(Plan plan) {
        if (plan.allBillIds.isEmpty()) {
            return new ArrayList<>();
        }
        return queryLongs(
                "SELECT inst_id FROM pcs_hi_execution WHERE org_id = :org AND form_id IN (:ids) "
                        + "AND inst_id IS NOT NULL",
                plan.baseParams().addValue("ids", plan.allBillIds));
    }

    // ============================ 物理删除 ============================

    private void deletePlan(Plan plan) {
        // 先单据（逆向业务链路），后档案；明细先于主表
        deleteDetail("asset_return_detail", "return_order_id", plan.returnIds, plan);
        deleteBill("asset_return_order", "return_order_id", plan.returnIds, plan);

        deleteDetail("asset_receive_detail", "receive_order_id", plan.receiveIds, plan);
        deleteBill("asset_receive_order", "receive_order_id", plan.receiveIds, plan);

        deleteDetail("asset_dispose_detail", "dispose_order_id", plan.disposeIds, plan);
        deleteBill("asset_dispose_order", "dispose_order_id", plan.disposeIds, plan);

        deleteDetail("asset_entry_sn", "entry_id", plan.entryIds, plan);
        deleteDetail("asset_entry_detail", "entry_id", plan.entryIds, plan);
        deleteBill("asset_entry_order", "entry_id", plan.entryIds, plan);

        deleteDetail("asset_purchase_detail", "purchase_order_id", plan.purchaseIds, plan);
        deleteBill("asset_purchase_order", "purchase_order_id", plan.purchaseIds, plan);

        // 档案三子表先删，再删档案主表
        deleteDetail("asset_info_finance", "asset_id", plan.assetIds, plan);
        deleteDetail("asset_info_purchase", "asset_id", plan.assetIds, plan);
        deleteDetail("asset_info_mgr", "asset_id", plan.assetIds, plan);
        deleteBill("asset_info", "asset_id", plan.assetIds, plan);

        // 分类关系（宿主为档案/五类明细，雪花全局唯一，混合匹配安全）
        if (!plan.relHostIds.isEmpty()) {
            deleteInBatches("DELETE FROM asset_category_rel WHERE org_id = :org AND host_id IN (:ids)",
                    "ids", plan.relHostIds, plan.baseParams());
        }

        // 附件：复用文件服务标准链路——删关联、共享文件保护、逻辑删 sys_file、
        // 事务提交后删除 OSS/MinIO 物理对象（提交失败不删，删 OSS 失败由定时任务兜底）
        deleteFilesByObj(OBJ_ASSET_IMAGE, plan.assetIds, plan);
        deleteFilesByObj(OBJ_ASSET_CONTRACT, plan.assetIds, plan);
        deleteFilesByObj(OBJ_PURCHASE_CONTRACT, plan.purchaseIds, plan);
        deleteFilesByObj(OBJ_ENTRY_FILE, plan.entryIds, plan);
        deleteFilesByObj(OBJ_DISPOSE_FILE, plan.disposeIds, plan);
        log.info("资产清理附件处理完成 组织={} 逻辑删除文件记录数={}（被其他业务共享的文件已自动保留，OSS 物理对象在事务提交后删除）",
                plan.orgId, plan.deletedFileRecords);

        // 审批运行时待办（form_id 为业务单据雪花 id，全局唯一）
        if (plan.includeApproval) {
            if (!plan.allBillIds.isEmpty()) {
                deleteInBatches("DELETE FROM pcs_ru_task WHERE form_id IN (:ids)",
                        "ids", plan.allBillIds, new MapSqlParameterSource());
                deleteInBatches("DELETE FROM pcs_ru_assignee WHERE form_id IN (:ids)",
                        "ids", plan.allBillIds, new MapSqlParameterSource());
            }
            if (!plan.instanceIds.isEmpty()) {
                deleteInBatches("DELETE FROM pcs_ru_revoke WHERE inst_id IN (:ids)",
                        "ids", plan.instanceIds, new MapSqlParameterSource());
            }
        }
    }

    private void deleteDetail(String table, String fk, Collection<Long> ids, Plan plan) {
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }
        deleteInBatches("DELETE FROM " + table + " WHERE org_id = :org AND "
                + fk + " IN (:ids)", "ids", ids, plan.baseParams());
    }

    private void deleteBill(String table, String pk, Collection<Long> ids, Plan plan) {
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }
        // 主表带 delete_flag = 0 与圈定口径一致，物理删除
        deleteInBatches("DELETE FROM " + table + " WHERE org_id = :org "
                + "AND delete_flag = 0 AND " + pk + " IN (:ids)", "ids", ids, plan.baseParams());
    }

    /**
     * 复用文件服务标准删除：按 objType + objIds 删除关联、逻辑删 sys_file、提交后删 OSS 对象。
     * 文件服务各查询均带 @InterceptorIgnore、sys_file 在租户白名单，内部无登录态可安全调用；
     * 按雪花全局 id 匹配，并自动保留仍被其他业务引用的共享文件。
     */
    private void deleteFilesByObj(int objType, Collection<Long> objIds, Plan plan) {
        if (CollectionUtils.isEmpty(objIds)) {
            return;
        }
        List<Long> all = new ArrayList<>(objIds);
        for (int from = 0; from < all.size(); from += BATCH_SIZE) {
            List<Long> batch = all.subList(from, Math.min(from + BATCH_SIZE, all.size()));
            plan.deletedFileRecords += sysFileService.batchDeleteFilesByObjIdsAndType(new ArrayList<>(batch), objType);
        }
    }

    // ============================ 通用 JDBC 辅助 ============================

    private List<Long> queryLongs(String sql, MapSqlParameterSource params) {
        return jdbc.queryForList(sql, params, Long.class);
    }

    private int countSql(String sql, MapSqlParameterSource params) {
        Integer value = jdbc.queryForObject(sql, params, Integer.class);
        return value == null ? 0 : value;
    }

    /**
     * 分批执行删除，返回累计影响行数。
     */
    private int deleteInBatches(String sql, String listParam, Collection<Long> ids,
                                MapSqlParameterSource baseParams) {
        List<Long> all = new ArrayList<>(ids);
        int affected = 0;
        for (int from = 0; from < all.size(); from += BATCH_SIZE) {
            int to = Math.min(from + BATCH_SIZE, all.size());
            MapSqlParameterSource params = new MapSqlParameterSource()
                    .addValues(baseParams.getValues());
            params.addValue(listParam, all.subList(from, to));
            affected += jdbc.update(sql, params);
        }
        return affected;
    }

    private void addCount(Map<String, Integer> rows, String table, int count) {
        if (count > 0) {
            rows.put(table, count);
        } else {
            rows.putIfAbsent(table, 0);
        }
    }

    /**
     * NOT IN 不接受空集，空集合时放入不可能命中的占位 id。
     */
    private Collection<Long> orSelf(Collection<Long> ids) {
        if (!CollectionUtils.isEmpty(ids)) {
            return ids;
        }
        return Collections.singletonList(-1L);
    }

    /**
     * 一次清理的完整范围快照。
     */
    private static class Plan {
        private Long orgId;
        private String orgName;
        private Long tenantId;
        private LocalDate cutoffDate;
        private LocalDateTime cutoffTs;
        private boolean includeApproval;
        private boolean executing;
        private boolean force;

        private List<Long> purchaseIds = new ArrayList<>();
        private List<Long> entryIds = new ArrayList<>();
        private List<Long> receiveIds = new ArrayList<>();
        private List<Long> returnIds = new ArrayList<>();
        private List<Long> disposeIds = new ArrayList<>();
        private List<Long> assetIds = new ArrayList<>();

        private List<Long> purchaseDetailIds = new ArrayList<>();
        private List<Long> entryDetailIds = new ArrayList<>();
        private List<Long> receiveDetailIds = new ArrayList<>();
        private List<Long> returnDetailIds = new ArrayList<>();
        private List<Long> disposeDetailIds = new ArrayList<>();

        private Set<Long> relHostIds = new HashSet<>();
        private Set<Long> allBillIds = new HashSet<>();
        private List<Long> instanceIds = new ArrayList<>();
        private int deletedFileRecords;

        private final AssetTestDataCleanReport report = new AssetTestDataCleanReport();

        private MapSqlParameterSource baseParams() {
            return new MapSqlParameterSource("org", orgId);
        }
    }
}
