package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.fms.dao.FmsInvoiceNotificationMigrationMapper;
import com.huake.erp.fms.entity.FmsInvoiceNotification;
import com.huake.erp.fms.entity.FmsInvoiceNotificationCard;
import com.huake.erp.fms.entity.FmsInvoiceNotificationCardDetail;
import com.huake.erp.fms.entity.FmsInvoiceNotificationRelCard;
import com.huake.erp.fms.entity.FmsInvoiceNotificationRelCardCost;
import com.huake.erp.fms.entity.FmsInvoiceNotificationRelCardProduct;
import com.huake.erp.fms.enums.FmsInvoiceBusinessPartnerEnum;
import com.huake.erp.fms.vo.migration.FmsInvoiceNotificationMigrationBakVo;
import com.huake.erp.fms.vo.migration.FmsInvoiceNotificationProductVo;
import com.huake.erp.fms.vo.migration.FmsInvoiceNotificationRelateVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceNotificationMigrationRespVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 开票通知单历史数据迁移服务
 * <p>数据源：备份表 fms_invoice_notification_bak_20260830（老主表）+ 旧关联表 fms_invoice_notification_relate +
 * 老收票信息 fms_invoice_notification_product（老库只读归档）。</p>
 * <p>迁移口径（迁移方案 V1.0 已确认决策）：老通知单 → 新通知单 1:1，老单据编号原值迁移作为映射键（不换号）；
 * 老「价税合计」→ 新「申请开票总额」（头表口径）；老 1 条关联单据 → 新 1 张关联订单卡片，
 * 卡片「申请开票金额」= 该行收票信息价税合计之和；产品/费用信息从源单（采购订单）当前最新版本回填；
 * 收票信息按方案 A 迁入卡片「开票明细」：项目名称←产品名称、单位←开票单位、数量←开票数量、单价←开票单价、
 * 金额←价税合计，税率/税额置空由用户补录；制单人/单据状态不迁移；申请人/申请部门/纳税人识别号直迁；
 * 卡片本位币金额取源单采购订单、本位币币别固定 CNY。</p>
 * <p>幂等：落库前按老单据编号查询新表已有单据，已存在的跳过，可重复执行断点续传。</p>
 *
 * @author jiangzc
 * @since 2026-09-21
 */
@Slf4j
@Service
public class FmsInvoiceNotificationMigrationService {

    /**
     * 批量落库大小
     */
    private static final int BATCH_SIZE = 500;

    /**
     * 迁移数据来源标记（新通知单 source 列，用于 clean 定位迁移数据）
     */
    private static final String MIGRATION_SOURCE = "migration";

    @Resource
    private FmsInvoiceNotificationMigrationMapper migrationMapper;

    @Resource
    private FmsInvoiceNotificationService fmsInvoiceNotificationService;

    @Resource
    private FmsInvoiceNotificationRelCardService fmsInvoiceNotificationRelCardService;

    @Resource
    private FmsInvoiceNotificationRelCardProductService fmsInvoiceNotificationRelCardProductService;

    @Resource
    private FmsInvoiceNotificationRelCardCostService fmsInvoiceNotificationRelCardCostService;

    @Resource
    private FmsInvoiceNotificationCardService fmsInvoiceNotificationCardService;

    @Resource
    private FmsInvoiceNotificationCardDetailService fmsInvoiceNotificationCardDetailService;

    /**
     * 清除历史数据迁移导入的数据（物理删除，仅清理 source='migration' 的迁移数据），清除后可重新执行 migrate
     */
    public BaseResult<String> cleanMigratedData() {
        // 子表先于主表删除
        int cardDetailCount = migrationMapper.cleanMigratedNotificationCardDetails();
        int cardCount = migrationMapper.cleanMigratedNotificationCards();
        int costCount = migrationMapper.cleanMigratedNotificationRelCardCosts();
        int productCount = migrationMapper.cleanMigratedNotificationRelCardProducts();
        int relCardCount = migrationMapper.cleanMigratedNotificationRelCards();
        int notificationCount = migrationMapper.cleanMigratedNotifications();
        log.info("清除开票通知单历史迁移数据完成：通知单{}张、关联订单卡片{}个、产品{}行、费用{}行、开票明细卡片{}张、开票明细行{}行",
                notificationCount, relCardCount, productCount, costCount, cardCount, cardDetailCount);
        return BaseResult.ofSuccess(String.format(
                "清除完成：开票通知单%d张、关联订单卡片%d个、产品%d行、费用%d行、开票明细卡片%d张、开票明细行%d行",
                notificationCount, relCardCount, productCount, costCount, cardCount, cardDetailCount));
    }

    /**
     * 开票通知单历史数据迁移主流程：
     * 1.加载老主表（状态=未完成/执行中/已完成）、旧关联单据行、老收票信息行；
     * 2.按老通知单聚合关联单据行与收票信息行，批量加载源单采购订单及产品/费用明细；
     * 3.构建新表数据（老编号已存在新表的幂等跳过）：老 1 条关联单据 → 1 张关联订单卡片 + 1 张开票明细卡片
     *   （收票信息行按方案 A 转开票明细行，税率/税额置空）；
     * 4.分批落库并返回统计（含差异 warnings，不中断迁移）。
     * <p>接口可重复执行：已迁移的老单据编号跳过，中断后重跑续传。</p>
     */
    public BaseResult<FmsInvoiceNotificationMigrationRespVo> migrate() {
        // ========== 0~2.自动发现备份表（跨环境兼容）、加载老数据与源单快照 ==========
        LoadedSource source = loadOldData();
        if (source == null) {
            FmsInvoiceNotificationMigrationRespVo empty = new FmsInvoiceNotificationMigrationRespVo();
            empty.setWarnings(Collections.singletonList("未发现通知单备份表（fms_invoice_notification_bak_*），无可迁移历史数据"));
            return BaseResult.ofSuccess(empty);
        }
        if (CollUtil.isEmpty(source.notifications)) {
            FmsInvoiceNotificationMigrationRespVo empty = new FmsInvoiceNotificationMigrationRespVo();
            empty.setBakTableName(source.bakTable);
            empty.setBakTotal(0);
            empty.setWarnings(Collections.singletonList("备份表" + source.bakTable + "中无待迁移数据（状态=未完成/执行中/已完成）"));
            return BaseResult.ofSuccess(empty);
        }

        // ========== 3.构建新表数据（老编号已存在新表的幂等跳过）==========
        Set<String> existingCodes = new HashSet<>(migrationMapper.getExistingNotificationCodes());

        List<FmsInvoiceNotification> notifications = new ArrayList<>();
        List<FmsInvoiceNotificationRelCard> relCards = new ArrayList<>();
        List<FmsInvoiceNotificationRelCardProduct> relCardProducts = new ArrayList<>();
        List<FmsInvoiceNotificationRelCardCost> relCardCosts = new ArrayList<>();
        List<FmsInvoiceNotificationCard> invoiceCards = new ArrayList<>();
        List<FmsInvoiceNotificationCardDetail> invoiceCardDetails = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        int skippedCount = 0;
        int missingSourceCount = 0;

        for (FmsInvoiceNotificationMigrationBakVo bak : source.notifications) {
            if (existingCodes.contains(bak.getInvoiceCode())) {
                skippedCount++;
                continue;
            }
            long newInvoiceId = IdWorker.getId();
            List<FmsInvoiceNotificationRelateVo> relates = source.relateMap
                    .getOrDefault(bak.getInvoiceId(), Collections.emptyList());
            if (CollUtil.isEmpty(relates)) {
                warnings.add(String.format("老通知单[%s]无关联单据行，仅迁移主表", bak.getInvoiceCode()));
            }
            notifications.add(buildNotification(bak, relates, newInvoiceId, source.gen1, warnings));

            int cardSort = 0;
            for (FmsInvoiceNotificationRelateVo relate : relates) {
                Integer sourceOrderType = parseOrderType(relate.getSourceOrderType());
                BizPurchaseOrderBase purchaseOrder = source.purchaseOrderMap.get(relate.getRelateOrderId());
                if (purchaseOrder == null) {
                    missingSourceCount++;
                    warnings.add(String.format("老通知单[%s]关联单据[%s]的源单采购订单不存在，卡片本位币金额/产品/费用未回填",
                            bak.getInvoiceCode(), relate.getSourceOrderCode()));
                }
                boolean purchaseSource = BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(sourceOrderType)
                        && purchaseOrder != null;

                // 收票信息行（该关联单据行下的开票明细来源）
                List<FmsInvoiceNotificationProductVo> billedProducts = source.productMap
                        .getOrDefault(billedKey(bak.getInvoiceId(), relate.getRelateOrderId()), Collections.emptyList());
                // 卡片申请开票金额 = 该行收票信息价税合计之和
                BigDecimal applyInvoiceAmount = billedProducts.stream()
                        .map(FmsInvoiceNotificationProductVo::getPriceTax)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                // 关联订单卡片
                FmsInvoiceNotificationRelCard relCard = buildRelCard(bak, relate, sourceOrderType, purchaseOrder,
                        newInvoiceId, purchaseSource, applyInvoiceAmount, warnings);
                relCards.add(relCard);

                // 卡片产品/费用快照（源单采购订单当前最新版本）
                List<BizPurchaseOrderProduct> cardProducts = purchaseSource
                        ? source.purchaseProductMap.getOrDefault(relate.getRelateOrderId(), Collections.emptyList())
                        : Collections.emptyList();
                for (BizPurchaseOrderProduct cardProduct : cardProducts) {
                    relCardProducts.add(buildCardProduct(cardProduct, relCard.getId(), relate.getRelateOrderId(),
                            newInvoiceId, bak, relCardProducts.size()));
                }
                if (purchaseSource) {
                    List<BizCost> cardCostList = source.purchaseCostMap
                            .getOrDefault(relate.getRelateOrderId(), Collections.emptyList());
                    for (BizCost cardCost : cardCostList) {
                        relCardCosts.add(buildCardCost(cardCost, relCard.getId(), relate.getRelateOrderId(),
                                newInvoiceId, bak, relCardCosts.size()));
                    }
                }

                // 开票明细卡片（方案 A：收票信息行 → 开票明细行，税率/税额置空）
                FmsInvoiceNotificationCard invoiceCard = buildInvoiceCard(newInvoiceId, relCard.getId(),
                        relate.getRelateOrderId(), cardSort, billedProducts, bak,
                        purchaseSource ? cardProducts.size() : 0);
                invoiceCards.add(invoiceCard);
                for (FmsInvoiceNotificationProductVo billedProduct : billedProducts) {
                    invoiceCardDetails.add(buildCardDetail(billedProduct, newInvoiceId, relCard.getId(),
                            relate.getRelateOrderId(), invoiceCard.getId(), bak, invoiceCardDetails.size()));
                }
                if (CollUtil.isEmpty(billedProducts)) {
                    warnings.add(String.format("老通知单[%s]关联单据[%s]无收票信息行，已生成空开票明细卡片",
                            bak.getInvoiceCode(), relate.getSourceOrderCode()));
                }
                cardSort++;
            }
        }

        // ========== 4.批量落库 + 统计 ==========
        saveInBatches(notifications, fmsInvoiceNotificationService::saveBatch);
        saveInBatches(relCards, fmsInvoiceNotificationRelCardService::saveBatch);
        saveInBatches(relCardProducts, fmsInvoiceNotificationRelCardProductService::saveBatch);
        saveInBatches(relCardCosts, fmsInvoiceNotificationRelCardCostService::saveBatch);
        saveInBatches(invoiceCards, fmsInvoiceNotificationCardService::saveBatch);
        saveInBatches(invoiceCardDetails, fmsInvoiceNotificationCardDetailService::saveBatch);

        FmsInvoiceNotificationMigrationRespVo respVo = new FmsInvoiceNotificationMigrationRespVo();
        respVo.setBakTableName(source.bakTable + (source.gen1 ? "（Gen-1老结构，列已自动映射）" : ""));
        respVo.setBakTotal(source.notifications.size());
        respVo.setMigratedCount(source.notifications.size() - skippedCount);
        respVo.setSkippedCount(skippedCount);
        respVo.setRelCardCount(relCards.size());
        respVo.setRelCardProductCount(relCardProducts.size());
        respVo.setRelCardCostCount(relCardCosts.size());
        respVo.setInvoiceCardCount(invoiceCards.size());
        respVo.setInvoiceCardDetailCount(invoiceCardDetails.size());
        respVo.setMissingSourceCount(missingSourceCount);
        respVo.setWarnings(warnings);
        log.info("开票通知单历史数据迁移完成：老库{}张，迁移{}张，跳过{}张，卡片{}个，产品{}行，费用{}行，开票明细卡片{}张、明细行{}行，警告{}条",
                source.notifications.size(), respVo.getMigratedCount(), skippedCount, relCards.size(),
                relCardProducts.size(), relCardCosts.size(), invoiceCards.size(), invoiceCardDetails.size(), warnings.size());
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 老数据装载结果（备份表名/结构代次/老数据与源单快照）
     */
    private static class LoadedSource {
        private String bakTable;
        private boolean gen1;
        private List<FmsInvoiceNotificationMigrationBakVo> notifications;
        private Map<Long, List<FmsInvoiceNotificationRelateVo>> relateMap;
        private Map<String, List<FmsInvoiceNotificationProductVo>> productMap;
        private Map<Long, BizPurchaseOrderBase> purchaseOrderMap;
        private Map<Long, List<BizPurchaseOrderProduct>> purchaseProductMap;
        private Map<Long, List<BizCost>> purchaseCostMap;
    }

    /**
     * 自动发现备份表并装载老数据与源单快照；
     * 备份表不存在时返回 null（两代老结构通过 order_code 列探测自动兼容）
     */
    private LoadedSource loadOldData() {
        String bakTable = migrationMapper.findLatestBakTable("fms_invoice_notification_bak_");
        if (bakTable == null) {
            return null;
        }
        // Gen-1 老结构含 order_code 列；Gen-2 含 invoice_code 列
        boolean gen1 = migrationMapper.countColumn(bakTable, "order_code") > 0;
        log.info("开票通知单迁移：备份表={}，结构代次={}", bakTable, gen1 ? "Gen-1" : "Gen-2");

        LoadedSource source = new LoadedSource();
        source.bakTable = bakTable;
        source.gen1 = gen1;
        source.notifications = migrationMapper.getAllNotifications(bakTable, gen1);
        if (CollUtil.isEmpty(source.notifications)) {
            return source;
        }
        List<FmsInvoiceNotificationRelateVo> allRelates = migrationMapper.getAllRelates();
        // 老通知单 -> 关联单据行（按行主键升序，保持老单行号顺序）
        source.relateMap = allRelates.stream()
                .filter(r -> r.getInvoiceId() != null)
                .collect(Collectors.groupingBy(FmsInvoiceNotificationRelateVo::getInvoiceId));

        List<FmsInvoiceNotificationProductVo> allProducts = migrationMapper.getAllProducts();
        // 收票信息行：(invoiceId, relateOrderId) 维度，用于卡片申请开票金额汇总与开票明细行生成
        source.productMap = allProducts.stream()
                .filter(p -> p.getInvoiceId() != null && p.getRelateOrderId() != null)
                .collect(Collectors.groupingBy(p -> billedKey(p.getInvoiceId(), p.getRelateOrderId())));

        // 批量加载源单采购订单及产品/费用明细
        List<Long> purchaseIds = allRelates.stream()
                .filter(r -> BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(parseOrderType(r.getSourceOrderType())))
                .map(FmsInvoiceNotificationRelateVo::getRelateOrderId)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        source.purchaseOrderMap = queryMap(migrationMapper.getPurchaseOrdersByIds(purchaseIds),
                BizPurchaseOrderBase::getOrderId);
        source.purchaseProductMap = queryListMap(
                migrationMapper.getPurchaseOrderProductsByIds(purchaseIds), BizPurchaseOrderProduct::getPurchaseId);
        source.purchaseCostMap = queryListMap(
                migrationMapper.getPurchaseOrderCostsByIds(purchaseIds), BizCost::getBillId);
        return source;
    }

    /**
     * 新通知单主表：头字段按方案映射，老「价税合计」→ 新「申请开票总额」，供应商取首条关联单据行
     */
    private FmsInvoiceNotification buildNotification(FmsInvoiceNotificationMigrationBakVo bak,
                                                     List<FmsInvoiceNotificationRelateVo> relates,
                                                     long newInvoiceId, boolean gen1, List<String> warnings) {
        FmsInvoiceNotification notification = new FmsInvoiceNotification();
        notification.setInvoiceId(newInvoiceId);
        // 老单据编号原值迁移（不换号），作为迁移映射键
        notification.setInvoiceCode(bak.getInvoiceCode());
        notification.setOrderDate(bak.getOrderDate());
        // 老单据状态不迁移：统一置新表正常态 1（与现网数据一致）
        notification.setOrderStatus(1);
        // 供应商（C2：同一通知单供应商一致，取首条关联单据行）
        if (CollUtil.isNotEmpty(relates)) {
            FmsInvoiceNotificationRelateVo firstRelate = relates.get(0);
            notification.setBusinessPartnerId(firstRelate.getSupplierId());
            notification.setBusinessPartnerCode(firstRelate.getSupplierCode());
            notification.setBusinessPartnerName(firstRelate.getSupplierName());
        }
        notification.setBusinessPartnerType(FmsInvoiceBusinessPartnerEnum.SUPPLIER.getValue());
        // 申请人/申请部门/纳税人识别号直迁（C3）
        notification.setApplicantId(bak.getApplicantId());
        notification.setApplicantName(bak.getApplicantName());
        notification.setDeptId(bak.getDeptId());
        notification.setDeptName(bak.getDeptName());
        // 老「价税合计」→ 新「申请开票总额」
        notification.setTotalInvoiceAmount(bak.getTotalInvoiceAmount());
        // 发票票种映射：
        // Gen-1 老字典（0 增值税普通发票 / 1 增值税专用发票）→ 新枚举（6 普通 / 5 专用）；
        // Gen-2 老表列名与值域即为新枚举（FmsInvoiceTypeEnum 1~7），原值迁移
        notification.setBillType(mapBillType(bak.getBillType(), gen1, bak.getInvoiceCode(), warnings));
        // 开票信息（同义字段取数，名称以库表为准）
        notification.setTaxpayerNo(bak.getTaxpayerNo());
        notification.setDepositBankName(bak.getDepositBankName());
        notification.setDepositBankAccount(bak.getDepositBankAccount());
        notification.setBillingAddress(bak.getBillingAddress());
        // 老页面「联系人」→ 新「联系电话」
        notification.setContactPhone(bak.getContactPhone());
        notification.setReceiveEmail(bak.getReceiveEmail());
        notification.setRemark(bak.getRemark());
        // 冻结/逆向标记：迁移单均为正常态
        notification.setIsAbnormal(0);
        notification.setIsCancel(0);
        notification.setIsSourceChanged(0);
        notification.setIsSourceRevoke(0);
        notification.setOrderFreezeStatus(Boolean.FALSE);
        notification.setFreezeFrequency(0);
        notification.setSendStatus(0);
        notification.setVersion(0);
        // 迁移标记
        notification.setSource(MIGRATION_SOURCE);
        // 组织/租户/审计字段沿用老数据
        notification.setOrgId(bak.getOrgId());
        notification.setTenantId(bak.getTenantId());
        notification.setCreateBy(bak.getCreateBy());
        notification.setCreateName(bak.getCreateName());
        notification.setCreateTime(bak.getCreateTime());
        return notification;
    }

    /**
     * 老发票类型 → 新发票票种（FmsInvoiceTypeEnum 1~7）：
     * Gen-1 老字典：0 增值税普通发票 → 6；1 增值税专用发票 → 5；
     * Gen-2 老表列名（bill_type）与值域即为新枚举，原值迁移（0 为非法值兜底置 6 并告警）；
     * 其余未知值原值迁移并输出警告，请人工核对
     */
    private Integer mapBillType(Integer oldBillType, boolean gen1, String invoiceCode, List<String> warnings) {
        if (oldBillType == null) {
            return null;
        }
        if (gen1) {
            if (oldBillType == 0) {
                return 6;
            }
            if (oldBillType == 1) {
                return 5;
            }
            warnings.add(String.format("老通知单[%s]发票类型[%d]未在映射范围内，已按原值迁移，请人工核对枚举对齐", invoiceCode, oldBillType));
            return oldBillType;
        }
        // Gen-2：值域与新枚举一致，0 非法兜底为增值税普通发票
        if (oldBillType == 0) {
            warnings.add(String.format("老通知单[%s]发票类型为 0（非法值），已置为增值税普通发票(6)", invoiceCode));
            return 6;
        }
        if (oldBillType < 1 || oldBillType > 7) {
            warnings.add(String.format("老通知单[%s]发票类型[%d]超出枚举范围，已按原值迁移，请人工核对", invoiceCode, oldBillType));
        }
        return oldBillType;
    }

    /**
     * 关联订单卡片：老 1 条关联单据 → 新 1 张卡片；
     * 申请开票金额 = 该行收票信息价税合计之和；本位币金额取源单采购订单、本位币别固定 CNY
     */
    private FmsInvoiceNotificationRelCard buildRelCard(FmsInvoiceNotificationMigrationBakVo bak,
                                                       FmsInvoiceNotificationRelateVo relate, Integer sourceOrderType,
                                                       BizPurchaseOrderBase purchaseOrder, long newInvoiceId,
                                                       boolean purchaseSource, BigDecimal applyInvoiceAmount,
                                                       List<String> warnings) {
        FmsInvoiceNotificationRelCard relCard = new FmsInvoiceNotificationRelCard();
        relCard.setId(IdWorker.getId());
        relCard.setInvoiceId(newInvoiceId);
        relCard.setSourceOrderId(relate.getRelateOrderId());
        relCard.setSourceOrderCode(relate.getSourceOrderCode());
        relCard.setSourceOrderType(sourceOrderType);
        relCard.setPurchaseTypeName(mapPurchaseTypeName(relate.getPurchaseType()));
        relCard.setSourceCreateBy(relate.getSourceCreateBy());
        relCard.setSourceCreateName(relate.getSourceCreateName());
        relCard.setManufacturerNum(relate.getFactoryNum());
        relCard.setSupplierId(relate.getSupplierId());
        relCard.setSupplierCode(relate.getSupplierCode());
        relCard.setSupplierName(relate.getSupplierName());
        // 订单金额（保持源单币别原值，不折算）
        relCard.setTotalOrderAmount(relate.getTotalOrderAmount());
        // 订单币别（交易币别）
        relCard.setCurrencyType(relate.getCurrencyName());
        // 卡片本位币金额/本位币币别从源单采购订单取数（C4）；本位币别固定 CNY（系统本位币）
        if (purchaseOrder != null) {
            relCard.setTotalOrderBaseCurrencyAmount(purchaseOrder.getBaseCurrencyAmount());
        }
        relCard.setBaseCurrency("CNY");
        relCard.setApplyInvoiceAmount(applyInvoiceAmount);
        relCard.setIsCancel(relate.getIsCancel() == null ? 0 : relate.getIsCancel());
        relCard.setIsSourceChanged(0);
        relCard.setIsSourceRevoke(0);
        // 采购订单源单：费用并入产品=1、分摊规则=按数量比例(1)（口径同进项发票迁移）
        relCard.setFeeMergeProduct(purchaseSource ? 1 : 0);
        relCard.setAllocationRule(1);
        relCard.setOrgId(bak.getOrgId());
        relCard.setTenantId(bak.getTenantId());
        return relCard;
    }

    /**
     * 开票明细卡片：每条关联单据行一张卡片，收票信息行转换为开票明细行，卡片合计由行数据汇总；
     * 无收票信息行时生成空卡片（emptySize = 回填的产品行数）
     */
    private FmsInvoiceNotificationCard buildInvoiceCard(long newInvoiceId, Long relCardId, Long sourceOrderId,
                                                        int cardSort, List<FmsInvoiceNotificationProductVo> billedProducts,
                                                        FmsInvoiceNotificationMigrationBakVo bak, Integer emptySize) {
        FmsInvoiceNotificationCard invoiceCard = new FmsInvoiceNotificationCard();
        invoiceCard.setId(IdWorker.getId());
        invoiceCard.setInvoiceId(newInvoiceId);
        invoiceCard.setOrderCardId(relCardId);
        invoiceCard.setSourceOrderId(sourceOrderId);
        invoiceCard.setSort(cardSort);
        invoiceCard.setOrgId(bak.getOrgId());
        invoiceCard.setTenantId(bak.getTenantId());
        // 方案 A：税率/税额置空，仅金额（价税合计）汇总
        BigDecimal totalPriceTaxAmount = billedProducts.stream()
                .map(FmsInvoiceNotificationProductVo::getPriceTax)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        invoiceCard.setTotalPriceTaxAmount(totalPriceTaxAmount);
        invoiceCard.setTotalAmount(BigDecimal.ZERO);
        invoiceCard.setTotalTaxAmount(BigDecimal.ZERO);
        if (emptySize != null) {
            invoiceCard.setEmptySize(emptySize);
        }
        return invoiceCard;
    }

    /**
     * 开票明细行（方案 A）：项目名称←产品名称、单位←开票单位、数量←开票数量、单价←开票单价、
     * 价税合计←老收票信息价税合计，税率/税额/不含税金额置空由用户补录
     */
    private FmsInvoiceNotificationCardDetail buildCardDetail(FmsInvoiceNotificationProductVo product, long newInvoiceId,
                                                             Long relCardId, Long sourceOrderId, Long invoiceCardId,
                                                             FmsInvoiceNotificationMigrationBakVo bak, int rowSort) {
        FmsInvoiceNotificationCardDetail detail = new FmsInvoiceNotificationCardDetail();
        detail.setId(IdWorker.getId());
        detail.setInvoiceId(newInvoiceId);
        detail.setOrderCardId(relCardId);
        detail.setSourceOrderId(sourceOrderId);
        detail.setInvoiceCardId(invoiceCardId);
        detail.setInvoiceItemName(product.getPdCnName());
        detail.setInvoiceUnit(product.getInvoiceMeterUnitName());
        detail.setInvoiceCount(product.getInvoiceNum());
        detail.setInvoiceUnitPrice(product.getInvoiceUnitPrice());
        detail.setInvoiceUnitPricePointTwo(product.getInvoiceUnitPrice());
        detail.setIsManualPrice(0);
        // 方案 A：税率/税额置空由用户补录
        detail.setBaseDataId(null);
        detail.setTaxRate(null);
        detail.setTaxRateCnName(null);
        detail.setTaxAmount(null);
        // 价税合计 ← 老收票信息「价税合计」；不含税金额置空由用户补录
        detail.setTotalPriceTax(product.getPriceTax());
        detail.setSort(rowSort);
        detail.setOrgId(bak.getOrgId());
        detail.setTenantId(bak.getTenantId());
        return detail;
    }

    /**
     * 卡片产品快照（来源：源单采购订单产品行，取源单当前最新版本；
     * 短列按目标表长度截断，避免历史数据超长导致迁移中断）
     */
    private FmsInvoiceNotificationRelCardProduct buildCardProduct(BizPurchaseOrderProduct sourceProduct, Long relCardId,
                                                                  Long sourceOrderId, long newInvoiceId,
                                                                  FmsInvoiceNotificationMigrationBakVo bak, int sort) {
        FmsInvoiceNotificationRelCardProduct cardProduct = new FmsInvoiceNotificationRelCardProduct();
        cardProduct.setId(IdWorker.getId());
        cardProduct.setInvoiceId(newInvoiceId);
        cardProduct.setOrderCardId(relCardId);
        cardProduct.setSourceOrderId(sourceOrderId);
        cardProduct.setProductId(sourceProduct.getPdId());
        cardProduct.setPdCode(fit(sourceProduct.getPdCode(), 64));
        cardProduct.setPdCnName(fit(sourceProduct.getPdCnName(), 256));
        cardProduct.setPdEnName(fit(sourceProduct.getPdEnName(), 256));
        cardProduct.setSpecsCnName(fit(sourceProduct.getSpecsCnName(), 256));
        cardProduct.setSpecsEnName(fit(sourceProduct.getSpecsEnName(), 256));
        cardProduct.setPdCnModel(fit(sourceProduct.getPdCnModel(), 128));
        cardProduct.setPdEnModel(fit(sourceProduct.getPdEnModel(), 128));
        cardProduct.setMeterUnitName(fit(sourceProduct.getMeterUnitName(), 32));
        cardProduct.setMeterUnitSymbol(fit(sourceProduct.getMeterUnitSymbol(), 16));
        cardProduct.setStandardCount(sourceProduct.getPurchaseNum());
        cardProduct.setGiveawayCount(sourceProduct.getGiveawayNum());
        cardProduct.setPdUnitPrice(sourceProduct.getUnitPrice());
        cardProduct.setPdBaseCurrencyUnitAmount(sourceProduct.getBaseCurrencyUnitPrice());
        cardProduct.setPdAmount(sourceProduct.getOrderPrice());
        cardProduct.setPdBaseCurrencyAmount(sourceProduct.getBaseCurrencyProductAmount());
        cardProduct.setSort(sort);
        cardProduct.setOrgId(bak.getOrgId());
        cardProduct.setTenantId(bak.getTenantId());
        return cardProduct;
    }

    /**
     * 卡片费用快照（来源：源单采购订单费用行，含负数费用按现行开票规则处理，不丢弃；
     * 短列按目标表长度截断）
     */
    private FmsInvoiceNotificationRelCardCost buildCardCost(BizCost sourceCost, Long relCardId,
                                                            Long sourceOrderId, long newInvoiceId,
                                                            FmsInvoiceNotificationMigrationBakVo bak, int sort) {
        FmsInvoiceNotificationRelCardCost cardCost = new FmsInvoiceNotificationRelCardCost();
        cardCost.setId(IdWorker.getId());
        cardCost.setInvoiceId(newInvoiceId);
        cardCost.setOrderCardId(relCardId);
        cardCost.setSourceOrderId(sourceOrderId);
        cardCost.setCostId(sourceCost.getCostId());
        cardCost.setCostName(fit(sourceCost.getCostName(), 128));
        cardCost.setCostEnName(fit(sourceCost.getCostEnName(), 128));
        cardCost.setCostAmount(sourceCost.getCostAmount());
        cardCost.setCurrencyId(sourceCost.getCurrencyId());
        cardCost.setCurrencyName(fit(sourceCost.getCurrencyName(), 16));
        cardCost.setCostBaseCurrencyAmount(sourceCost.getBaseCurrencyCostAmount());
        cardCost.setSort(sort);
        cardCost.setOrgId(bak.getOrgId());
        cardCost.setTenantId(bak.getTenantId());
        return cardCost;
    }

    /**
     * 字符串按目标列长度截断（历史脏数据防超长中断迁移）
     */
    private String fit(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    /**
     * 老采购类型 → 新卡片采购类型名称：0 出口采购 1 内销采购 2 库存采购 3 其他采购 4 合并采购
     */
    private String mapPurchaseTypeName(Integer purchaseType) {
        if (purchaseType == null) {
            return null;
        }
        switch (purchaseType) {
            case 0:
                return "出口采购";
            case 1:
                return "内销采购";
            case 2:
                return "库存采购";
            case 3:
                return "其他采购";
            case 4:
                return "合并采购";
            default:
                return null;
        }
    }

    /**
     * 老源单类型（varchar）解析为整数，解析失败返回 null
     */
    private Integer parseOrderType(String sourceOrderType) {
        if (sourceOrderType == null || sourceOrderType.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(sourceOrderType.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String billedKey(Long invoiceId, Long relateOrderId) {
        return invoiceId + "_" + relateOrderId;
    }

    private <T> Map<Long, T> queryMap(List<T> list, Function<T, Long> keyGetter) {
        if (CollUtil.isEmpty(list)) {
            return Collections.emptyMap();
        }
        return list.stream().filter(item -> keyGetter.apply(item) != null)
                .collect(Collectors.toMap(keyGetter, Function.identity(), (a, b) -> a));
    }

    private <T> Map<Long, List<T>> queryListMap(List<T> list, Function<T, Long> keyGetter) {
        if (CollUtil.isEmpty(list)) {
            return Collections.emptyMap();
        }
        return list.stream().filter(item -> keyGetter.apply(item) != null)
                .collect(Collectors.groupingBy(keyGetter));
    }

    private <T> void saveInBatches(List<T> dataList, Function<List<T>, Boolean> batchSaver) {
        if (CollUtil.isEmpty(dataList)) {
            return;
        }
        for (List<T> batch : CollUtil.split(dataList, BATCH_SIZE)) {
            batchSaver.apply(batch);
        }
    }
}
