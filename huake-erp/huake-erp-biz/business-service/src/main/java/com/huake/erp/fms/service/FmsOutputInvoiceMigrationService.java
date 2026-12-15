package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.fms.dao.FmsOutputInvoiceMigrationMapper;
import com.huake.erp.fms.entity.FmsInvoicingOrder;
import com.huake.erp.fms.entity.FmsOutputInvoice;
import com.huake.erp.fms.entity.FmsOutputInvoiceCard;
import com.huake.erp.fms.entity.FmsOutputInvoiceCardDetail;
import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderCost;
import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderProduct;
import com.huake.erp.fms.entity.FmsOutputRelApply;
import com.huake.erp.fms.entity.FmsOutputRelCard;
import com.huake.erp.fms.entity.FmsOutputRelCardCost;
import com.huake.erp.fms.entity.FmsOutputRelCardProduct;
import com.huake.erp.fms.enums.FmsInvoiceTypeEnum;
import com.huake.erp.fms.vo.migration.FmsOutputInvoiceMigrationBakVo;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceMigrationRespVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.SysBaseDataPageVo;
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
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 销项发票历史数据迁移服务
 * <p>数据源：备份表 fms_output_invoice_bak_20260928（旧 fms_output_invoice 结构）+ 旧开票申请单关联订单表
 * fms_invoicing_order + 历史开票明细 fms_output_invoice_relation_order_product/_cost（invoice_source=49）。</p>
 * <p>迁移口径：历史销项发票的源单（source_order_id）即开票申请单，经 fms_invoicing_order 定位内销订单，
 * 按内销订单聚合，一张内销订单生成一张新销项发票 + 一个开票内容块；同一订单的多张历史发票
 * （可能来自不同开票申请单）合并到同一张新发票，并按申请单去重写入 fms_output_rel_apply；
 * 仅已完成（bill_status=3）与纯未完成/执行中的组生成开票明细卡片（已作废发票不迁移；
 * 订单下无任何开票明细行时只生成一张空卡片用于下次核销；混合组仅同步已完成发票的数据），
 * 历史发票的产品行转换为卡片的开票明细行（费用按金额均摊到产品，不生成费用明细行）。</p>
 * <p>字段口径：新主表 sale_order_* 为关联销售订单（内销订单）快照，source_order_* 为源单（开票申请单）快照；
 * 旧发票类型 0/1 映射新枚举 6/5；开票明细行 totalPriceTax 为价税合计、totalAmount 为不含税金额（价税合计 = 不含税金额 + 税额）。</p>
 * <p>幂等：新销项发票表无来源标记列，落库前查询新表中已有销项发票（delete_flag=0）的订单跳过，
 * 同一订单不重复生成发票，可重复执行断点续传；如新流程已为某订单生成发票，该订单的历史数据不迁移，
 * 需人工核对后处理。备份表与旧关联表只读不清理。</p>
 *
 * @author jiangzc
 * @since 2026-09-19
 */
@Slf4j
@Service
public class FmsOutputInvoiceMigrationService {

    /**
     * 批量落库大小
     */
    private static final int BATCH_SIZE = 500;

    @Resource
    private FmsOutputInvoiceMigrationMapper migrationMapper;

    @Resource
    private FmsOutputInvoiceService fmsOutputInvoiceService;

    @Resource
    private FmsOutputRelApplyService fmsOutputRelApplyService;

    @Resource
    private FmsOutputRelCardService fmsOutputRelCardService;

    @Resource
    private FmsOutputRelCardProductService fmsOutputRelCardProductService;

    @Resource
    private FmsOutputRelCardCostService fmsOutputRelCardCostService;

    @Resource
    private FmsOutputInvoiceCardService fmsOutputInvoiceCardService;

    @Resource
    private FmsOutputInvoiceCardDetailService fmsOutputInvoiceCardDetailService;

    public BaseResult<FmsOutputInvoiceMigrationRespVo> migrate() {
        long startMillis = System.currentTimeMillis();
        log.info("销项发票历史数据迁移开始");
        // ========== 1.加载历史数据 ==========
        // 查询所有历史的销项发票（备份表，SQL 已排除逻辑删除 delete_flag=1 的历史发票，已删除数据不迁移）
        List<FmsOutputInvoiceMigrationBakVo> allInvoices = migrationMapper.getAllInvoices();
        log.info("历史销项发票加载完成：备份表{}张", allInvoices.size());
        if (CollUtil.isEmpty(allInvoices)) {
            log.info("备份表无历史销项发票，迁移结束");
            return BaseResult.ofSuccess();
        }
        MigrationContext context = new MigrationContext();

        // 获取所有销项发票基础信息里面的源单id（开票申请单id），按开票申请单聚合历史发票
        Map<Long, List<FmsOutputInvoiceMigrationBakVo>> invoicesByApplication = new HashMap<>();
        int noRelCount = 0;
        for (FmsOutputInvoiceMigrationBakVo invoice : allInvoices) {
            if (invoice.getSourceOrderId() == null) {
                // 无源单id无法定位开票申请单，跳过
                context.warnings.add(String.format("历史发票[%s]无源单id（开票申请单id），未迁移", invoice.getBillCode()));
                noRelCount++;
                continue;
            }
            invoicesByApplication.computeIfAbsent(invoice.getSourceOrderId(), k -> new ArrayList<>()).add(invoice);
        }

        // 通过开票申请单id查询所有对应的开票申请单关联单据（旧表 fms_invoicing_order）
        Map<Long, List<FmsInvoicingOrder>> invoicingOrdersByApplication = migrationMapper.getAllInvoicingOrders().stream()
                .filter(order -> order.getApplicationId() != null && order.getOrderId() != null)
                .collect(Collectors.groupingBy(FmsInvoicingOrder::getApplicationId));

        // 按内销订单聚合历史发票：一张内销订单生成一张新销项发票
        Map<Long, List<FmsOutputInvoiceMigrationBakVo>> invoicesBySaleOrder = new HashMap<>();
        // (历史发票, 内销订单) 维度去重，避免重复关联行导致同一发票对同一订单重复计入
        Set<String> processedPairKeys = new HashSet<>();
        for (Map.Entry<Long, List<FmsOutputInvoiceMigrationBakVo>> applicationEntry : invoicesByApplication.entrySet()) {
            List<FmsInvoicingOrder> applicationOrders = invoicingOrdersByApplication.get(applicationEntry.getKey());
            if (CollUtil.isEmpty(applicationOrders)) {
                context.warnings.add(String.format("开票申请单[%s]在fms_invoicing_order中无关联订单，其下%d张历史发票未迁移",
                        applicationEntry.getKey(), applicationEntry.getValue().size()));
                noRelCount += applicationEntry.getValue().size();
                continue;
            }
            for (FmsOutputInvoiceMigrationBakVo invoice : applicationEntry.getValue()) {
                for (FmsInvoicingOrder applicationOrder : applicationOrders) {
                    Long saleOrderId = applicationOrder.getOrderId();
                    if (!processedPairKeys.add(billedKey(invoice.getInvoiceId(), saleOrderId))) {
                        continue;
                    }
                    invoicesBySaleOrder.computeIfAbsent(saleOrderId, k -> new ArrayList<>()).add(invoice);
                }
            }
        }

        log.info("按内销订单聚合完成：{}个内销订单组（涉及开票申请单{}个，无源单id/无关联订单未迁移{}张），历史数据加载耗时{}ms",
                invoicesBySaleOrder.size(), invoicesByApplication.size(), noRelCount, System.currentTimeMillis() - startMillis);

        // ========== 2.加载关联单据（内销订单）档案与产品/费用明细 ==========
        List<Long> saleOrderIds = new ArrayList<>(invoicesBySaleOrder.keySet());
        context.domesticOrderMap = querySourceOrderMap(saleOrderIds, migrationMapper::getDomesticOrdersByIds, BizDomesticOrderBase::getOrderId);
        context.domesticProductMap = querySourceOrderDetailMap(saleOrderIds, migrationMapper::getDomesticOrderProductsByIds, BizDomesticOrderProduct::getOrderId);
        context.domesticCostMap = querySourceOrderDetailMap(saleOrderIds, migrationMapper::getDomesticOrderCostsByIds, BizCost::getBillId);

        // 发票存根核销明细按订单汇总的实际核销金额（真实生效的开票/核销台账，已开票金额唯一口径）
        Map<Long, BigDecimal> writtenOffMap = new HashMap<>();
        for (Map<String, Object> row : migrationMapper.getStubWrittenOffByOrderIds(saleOrderIds)) {
            writtenOffMap.put(((Number) row.get("orderId")).longValue(),
                    row.get("writtenOff") == null ? BigDecimal.ZERO : new BigDecimal(row.get("writtenOff").toString()));
        }
        context.orderWrittenOffMap = writtenOffMap;

        // 开票人名称字典（历史单据修改人 -> 姓名）
        Map<Long, String> userNameMap = new HashMap<>();
        List<Long> updaterIds = allInvoices.stream().map(FmsOutputInvoiceMigrationBakVo::getUpdateBy)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        for (Map<String, Object> row : migrationMapper.getUserNamesByIds(updaterIds)) {
            userNameMap.put(((Number) row.get("userId")).longValue(), (String) row.get("userName"));
        }
        context.userNameMap = userNameMap;

        // 获取历史的销项发票所有对应的历史开票明细（invoice_source=49），(历史发票, 内销订单) 维度聚合
        context.billedProducts = migrationMapper.getAllRelationOrderProducts().stream()
                .collect(Collectors.groupingBy(product -> billedKey(product.getInvoiceId(), product.getOrderId())));
        context.billedCosts = migrationMapper.getAllRelationOrderCosts().stream()
                .collect(Collectors.groupingBy(cost -> billedKey(cost.getInvoiceId(), cost.getOrderId())));

        // 税率基础资料字典（按税率分组，用于回填开票明细行的 base_data_id）
        context.taxRateDictMap = migrationMapper.getTaxRateBaseDataList().stream()
                .filter(item -> item.getTaxRate() != null)
                .collect(Collectors.groupingBy(item -> item.getTaxRate().stripTrailingZeros()));
        log.info("内销订单档案与字典加载完成：订单{}个、订单核销汇总{}条、历史开票产品组{}、费用组{}，耗时{}ms",
                context.domesticOrderMap.size(), writtenOffMap.size(), context.billedProducts.size(),
                context.billedCosts.size(), System.currentTimeMillis() - startMillis);

        // ========== 3.按内销订单聚合构建新表数据（幂等跳过已有发票的订单）==========
        Set<Long> invoicedSaleOrderIds = migrationMapper.getInvoicedSaleOrders().stream()
                .map(FmsOutputInvoice::getSaleOrderId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        MigrationData data = buildMigrationData(context, invoicesBySaleOrder, invoicedSaleOrderIds);
        // 兜底空核销卡片按状态聚合为单条警告（仅统计总数），便于查看
        context.emptyCardSourceOrders.forEach((statusLabel, descs) -> context.warnings.add(
                String.format("【%s】：共%d个内销订单无开票明细行，已各生成一张空核销卡片", statusLabel, descs.size())));
        // 审计警告：已完成但无有效核销明细的历史发票（按订单聚合），已开票金额为0，供业务人工核对后补核销
        List<Map<String, Object>> missingDetailInvoices = migrationMapper.getCompletedInvoicesWithoutStubDetails();
        if (CollUtil.isNotEmpty(missingDetailInvoices)) {
            // 同一发票可覆盖多个订单，发票张数按单号去重
            long missingInvoiceCount = missingDetailInvoices.stream().map(row -> row.get("billCode")).distinct().count();
            Map<Object, List<Map<String, Object>>> byOrder = missingDetailInvoices.stream()
                    .collect(Collectors.groupingBy(row -> row.get("orderLabel")));
            String detail = byOrder.entrySet().stream().limit(20)
                    .map(entry -> entry.getKey() + "[" + entry.getValue().stream()
                            .map(row -> String.valueOf(row.get("billCode"))).collect(Collectors.joining("、")) + "]")
                    .collect(Collectors.joining("；"));
            context.warnings.add(String.format("【已完成-缺核销明细】共%d张已完成历史发票无有效核销明细，涉及%d个订单：%s%s",
                    missingInvoiceCount, byOrder.size(), detail,
                    byOrder.size() > 20 ? "……(仅展示前20个订单)" : ""));
        }
        log.info("迁移数据构建完成：销项发票{}张、开票申请关联{}条、开票内容块{}个、产品快照{}行、费用快照{}行、核销卡片{}张、核销明细行{}行，幂等跳过{}个订单，警告{}条，耗时{}ms",
                data.outputInvoices.size(), data.relApplies.size(), data.relCards.size(), data.relCardProducts.size(),
                data.relCardCosts.size(), data.invoiceCards.size(), data.invoiceCardDetails.size(), data.skippedCount,
                context.warnings.size(), System.currentTimeMillis() - startMillis);

        // ========== 4.批量落库 + 统计 ==========
        saveInBatches("销项发票", data.outputInvoices, fmsOutputInvoiceService::saveBatch);
        saveInBatches("开票申请关联", data.relApplies, fmsOutputRelApplyService::saveBatch);
        saveInBatches("开票内容块", data.relCards, fmsOutputRelCardService::saveBatch);
        saveInBatches("卡片产品快照", data.relCardProducts, fmsOutputRelCardProductService::saveBatch);
        saveInBatches("卡片费用快照", data.relCardCosts, fmsOutputRelCardCostService::saveBatch);
        saveInBatches("核销明细卡片", data.invoiceCards, fmsOutputInvoiceCardService::saveBatch);
        saveInBatches("核销明细行", data.invoiceCardDetails, fmsOutputInvoiceCardDetailService::saveBatch);

        FmsOutputInvoiceMigrationRespVo respVo = buildRespVo(allInvoices, noRelCount, data, context.warnings);
        log.info("销项发票历史数据迁移完成：备份表发票{}张，本次迁移{}张、幂等跳过{}个订单，无源单id/无关联订单未迁移{}张，总耗时{}ms",
                respVo.getBakTotal(), respVo.getMigratedCount(), respVo.getSkippedCount(), respVo.getNoRelCount(),
                System.currentTimeMillis() - startMillis);
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 清除历史数据迁移导入的数据（物理删除），清除后可重新执行 migrate
     * <p>迁移行 invoice_code 复制备份表 bill_code，新流程单号由编码规则连续发放不会与历史单号重复，
     * 按单号关联回备份表定位迁移数据；子表先于主表删除</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<String> cleanMigratedData() {
        // 子表先于主表删除
        int cardDetailCount = migrationMapper.cleanMigratedInvoiceCardDetails();
        int cardCount = migrationMapper.cleanMigratedInvoiceCards();
        int relApplyCount = migrationMapper.cleanMigratedRelApplies();
        int costCount = migrationMapper.cleanMigratedRelCardCosts();
        int productCount = migrationMapper.cleanMigratedRelCardProducts();
        int relCardCount = migrationMapper.cleanMigratedRelCards();
        int invoiceCount = migrationMapper.cleanMigratedInvoices();
        log.info("清除历史数据迁移导入的数据完成：销项发票{}张、开票申请关联{}条、开票内容块{}个、产品{}行、费用{}行、开票明细卡片{}张、开票明细行{}行",
                invoiceCount, relApplyCount, relCardCount, productCount, costCount, cardCount, cardDetailCount);
        return BaseResult.ofSuccess(String.format(
                "清除完成：销项发票%d张、开票申请关联%d条、开票内容块%d个、产品%d行、费用%d行、开票明细卡片%d张、开票明细行%d行",
                invoiceCount, relApplyCount, relCardCount, productCount, costCount, cardCount, cardDetailCount));
    }

    /**
     * 修复发票存根核销明细的 source_invoice_id：迁移后新销项发票主键重新生成，
     * 历史核销明细（source_invoice_type=2）仍指向历史发票id（备份表），
     * 按 源单id+源单类型（销售订单）关联新发票完成映射替换
     * <p>守卫条件：源销项发票状态必须为已完成(bill_status=3)才参与映射，未完成/执行中的历史发票核销行不映射；
     * 执行前自动备份核销明细表（仅首次，与进项修复共用备份表，重复执行不覆盖）、
     * 自动恢复此前被误映射的非已完成行；修复动作天然幂等，可重复执行</p>
     */
    public BaseResult<String> repairWriteOffSourceInvoiceId() {
        // 1.备份（DDL 隐式提交，独立于修复动作；IF NOT EXISTS 保证仅首次备份原始状态）
        migrationMapper.backupWriteOffDetail();
        // 2.恢复被误映射的行：源销项发票状态非已完成的核销行恢复为备份表中的原始历史发票id
        int restoredCount = migrationMapper.restoreMisMappedWriteOffSourceInvoiceId();
        // 3.统计待修复行数
        int repairableCount = migrationMapper.countRepairableWriteOffDetails();
        if (repairableCount == 0) {
            String emptyMessage = "无待修复数据（销项核销明细的 source_invoice_id 均已指向新发票）";
            if (restoredCount > 0) {
                emptyMessage += String.format("；本次恢复被误映射行%d行", restoredCount);
            }
            return BaseResult.ofSuccess(emptyMessage);
        }
        // 4.按 源单id+源单类型 映射替换为新发票id（仅源销项发票状态为已完成的行）
        int repairedCount = migrationMapper.repairWriteOffSourceInvoiceId();
        int unmatchedCount = repairableCount - repairedCount;
        log.info("修复销项发票存根核销明细 source_invoice_id 完成：待修复{}行，成功{}行，未匹配{}行，恢复被误映射行{}行（备份表：fms_invoice_stub_write_off_detail_bak_20260928）",
                repairableCount, repairedCount, unmatchedCount, restoredCount);
        String message = String.format("修复完成：待修复%d行，成功%d行，未匹配%d行，恢复被误映射行%d行。原始数据已备份至 fms_invoice_stub_write_off_detail_bak_20260928",
                repairableCount, repairedCount, unmatchedCount, restoredCount);
        if (unmatchedCount > 0) {
            message += "；未匹配行请核对源单id/类型是否与迁移数据一致";
        }
        return BaseResult.ofSuccess(message);
    }

    /**
     * 按内销订单聚合构建7张新表数据：一张内销订单 -> 一张新销项发票 + 一个开票内容块
     * （另有开票申请关联、订单产品/费用快照；已完成的历史发票各生成一张开票明细卡片）
     */
    private MigrationData buildMigrationData(MigrationContext context,
                                             Map<Long, List<FmsOutputInvoiceMigrationBakVo>> invoicesBySaleOrder,
                                             Set<Long> invoicedSaleOrderIds) {
        MigrationData data = new MigrationData();
        for (Map.Entry<Long, List<FmsOutputInvoiceMigrationBakVo>> orderEntry : invoicesBySaleOrder.entrySet()) {
            Long saleOrderId = orderEntry.getKey();
            if (invoicedSaleOrderIds.contains(saleOrderId)) {
                data.skippedCount++;
                continue;
            }
            // 该订单关联的所有历史发票（经各自开票申请单定位）
            List<FmsOutputInvoiceMigrationBakVo> saleOrderInvoices = orderEntry.getValue();
            // 同一订单可能关联多张历史发票，主表/卡片的快照字段取第一个数据（快照口径一致）
            FmsOutputInvoiceMigrationBakVo firstInvoice = saleOrderInvoices.get(0);

            BizDomesticOrderBase domesticOrder = context.domesticOrderMap.get(saleOrderId);
            if (domesticOrder == null) {
                context.warnings.add(String.format("内销订单[%s]在biz_domestic_order_base中不存在，其下%d张历史发票未迁移",
                        saleOrderId, saleOrderInvoices.size()));
                continue;
            }

            long newOutputInvoiceId = IdWorker.getId();
            // 开票内容块
            FmsOutputRelCard relCard = buildRelCard(newOutputInvoiceId, firstInvoice);

            // 内销订单：卡片产品/费用快照
            List<BizDomesticOrderProduct> products = context.domesticProductMap.getOrDefault(saleOrderId, Collections.emptyList());
            for (int i = 0; i < products.size(); i++) {
                data.relCardProducts.add(buildCardProduct(products.get(i), relCard.getId(), saleOrderId, newOutputInvoiceId, firstInvoice, i));
            }
            List<BizCost> costs = context.domesticCostMap.getOrDefault(saleOrderId, Collections.emptyList());
            for (int i = 0; i < costs.size(); i++) {
                data.relCardCosts.add(buildCardCost(costs.get(i), relCard.getId(), saleOrderId, newOutputInvoiceId, firstInvoice, i));
            }

            // 开票申请关联：同一订单的多张历史发票可能来自不同开票申请单，按申请单去重各生成一条
            buildRelApplies(saleOrderInvoices, newOutputInvoiceId, data.relApplies);

            // 核销明细卡片：已完成的历史发票各生成一张开票明细卡片（历史开票内容快照，不参与已开票金额计算）
            buildWriteOffCards(saleOrderInvoices, saleOrderId, newOutputInvoiceId, relCard.getId(),
                    context, data.invoiceCards, data.invoiceCardDetails);

            // 新主表：一张内销订单对应一张新销项发票
            FmsOutputInvoice outputInvoice = buildOutputInvoice(firstInvoice, domesticOrder, saleOrderId, newOutputInvoiceId);
            // 已开票金额：发票存根核销明细按订单汇总的实际核销金额（真实生效口径，无核销记录即为0）；
            // 未开票金额 = 订单本位币金额 - 已开票金额（保留负数，便于暴露超核销的异常数据）
            BigDecimal invoiced = context.orderWrittenOffMap.getOrDefault(saleOrderId, BigDecimal.ZERO);
            outputInvoice.setInvoicedAmount(invoiced);
            BigDecimal baseAmount = domesticOrder.getBaseCurrencyTotalOrderAmount() != null
                    ? domesticOrder.getBaseCurrencyTotalOrderAmount() : domesticOrder.getTotalOrderAmount();
            if (baseAmount != null) {
                outputInvoice.setUnInvoicedAmount(baseAmount.subtract(invoiced));
            }
            // 部分开票/已开票的发票填充开票人：取对应历史单据的修改人（已完成发票优先）
            if (invoiced.compareTo(BigDecimal.ZERO) > 0) {
                fillInvoiceBy(outputInvoice, saleOrderInvoices, context);
            }
            data.outputInvoices.add(outputInvoice);
            data.relCards.add(relCard);
        }
        return data;
    }

    /**
     * 迁移结果统计
     */
    private FmsOutputInvoiceMigrationRespVo buildRespVo(List<FmsOutputInvoiceMigrationBakVo> allInvoices,
                                                        int noRelCount, MigrationData data, List<String> warnings) {
        FmsOutputInvoiceMigrationRespVo respVo = new FmsOutputInvoiceMigrationRespVo();
        respVo.setBakTotal(allInvoices.size());
        // 预计生成总数 = 本次已迁移 + 幂等跳过（均为按规则遍历的订单组，含已迁移；缺内销订单档案的组不计入）
        respVo.setExpectCount(data.outputInvoices.size() + data.skippedCount);
        respVo.setMigratedCount(data.outputInvoices.size());
        respVo.setSkippedCount(data.skippedCount);
        respVo.setNoRelCount(noRelCount);
        respVo.setRelApplyCount(data.relApplies.size());
        respVo.setRelCardCount(data.relCards.size());
        respVo.setRelCardProductCount(data.relCardProducts.size());
        respVo.setRelCardCostCount(data.relCardCosts.size());
        respVo.setInvoiceCardCount(data.invoiceCards.size());
        respVo.setInvoiceCardDetailCount(data.invoiceCardDetails.size());
        // 警告信息按类别分组排序：已完成-无明细 → 未完成/执行中/已作废 → 其他
        warnings.sort(java.util.Comparator.comparingInt(FmsOutputInvoiceMigrationService::warningOrder));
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
     * 按源单id批量查询源单信息并聚合（key = 源单id）
     */
    private <T> Map<Long, T> querySourceOrderMap(List<Long> sourceOrderIds, Function<List<Long>, List<T>> loader, Function<T, Long> keyGetter) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return Collections.emptyMap();
        }
        return loader.apply(sourceOrderIds).stream()
                .collect(Collectors.toMap(keyGetter, Function.identity(), (a, b) -> a));
    }

    /**
     * 按源单id批量查询明细并按源单id分组
     */
    private <T> Map<Long, List<T>> querySourceOrderDetailMap(List<Long> sourceOrderIds, Function<List<Long>, List<T>> loader, Function<T, Long> keyGetter) {
        if (CollUtil.isEmpty(sourceOrderIds)) {
            return Collections.emptyMap();
        }
        return loader.apply(sourceOrderIds).stream().collect(Collectors.groupingBy(keyGetter));
    }

    /**
     * 新主表：一张内销订单对应一张新销项发票
     * <p>sale_order_* 为关联销售订单（内销订单）快照；source_order_* 为源单（开票申请单）快照；
     * 已开票金额由调用方按核销明细行价税合计汇总后回填；未开票金额 = 订单本位币金额 - 已开票金额</p>
     */
    private FmsOutputInvoice buildOutputInvoice(FmsOutputInvoiceMigrationBakVo firstInvoice, BizDomesticOrderBase domesticOrder,
                                                Long saleOrderId, Long outputInvoiceId) {
        FmsOutputInvoice outputInvoice = new FmsOutputInvoice();
        // 使用调用方预生成的id：开票申请关联/卡片/产品/费用/核销明细均以该id作为 output_invoice_id 关联
        outputInvoice.setInvoiceId(outputInvoiceId);
        // 历史旧单号：暂时取订单下第一张历史发票的单号
        outputInvoice.setInvoiceCode(firstInvoice.getBillCode());
        outputInvoice.setInvoiceDate(firstInvoice.getBillDate());
        outputInvoice.setBillType(mapBillType(firstInvoice.getBillType()));
        // 关联销售订单快照（内销订单）
        outputInvoice.setSaleOrderId(saleOrderId);
        outputInvoice.setSaleOrderCode(domesticOrder.getOrderCode());
        outputInvoice.setSaleOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        outputInvoice.setSaleOrderVersion(domesticOrder.getVersion());
        outputInvoice.setSaleOrderDate(domesticOrder.getOrderDate());
        outputInvoice.setSaleOrderStatus(domesticOrder.getOrderStatus());
        outputInvoice.setSaleSubmitDateRate(domesticOrder.getSubmitDateRate());
        outputInvoice.setSaleOrderCreateBy(domesticOrder.getPreparedBy());
        // 制单人取业务制单人（prepared_name），与系统自动生成口径一致
        outputInvoice.setSaleOrderCreateName(domesticOrder.getPreparedName());
        outputInvoice.setOrderAmount(domesticOrder.getTotalOrderAmount());
        outputInvoice.setOrderCurrency(domesticOrder.getCurrencyType());
        outputInvoice.setBaseCurrencyAmount(domesticOrder.getBaseCurrencyTotalOrderAmount());
        // 源单快照：历史销项发票的源单即开票申请单
        outputInvoice.setSourceOrderId(firstInvoice.getSourceOrderId());
        outputInvoice.setSourceOrderCode(firstInvoice.getSourceOrderCode());
        outputInvoice.setSourceOrderType(BizSourceBillTypeEnum.INVOICING_APPLICATION.getValue());
        // 源制单人：取内销订单的制单人（prepared_name）
        outputInvoice.setSourceCreateName(domesticOrder.getPreparedName());
        // 客户与开票信息快照
        outputInvoice.setCustomerId(firstInvoice.getCustomerId());
        outputInvoice.setOriginalCustomerId(firstInvoice.getOriginalCustomerId());
        outputInvoice.setCustomerCode(firstInvoice.getCustomerCode());
        outputInvoice.setCustomerName(firstInvoice.getCustomerName());
        outputInvoice.setBillingName(firstInvoice.getBillingName());
        outputInvoice.setTaxpayerNo(firstInvoice.getTaxpayerNo());
        outputInvoice.setBillingAddress(firstInvoice.getBillingAddress());
        outputInvoice.setContactPhone(firstInvoice.getTelephone());
        outputInvoice.setDepositBankName(firstInvoice.getDepositBankName());
        outputInvoice.setDepositBankAccount(firstInvoice.getBankAccount());
        outputInvoice.setReceiveEmail(firstInvoice.getInvoicingEmail());
        // 单据基础信息快照（保留原制单人）
        outputInvoice.setRemark(firstInvoice.getRemark());
        outputInvoice.setCreateBy(firstInvoice.getCreateBy());
        outputInvoice.setCreateName(firstInvoice.getCreateName());
        outputInvoice.setIsAbnormal(0);
        // 冻结状态：销售订单状态为 变更中/作废中/关闭中 时冻结（次数1），其余不冻结
        Integer saleOrderStatusValue = domesticOrder.getOrderStatus();
        boolean orderFrozen = BizOrderStatusEnum.CHANGE_ING.getValue().equals(saleOrderStatusValue)
                || BizOrderStatusEnum.TO_CANCEL.getValue().equals(saleOrderStatusValue)
                || BizOrderStatusEnum.TO_CLOSE.getValue().equals(saleOrderStatusValue);
        outputInvoice.setOrderFreezeStatus(orderFrozen);
        outputInvoice.setFreezeFrequency(orderFrozen ? 1 : 0);
        // 逆向标记：按销售订单状态映射 已作废→1 已关闭→2 其余→0
        Integer saleOrderStatus = domesticOrder.getOrderStatus();
        outputInvoice.setIsCancel(BizOrderStatusEnum.CANCELLED.getValue().equals(saleOrderStatus) ? 1
                : BizOrderStatusEnum.CLOSED.getValue().equals(saleOrderStatus) ? 2 : 0);
        outputInvoice.setIsSourceChanged(0);
        outputInvoice.setIsSourceRevoke(0);
        outputInvoice.setVersion(0);
        outputInvoice.setOrgId(firstInvoice.getOrgId());
        outputInvoice.setTenantId(firstInvoice.getTenantId());
        return outputInvoice;
    }

    /**
     * 开票申请关联中间表：同一订单的多张历史发票可能来自不同开票申请单，按申请单去重各生成一条
     */
    private void buildRelApplies(List<FmsOutputInvoiceMigrationBakVo> saleOrderInvoices, Long outputInvoiceId,
                                 List<FmsOutputRelApply> relApplies) {
        Set<Long> processedApplicationIds = new HashSet<>();
        for (FmsOutputInvoiceMigrationBakVo invoice : saleOrderInvoices) {
            if (!processedApplicationIds.add(invoice.getSourceOrderId())) {
                continue;
            }
            FmsOutputRelApply relApply = new FmsOutputRelApply();
            relApply.setOutputInvoiceId(outputInvoiceId);
            relApply.setInvoicingApplicationId(invoice.getSourceOrderId());
            relApply.setInvoicingApplicationNo(invoice.getSourceOrderCode());
            relApply.setOrgId(invoice.getOrgId());
            relApply.setTenantId(invoice.getTenantId());
            relApplies.add(relApply);
        }
    }

    /**
     * 开票内容块
     * <p>历史销项发票费用已并入产品：费用并入产品=1、分摊规则=按数量比例(1)</p>
     */
    private FmsOutputRelCard buildRelCard(Long outputInvoiceId, FmsOutputInvoiceMigrationBakVo invoice) {
        FmsOutputRelCard relCard = new FmsOutputRelCard();
        relCard.setId(IdWorker.getId());
        relCard.setOutputInvoiceId(outputInvoiceId);
        relCard.setFeeMergeProduct(1);
        relCard.setAllocationRule(1);
        relCard.setOrgId(invoice.getOrgId());
        relCard.setTenantId(invoice.getTenantId());
        return relCard;
    }

    /**
     * 卡片产品快照（来源：内销订单产品行）
     */
    private FmsOutputRelCardProduct buildCardProduct(BizDomesticOrderProduct sourceProduct, Long relCardId,
                                                     Long saleOrderId, Long outputInvoiceId,
                                                     FmsOutputInvoiceMigrationBakVo invoice, int sort) {
        FmsOutputRelCardProduct cardProduct = new FmsOutputRelCardProduct();
        cardProduct.setId(IdWorker.getId());
        cardProduct.setOutputInvoiceId(outputInvoiceId);
        cardProduct.setOrderCardId(relCardId);
        cardProduct.setSourceOrderId(saleOrderId);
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
        cardProduct.setStandardCount(sourceProduct.getCount());
        cardProduct.setGiveawayCount(sourceProduct.getGiveawayCount());
        cardProduct.setPdUnitPrice(sourceProduct.getUnitPrice());
        cardProduct.setPdAmount(sourceProduct.getOrderAmount());
        cardProduct.setPdBaseCurrencyAmount(sourceProduct.getBaseCurrencyProductAmount());
        cardProduct.setSort(sort);
        cardProduct.setOrgId(invoice.getOrgId());
        cardProduct.setTenantId(invoice.getTenantId());
        return cardProduct;
    }

    /**
     * 卡片费用快照（来源：内销订单费用）
     */
    private FmsOutputRelCardCost buildCardCost(BizCost sourceCost, Long relCardId,
                                               Long saleOrderId, Long outputInvoiceId,
                                               FmsOutputInvoiceMigrationBakVo invoice, int sort) {
        FmsOutputRelCardCost cardCost = new FmsOutputRelCardCost();
        cardCost.setId(IdWorker.getId());
        cardCost.setOutputInvoiceId(outputInvoiceId);
        cardCost.setOrderCardId(relCardId);
        cardCost.setSourceOrderId(saleOrderId);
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
     * 核销明细卡片：订单下的历史发票各生成一张开票明细卡片（已作废已在加载阶段排除），
     * 仅作为历史开票内容快照，不参与已开票金额计算（已开票金额唯一口径为发票存根核销明细）
     * <p>混合组（含已完成）仅同步已完成发票的开票明细数据；
     * 纯未完成/执行中的组同样生成卡片与明细行；
     * 无产品明细行的不单独生成卡片，订单下最终不存在任何开票明细卡片时，
     * 兜底生成一张空核销卡片用于下次核销（只生成一张，不按发票重复生成）；
     * 历史逻辑费用按金额均摊到产品：费用行不生成开票明细行，仅产品行生成</p>
     */
    private void buildWriteOffCards(List<FmsOutputInvoiceMigrationBakVo> saleOrderInvoices, Long saleOrderId,
                                    Long outputInvoiceId, Long relCardId, MigrationContext context,
                                    List<FmsOutputInvoiceCard> invoiceCards,
                                    List<FmsOutputInvoiceCardDetail> invoiceCardDetails) {
        int cardSort = 0;
        // 组内是否存在已完成发票：混合组（含已完成）仅同步已完成的数据，未完成/执行中的忽略
        boolean hasCompletedInvoice = saleOrderInvoices.stream()
                .anyMatch(invoice -> BizOrderStatusEnum.COMPLETED.getValue().equals(invoice.getBillStatus()));
        Set<Integer> notCompletedStatuses = new HashSet<>();
        // 脏关联行去重：同一历史发票对同一订单只生成一张核销明细卡片
        Set<String> processedBilledKeys = new HashSet<>();
        for (FmsOutputInvoiceMigrationBakVo billedInvoice : saleOrderInvoices) {
            boolean completed = BizOrderStatusEnum.COMPLETED.getValue().equals(billedInvoice.getBillStatus());
            if (!completed) {
                // 未完成/执行中(bill_status=1/2)：仅在纯未完成/执行中的组内生成核销明细卡片与明细行；
                // 混合组（含已完成）仅同步已完成的数据；已作废(bill_status=5)已在加载阶段排除，不会进入本方法
                notCompletedStatuses.add(billedInvoice.getBillStatus());
                if (hasCompletedInvoice) {
                    continue;
                }
            }
            String billedKey = billedKey(billedInvoice.getInvoiceId(), saleOrderId);
            if (!processedBilledKeys.add(billedKey)) {
                continue;
            }
            List<FmsOutputInvoiceRelationOrderProduct> products = context.billedProducts.getOrDefault(billedKey, Collections.emptyList());
            // 历史逻辑费用按金额均摊到产品：费用行不生成开票明细行，仅产品行生成（与进项采购订单源单口径一致）
            List<FmsOutputInvoiceRelationOrderCost> costs = Collections.emptyList();
            if (products.isEmpty()) {
                // 无产品明细行：不单独生成卡片，由订单维度的空核销卡片兜底
                // 注意：同一历史发票可能覆盖多个内销订单，此处仅指该订单下无明细，并非发票整体无明细
                if (completed) {
                    context.warnings.add(String.format("【已完成-无明细】销售订单%s在源销项发票%s中无开票明细行，不同步开票信息",
                            getOrderCode(context, saleOrderId), billedInvoice.getBillCode()));
                }
                continue;
            }
            FmsOutputInvoiceCard writeOffCard = buildWriteOffCard(context, outputInvoiceId, relCardId, saleOrderId, billedInvoice,
                    cardSort, products, Collections.emptyList(), invoiceCardDetails);
            invoiceCards.add(writeOffCard);
            cardSort++;
        }
        if (cardSort == 0 && CollUtil.isNotEmpty(saleOrderInvoices)) {
            // 订单下最终无任何开票明细卡片：只生成一张空核销卡片用于下次核销（不按发票重复生成）
            if (hasCompletedInvoice) {
                context.warnings.add(String.format("【已完成-无明细】内销订单%s[%s]的已完成发票均无开票明细行，已生成一张空核销卡片",
                        getOrderCode(context, saleOrderId), saleOrderId));
            } else {
                String statusLabel = notCompletedStatuses.stream().sorted().map(FmsOutputInvoiceMigrationService::statusName)
                        .collect(Collectors.joining("/"));
                // 按状态聚合内销订单，migrate 末尾汇总为单条警告
                context.emptyCardSourceOrders.computeIfAbsent(statusLabel, k -> new ArrayList<>())
                        .add(String.format("内销订单%s[%s]", getOrderCode(context, saleOrderId), saleOrderId));
            }
            invoiceCards.add(buildWriteOffCard(context, outputInvoiceId, relCardId, saleOrderId,
                    saleOrderInvoices.get(0), cardSort, Collections.emptyList(), Collections.emptyList(), invoiceCardDetails));
            // 空行数量 = 对应的产品数量（开票内容块产品行数）
            invoiceCards.get(invoiceCards.size() - 1)
                    .setEmptySize(context.domesticProductMap.getOrDefault(saleOrderId, Collections.emptyList()).size());
        }
    }

    /**
     * 内销订单编码（用于警告信息展示，缺失时回退为订单id）
     */
    private String getOrderCode(MigrationContext context, Long saleOrderId) {
        BizDomesticOrderBase domesticOrder = context.domesticOrderMap.get(saleOrderId);
        return domesticOrder == null || domesticOrder.getOrderCode() == null
                ? String.valueOf(saleOrderId) : domesticOrder.getOrderCode();
    }

    /**
     * 填充开票人：取对应历史单据的修改人（已完成发票优先，姓名经用户字典回填）
     */
    private void fillInvoiceBy(FmsOutputInvoice outputInvoice, List<FmsOutputInvoiceMigrationBakVo> saleOrderInvoices,
                               MigrationContext context) {
        FmsOutputInvoiceMigrationBakVo invoicedInvoice = null;
        for (FmsOutputInvoiceMigrationBakVo invoice : saleOrderInvoices) {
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
            outputInvoice.setInvoiceBy(invoicedInvoice.getUpdateBy());
            outputInvoice.setInvoiceName(context.userNameMap.get(invoicedInvoice.getUpdateBy()));
        }
    }

    /**
     * 核销明细卡片：每张已完成的历史销项发票对应一张开票明细卡片，
     * 历史发票下的产品行、费用行分别转换为卡片的开票明细行，卡片三个合计由行数据汇总
     * <p>金额口径：源行的 total_price_tax 为价税合计，不含税金额 = 价税合计 - 税额；
     * 明细行落库为 totalAmount（不含税金额）+ totalPriceTax（价税合计，直接取源行值）；
     * 费用行的 cost_amount 即不含税金额（历史费用行无税额拆分）</p>
     */
    private FmsOutputInvoiceCard buildWriteOffCard(MigrationContext context, Long outputInvoiceId, Long relCardId, Long saleOrderId,
                                                   FmsOutputInvoiceMigrationBakVo billedInvoice, int cardSort,
                                                   List<FmsOutputInvoiceRelationOrderProduct> billedProducts,
                                                   List<FmsOutputInvoiceRelationOrderCost> billedCosts,
                                                   List<FmsOutputInvoiceCardDetail> invoiceCardDetails) {
        FmsOutputInvoiceCard invoiceCard = new FmsOutputInvoiceCard();
        invoiceCard.setId(IdWorker.getId());
        invoiceCard.setOutputInvoiceId(outputInvoiceId);
        invoiceCard.setOrderCardId(relCardId);
        invoiceCard.setSourceOrderId(saleOrderId);
        invoiceCard.setEmptySize(0);
        invoiceCard.setSort(cardSort);
        invoiceCard.setOrgId(billedInvoice.getOrgId());
        invoiceCard.setTenantId(billedInvoice.getTenantId());

        BigDecimal totalAmount = BigDecimal.ZERO;
        BigDecimal totalTaxAmount = BigDecimal.ZERO;
        BigDecimal totalPriceTaxAmount = BigDecimal.ZERO;
        int rowSort = 0;
        // 产品行 → 开票明细行
        for (FmsOutputInvoiceRelationOrderProduct billedProduct : billedProducts) {
            FmsOutputInvoiceCardDetail detail = new FmsOutputInvoiceCardDetail();
            detail.setId(IdWorker.getId());
            detail.setOutputInvoiceId(outputInvoiceId);
            detail.setOrderCardId(relCardId);
            detail.setSourceOrderId(saleOrderId);
            detail.setInvoiceCardId(invoiceCard.getId());
            detail.setInvoiceItemName(billedProduct.getPdCnName());
            detail.setInvoiceUnit(billedProduct.getMeterUnitName());
            detail.setInvoiceCount(billedProduct.getInvoicingNum());
            detail.setInvoiceUnitPrice(billedProduct.getBillingAmount());
            detail.setIsManualPrice(0);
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
            FmsOutputInvoiceCardDetail detail = new FmsOutputInvoiceCardDetail();
            detail.setId(IdWorker.getId());
            detail.setOutputInvoiceId(outputInvoiceId);
            detail.setOrderCardId(relCardId);
            detail.setSourceOrderId(saleOrderId);
            detail.setInvoiceCardId(invoiceCard.getId());
            detail.setInvoiceItemName(billedCost.getCostName());
            detail.setInvoiceUnit(billedCost.getMeterUnitName());
            detail.setInvoiceCount(billedCost.getCount() == null ? null : BigDecimal.valueOf(billedCost.getCount()));
            detail.setInvoiceUnitPrice(billedCost.getUnitPrice());
            detail.setIsManualPrice(0);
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
     * 迁移上下文：历史数据索引与按订单加载的内销订单档案/明细
     */
    private static class MigrationContext {
        private final List<String> warnings = new ArrayList<>();
        // 兜底空核销卡片内销订单聚合：状态标签 -> 订单描述列表（migrate 末尾汇总为单条警告）
        private final Map<String, List<String>> emptyCardSourceOrders = new HashMap<>();
        // 税率基础资料字典：key = 税率，同税率多条时按名称细分
        private Map<BigDecimal, List<SysBaseDataPageVo>> taxRateDictMap = Collections.emptyMap();
        private Map<Long, BizDomesticOrderBase> domesticOrderMap = Collections.emptyMap();
        private Map<Long, List<BizDomesticOrderProduct>> domesticProductMap = Collections.emptyMap();
        private Map<Long, List<BizCost>> domesticCostMap = Collections.emptyMap();
        // 发票存根核销明细按订单汇总的实际核销金额（真实生效的开票/核销台账，已开票金额唯一口径）
        private Map<Long, BigDecimal> orderWrittenOffMap = Collections.emptyMap();
        // 开票人名称字典：修改人id -> 姓名
        private Map<Long, String> userNameMap = Collections.emptyMap();
        // (历史发票id_内销订单id) 维度的已开票产品/费用，用于生成开票明细
        private Map<String, List<FmsOutputInvoiceRelationOrderProduct>> billedProducts = Collections.emptyMap();
        private Map<String, List<FmsOutputInvoiceRelationOrderCost>> billedCosts = Collections.emptyMap();
    }

    /**
     * 迁移构建结果：7张新表待落库数据与跳过统计
     */
    private static class MigrationData {
        private final List<FmsOutputInvoice> outputInvoices = new ArrayList<>();
        private final List<FmsOutputRelApply> relApplies = new ArrayList<>();
        private final List<FmsOutputRelCard> relCards = new ArrayList<>();
        private final List<FmsOutputRelCardProduct> relCardProducts = new ArrayList<>();
        private final List<FmsOutputRelCardCost> relCardCosts = new ArrayList<>();
        private final List<FmsOutputInvoiceCard> invoiceCards = new ArrayList<>();
        private final List<FmsOutputInvoiceCardDetail> invoiceCardDetails = new ArrayList<>();
        private int skippedCount;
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
                .filter(item -> Objects.equals(item.getCnName(), taxRateCnName))
                .collect(Collectors.toList());
        return (nameMatched.size() == 1 ? nameMatched.get(0) : candidates.get(0)).getBaseDataId();
    }

    private static String billedKey(Object invoiceId, Object saleOrderId) {
        return invoiceId + "_" + saleOrderId;
    }

    /**
     * 发票类型映射：旧口径 0-增值税普通发票/1-增值税专用发票 → 新枚举 6-增值税普通发票/5-增值税专用发票，
     * 与进项迁移逻辑一致
     */
    private Integer mapBillType(Integer oldBillType) {
        if (oldBillType == null) {
            return null;
        }
        if (oldBillType == 0) {
            return FmsInvoiceTypeEnum.VAT_NORMAL_INVOICE.getType();
        }
        if (oldBillType == 1) {
            return FmsInvoiceTypeEnum.VAT_SPECIAL_INVOICE.getType();
        }
        return oldBillType;
    }
}
