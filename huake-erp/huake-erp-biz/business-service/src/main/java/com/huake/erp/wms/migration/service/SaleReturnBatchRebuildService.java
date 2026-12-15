package com.huake.erp.wms.migration.service;

import com.huake.erp.business.dao.BizSaleReturnProductSkuMapper;
import com.huake.erp.business.entity.BizSaleReturnProductBatch;
import com.huake.erp.business.entity.BizSaleReturnProductSku;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.dao.WmsSaleReturnEntryMapper;
import com.huake.erp.wms.dao.WmsSaleReturnEntryProductMapper;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import com.huake.erp.wms.entity.WmsSaleReturnEntryProduct;
import com.huake.erp.wms.migration.model.SaleReturnBatchRebuildResult;
import com.huake.erp.wms.service.inv.WmsActualReceiptPositionAssembler;
import com.huake.erp.wms.vo.req.WmsActualReceiptPositionQueryReqVo;
import com.huake.erp.wms.vo.req.WmsActualReceiptProductLineReqVo;
import com.huake.erp.wms.vo.resp.WmsActualReceiptPositionRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 历史销售退货单批次明细重建服务（TX-100 后续）。
 *
 * <p>历史销售退货单提交时批次管理未启用，批次明细表（biz_sale_return_product_batch）
 * 无批次选择行，退货入库单的批次溯源字段（source_*）随之缺失。本服务按 WMS 实际实收
 * （action 3，execution_bill=退货入库单，含正品仓与次品仓全部实收）重建批次明细行，
 * 并同步回填退货入库单产品行的批次溯源字段，使历史退货单与在线新单拥有相同的批次
 * 溯源能力。按数据条件幂等：已存在批次明细行的退货单自动跳过。</p>
 *
 * @author kimi0614
 * @since 2026-10-08
 */
@Slf4j
@Service
public class SaleReturnBatchRebuildService {

    private static final Integer RECEIPT_ACTION = 3;
    private static final Integer BUSINESS_TYPE_SALE_RETURN_ENTRY = 116;

    private static final String EMPTY = "";

    @Resource
    private WmsSaleReturnEntryMapper saleReturnEntryMapper;
    @Resource
    private WmsSaleReturnEntryProductMapper saleReturnEntryProductMapper;
    @Resource
    private BizSaleReturnProductSkuMapper saleReturnProductSkuMapper;
    @Resource
    private WmsActualReceiptPositionAssembler actualReceiptPositionAssembler;
    @Resource
    private MigrationRebuildPersistService rebuildPersistService;

    /**
     * 扫描并重建全部待处理退货入库单的批次明细。
     *
     * <p>处理步骤：1. 扫描候选（已完成、有源退货单、批次明细行缺失，跨租户）；
     * 2. 逐单按 WMS 实际实收聚合批次并计算重建行；3. 循环外批量落库。
     * 单内失败不影响其他单，幂等可重跑。</p>
     *
     * @param user 当前操作用户
     * @return 重建结果统计
     */
    public SaleReturnBatchRebuildResult rebuildAllPending(SecurityUserInfo user) {
        SaleReturnBatchRebuildResult result = new SaleReturnBatchRebuildResult();
        // 1. 跨租户扫描候选：已完成退货入库单、有源退货单、且批次明细表无该单批次行
        List<WmsSaleReturnEntry> entries = saleReturnEntryMapper
                .selectCompletedWithoutBatchRows();
        result.setCandidateCount(entries.size());
        if (entries.isEmpty()) {
            log.info("销售退货单批次明细重建：无待处理候选");
            return result;
        }
        List<Long> plannedEntryIds = new ArrayList<>();
        List<BizSaleReturnProductBatch> batchRows = new ArrayList<>();
        List<WmsSaleReturnEntryProduct> entryProductUpdates = new ArrayList<>();
        // 2. 逐单查询 WMS 实际实收并计算重建行，失败单记录原因不中断整体。
        //    逐单按单据自身租户/组织构造系统上下文（内部凭证降级），使跨组织的退货入库单
        //    也能通过 WMS 组织范围校验；处理完恢复原上下文。
        for (WmsSaleReturnEntry entry : entries) {
            SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
            SecurityUserInfo orderContext = SecurityUserInfo.build(
                    entry.getTenantId(), entry.getOrgId(), user == null ? null : user.getUserId());
            try {
                HuakeSecurityContextHolder.setContext(orderContext);
                SecurityUtil.setUser(orderContext);
                List<BizSaleReturnProductBatch> entryRows = new ArrayList<>();
                List<WmsSaleReturnEntryProduct> entryUpdates = new ArrayList<>();
                planEntryRebuild(entry, user, result, entryRows, entryUpdates);
                // 单内计划完整才并入，异常不得遗留前半单待写数据。
                if (!entryRows.isEmpty() || !entryUpdates.isEmpty()) {
                    batchRows.addAll(entryRows);
                    entryProductUpdates.addAll(entryUpdates);
                    plannedEntryIds.add(entry.getEntryId());
                }
            } catch (RuntimeException exception) {
                log.error("销售退货单批次明细重建失败，entryId={}", entry.getEntryId(), exception);
                result.getFailedEntryMessages().add(entry.getEntryId() + ":" + exception.getMessage());
            } finally {
                SecurityUtil.clearUser();
                if (previous != null) {
                    HuakeSecurityContextHolder.setContext(previous);
                }
            }
        }
        // 3. 循环外批量落库：插入与溯源回填同事务（TX-048），避免半完成态
        Long operatorId = user == null ? null : user.getUserId();
        if (!batchRows.isEmpty() || !entryProductUpdates.isEmpty()) {
            rebuildPersistService.persistSaleReturnBatchRows(batchRows, entryProductUpdates,
                    operatorId);
            result.getRebuiltEntryIds().addAll(plannedEntryIds);
            result.setInsertedBatchRowCount(batchRows.size());
            result.setUpdatedEntryProductCount(entryProductUpdates.size());
        }
        log.info("销售退货单批次明细重建完成，候选={}，重建={}，批次行={}，入库明细回填={}",
                result.getCandidateCount(), result.getRebuiltEntryIds().size(),
                result.getInsertedBatchRowCount(), result.getUpdatedEntryProductCount());
        return result;
    }

    /**
     * 计算单张退货入库单的重建行。
     *
     * <p>步骤：1. 查源退货单 SKU 行与入库产品行；2. 按 WMS 实际实收（仓位×批次净额，
     * 含次品仓）聚合各 SKU 实收批次；3. 每个批次生成一行批次明细（首行承担入库产品行
     * 溯源引用），并回填入库产品行的批次溯源字段。</p>
     *
     * @param entry               退货入库单
     * @param user                当前操作用户
     * @param result              汇总结果
     * @param batchRows           出参：批次明细重建行
     * @param entryProductUpdates 出参：入库产品行回填行
     */
    private void planEntryRebuild(WmsSaleReturnEntry entry, SecurityUserInfo user,
                                  SaleReturnBatchRebuildResult result,
                                  List<BizSaleReturnProductBatch> batchRows,
                                  List<WmsSaleReturnEntryProduct> entryProductUpdates) {
        Long operatorId = user == null ? null : user.getUserId();
        // 1. 源退货单 SKU 行（批次明细行的 bill_product_sku_id 锚定）
        List<BizSaleReturnProductSku> returnSkuRows = saleReturnProductSkuMapper
                .selectByBillIdsIgnoreTenant(List.of(entry.getSourceBillId()));
        if (returnSkuRows.isEmpty()) {
            result.getSkippedEntryMessages().add(entry.getEntryId() + ":源退货单无SKU行");
            return;
        }
        // 2. 入库产品行（实收查询的执行行锚点 = 入库产品行 ID）
        List<WmsSaleReturnEntryProduct> products = saleReturnEntryProductMapper
                .selectByEntryIdsIgnoreTenant(List.of(entry.getEntryId()));
        if (products.isEmpty()) {
            result.getSkippedEntryMessages().add(entry.getEntryId() + ":入库产品行缺失");
            return;
        }
        // 3. WMS 实际实收（仓位×批次净额，含次品仓）
        Map<Long, List<WmsActualReceiptPositionRespVo>> actualByProduct = actualReceiptPositionAssembler
                .queryNetPositions(WmsActualReceiptPositionQueryReqVo.ofInbound(
                        entry.getOrgId(), BUSINESS_TYPE_SALE_RETURN_ENTRY, entry.getEntryId(),
                        entry.getBillCode(), entry.getCreateBy(),
                        products.stream().map(product -> WmsActualReceiptProductLineReqVo.of(
                                product.getId(), product.getPdId(), product.getSkuPdId())).toList()));
        if (actualByProduct.isEmpty()) {
            result.getSkippedEntryMessages().add(entry.getEntryId() + ":WMS无实际实收");
            return;
        }
        // 4. 按入库产品行展开批次明细行并回填溯源字段
        Map<Long, BizSaleReturnProductSku> skuRowBySnapshot = new LinkedHashMap<>();
        for (BizSaleReturnProductSku skuRow : returnSkuRows) {
            BizSaleReturnProductSku previous = skuRowBySnapshot.putIfAbsent(skuRow.getSkuSnapshotId(), skuRow);
            if (previous != null && !Objects.equals(previous.getId(), skuRow.getId())) {
                throw new IllegalStateException("SALE_RETURN_SKU_SOURCE_AMBIGUOUS");
            }
        }
        for (WmsSaleReturnEntryProduct product : products) {
            BizSaleReturnProductSku skuRow = skuRowBySnapshot.get(product.getSkuSnapshotId());
            if (skuRow == null) {
                throw new IllegalStateException("SALE_RETURN_SKU_SOURCE_MISSING");
            }
            List<WmsActualReceiptPositionRespVo> actuals = actualByProduct
                    .getOrDefault(product.getId(), new ArrayList<>());
            boolean first = true;
            for (WmsActualReceiptPositionRespVo actual : actuals) {
                // ID 预生成：入库产品行溯源引用（source_sale_return_product_batch_id）需要先行确定批次行主键
                BizSaleReturnProductBatch batchRow = buildBatchRow(entry, skuRow,
                        product.getSkuPdId(), product.getPdId(), actual, operatorId);
                if (first) {
                    // 首个批次行承担入库产品行的溯源引用
                    product.setSourceSaleReturnProductBatchId(batchRow.getId());
                    product.setSourceReturnableBatchKey(batchRow.getReturnableBatchKey());
                    product.setSourceSystemBatchNo(actual.getSystemBatchNo());
                    product.setSourceSystemBatchType(actual.getSystemBatchType());
                    product.setSourceExternalBatchNo(actual.getExternalBatchNo());
                    entryProductUpdates.add(product);
                    first = false;
                }
                batchRows.add(batchRow);
            }
            if (first) {
                // 该产品行无实收：保留原样计数
                throw new IllegalStateException("SALE_RETURN_RECEIPT_SOURCE_MISSING");
            }
        }
    }

    /**
     * 构造批次明细行：ID 预生成（入库产品行溯源引用需要），批次键与在线候选口径同构
     * （源退货单 + SKU + 系统批次维度）。
     */
    private BizSaleReturnProductBatch buildBatchRow(WmsSaleReturnEntry entry,
                                                    BizSaleReturnProductSku skuRow,
                                                    Long skuPdId, Long pdId,
                                                    WmsActualReceiptPositionRespVo actual,
                                                    Long operatorId) {
        BizSaleReturnProductBatch row = new BizSaleReturnProductBatch();
        row.setId(com.baomidou.mybatisplus.core.toolkit.IdWorker.getId());
        row.setBillId(entry.getSourceBillId());
        row.setBillProductSkuId(skuRow.getId());
        // 实际实收 VO 无批次 ID 字段：批次键以收货批次键（receiptBatchKey，WMS 原始批次身份）承载
        row.setReturnableBatchKey("SRB-V2:" + BUSINESS_TYPE_SALE_RETURN_ENTRY + ":"
                + entry.getSourceBillId() + ":" + pdId + ":" + skuPdId
                + ":" + Objects.requireNonNullElse(actual.getReceiptBatchKey(), EMPTY));
        row.setPdId(pdId);
        row.setSkuPdId(skuPdId);
        row.setSourceSystemBatchNo(Objects.requireNonNullElse(actual.getSystemBatchNo(), ""));
        row.setSourceSystemBatchType(actual.getSystemBatchType());
        row.setSourceExternalBatchNo(Objects.requireNonNullElse(actual.getExternalBatchNo(), ""));
        row.setReturnQuantity(Objects.requireNonNullElse(actual.getQuantity(), BigDecimal.ZERO));
        row.setOrgId(entry.getOrgId());
        row.setTenantId(entry.getTenantId());
        row.setCreateBy(operatorId);
        row.setUpdateBy(operatorId);
        return row;
    }
}
