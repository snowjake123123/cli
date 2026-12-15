package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizAfterSalesOrderProduct;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.BizSupplyReturn;
import com.huake.erp.business.entity.BizSaleReturnOrder;
import com.huake.erp.business.entity.BizSaleReturnProductSku;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.fms.dao.FmsInputInvoiceMigrationMapper;
import com.huake.erp.fms.enums.FmsInvoiceTypeEnum;
import com.huake.erp.fms.entity.FmsApplyBillRelationExpense;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import com.huake.erp.fms.entity.FmsExpenseApplyTravel;
import com.huake.erp.fms.entity.FmsExpenseApplyTravelItem;
import com.huake.erp.fms.entity.FmsInputInvoice;
import com.huake.erp.fms.entity.FmsInputInvoiceCard;
import com.huake.erp.fms.entity.FmsInputInvoiceCardDetail;
import com.huake.erp.fms.entity.FmsInputInvoiceRelationOrder;
import com.huake.erp.fms.entity.FmsInputRelCard;
import com.huake.erp.fms.entity.FmsInputRelCardCost;
import com.huake.erp.fms.entity.FmsInputRelCardProduct;
import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderCost;
import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderProduct;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.enums.FmsInvoiceBusinessPartnerEnum;
import com.huake.erp.fms.vo.migration.FmsInputInvoiceMigrationBakVo;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceMigrationRespVo;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
import com.huake.erp.wms.entity.WmsSettlementBase;
import com.huake.erp.wms.entity.WmsSettlementRelateOrders;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 进项发票历史数据迁移服务
 * <p>数据源：备份表 fms_input_invoice_bak_20260928 + 旧关联表 fms_input_invoice_relation_order +
 * 历史开票明细 fms_output_invoice_relation_order_product/_cost（invoice_source=50）。</p>
 * <p>迁移口径：按源单聚合，一张源单（采购订单/物流结算单/报销单等）生成一张新进项发票 + 一个开票内容块；
 * 源单下关联的多张历史发票各自生成一张开票明细卡片（即核销明细，已作废发票不迁移；
 * 源单下无任何开票明细行时只生成一张空卡片用于下次核销；
 * 混合组仅同步已完成发票的数据，纯未完成/执行中的组同样生成卡片但不计入已开票金额），
 * 历史发票的产品行、费用行转换为卡片的开票明细行。</p>
 * <p>字段口径：旧关联表的"源单"即新模型的关联单据（rel_order_*），新模型的源单（source_order_*）
 * 取采购订单自身的上游销售订单；开票明细行 totalPriceTax 为价税合计、totalAmount 为不含税金额（价税合计 = 不含税金额 + 税额）。</p>
 * <p>幂等：落库前按 (rel_order_type, rel_order_id) 且 source=-1 查询已迁移记录，已迁移的源单跳过，
 * 可重复执行断点续传。备份表与旧关联表只读不清理。</p>
 *
 * @author jiangzc
 * @since 2026-09-05
 */
@Slf4j
@Service
public class FmsInputInvoiceMigrationService {

    /**
     * 批量落库大小
     */
    private static final int BATCH_SIZE = 500;

    /**
     * 单据来源：历史数据迁移
     */
    private static final Integer MIGRATION_SOURCE = -1;

    @Resource
    private FmsInputInvoiceMigrationMapper migrationMapper;

    @Resource
    private FmsInputInvoiceService fmsInputInvoiceService;

    @Resource
    private FmsInputRelCardService fmsInputRelCardService;

    @Resource
    private FmsInputRelCardProductService fmsInputRelCardProductService;

    @Resource
    private FmsInputRelCardCostService fmsInputRelCardCostService;

    @Resource
    private FmsInputInvoiceCardService fmsInputInvoiceCardService;

    @Resource
    private FmsInputInvoiceCardDetailService fmsInputInvoiceCardDetailService;

    /**
     * 清除历史数据迁移导入的数据（物理删除，仅清理 source=-1 的迁移数据），清除后可重新执行 migrate
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> cleanMigratedData() {
        // 子表先于主表删除
        int cardDetailCount = migrationMapper.cleanMigratedInvoiceCardDetails();
        int cardCount = migrationMapper.cleanMigratedInvoiceCards();
        int productCount = migrationMapper.cleanMigratedRelCardProducts();
        int costCount = migrationMapper.cleanMigratedRelCardCosts();
        int relCardCount = migrationMapper.cleanMigratedRelCards();
        int invoiceCount = migrationMapper.cleanMigratedInvoices();
        log.info("清除历史数据迁移导入的数据完成：进项发票{}张、开票内容块{}个、产品{}行、费用{}行、开票明细卡片{}张、开票明细行{}行",
                invoiceCount, relCardCount, productCount, costCount, cardCount, cardDetailCount);
        return BaseResult.ofSuccess(String.format(
                "清除完成：进项发票%d张、开票内容块%d个、产品%d行、费用%d行、开票明细卡片%d张、开票明细行%d行",
                invoiceCount, relCardCount, productCount, costCount, cardCount, cardDetailCount));
    }

    /**
     * 修复发票存根核销明细的 source_invoice_id：迁移后新进项发票主键重新生成，
     * 历史核销明细仍指向历史发票id（备份表），按 源单id+源单类型 关联新发票完成映射替换
     * <p>守卫条件：源进项发票状态必须为已完成(bill_status=3)才参与映射，未完成/执行中/已作废的历史发票核销行不映射；
     * 执行前自动备份核销明细表（仅首次，重复执行不覆盖）、自动恢复此前被误映射的非已完成行；修复动作天然幂等，可重复执行</p>
     */
    public BaseResult<String> repairWriteOffSourceInvoiceId() {
        // 1.备份（DDL 隐式提交，独立于修复动作；IF NOT EXISTS 保证仅首次备份原始状态）
        migrationMapper.backupWriteOffDetail();
        // 2.恢复被误映射的行：源进项发票状态非已完成的核销行恢复为备份表中的原始历史发票id
        int restoredCount = migrationMapper.restoreMisMappedWriteOffSourceInvoiceId();
        // 3.统计待修复行数
        int repairableCount = migrationMapper.countRepairableWriteOffDetails();
        if (repairableCount == 0) {
            String emptyMessage = "无待修复数据（核销明细的 source_invoice_id 均已指向新发票）";
            if (restoredCount > 0) {
                emptyMessage += String.format("；本次恢复被误映射行%d行", restoredCount);
            }
            return BaseResult.ofSuccess(emptyMessage);
        }
        // 4.按 源单id+源单类型 映射替换为新发票id（仅源进项发票状态为已完成的行）
        int repairedCount = migrationMapper.repairWriteOffSourceInvoiceId();
        int unmatchedCount = repairableCount - repairedCount;
        log.info("修复发票存根核销明细 source_invoice_id 完成：待修复{}行，成功{}行，未匹配{}行，恢复被误映射行{}行（备份表：fms_invoice_stub_write_off_detail_bak_20260928）",
                repairableCount, repairedCount, unmatchedCount, restoredCount);
        String message = String.format("修复完成：待修复%d行，成功%d行，未匹配%d行，恢复被误映射行%d行。原始数据已备份至 fms_invoice_stub_write_off_detail_bak_20260928",
                repairableCount, repairedCount, unmatchedCount, restoredCount);
        if (unmatchedCount > 0) {
            message += "；未匹配行请核对源单id/类型是否与迁移数据一致";
        }
        return BaseResult.ofSuccess(message);
    }

    /**
     * 进项发票历史数据迁移主流程：
     * 1.加载历史数据（备份表发票、旧关联表、历史开票明细）并按源单维度聚合；
     * 2.按源单类型批量加载源单档案与产品/费用明细、税率基础资料字典；
     * 3.按源单聚合构建6张新表数据（按 rel_order_type+rel_order_id 幂等跳过已迁移源单）：
     *   一张源单 -> 一张新进项发票 + 一个开票内容块（+采购订单产品/费用快照、各类型费用快照），
     *   源进项发票状态为已完成(bill_status=3)的才同步开票明细数据（每张各生成一张开票明细卡片）；
     * 4.分批落库并返回统计（含脏数据 warnings，不中断迁移）。
     * <p>接口可重复执行：已迁移的源单跳过，中断后重跑续传。</p>
     */
    public BaseResult<FmsInputInvoiceMigrationRespVo> migrate() {
        long startMillis = System.currentTimeMillis();
        log.info("进项发票历史数据迁移开始");
        // ========== 1.加载历史数据 ==========
        // 获取所有历史的进项票
        List<FmsInputInvoiceMigrationBakVo> allInvoices = migrationMapper.getAllInvoices();
        log.info("历史进项发票加载完成：备份表{}张", allInvoices.size());
        if (CollUtil.isEmpty(allInvoices)) {
            log.info("备份表无历史进项发票，迁移结束");
            return BaseResult.ofSuccess();
        }
        Map<Long, FmsInputInvoiceMigrationBakVo> bakInvoiceMap = allInvoices.stream()
                .collect(Collectors.toMap(FmsInputInvoiceMigrationBakVo::getInvoiceId, Function.identity(), (a, b) -> a));

        // 获取所有进项发票的关联单据
        List<FmsInputInvoiceRelationOrder> allRelationOrders = migrationMapper.getAllRelationOrders();
        log.info("历史进项发票关联单据加载完成：{}行", allRelationOrders.size());
        if (CollUtil.isEmpty(allRelationOrders)) {
            log.info("旧关联表无关联单据，迁移结束");
            return BaseResult.ofSuccess();
        }
        // 源单维度聚合：源单id -> 该源单关联的所有历史进项发票（跳过备份表中不存在的脏关联行）
        Map<Long, List<FmsInputInvoiceMigrationBakVo>> invoicesBySourceOrder = new HashMap<>();
        for (FmsInputInvoiceRelationOrder relationOrder : allRelationOrders) {
            FmsInputInvoiceMigrationBakVo invoice = bakInvoiceMap.get(relationOrder.getInvoiceId());
            if (invoice != null) {
                invoicesBySourceOrder.computeIfAbsent(relationOrder.getSourceOrderId(), k -> new ArrayList<>()).add(invoice);
            }
        }
        log.info("按源单聚合完成：{}个源单组", invoicesBySourceOrder.size());
        // (历史进项发票, 关联单据源单) 维度的已开票产品/费用，用于生成开票明细：key = invoiceId_sourceOrderId
        List<FmsOutputInvoiceRelationOrderProduct> allRelationOrderProducts = migrationMapper.getAllRelationOrderProducts();
        Map<String, List<FmsOutputInvoiceRelationOrderProduct>> billedProducts = allRelationOrderProducts.stream()
                .collect(Collectors.groupingBy(product -> billedKey(product.getInvoiceId(), product.getOrderId())));

        List<FmsOutputInvoiceRelationOrderCost> allRelationOrderCosts = migrationMapper.getAllRelationOrderCosts();
        Map<String, List<FmsOutputInvoiceRelationOrderCost>> billedCosts = allRelationOrderCosts.stream()
                .collect(Collectors.groupingBy(cost -> billedKey(cost.getInvoiceId(), cost.getOrderId())));
        log.info("历史开票明细加载完成：产品{}行、费用{}行，历史数据加载耗时{}ms",
                allRelationOrderProducts.size(), allRelationOrderCosts.size(), System.currentTimeMillis() - startMillis);

        Map<Integer, List<FmsInputInvoiceRelationOrder>> relationOrdersByType = allRelationOrders.stream()
                // 防护：源单类型或源单id为null的脏关联行直接剔除，避免后续 groupingBy 空key抛NPE
                .filter(relationOrder -> relationOrder.getSourceOrderType() != null
                        && relationOrder.getSourceOrderId() != null)
                .collect(Collectors.groupingBy(FmsInputInvoiceRelationOrder::getSourceOrderType));

        // ========== 2.按源单类型加载源单信息与产品/费用明细 ==========
        MigrationContext context = loadSourceOrderData(relationOrdersByType);
        context.invoicesBySourceOrder = invoicesBySourceOrder;
        context.billedProducts = billedProducts;
        context.billedCosts = billedCosts;
        // 发票存根核销明细按源单汇总的实际核销金额（真实生效的收票/核销台账，已收票金额唯一口径）
        Map<Long, BigDecimal> writtenOffMap = new HashMap<>();
        List<Long> sourceOrderIds = new ArrayList<>(invoicesBySourceOrder.keySet());
        if (CollUtil.isNotEmpty(sourceOrderIds)) {
            for (Map<String, Object> row : migrationMapper.getStubWrittenOffByOrderIds(sourceOrderIds)) {
                writtenOffMap.put(((Number) row.get("orderId")).longValue(),
                        row.get("writtenOff") == null ? BigDecimal.ZERO : new BigDecimal(row.get("writtenOff").toString()));
            }
        }
        context.orderWrittenOffMap = writtenOffMap;
        // 税率基础资料字典（按税率分组，用于回填开票明细行的 base_data_id）
        context.taxRateDictMap = migrationMapper.getTaxRateBaseDataList().stream()
                .filter(item -> item.getTaxRate() != null)
                .collect(Collectors.groupingBy(item -> item.getTaxRate().stripTrailingZeros()));

        // 收票人名称字典（历史单据修改人 -> 姓名）
        Map<Long, String> userNameMap = new HashMap<>();
        List<Long> updaterIds = allInvoices.stream().map(FmsInputInvoiceMigrationBakVo::getUpdateBy)
                .filter(java.util.Objects::nonNull).distinct().collect(Collectors.toList());
        for (Map<String, Object> row : migrationMapper.getUserNamesByIds(updaterIds)) {
            userNameMap.put(((Number) row.get("userId")).longValue(), (String) row.get("userName"));
        }
        context.userNameMap = userNameMap;
        log.info("源单档案与字典加载完成：源单类型{}类，耗时{}ms", relationOrdersByType.size(),
                System.currentTimeMillis() - startMillis);

        // ========== 3.按源单聚合构建新表数据（幂等跳过已迁移源单）==========
        Set<String> migratedRelOrderKeys = migrationMapper.getMigratedRelOrders().stream()
                .map(invoice -> billedKey(invoice.getRelOrderType(), invoice.getRelOrderId()))
                .collect(Collectors.toSet());
        MigrationData data = buildMigrationData(context, relationOrdersByType, migratedRelOrderKeys);
        // 兜底空核销卡片按状态聚合为单条警告（仅统计总数），便于查看
        context.emptyCardSourceOrders.forEach((statusLabel, descs) -> context.warnings.add(
                String.format("【%s】：共%d个源单无开票明细行，已各生成一张空核销卡片", statusLabel, descs.size())));
        // 审计警告：已完成但无有效核销明细的历史进项发票（按源单聚合），已收票金额为0，供业务人工核对后补核销
        List<Map<String, Object>> missingDetailInvoices = migrationMapper.getCompletedInvoicesWithoutStubDetails();
        if (CollUtil.isNotEmpty(missingDetailInvoices)) {
            // 同一发票可覆盖多个源单，发票张数按单号去重
            long missingInvoiceCount = missingDetailInvoices.stream().map(row -> row.get("billCode")).distinct().count();
            Map<Object, List<Map<String, Object>>> byOrder = missingDetailInvoices.stream()
                    .collect(Collectors.groupingBy(row -> row.get("orderLabel")));
            String detail = byOrder.entrySet().stream().limit(20)
                    .map(entry -> entry.getKey() + "[" + entry.getValue().stream()
                            .map(row -> String.valueOf(row.get("billCode"))).collect(Collectors.joining("、")) + "]")
                    .collect(Collectors.joining("；"));
            context.warnings.add(String.format("【已完成-缺核销明细】共%d张已完成历史进项发票无有效核销明细，涉及%d个源单：%s%s",
                    missingInvoiceCount, byOrder.size(), detail,
                    byOrder.size() > 20 ? "……(仅展示前20个源单)" : ""));
        }
        log.info("迁移数据构建完成：进项发票{}张、开票内容块{}个、产品快照{}行、费用快照{}行、核销卡片{}张、核销明细行{}行，幂等跳过{}个源单，警告{}条，耗时{}ms",
                data.inputInvoices.size(), data.relCards.size(), data.relCardProducts.size(), data.relCardCosts.size(),
                data.invoiceCards.size(), data.invoiceCardDetails.size(), data.skippedCount, context.warnings.size(),
                System.currentTimeMillis() - startMillis);

        // ========== 4.批量落库 + 统计 ==========
        saveInBatches("进项发票", data.inputInvoices, fmsInputInvoiceService::saveBatch);
        saveInBatches("开票内容块", data.relCards, fmsInputRelCardService::saveBatch);
        saveInBatches("卡片产品快照", data.relCardProducts, fmsInputRelCardProductService::saveBatch);
        saveInBatches("卡片费用快照", data.relCardCosts, fmsInputRelCardCostService::saveBatch);
        saveInBatches("核销明细卡片", data.invoiceCards, fmsInputInvoiceCardService::saveBatch);
        saveInBatches("核销明细行", data.invoiceCardDetails, fmsInputInvoiceCardDetailService::saveBatch);

        FmsInputInvoiceMigrationRespVo respVo = buildRespVo(allInvoices, allRelationOrders, bakInvoiceMap, data, context.warnings);
        log.info("进项发票历史数据迁移完成：备份表发票{}张，本次迁移{}张、幂等跳过{}个源单，历史关联分布（单关联{}、多关联{}、无关联{}），警告{}条，总耗时{}ms",
                respVo.getBakTotal(), respVo.getMigratedCount(), respVo.getSkippedCount(),
                respVo.getSingleRelCount(), respVo.getMultiRelCount(), respVo.getNoRelCount(),
                respVo.getWarnings().size(), System.currentTimeMillis() - startMillis);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 按源单类型批量加载源单档案与产品/费用明细（暂未参与构建的类型仅预加载）
     */
    private MigrationContext loadSourceOrderData(Map<Integer, List<FmsInputInvoiceRelationOrder>> relationOrdersByType) {
        MigrationContext context = new MigrationContext();

        // 采购订单 3
        List<Long> purchaseIds = getSourceOrderIds(relationOrdersByType, BizSourceBillTypeEnum.PURCHASE_ORDER);
        context.purchaseOrderMap = querySourceOrderMap(purchaseIds, migrationMapper::getPurchaseOrdersByIds, BizPurchaseOrderBase::getOrderId);
        context.purchaseProductMap = querySourceOrderDetailMap(purchaseIds, migrationMapper::getPurchaseOrderProductsByIds, BizPurchaseOrderProduct::getPurchaseId);
        context.purchaseCostMap = querySourceOrderDetailMap(purchaseIds, migrationMapper::getPurchaseOrderCostsByIds, BizCost::getBillId);

        // 物流结算单 24（无产品/费用明细表）
        List<Long> settlementIds = getSourceOrderIds(relationOrdersByType, BizSourceBillTypeEnum.WMS_SETTLEMENT);
        context.settlementMap = querySourceOrderMap(settlementIds, migrationMapper::getWmsSettlementsByIds, WmsSettlementBase::getSettlementId);
        // 结算单关联订单费用明细（结算单无产品，费用即其开票内容）
        context.settlementRelateOrderMap = querySourceOrderDetailMap(settlementIds, migrationMapper::getSettlementRelateOrdersByIds, WmsSettlementRelateOrders::getSettlementId);

        // 费用报销单 44
        List<Long> expenseApplyIds = getSourceOrderIds(relationOrdersByType, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER);
        context.expenseApplyMap = querySourceOrderMap(expenseApplyIds, migrationMapper::getExpenseAppliesByIds, FmsExpenseApply::getApplyId);
        context.expenseItemMap = querySourceOrderDetailMap(expenseApplyIds, migrationMapper::getExpenseApplyItemsByIds, FmsExpenseApplyItem::getApplyId);

        // 差旅报销单 45
        List<Long> travelExpenseApplyIds = getSourceOrderIds(relationOrdersByType, BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER);
        context.travelExpenseApplyMap = querySourceOrderMap(travelExpenseApplyIds, migrationMapper::getExpenseAppliesByIds, FmsExpenseApply::getApplyId);
        context.travelMap = querySourceOrderDetailMap(travelExpenseApplyIds, migrationMapper::getExpenseApplyTravelsByIds, FmsExpenseApplyTravel::getApplyId);
        context.travelItemMap = querySourceOrderDetailMap(travelExpenseApplyIds,
                migrationMapper::getExpenseApplyTravelItemsByIds, FmsExpenseApplyTravelItem::getApplyId);

        // 付款申请单 26
        List<Long> paymentApplyBillIds = getSourceOrderIds(relationOrdersByType, BizSourceBillTypeEnum.PAYMENT_APPLY_BILL);
        context.paymentApplyBillMap = querySourceOrderMap(paymentApplyBillIds, migrationMapper::getPaymentApplyBillsByIds, FmsPaymentApplyBillBase::getBillId);
        context.applyBillExpenseMap = querySourceOrderDetailMap(paymentApplyBillIds,
                migrationMapper::getApplyBillRelationExpensesByIds, FmsApplyBillRelationExpense::getApplyBillId);

        // 售后服务单 40
        List<Long> afterSalesOrderIds = getSourceOrderIds(relationOrdersByType, BizSourceBillTypeEnum.AFTER_SALES_ORDER);
        context.afterSalesOrderMap = querySourceOrderMap(afterSalesOrderIds, migrationMapper::getAfterSalesOrdersByIds, BizAfterSalesOrder::getId);
        context.afterSalesProductMap = querySourceOrderDetailMap(afterSalesOrderIds,
                migrationMapper::getAfterSalesOrderProductsByIds, BizAfterSalesOrderProduct::getBillId);

        // 销售退货单 41
        List<Long> saleReturnOrderIds = getSourceOrderIds(relationOrdersByType, BizSourceBillTypeEnum.SALES_RETURN_ORDER);
        context.saleReturnOrderMap = querySourceOrderMap(saleReturnOrderIds, migrationMapper::getSaleReturnOrdersByIds, BizSaleReturnOrder::getId);
        context.saleReturnSkuMap = querySourceOrderDetailMap(saleReturnOrderIds,
                migrationMapper::getSaleReturnProductSkusByIds, BizSaleReturnProductSku::getBillId);

        // 采购退货单 42 / 生产退货单 43（同一张 biz_supply_return，均无产品/费用明细表）
        List<Long> returnOrderIds = new ArrayList<>(getSourceOrderIds(relationOrdersByType, BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER));
        returnOrderIds.addAll(getSourceOrderIds(relationOrdersByType, BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER));
        context.returnOrderMap = querySourceOrderMap(returnOrderIds, migrationMapper::getReturnOrdersByIds, BizSupplyReturn::getId);

        return context;
    }

    /**
     * 按源单聚合构建6张新表数据：一张源单 -> 一张新进项发票 + 一个开票内容块
     * （采购订单另有卡片产品/费用快照；已完成的历史发票各生成一张开票明细卡片）
     */
    private MigrationData buildMigrationData(MigrationContext context,
                                             Map<Integer, List<FmsInputInvoiceRelationOrder>> relationOrdersByType,
                                             Set<String> migratedRelOrderKeys) {
        MigrationData data = new MigrationData();
        for (List<FmsInputInvoiceRelationOrder> sourceOrderRelations : relationOrdersByType.values()) {
            Map<Long, List<FmsInputInvoiceRelationOrder>> ordersBySourceOrderId = sourceOrderRelations.stream()
                    .collect(Collectors.groupingBy(FmsInputInvoiceRelationOrder::getSourceOrderId));
            for (Map.Entry<Long, List<FmsInputInvoiceRelationOrder>> orderEntry : ordersBySourceOrderId.entrySet()) {
                Long sourceOrderId = orderEntry.getKey();
                // 同一源单可能关联多张历史发票，主表/卡片的快照字段取第一个数据（主表数据同一源单数据应该一致）
                FmsInputInvoiceRelationOrder relationOrder = orderEntry.getValue().get(0);
                if (migratedRelOrderKeys.contains(billedKey(relationOrder.getSourceOrderType(), sourceOrderId))) {
                    data.skippedCount++;
                    continue;
                }
                // 该源单关联的所有历史发票（备份表中存在的）
                List<FmsInputInvoiceMigrationBakVo> sourceOrderInvoices =
                        context.invoicesBySourceOrder.getOrDefault(sourceOrderId, Collections.emptyList());
                if (CollUtil.isEmpty(sourceOrderInvoices)) {
                    // 该源单关联的历史发票均已逻辑删除（getAllInvoices 已排除）或不在备份表中，该源单组不迁移
                    context.warnings.add(String.format("源单[%s]%s关联的历史发票均已逻辑删除/已作废或不存在，未迁移",
                            relationOrder.getSourceOrderCode(), sourceOrderId));
                    data.skippedCount++;
                    continue;
                }

                // 取任意一条历史进项发票作为主表快照数据
                FmsInputInvoiceMigrationBakVo firstInvoice = sourceOrderInvoices.get(0);
                // 是否采购订单源单：历史采购订单进项发票的费用并入产品
                boolean purchaseOrderSource = BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(relationOrder.getSourceOrderType());

                long newInputInvoiceId = IdWorker.getId();
                // 开票内容块
                FmsInputRelCard relCard = buildRelCard(newInputInvoiceId, firstInvoice, purchaseOrderSource);

                // 采购订单：卡片产品/费用快照
                if (purchaseOrderSource) {
                    List<BizPurchaseOrderProduct> products = context.purchaseProductMap.getOrDefault(sourceOrderId, Collections.emptyList());
                    for (int i = 0; i < products.size(); i++) {
                        data.relCardProducts.add(buildCardProduct(products.get(i), relCard.getId(), sourceOrderId, newInputInvoiceId, firstInvoice, i));
                    }
                    List<BizCost> costs = context.purchaseCostMap.getOrDefault(sourceOrderId, Collections.emptyList());
                    for (int i = 0; i < costs.size(); i++) {
                        data.relCardCosts.add(buildCardCost(costs.get(i), relCard.getId(), sourceOrderId, newInputInvoiceId, firstInvoice, i));
                    }
                }

                // 物流结算单：卡片费用快照（结算单无产品，关联订单费用行即开票内容）
                if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(relationOrder.getSourceOrderType())) {
                    List<WmsSettlementRelateOrders> relateOrders = context.settlementRelateOrderMap.getOrDefault(sourceOrderId, Collections.emptyList());
                    for (int i = 0; i < relateOrders.size(); i++) {
                        data.relCardCosts.add(buildSettlementCardCost(context, relateOrders.get(i), relCard.getId(), sourceOrderId, newInputInvoiceId, firstInvoice, i));
                    }
                }

                // 付款申请单：卡片费用快照（关联订单费用明细）
                if (BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue().equals(relationOrder.getSourceOrderType())) {
                    List<FmsApplyBillRelationExpense> expenses = context.applyBillExpenseMap.getOrDefault(sourceOrderId, Collections.emptyList());
                    for (int i = 0; i < expenses.size(); i++) {
                        data.relCardCosts.add(buildApplyBillCardCost(context, expenses.get(i), relCard.getId(), sourceOrderId, newInputInvoiceId, firstInvoice, i));
                    }
                }

                // 费用报销单：卡片费用快照（报销费用明细）
                if (BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(relationOrder.getSourceOrderType())) {
                    List<FmsExpenseApplyItem> expenseItems = context.expenseItemMap.getOrDefault(sourceOrderId, Collections.emptyList());
                    for (int i = 0; i < expenseItems.size(); i++) {
                        data.relCardCosts.add(buildExpenseItemCardCost(context, expenseItems.get(i), relCard.getId(), sourceOrderId, newInputInvoiceId, firstInvoice, i));
                    }
                }

                // 差旅报销单：卡片费用快照（差旅费用行，出差补助必须带发票附件，与选单口径一致）
                if (BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue().equals(relationOrder.getSourceOrderType())) {
                    List<FmsExpenseApplyTravelItem> travelItems = context.travelItemMap.getOrDefault(sourceOrderId, Collections.emptyList());
                    List<Long> travelItemIds = travelItems.stream().map(FmsExpenseApplyTravelItem::getItemId).collect(Collectors.toList());
                    Set<Long> itemIdsWithInvoice = CollUtil.isEmpty(travelItemIds) ? Collections.emptySet()
                            : new HashSet<>(migrationMapper.getTravelItemIdsWithInvoices(travelItemIds,
                            FileObjTypeEnum.TRAVEL_EXPENSE_APPLY_INVOICE.getObjType()));
                    int sort = 0;
                    for (FmsExpenseApplyTravelItem travelItem : travelItems) {
                        // 出差补助必须包含发票信息，否则不纳入；其余费用类型不限制
                        if ("出差补助".equals(travelItem.getItemTypeName()) && !itemIdsWithInvoice.contains(travelItem.getItemId())) {
                            continue;
                        }
                        data.relCardCosts.add(buildTravelItemCardCost(context, travelItem, relCard.getId(), sourceOrderId, newInputInvoiceId, firstInvoice, sort++));
                    }
                }

                // 核销明细卡片：已完成的历史发票各生成一张开票明细卡片（历史收票内容快照，不参与已收票金额计算）
                buildWriteOffCards(sourceOrderId, newInputInvoiceId, relCard.getId(),
                        purchaseOrderSource, context, data.invoiceCards, data.invoiceCardDetails);

                // 采购订单信息（业务伙伴/版本/汇率快照，其他源单类型为 null）
                BizPurchaseOrderBase purchaseOrder = context.purchaseOrderMap.get(sourceOrderId);

                // 新主表：一张源单对应一张新进项发票
                FmsInputInvoice inputInvoice = buildInputInvoice(relationOrder, sourceOrderId, firstInvoice, purchaseOrder, context, newInputInvoiceId);
                // 已收票金额：发票存根核销明细按源单汇总的实际核销金额（真实生效口径，无核销记录即为0）；
                // 未收票金额 = 源单本位币金额 - 已收票金额（保留负数，便于暴露超收票的异常数据）
                BigDecimal invoiced = context.orderWrittenOffMap.getOrDefault(sourceOrderId, BigDecimal.ZERO);
                inputInvoice.setInvoicedAmount(invoiced);
                // 未开票金额基数：采购/付款申请/报销源单取单据当前本位币金额，其余取关联表快照
                BigDecimal baseAmount = resolveOrderBaseAmount(relationOrder, sourceOrderId, purchaseOrder, context);
                if (baseAmount != null) {
                    inputInvoice.setUnInvoicedAmount(baseAmount.subtract(invoiced));
                }
                // 部分收票/已收票的发票填充收票人：取对应历史单据的修改人（已完成发票优先）
                if (invoiced.compareTo(BigDecimal.ZERO) > 0) {
                    fillReceiver(inputInvoice, sourceOrderInvoices, context);
                }
                data.inputInvoices.add(inputInvoice);
                data.relCards.add(relCard);
            }
        }
        return data;
    }

    /**
     * 迁移结果统计
     */
    private FmsInputInvoiceMigrationRespVo buildRespVo(List<FmsInputInvoiceMigrationBakVo> allInvoices,
                                                       List<FmsInputInvoiceRelationOrder> allRelationOrders,
                                                       Map<Long, FmsInputInvoiceMigrationBakVo> bakInvoiceMap,
                                                       MigrationData data, List<String> warnings) {
        // 旧发票关联情况分布
        Map<Long, List<FmsInputInvoiceRelationOrder>> relationsByInvoiceId = allRelationOrders.stream()
                .collect(Collectors.groupingBy(FmsInputInvoiceRelationOrder::getInvoiceId));
        int singleRelCount = 0;
        int multiRelCount = 0;
        int noRelCount = 0;
        for (FmsInputInvoiceMigrationBakVo invoice : allInvoices) {
            List<FmsInputInvoiceRelationOrder> relations = relationsByInvoiceId.get(invoice.getInvoiceId());
            if (CollUtil.isEmpty(relations)) {
                noRelCount++;
            } else if (relations.size() == 1) {
                singleRelCount++;
            } else {
                multiRelCount++;
            }
        }
        // 引用了备份表中不存在发票的脏关联行
        int relMismatchCount = (int) relationsByInvoiceId.keySet().stream()
                .filter(invoiceId -> !bakInvoiceMap.containsKey(invoiceId)).count();

        FmsInputInvoiceMigrationRespVo respVo = new FmsInputInvoiceMigrationRespVo();
        respVo.setBakTotal(allInvoices.size());
        // 预计生成总数 = 本次已迁移 + 幂等跳过（均为按规则遍历的源单组，含已迁移）
        respVo.setExpectCount(data.inputInvoices.size() + data.skippedCount);
        respVo.setMigratedCount(data.inputInvoices.size());
        respVo.setSkippedCount(data.skippedCount);
        respVo.setSingleRelCount(singleRelCount);
        respVo.setMultiRelCount(multiRelCount);
        respVo.setNoRelCount(noRelCount);
        respVo.setRelMismatchCount(relMismatchCount);
        respVo.setRelCardCount(data.relCards.size());
        respVo.setRelCardProductCount(data.relCardProducts.size());
        respVo.setRelCardCostCount(data.relCardCosts.size());
        respVo.setInvoiceCardCount(data.invoiceCards.size());
        respVo.setInvoiceCardDetailCount(data.invoiceCardDetails.size());
        // 警告信息按类别分组排序：已完成-无明细 → 未完成/执行中/已作废 → 其他
        warnings.sort(java.util.Comparator.comparingInt(FmsInputInvoiceMigrationService::warningOrder));
        respVo.setWarnings(warnings);
        return respVo;
    }

    /**
     * 警告信息分组排序序号：【已完成-无明细】在前，【状态标签】分组次之，其余最后
     */
    private static int warningOrder(String warning) {
        if (warning.startsWith("【已完成-无明细】")) {
            return 0;
        }
        if (warning.startsWith("【未完成】")) {
            return 1;
        }
        if (warning.startsWith("【执行中】")) {
            return 2;
        }
        if (warning.startsWith("【已作废】")) {
            return 3;
        }
        if (warning.startsWith("【")) {
            return 4;
        }
        return 5;
    }

    /**
     * 历史单据状态名称（1未完成 2执行中 5已作废），用于警告信息分组
     */
    private static String statusName(Integer billStatus) {
        if (billStatus == null) {
            return "未知";
        }
        switch (billStatus) {
            case 1:
                return "未完成";
            case 2:
                return "执行中";
            case 5:
                return "已作废";
            default:
                return "状态" + billStatus;
        }
    }

    /**
     * 分批落库（每批独立事务，配合幂等跳过支持中断后重跑续传）；
     * 记录落库进度日志，失败时可从最后一条进度日志定位出错的表和批次
     */
    private <T> void saveInBatches(String tableLabel, List<T> dataList, Function<List<T>, Boolean> batchSaver) {
        if (CollUtil.isEmpty(dataList)) {
            return;
        }
        List<List<T>> batches = CollUtil.split(dataList, BATCH_SIZE);
        log.info("开始落库{}：共{}行，分{}批", tableLabel, dataList.size(), batches.size());
        int batchIndex = 0;
        for (List<T> batch : batches) {
            batchSaver.apply(batch);
            batchIndex++;
            log.info("{}落库进度：第{}/{}批完成，本批{}行", tableLabel, batchIndex, batches.size(), batch.size());
        }
    }

    /**
     * 提取指定类型的源单id集合（去重）
     */
    private List<Long> getSourceOrderIds(Map<Integer, List<FmsInputInvoiceRelationOrder>> relationOrdersByType,
                                         BizSourceBillTypeEnum sourceOrderType) {
        List<FmsInputInvoiceRelationOrder> relationOrders = relationOrdersByType.get(sourceOrderType.getValue());
        if (CollUtil.isEmpty(relationOrders)) {
            return Collections.emptyList();
        }
        return relationOrders.stream().map(FmsInputInvoiceRelationOrder::getSourceOrderId).distinct().collect(Collectors.toList());
    }

    /**
     * 按源单id批量查询源单信息并聚合（key = 源单id）
     * <p>防护：key为null的脏数据行直接剔除，避免 groupingBy/toMap 空key抛NPE</p>
     */
    private <T> Map<Long, T> querySourceOrderMap(List<Long> sourceOrderIds, Function<List<Long>, List<T>> loader, Function<T, Long> keyGetter) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return Collections.emptyMap();
        }
        return loader.apply(sourceOrderIds).stream()
                .filter(item -> keyGetter.apply(item) != null)
                .collect(Collectors.toMap(keyGetter, Function.identity(), (a, b) -> a));
    }

    /**
     * 按源单id批量查询明细并按源单id分组
     * <p>防护：key为null的脏数据行直接剔除，避免 groupingBy 空key抛NPE</p>
     */
    private <T> Map<Long, List<T>> querySourceOrderDetailMap(List<Long> sourceOrderIds, Function<List<Long>, List<T>> loader, Function<T, Long> keyGetter) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return Collections.emptyMap();
        }
        return loader.apply(sourceOrderIds).stream()
                .filter(item -> keyGetter.apply(item) != null)
                .collect(Collectors.groupingBy(keyGetter));
    }

    /**
     * 新主表：一张源单对应一张新进项发票
     * <p>旧关联表的"源单"即新模型的关联单据（rel_order_*）；新模型的源单（source_order_*）
     * 仅采购订单有，取采购订单自身的上游销售订单。
     * 已开票金额由调用方按核销明细行价税合计汇总后回填；未开票金额 = 本位币金额 - 已开票金额</p>
     */
    private FmsInputInvoice buildInputInvoice(FmsInputInvoiceRelationOrder relationOrder, Long sourceOrderId,
                                              FmsInputInvoiceMigrationBakVo firstInvoice, BizPurchaseOrderBase purchaseOrder,
                                              MigrationContext context, Long inputInvoiceId) {
        FmsInputInvoice inputInvoice = new FmsInputInvoice();
        // 使用调用方预生成的id：卡片/产品/费用/核销明细均以该id作为 input_invoice_id 关联
        inputInvoice.setInvoiceId(inputInvoiceId);
        // 历史旧单号：暂时取源单下第一张历史发票的单号
        inputInvoice.setInvoiceCode(firstInvoice.getBillCode());
        // 关联单据快照（旧关联表的源单）
        inputInvoice.setRelOrderId(sourceOrderId);
        inputInvoice.setRelOrderCode(relationOrder.getSourceOrderCode());
        inputInvoice.setRelOrderType(relationOrder.getSourceOrderType());
        inputInvoice.setSource(MIGRATION_SOURCE);
        inputInvoice.setRelOrderAmount(relationOrder.getTotalOrderAmount());
        inputInvoice.setRelOrderCurrency(relationOrder.getCurrencyType());
        inputInvoice.setRelBaseCurrencyAmount(relationOrder.getTotalOrderBaseCurrencyAmount());
        // 业务伙伴快照：采购订单-供货商（旧关联表）、物流结算单-承运商、付款申请单-收款账户名、报销单-创建人，其余置空
        inputInvoice.setBusinessPartnerType(resolvePartnerType(relationOrder.getSourceOrderType()));
        fillBusinessPartner(inputInvoice, relationOrder, sourceOrderId, context);
        // 关联订单补充快照（版本/汇率/制单人仅采购订单源单有）
        inputInvoice.setRelOrderCreateBy(relationOrder.getSourceCreateBy());
        inputInvoice.setRelOrderCreateName(relationOrder.getSourceCreateName());
        if (purchaseOrder != null) {
            inputInvoice.setRelOrderVersion(purchaseOrder.getVersion());
            inputInvoice.setRelSubmitDateRate(purchaseOrder.getSubmitDateRate());
            // 采购订单源单：订单金额/币别/本位币金额/制单人取采购订单当前值，与采购订单详情保持一致
            inputInvoice.setRelOrderAmount(purchaseOrder.getTotalOrderAmount());
            inputInvoice.setRelOrderCurrency(purchaseOrder.getCurrencyName());
            inputInvoice.setRelBaseCurrencyAmount(purchaseOrder.getBaseCurrencyAmount());
            inputInvoice.setRelOrderCreateBy(purchaseOrder.getPreparedBy());
            inputInvoice.setRelOrderCreateName(purchaseOrder.getPreparedName());
            // 生成来源单据信息（source_order_*）不填充，历史迁移数据置空
        } else if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(relationOrder.getSourceOrderType())) {
            context.warnings.add(String.format("采购订单[%s]%s在biz_purchase_order_base中不存在，版本/汇率/源单快照缺失",
                    relationOrder.getSourceOrderCode(), sourceOrderId));
        } else if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(relationOrder.getSourceOrderType())) {
            WmsSettlementBase settlement = context.settlementMap.get(sourceOrderId);
            if (settlement != null) {
                inputInvoice.setRelOrderAmount(settlement.getTotalSettlementAmount());
                inputInvoice.setRelOrderCurrency(settlement.getCurrencyName());
                inputInvoice.setRelOrderCreateBy(settlement.getCreateBy());
                inputInvoice.setRelOrderCreateName(settlement.getCreateName());
            }
        } else if (BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue().equals(relationOrder.getSourceOrderType())) {
            FmsPaymentApplyBillBase paymentApplyBill = context.paymentApplyBillMap.get(sourceOrderId);
            if (paymentApplyBill != null) {
                inputInvoice.setRelOrderAmount(paymentApplyBill.getTotalAmount());
                inputInvoice.setRelOrderCurrency(paymentApplyBill.getCurrencyName());
                inputInvoice.setRelBaseCurrencyAmount(paymentApplyBill.getBaseCurrencyAmount());
                inputInvoice.setRelOrderCreateBy(paymentApplyBill.getCreateBy());
                inputInvoice.setRelOrderCreateName(paymentApplyBill.getCreateName());
            }
        } else if (BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(relationOrder.getSourceOrderType())
                || BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue().equals(relationOrder.getSourceOrderType())) {
            FmsExpenseApply expenseApply = BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(relationOrder.getSourceOrderType())
                    ? context.expenseApplyMap.get(sourceOrderId) : context.travelExpenseApplyMap.get(sourceOrderId);
            if (expenseApply != null) {
                inputInvoice.setRelOrderAmount(expenseApply.getApplyAmount());
                inputInvoice.setRelOrderCurrency(expenseApply.getCurrencyName());
                inputInvoice.setRelBaseCurrencyAmount(expenseApply.getBaseCurrencyAmount());
                inputInvoice.setRelOrderCreateBy(expenseApply.getCreateBy());
                inputInvoice.setRelOrderCreateName(expenseApply.getCreateName());
            }
        } else if (BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(relationOrder.getSourceOrderType())
                || BizSourceBillTypeEnum.SALES_RETURN_ORDER.getValue().equals(relationOrder.getSourceOrderType())
                || BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue().equals(relationOrder.getSourceOrderType())
                || BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue().equals(relationOrder.getSourceOrderType())) {
            // 售后/销退/采退/产退四种历史单据类型：仅保留制单人，订单金额/币别/本位币金额不填充
            inputInvoice.setRelOrderAmount(null);
            inputInvoice.setRelOrderCurrency(null);
            inputInvoice.setRelBaseCurrencyAmount(null);
            if (BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(relationOrder.getSourceOrderType())) {
                BizAfterSalesOrder afterSalesOrder = context.afterSalesOrderMap.get(sourceOrderId);
                if (afterSalesOrder != null) {
                    inputInvoice.setRelOrderCreateBy(afterSalesOrder.getCreateBy());
                    inputInvoice.setRelOrderCreateName(afterSalesOrder.getCreateName());
                }
            } else if (BizSourceBillTypeEnum.SALES_RETURN_ORDER.getValue().equals(relationOrder.getSourceOrderType())) {
                BizSaleReturnOrder saleReturnOrder = context.saleReturnOrderMap.get(sourceOrderId);
                if (saleReturnOrder != null) {
                    inputInvoice.setRelOrderCreateBy(saleReturnOrder.getCreateBy());
                    inputInvoice.setRelOrderCreateName(saleReturnOrder.getCreateName());
                }
            } else {
                BizSupplyReturn returnOrder = context.returnOrderMap.get(sourceOrderId);
                if (returnOrder != null) {
                    inputInvoice.setRelOrderCreateBy(returnOrder.getCreateBy());
                    inputInvoice.setRelOrderCreateName(returnOrder.getCreateName());
                }
            }
        }
        // 单据日期/单据状态：取对应源单自身的单据日期与状态（报销单无对应字段，置空）
        fillBillDateAndStatus(inputInvoice, relationOrder.getSourceOrderType(), sourceOrderId, purchaseOrder, context);
        // 单据基础信息快照（保留原制单人，自动填充仅在为空时覆盖）
        // 发票类型映射：历史 0-增值税普通发票→6、1-增值税专用发票→5（FmsInvoiceTypeEnum 新口径）
        inputInvoice.setBillType(mapBillType(firstInvoice.getBillType()));
        inputInvoice.setRemark(firstInvoice.getRemark());
        inputInvoice.setCreateBy(firstInvoice.getCreateBy());
        inputInvoice.setCreateName(firstInvoice.getCreateName());
        inputInvoice.setIsAbnormal(Boolean.TRUE.equals(firstInvoice.getIsAbnormal()) ? 1 : 0);
        // 冻结状态/逆向标记：按源单当前状态映射——采购订单（变更中/作废中/关闭中→冻结；已作废→1 已关闭→2）；
        // 报销单（状态4已作废→1）；其余源单类型状态仅为 1/2/3，不冻结、正常
        Integer sourceStatus = resolveSourceOrderStatus(relationOrder.getSourceOrderType(), sourceOrderId, purchaseOrder, context);
        boolean orderFrozen = BizOrderStatusEnum.CHANGE_ING.getValue().equals(sourceStatus)
                || BizOrderStatusEnum.TO_CANCEL.getValue().equals(sourceStatus)
                || BizOrderStatusEnum.TO_CLOSE.getValue().equals(sourceStatus);
        inputInvoice.setOrderFreezeStatus(orderFrozen);
        inputInvoice.setFreezeFrequency(orderFrozen ? 1 : 0);
        int isCancelValue = BizOrderIsCancelEnum.NORMAL.getValue();
        if (purchaseOrder != null && BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(relationOrder.getSourceOrderType())) {
            if (BizOrderStatusEnum.CANCELLED.getValue().equals(sourceStatus)) {
                isCancelValue = 1;
            } else if (BizOrderStatusEnum.CLOSED.getValue().equals(sourceStatus)) {
                isCancelValue = 2;
            }
        } else if ((BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(relationOrder.getSourceOrderType())
                || BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue().equals(relationOrder.getSourceOrderType()))
                && Integer.valueOf(4).equals(sourceStatus)) {
            // 报销单状态枚举复用 BizOrderStatusEnum，4 为已作废
            isCancelValue = 1;
        }
        inputInvoice.setIsCancel(isCancelValue);
        inputInvoice.setIsSourceChanged(0);
        inputInvoice.setIsSourceRevoke(0);
        inputInvoice.setVersion(0);
        inputInvoice.setOrgId(firstInvoice.getOrgId());
        inputInvoice.setTenantId(firstInvoice.getTenantId());
        return inputInvoice;
    }

    /**
     * 按关联单据类型填充业务伙伴id/编码/名称：
     * 采购订单-供货商（旧关联表）、物流结算单-承运商、付款申请单-仅收款账户名、报销单-创建人，其余置空
     */
    private void fillBusinessPartner(FmsInputInvoice inputInvoice, FmsInputInvoiceRelationOrder relationOrder,
                                     Long sourceOrderId, MigrationContext context) {
        Integer relOrderType = relationOrder.getSourceOrderType();
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(relOrderType)) {
            inputInvoice.setBusinessPartnerId(relationOrder.getSupplierId());
            inputInvoice.setBusinessPartnerCode(relationOrder.getSupplierCode());
            inputInvoice.setBusinessPartnerName(relationOrder.getSupplierName());
            return;
        }
        if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(relOrderType)) {
            WmsSettlementBase settlement = context.settlementMap.get(sourceOrderId);
            if (settlement != null) {
                inputInvoice.setBusinessPartnerId(settlement.getCarrierId());
                inputInvoice.setBusinessPartnerName(settlement.getCarrierName());
            }
            return;
        }
        if (BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue().equals(relOrderType)) {
            // 仅取收款账户名作为业务伙伴名称
            FmsPaymentApplyBillBase paymentApplyBill = context.paymentApplyBillMap.get(sourceOrderId);
            if (paymentApplyBill != null) {
                inputInvoice.setBusinessPartnerName(paymentApplyBill.getAccountName());
            }
            return;
        }
        if (BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(relOrderType)) {
            FmsExpenseApply expenseApply = context.expenseApplyMap.get(sourceOrderId);
            if (expenseApply != null) {
                inputInvoice.setBusinessPartnerId(expenseApply.getCreateBy());
                inputInvoice.setBusinessPartnerName(expenseApply.getCreateName());
            }
            return;
        }
        if (BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue().equals(relOrderType)) {
            FmsExpenseApply travelExpenseApply = context.travelExpenseApplyMap.get(sourceOrderId);
            if (travelExpenseApply != null) {
                inputInvoice.setBusinessPartnerId(travelExpenseApply.getCreateBy());
                inputInvoice.setBusinessPartnerName(travelExpenseApply.getCreateName());
            }
        }
    }

    /**
     * 未开票金额基数：采购订单/付款申请单/报销单取单据当前本位币金额，其余源单取关联表快照
     */
    private BigDecimal resolveOrderBaseAmount(FmsInputInvoiceRelationOrder relationOrder, Long sourceOrderId,
                                              BizPurchaseOrderBase purchaseOrder, MigrationContext context) {
        if (purchaseOrder != null) {
            return purchaseOrder.getBaseCurrencyAmount();
        }
        Integer sourceOrderType = relationOrder.getSourceOrderType();
        if (BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue().equals(sourceOrderType)) {
            FmsPaymentApplyBillBase paymentApplyBill = context.paymentApplyBillMap.get(sourceOrderId);
            if (paymentApplyBill != null && paymentApplyBill.getBaseCurrencyAmount() != null) {
                return paymentApplyBill.getBaseCurrencyAmount();
            }
        }
        if (BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(sourceOrderType)) {
            FmsExpenseApply expenseApply = context.expenseApplyMap.get(sourceOrderId);
            if (expenseApply != null && expenseApply.getBaseCurrencyAmount() != null) {
                return expenseApply.getBaseCurrencyAmount();
            }
        }
        if (BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue().equals(sourceOrderType)) {
            FmsExpenseApply travelExpenseApply = context.travelExpenseApplyMap.get(sourceOrderId);
            if (travelExpenseApply != null && travelExpenseApply.getBaseCurrencyAmount() != null) {
                return travelExpenseApply.getBaseCurrencyAmount();
            }
        }
        return relationOrder.getTotalOrderBaseCurrencyAmount() != null
                ? relationOrder.getTotalOrderBaseCurrencyAmount() : relationOrder.getTotalOrderAmount();
    }

    /**
     * 源单当前状态（用于冻结/逆向标记映射）：采购订单、报销单取各自单据状态，其余类型返回 null（不参与映射）
     */
    private Integer resolveSourceOrderStatus(Integer sourceOrderType, Long sourceOrderId,
                                             BizPurchaseOrderBase purchaseOrder, MigrationContext context) {
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(sourceOrderType)) {
            return purchaseOrder != null ? purchaseOrder.getOrderStatus() : null;
        }
        if (BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(sourceOrderType)) {
            FmsExpenseApply expenseApply = context.expenseApplyMap.get(sourceOrderId);
            return expenseApply != null ? expenseApply.getApplyStatus() : null;
        }
        if (BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue().equals(sourceOrderType)) {
            FmsExpenseApply travelExpenseApply = context.travelExpenseApplyMap.get(sourceOrderId);
            return travelExpenseApply != null ? travelExpenseApply.getApplyStatus() : null;
        }
        return null;
    }

    /**
     * 填充单据日期/单据状态：按源单类型取源单自身的单据日期与状态（费用/差旅报销单无对应字段，置空）
     */
    private void fillBillDateAndStatus(FmsInputInvoice inputInvoice, Integer sourceOrderType, Long sourceOrderId,
                                       BizPurchaseOrderBase purchaseOrder, MigrationContext context) {
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(sourceOrderType)) {
            if (purchaseOrder != null) {
                inputInvoice.setBillDate(purchaseOrder.getOrderDate());
                inputInvoice.setBillStatus(purchaseOrder.getOrderStatus());
            }
            return;
        }
        if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(sourceOrderType)) {
            WmsSettlementBase settlement = context.settlementMap.get(sourceOrderId);
            if (settlement != null) {
                inputInvoice.setBillDate(settlement.getBillDate());
                inputInvoice.setBillStatus(settlement.getBillStatus());
            }
            return;
        }
        if (BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue().equals(sourceOrderType)) {
            FmsPaymentApplyBillBase paymentApplyBill = context.paymentApplyBillMap.get(sourceOrderId);
            if (paymentApplyBill != null) {
                inputInvoice.setBillDate(paymentApplyBill.getBillDate());
                inputInvoice.setBillStatus(paymentApplyBill.getBillStatus());
            }
            return;
        }
        if (BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(sourceOrderType)) {
            BizAfterSalesOrder afterSalesOrder = context.afterSalesOrderMap.get(sourceOrderId);
            if (afterSalesOrder != null) {
                inputInvoice.setBillDate(afterSalesOrder.getBillDate());
                inputInvoice.setBillStatus(afterSalesOrder.getBillStatus());
            }
            return;
        }
        if (BizSourceBillTypeEnum.SALES_RETURN_ORDER.getValue().equals(sourceOrderType)) {
            BizSaleReturnOrder saleReturnOrder = context.saleReturnOrderMap.get(sourceOrderId);
            if (saleReturnOrder != null) {
                inputInvoice.setBillDate(saleReturnOrder.getBillDate());
                inputInvoice.setBillStatus(saleReturnOrder.getBillStatus());
            }
            return;
        }
        if (BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue().equals(sourceOrderType)
                || BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue().equals(sourceOrderType)) {
            BizSupplyReturn returnOrder = context.returnOrderMap.get(sourceOrderId);
            if (returnOrder != null) {
                inputInvoice.setBillDate(returnOrder.getBillDate());
                inputInvoice.setBillStatus(returnOrder.getBillStatus());
            }
            return;
        }
        if (BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(sourceOrderType)) {
            FmsExpenseApply expenseApply = context.expenseApplyMap.get(sourceOrderId);
            if (expenseApply != null) {
                // 报销单无单据日期字段，取提交日期；状态枚举复用 BizOrderStatusEnum（4=已作废）
                inputInvoice.setBillStatus(expenseApply.getApplyStatus());
                inputInvoice.setBillDate(expenseApply.getSubmitDate());
            }
            return;
        }
        if (BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue().equals(sourceOrderType)) {
            FmsExpenseApply travelExpenseApply = context.travelExpenseApplyMap.get(sourceOrderId);
            if (travelExpenseApply != null) {
                inputInvoice.setBillStatus(travelExpenseApply.getApplyStatus());
                inputInvoice.setBillDate(travelExpenseApply.getSubmitDate());
            }
        }
    }

    /**
     * 业务伙伴类型按关联单据类型区分：采购订单-供货商、物流结算单-承运商、付款申请单-收款账户名、报销单-制单人、其余-无
     * （与进项发票正常生成链路 FmsInputInvoiceService 的类型口径一致）
     */
    private Integer resolvePartnerType(Integer relOrderType) {
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(relOrderType)) {
            return FmsInvoiceBusinessPartnerEnum.SUPPLIER.getValue();
        }
        if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(relOrderType)) {
            return FmsInvoiceBusinessPartnerEnum.CARRIER.getValue();
        }
        if (BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue().equals(relOrderType)) {
            return FmsInvoiceBusinessPartnerEnum.PAYEE_ACCOUNT.getValue();
        }
        if (BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue().equals(relOrderType)
                || BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue().equals(relOrderType)) {
            return FmsInvoiceBusinessPartnerEnum.CREATE_USER.getValue();
        }
        return FmsInvoiceBusinessPartnerEnum.NONE.getValue();
    }

    /**
     * 开票内容块
     * <p>采购订单源单：历史进项发票的费用并入产品，费用并入产品=1、分摊规则=按数量比例(1)；其余为 0/1（按数量比例）</p>
     */
    private FmsInputRelCard buildRelCard(Long inputInvoiceId, FmsInputInvoiceMigrationBakVo invoice, boolean purchaseOrderSource) {
        FmsInputRelCard relCard = new FmsInputRelCard();
        relCard.setId(IdWorker.getId());
        relCard.setInputInvoiceId(inputInvoiceId);
        relCard.setFeeMergeProduct(purchaseOrderSource ? 1 : 0);
        relCard.setAllocationRule(1);
        relCard.setOrgId(invoice.getOrgId());
        relCard.setTenantId(invoice.getTenantId());
        return relCard;
    }

    /**
     * 卡片产品快照（来源：采购订单产品行）
     */
    private FmsInputRelCardProduct buildCardProduct(BizPurchaseOrderProduct sourceProduct, Long relCardId,
                                                    Long sourceOrderId, Long inputInvoiceId,
                                                    FmsInputInvoiceMigrationBakVo invoice, int sort) {
        FmsInputRelCardProduct cardProduct = new FmsInputRelCardProduct();
        cardProduct.setId(IdWorker.getId());
        cardProduct.setInputInvoiceId(inputInvoiceId);
        cardProduct.setOrderCardId(relCardId);
        cardProduct.setSourceOrderId(sourceOrderId);
        cardProduct.setProductId(sourceProduct.getPdId());
        cardProduct.setPdCode(sourceProduct.getPdCode());
        cardProduct.setPdCnName(sourceProduct.getPdCnName());
        cardProduct.setPdEnName(sourceProduct.getPdEnName());
        cardProduct.setSpecsCnName(sourceProduct.getSpecsCnName());
        cardProduct.setSpecsEnName(sourceProduct.getSpecsEnName());
        cardProduct.setPdCnModel(sourceProduct.getPdCnModel());
        cardProduct.setPdEnModel(sourceProduct.getPdEnModel());
        cardProduct.setMeterUnitName(sourceProduct.getMeterUnitName());
        cardProduct.setMeterUnitSymbol(sourceProduct.getMeterUnitSymbol());
        cardProduct.setStandardCount(sourceProduct.getPurchaseNum());
        cardProduct.setGiveawayCount(sourceProduct.getGiveawayNum());
        cardProduct.setPdUnitPrice(sourceProduct.getUnitPrice());
        cardProduct.setPdBaseCurrencyUnitAmount(sourceProduct.getBaseCurrencyUnitPrice());
        cardProduct.setPdAmount(sourceProduct.getOrderPrice());
        cardProduct.setPdBaseCurrencyAmount(sourceProduct.getBaseCurrencyProductAmount());
        cardProduct.setSort(sort);
        cardProduct.setOrgId(invoice.getOrgId());
        cardProduct.setTenantId(invoice.getTenantId());
        return cardProduct;
    }

    /**
     * 卡片费用快照（来源：采购订单费用）
     */
    private FmsInputRelCardCost buildCardCost(BizCost sourceCost, Long relCardId,
                                              Long sourceOrderId, Long inputInvoiceId,
                                              FmsInputInvoiceMigrationBakVo invoice, int sort) {
        FmsInputRelCardCost cardCost = new FmsInputRelCardCost();
        cardCost.setId(IdWorker.getId());
        cardCost.setInputInvoiceId(inputInvoiceId);
        cardCost.setOrderCardId(relCardId);
        cardCost.setSourceOrderId(sourceOrderId);
        cardCost.setCostId(sourceCost.getCostId());
        cardCost.setCostName(sourceCost.getCostName());
        cardCost.setCostEnName(sourceCost.getCostEnName());
        cardCost.setCostAmount(sourceCost.getCostAmount());
        cardCost.setCurrencyId(sourceCost.getCurrencyId());
        cardCost.setCurrencyName(sourceCost.getCurrencyName());
        cardCost.setCostBaseCurrencyAmount(sourceCost.getBaseCurrencyCostAmount());
        cardCost.setSort(sort);
        cardCost.setOrgId(invoice.getOrgId());
        cardCost.setTenantId(invoice.getTenantId());
        return cardCost;
    }

    /**
     * 卡片费用快照（来源：付款申请单关联订单费用明细，参考 getRelateSourceProductAndCostInfo 付款申请单分支）
     * <p>本位币口径：费用行金额即本位币金额（同新流程）；币种取付款申请单头</p>
     */
    private FmsInputRelCardCost buildApplyBillCardCost(MigrationContext context, FmsApplyBillRelationExpense expense, Long relCardId,
                                                       Long sourceOrderId, Long inputInvoiceId,
                                                       FmsInputInvoiceMigrationBakVo invoice, int sort) {
        FmsInputRelCardCost cardCost = new FmsInputRelCardCost();
        cardCost.setId(IdWorker.getId());
        cardCost.setInputInvoiceId(inputInvoiceId);
        cardCost.setOrderCardId(relCardId);
        cardCost.setSourceOrderId(sourceOrderId);
        cardCost.setCostId(expense.getExpenseTypeId());
        cardCost.setCostName(expense.getExpenseTypeName());
        cardCost.setCostAmount(expense.getAmount());
        cardCost.setCostBaseCurrencyAmount(expense.getAmount());
        FmsPaymentApplyBillBase paymentApplyBill = context.paymentApplyBillMap.get(sourceOrderId);
        if (paymentApplyBill != null) {
            cardCost.setCurrencyId(paymentApplyBill.getCurrencyId());
            cardCost.setCurrencyName(paymentApplyBill.getCurrencyName());
        }
        cardCost.setSort(sort);
        cardCost.setOrgId(invoice.getOrgId());
        cardCost.setTenantId(invoice.getTenantId());
        return cardCost;
    }

    /**
     * 卡片费用快照（来源：费用报销单报销费用明细，参考 getRelateSourceProductAndCostInfo 费用报销单分支）
     * <p>本位币口径：费用行金额即本位币金额（不做换算）；币种取报销单头</p>
     */
    private FmsInputRelCardCost buildExpenseItemCardCost(MigrationContext context, FmsExpenseApplyItem item, Long relCardId,
                                                         Long sourceOrderId, Long inputInvoiceId,
                                                         FmsInputInvoiceMigrationBakVo invoice, int sort) {
        FmsInputRelCardCost cardCost = new FmsInputRelCardCost();
        cardCost.setId(IdWorker.getId());
        cardCost.setInputInvoiceId(inputInvoiceId);
        cardCost.setOrderCardId(relCardId);
        cardCost.setSourceOrderId(sourceOrderId);
        cardCost.setCostId(item.getCostId());
        cardCost.setCostName(item.getCostName());
        cardCost.setCostAmount(item.getCostAmount());
        cardCost.setCostBaseCurrencyAmount(item.getCostAmount());
        FmsExpenseApply expenseApply = context.expenseApplyMap.get(sourceOrderId);
        if (expenseApply != null) {
            cardCost.setCurrencyId(expenseApply.getCurrencyId());
            cardCost.setCurrencyName(expenseApply.getCurrencyName());
        }
        cardCost.setSort(sort);
        cardCost.setOrgId(invoice.getOrgId());
        cardCost.setTenantId(invoice.getTenantId());
        return cardCost;
    }

    /**
     * 卡片费用快照（来源：差旅报销单费用行，参考 getRelateSourceProductAndCostInfo 差旅报销单分支）
     * <p>本位币口径：费用行金额即本位币金额（不做换算）；币种取差旅报销单头</p>
     */
    private FmsInputRelCardCost buildTravelItemCardCost(MigrationContext context, FmsExpenseApplyTravelItem travelItem, Long relCardId,
                                                        Long sourceOrderId, Long inputInvoiceId,
                                                        FmsInputInvoiceMigrationBakVo invoice, int sort) {
        FmsInputRelCardCost cardCost = new FmsInputRelCardCost();
        cardCost.setId(IdWorker.getId());
        cardCost.setInputInvoiceId(inputInvoiceId);
        cardCost.setOrderCardId(relCardId);
        cardCost.setSourceOrderId(sourceOrderId);
        cardCost.setCostId(travelItem.getItemType());
        cardCost.setCostName(travelItem.getItemTypeName());
        cardCost.setCostAmount(travelItem.getItemAmount());
        cardCost.setCostBaseCurrencyAmount(travelItem.getItemAmount());
        FmsExpenseApply travelExpenseApply = context.travelExpenseApplyMap.get(sourceOrderId);
        if (travelExpenseApply != null) {
            cardCost.setCurrencyId(travelExpenseApply.getCurrencyId());
            cardCost.setCurrencyName(travelExpenseApply.getCurrencyName());
        }
        cardCost.setSort(sort);
        cardCost.setOrgId(invoice.getOrgId());
        cardCost.setTenantId(invoice.getTenantId());
        return cardCost;
    }

    /**
     * 卡片费用快照（来源：物流结算单关联订单费用行，参考 getRelateSourceProductAndCostInfo 结算单分支）
     * <p>币种取结算单头（关联行的 currency 字段历史数据基本为空，新流程同样取单据头）</p>
     */
    private FmsInputRelCardCost buildSettlementCardCost(MigrationContext context, WmsSettlementRelateOrders relateOrder, Long relCardId,
                                                        Long sourceOrderId, Long inputInvoiceId,
                                                        FmsInputInvoiceMigrationBakVo invoice, int sort) {
        FmsInputRelCardCost cardCost = new FmsInputRelCardCost();
        cardCost.setId(IdWorker.getId());
        cardCost.setInputInvoiceId(inputInvoiceId);
        cardCost.setOrderCardId(relCardId);
        cardCost.setSourceOrderId(sourceOrderId);
        cardCost.setCostId(relateOrder.getCostTypeId());
        cardCost.setCostName(relateOrder.getCostTypeName());
        cardCost.setCostAmount(relateOrder.getSettlementAmount());
        cardCost.setCostBaseCurrencyAmount(relateOrder.getBcSettlementAmount());
        WmsSettlementBase settlement = context.settlementMap.get(sourceOrderId);
        if (settlement != null) {
            cardCost.setCurrencyId(settlement.getCurrencyId());
            cardCost.setCurrencyName(settlement.getCurrencyName());
        }
        cardCost.setSort(sort);
        cardCost.setOrgId(invoice.getOrgId());
        cardCost.setTenantId(invoice.getTenantId());
        return cardCost;
    }

    /**
     * 核销明细卡片：源单下的历史发票各生成一张开票明细卡片（已作废已在加载阶段排除），
     * 仅作为历史收票内容快照，不参与已收票金额计算（已收票金额唯一口径为发票存根核销明细）
     * <p>混合组（含已完成）仅同步已完成发票的开票明细数据；
     * 纯未完成/执行中的组同样生成卡片与明细行；
     * 无产品明细行的不单独生成卡片，源单下最终不存在任何开票明细卡片时，
     * 兜底生成一张空核销卡片用于下次核销（只生成一张，不按发票重复生成）；
     * 历史逻辑费用按金额均摊到产品：采购订单源单费用行不生成开票明细行，仅产品行生成</p>
     */
    private void buildWriteOffCards(Long sourceOrderId, Long inputInvoiceId, Long relCardId,
                                    boolean purchaseOrderSource,
                                    MigrationContext context,
                                    List<FmsInputInvoiceCard> invoiceCards,
                                    List<FmsInputInvoiceCardDetail> invoiceCardDetails) {
        int cardSort = 0;
        Set<Integer> notCompletedStatuses = new HashSet<>();
        List<FmsInputInvoiceMigrationBakVo> sourceOrderInvoices = context.invoicesBySourceOrder
                .getOrDefault(sourceOrderId, Collections.emptyList());
        // 组内是否存在已完成发票：混合组（含已完成）仅同步已完成的数据，未完成/执行中的忽略
        boolean hasCompletedInvoice = sourceOrderInvoices.stream()
                .anyMatch(invoice -> BizOrderStatusEnum.COMPLETED.getValue().equals(invoice.getBillStatus()));
        // 脏关联行去重：同一历史发票对同一源单只生成一张核销明细卡片
        Set<String> processedBilledKeys = new HashSet<>();
        for (FmsInputInvoiceMigrationBakVo billedInvoice : sourceOrderInvoices) {
            boolean completed = BizOrderStatusEnum.COMPLETED.getValue().equals(billedInvoice.getBillStatus());
            if (!completed) {
                // 未完成/执行中(bill_status=1/2)：仅在纯未完成/执行中的组内生成核销明细卡片与明细行；
                // 混合组（含已完成）仅同步已完成的数据；已作废(bill_status=5)已在加载阶段排除，不会进入本方法
                notCompletedStatuses.add(billedInvoice.getBillStatus());
                if (hasCompletedInvoice) {
                    continue;
                }
            }
            String billedKey = billedKey(billedInvoice.getInvoiceId(), sourceOrderId);
            if (!processedBilledKeys.add(billedKey)) {
                continue;
            }
            List<FmsOutputInvoiceRelationOrderProduct> products = context.billedProducts.getOrDefault(billedKey, Collections.emptyList());
            List<FmsOutputInvoiceRelationOrderCost> costs = context.billedCosts.getOrDefault(billedKey, Collections.emptyList());
            if (products.isEmpty() && (costs.isEmpty() || purchaseOrderSource)) {
                // 无开票明细行：不单独生成卡片，由源单维度的空核销卡片兜底
                // （采购订单费用已并入产品，仅有费用行的历史发票同样不生成；
                //   同一历史发票可能覆盖多个源单，此处仅指该源单下无明细，并非发票整体无明细）
                if (completed) {
                    context.warnings.add(String.format("【已完成-无明细】历史发票[%s]在源单[%s]下无开票明细行，未同步该源单的开票明细",
                            billedInvoice.getBillCode(), sourceOrderId));
                }
                continue;
            }
            FmsInputInvoiceCard writeOffCard = buildWriteOffCard(context, inputInvoiceId, relCardId, sourceOrderId, billedInvoice,
                    cardSort, products, purchaseOrderSource ? Collections.emptyList() : costs, invoiceCardDetails);
            invoiceCards.add(writeOffCard);
            cardSort++;
        }
        if (cardSort == 0 && CollUtil.isNotEmpty(sourceOrderInvoices)) {
            // 源单下最终无任何开票明细卡片：只生成一张空核销卡片用于下次核销（不按发票重复生成）
            if (hasCompletedInvoice) {
                context.warnings.add(String.format("【已完成-无明细】源单[%s]的已完成发票均无开票明细行，已生成一张空核销卡片", sourceOrderId));
            } else {
                String statusLabel = notCompletedStatuses.stream().sorted().map(FmsInputInvoiceMigrationService::statusName)
                        .collect(Collectors.joining("/"));
                // 按状态聚合源单id，migrate 末尾汇总为单条警告
                context.emptyCardSourceOrders.computeIfAbsent(statusLabel, k -> new ArrayList<>()).add("源单[" + sourceOrderId + "]");
            }
            FmsInputInvoiceCard emptyCard = buildWriteOffCard(context, inputInvoiceId, relCardId, sourceOrderId,
                    sourceOrderInvoices.get(0), cardSort, Collections.emptyList(), Collections.emptyList(), invoiceCardDetails);
            // 空行数量 = 对应的产品数量（采购订单产品行数，非采购源单无产品则为0）
            emptyCard.setEmptySize(purchaseOrderSource
                    ? context.purchaseProductMap.getOrDefault(sourceOrderId, Collections.emptyList()).size() : 0);
            invoiceCards.add(emptyCard);
        }
    }

    /**
     * 核销明细卡片：每张已完成的历史进项发票对应一张开票明细卡片，
     * 发票下的产品行、费用行分别转换为卡片的开票明细行，卡片三个合计由行数据汇总
     * <p>金额口径：源行的 total_price_tax 为价税合计，不含税金额 = 价税合计 - 税额；
     * 明细行落库为 totalAmount（不含税金额）+ totalPriceTax（价税合计，直接取源行值）；
     * 采购订单源单费用已并入产品，调用方传入的费用列表为空，仅产品行生成明细行</p>
     */
    private FmsInputInvoiceCard buildWriteOffCard(MigrationContext context, Long inputInvoiceId, Long relCardId, Long sourceOrderId,
                                                  FmsInputInvoiceMigrationBakVo billedInvoice, int cardSort,
                                                  List<FmsOutputInvoiceRelationOrderProduct> billedProducts,
                                                  List<FmsOutputInvoiceRelationOrderCost> billedCosts,
                                                  List<FmsInputInvoiceCardDetail> invoiceCardDetails) {
        FmsInputInvoiceCard invoiceCard = new FmsInputInvoiceCard();
        invoiceCard.setId(IdWorker.getId());
        invoiceCard.setInputInvoiceId(inputInvoiceId);
        invoiceCard.setOrderCardId(relCardId);
        invoiceCard.setSourceOrderId(sourceOrderId);
        invoiceCard.setSort(cardSort);
        invoiceCard.setOrgId(billedInvoice.getOrgId());
        invoiceCard.setTenantId(billedInvoice.getTenantId());

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalTaxAmount = BigDecimal.ZERO;
        BigDecimal totalPriceTaxAmount = BigDecimal.ZERO;
        int rowSort = 0;
        // 产品行 → 开票明细行
        for (FmsOutputInvoiceRelationOrderProduct billedProduct : billedProducts) {
            FmsInputInvoiceCardDetail detail = new FmsInputInvoiceCardDetail();
            detail.setId(IdWorker.getId());
            detail.setInputInvoiceId(inputInvoiceId);
            detail.setOrderCardId(relCardId);
            detail.setSourceOrderId(sourceOrderId);
            detail.setInvoiceCardId(invoiceCard.getId());
            detail.setInvoiceItemName(billedProduct.getPdCnName());
            detail.setInvoiceUnit(billedProduct.getMeterUnitName());
            detail.setInvoiceCount(billedProduct.getInvoicingNum());
            detail.setInvoiceUnitPrice(billedProduct.getBillingAmount());
            detail.setInvoiceUnitPricePointTwo(billedProduct.getBillingAmount());
            detail.setTaxRate(billedProduct.getTaxRate());
            detail.setTaxRateCnName(billedProduct.getTaxRateCnName());
            detail.setBaseDataId(resolveTaxRateBaseDataId(context, billedProduct.getTaxRate(), billedProduct.getTaxRateCnName()));
            detail.setTaxAmount(billedProduct.getTaxAmount());
            // 源行 total_price_tax 为价税合计，不含税金额 = 价税合计 - 税额
            BigDecimal excludingTax = zeroIfNull(billedProduct.getTotalPriceTax()).subtract(zeroIfNull(billedProduct.getTaxAmount()));
            detail.setTotalAmount(excludingTax);
            detail.setTotalPriceTax(billedProduct.getTotalPriceTax());
            detail.setSort(rowSort++);
            detail.setOrgId(billedInvoice.getOrgId());
            detail.setTenantId(billedInvoice.getTenantId());
            invoiceCardDetails.add(detail);

            totalAmount = totalAmount.add(excludingTax);
            totalTaxAmount = totalTaxAmount.add(zeroIfNull(billedProduct.getTaxAmount()));
            totalPriceTaxAmount = totalPriceTaxAmount.add(zeroIfNull(billedProduct.getTotalPriceTax()));
        }
        // 费用行 → 开票明细行
        for (FmsOutputInvoiceRelationOrderCost billedCost : billedCosts) {
            FmsInputInvoiceCardDetail detail = new FmsInputInvoiceCardDetail();
            detail.setId(IdWorker.getId());
            detail.setInputInvoiceId(inputInvoiceId);
            detail.setOrderCardId(relCardId);
            detail.setSourceOrderId(sourceOrderId);
            detail.setInvoiceCardId(invoiceCard.getId());
            detail.setInvoiceItemName(billedCost.getCostName());
            detail.setInvoiceUnit(billedCost.getMeterUnitName());
            detail.setInvoiceCount(billedCost.getCount() == null ? null : BigDecimal.valueOf(billedCost.getCount()));
            detail.setInvoiceUnitPrice(billedCost.getUnitPrice());
            detail.setInvoiceUnitPricePointTwo(billedCost.getUnitPrice());
            detail.setTaxRate(billedCost.getTaxRate());
            detail.setTaxRateCnName(billedCost.getTaxRateCnName());
            detail.setBaseDataId(resolveTaxRateBaseDataId(context, billedCost.getTaxRate(), billedCost.getTaxRateCnName()));
            detail.setTaxAmount(billedCost.getTaxAmount());
            // 费用行的 cost_amount 即不含税金额，缺失时按 价税合计 - 税额 兜底
            BigDecimal excludingTax = billedCost.getCostAmount() != null ? billedCost.getCostAmount()
                    : zeroIfNull(billedCost.getTotalPriceTax()).subtract(zeroIfNull(billedCost.getTaxAmount()));
            detail.setTotalAmount(excludingTax);
            detail.setTotalPriceTax(billedCost.getTotalPriceTax());
            detail.setSort(rowSort++);
            detail.setOrgId(billedInvoice.getOrgId());
            detail.setTenantId(billedInvoice.getTenantId());
            invoiceCardDetails.add(detail);

            totalAmount = totalAmount.add(excludingTax);
            totalTaxAmount = totalTaxAmount.add(zeroIfNull(billedCost.getTaxAmount()));
            totalPriceTaxAmount = totalPriceTaxAmount.add(zeroIfNull(billedCost.getTotalPriceTax()));
        }
        invoiceCard.setTotalAmount(totalAmount);
        invoiceCard.setTotalTaxAmount(totalTaxAmount);
        invoiceCard.setTotalPriceTaxAmount(totalPriceTaxAmount);
        return invoiceCard;
    }

    /**
     * 迁移上下文：历史数据索引与按类型加载的源单档案/明细
     */
    private static class MigrationContext {
        private final List<String> warnings = new ArrayList<>();
        // 兜底空核销卡片源单聚合：状态标签 -> 源单描述列表（migrate 末尾汇总为单条警告）
        private final Map<String, List<String>> emptyCardSourceOrders = new HashMap<>();
        private Map<Long, List<FmsInputInvoiceMigrationBakVo>> invoicesBySourceOrder = Collections.emptyMap();
        private Map<String, List<FmsOutputInvoiceRelationOrderProduct>> billedProducts = Collections.emptyMap();
        private Map<String, List<FmsOutputInvoiceRelationOrderCost>> billedCosts = Collections.emptyMap();
        // 税率基础资料字典：key = 税率，同税率多条时按名称细分
        private Map<BigDecimal, List<SysBaseDataPageVo>> taxRateDictMap = Collections.emptyMap();
        // 发票存根核销明细按源单汇总的实际核销金额（真实生效的收票/核销台账，已收票金额唯一口径）
        private Map<Long, BigDecimal> orderWrittenOffMap = Collections.emptyMap();
        // 开票人名称字典：修改人id -> 姓名
        private Map<Long, String> userNameMap = Collections.emptyMap();
        private Map<Long, BizPurchaseOrderBase> purchaseOrderMap = Collections.emptyMap();
        private Map<Long, List<BizPurchaseOrderProduct>> purchaseProductMap = Collections.emptyMap();
        private Map<Long, List<BizCost>> purchaseCostMap = Collections.emptyMap();
        private Map<Long, WmsSettlementBase> settlementMap = Collections.emptyMap();
        private Map<Long, List<WmsSettlementRelateOrders>> settlementRelateOrderMap = Collections.emptyMap();
        private Map<Long, FmsExpenseApply> expenseApplyMap = Collections.emptyMap();
        private Map<Long, List<FmsExpenseApplyItem>> expenseItemMap = Collections.emptyMap();
        private Map<Long, FmsExpenseApply> travelExpenseApplyMap = Collections.emptyMap();
        private Map<Long, List<FmsExpenseApplyTravel>> travelMap = Collections.emptyMap();
        private Map<Long, List<FmsExpenseApplyTravelItem>> travelItemMap = Collections.emptyMap();
        private Map<Long, FmsPaymentApplyBillBase> paymentApplyBillMap = Collections.emptyMap();
        private Map<Long, List<FmsApplyBillRelationExpense>> applyBillExpenseMap = Collections.emptyMap();
        private Map<Long, BizAfterSalesOrder> afterSalesOrderMap = Collections.emptyMap();
        private Map<Long, List<BizAfterSalesOrderProduct>> afterSalesProductMap = Collections.emptyMap();
        private Map<Long, BizSaleReturnOrder> saleReturnOrderMap = Collections.emptyMap();
        private Map<Long, List<BizSaleReturnProductSku>> saleReturnSkuMap = Collections.emptyMap();
        private Map<Long, BizSupplyReturn> returnOrderMap = Collections.emptyMap();
    }

    /**
     * 迁移构建结果：6张新表待落库数据与跳过统计
     */
    private static class MigrationData {
        private final List<FmsInputInvoice> inputInvoices = new ArrayList<>();
        private final List<FmsInputRelCard> relCards = new ArrayList<>();
        private final List<FmsInputRelCardProduct> relCardProducts = new ArrayList<>();
        private final List<FmsInputRelCardCost> relCardCosts = new ArrayList<>();
        private final List<FmsInputInvoiceCard> invoiceCards = new ArrayList<>();
        private final List<FmsInputInvoiceCardDetail> invoiceCardDetails = new ArrayList<>();
        private int skippedCount;
    }

    /**
     * 发票类型映射：旧口径 0-增值税普通发票/1-增值税专用发票 → 新枚举 6-增值税普通发票/5-增值税专用发票
     */
    private static Integer mapBillType(Integer oldBillType) {
        if (Integer.valueOf(0).equals(oldBillType)) {
            return FmsInvoiceTypeEnum.VAT_NORMAL_INVOICE.getType();
        }
        if (Integer.valueOf(1).equals(oldBillType)) {
            return FmsInvoiceTypeEnum.VAT_SPECIAL_INVOICE.getType();
        }
        return oldBillType;
    }

    private static BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /**
     * 按税率映射基础资料id（m_base_data 中 base_data_type='TaxRate'）：
     * 同税率多条时按税率名称细分，仍无法唯一则取第一条
     */
    private Long resolveTaxRateBaseDataId(MigrationContext context, BigDecimal taxRate, String taxRateCnName) {
        if (taxRate == null) {
            return null;
        }
        List<SysBaseDataPageVo> candidates = context.taxRateDictMap.get(taxRate.stripTrailingZeros());
        if (CollUtil.isEmpty(candidates)) {
            return null;
        }
        if (candidates.size() == 1) {
            return candidates.get(0).getBaseDataId();
        }
        List<SysBaseDataPageVo> nameMatched = candidates.stream()
                .filter(item -> java.util.Objects.equals(item.getCnName(), taxRateCnName))
                .collect(Collectors.toList());
        return (nameMatched.size() == 1 ? nameMatched.get(0) : candidates.get(0)).getBaseDataId();
    }

    /**
     * 填充收票人：取对应历史单据的修改人（已完成发票优先，姓名经用户字典回填）
     */
    private void fillReceiver(FmsInputInvoice inputInvoice, List<FmsInputInvoiceMigrationBakVo> sourceOrderInvoices,
                              MigrationContext context) {
        FmsInputInvoiceMigrationBakVo invoicedInvoice = null;
        for (FmsInputInvoiceMigrationBakVo invoice : sourceOrderInvoices) {
            if (invoice.getUpdateBy() == null) {
                continue;
            }
            if (BizOrderStatusEnum.COMPLETED.getValue().equals(invoice.getBillStatus())) {
                invoicedInvoice = invoice;
                break;
            }
            if (invoicedInvoice == null) {
                invoicedInvoice = invoice;
            }
        }
        if (invoicedInvoice != null) {
            inputInvoice.setReceiverId(invoicedInvoice.getUpdateBy());
            inputInvoice.setReceiverName(context.userNameMap.get(invoicedInvoice.getUpdateBy()));
        }
    }

    private static String billedKey(Object invoiceId, Object sourceOrderId) {
        return invoiceId + "_" + sourceOrderId;
    }
}
