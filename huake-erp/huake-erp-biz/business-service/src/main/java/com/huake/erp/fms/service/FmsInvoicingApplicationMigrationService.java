package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.entity.BizCost;
import com.huake.erp.fms.dao.FmsInvoicingApplicationMigrationMapper;
import com.huake.erp.fms.entity.FmsInvoicingApplication;
import com.huake.erp.fms.entity.FmsInvoicingApplicationCardCost;
import com.huake.erp.fms.entity.FmsInvoicingApplicationCardProduct;
import com.huake.erp.fms.entity.FmsInvoicingApplicationRelationOrderCard;
import com.huake.erp.fms.vo.migration.FmsInvoicingApplicationInfoVo;
import com.huake.erp.fms.vo.migration.FmsInvoicingApplicationMigrationBakVo;
import com.huake.erp.fms.vo.migration.FmsInvoicingApplicationOrderVo;
import com.huake.erp.fms.vo.migration.FmsInvoicingApplicationSourceOrderVo;
import com.huake.erp.fms.vo.migration.FmsInvoicingApplicationSourceProductVo;
import com.huake.erp.fms.vo.resp.FmsInvoicingApplicationMigrationRespVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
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
 * 开票申请单历史数据迁移服务
 * <p>数据源：备份表 fms_invoicing_application_bak_20260819（老主表）+ fms_invoicing_info（老开票信息）+
 * fms_invoicing_order（老关联订单行）（老库只读归档）。</p>
 * <p>迁移口径（迁移方案 V1.0 已确认决策）：老申请单 → 新申请单 1:1，老单据编号原值迁移作为映射键（不换号）；
 * 老「审核状态」→ 新「单据状态」（值域一致原值迁移，C2），老「单据状态」不迁移；制单人不迁移（C3）；
 * 老「开票金额」→ 新「申请开票总额」；开票信息区按新版本同名字段取数（C5），老「开票名称」→ 新「开票名称」；
 * 纳税人识别号直迁（C6）；收票电话置空；可收/已开票/未开票金额不迁移（C7）；
 * 老 1 条关联订单 → 新 1 张关联订单卡片，卡片产品/费用信息从源单（内销/出口订单）当前最新版本回填（C8）；
 * 开票明细不迁移、不生成任何开票明细行（V6 校验行数 = 0）。</p>
 * <p>幂等：落库前按老单据编号查询新表已有单据，已存在的跳过，可重复执行断点续传。</p>
 *
 * @author jiangzc
 * @since 2026-09-21
 */
@Slf4j
@Service
public class FmsInvoicingApplicationMigrationService {

    /**
     * 批量落库大小
     */
    private static final int BATCH_SIZE = 500;

    @Resource
    private FmsInvoicingApplicationMigrationMapper migrationMapper;

    @Resource
    private FmsInvoicingApplicationService fmsInvoicingApplicationService;

    @Resource
    private FmsInvoicingApplicationRelationOrderCardService fmsInvoicingApplicationRelationOrderCardService;

    @Resource
    private FmsInvoicingApplicationCardProductService fmsInvoicingApplicationCardProductService;

    @Resource
    private FmsInvoicingApplicationCardCostService fmsInvoicingApplicationCardCostService;

    /**
     * 清除历史数据迁移导入的数据（物理删除，按老单据编号映射键定位），清除后可重新执行 migrate
     */
    public BaseResult<String> cleanMigratedData() {
        // 自动发现备份表（按老编号映射键定位删除范围）
        String bakTable = migrationMapper.findLatestBakTable("fms_invoicing_application_bak_");
        if (bakTable == null) {
            return BaseResult.ofSuccess("未发现申请单备份表（fms_invoicing_application_bak_*），无可清理的迁移数据");
        }
        // 子表先于主表删除
        int cardDetailCount = migrationMapper.cleanMigratedApplicationInvoiceCardDetails(bakTable);
        int cardCount = migrationMapper.cleanMigratedApplicationInvoiceCards(bakTable);
        int costCount = migrationMapper.cleanMigratedApplicationCardCosts(bakTable);
        int productCount = migrationMapper.cleanMigratedApplicationCardProducts(bakTable);
        int relationCardCount = migrationMapper.cleanMigratedApplicationRelationOrderCards(bakTable);
        int applicationCount = migrationMapper.cleanMigratedApplications(bakTable);
        log.info("清除开票申请单历史迁移数据完成（备份表={}）：申请单{}张、关联订单卡片{}个、产品{}行、费用{}行、开票明细卡片{}张、开票明细行{}行",
                bakTable, applicationCount, relationCardCount, productCount, costCount, cardCount, cardDetailCount);
        return BaseResult.ofSuccess(String.format(
                "清除完成（备份表=%s）：开票申请单%d张、关联订单卡片%d个、产品%d行、费用%d行、开票明细卡片%d张、开票明细行%d行",
                bakTable, applicationCount, relationCardCount, productCount, costCount, cardCount, cardDetailCount));
    }

    /**
     * 开票申请单历史数据迁移主流程：
     * 1.加载老主表（单据状态=未完成/执行中/已完成）、老开票信息、老关联订单行；
     * 2.批量加载源单（内销/出口订单）头、产品明细、费用明细及客户主数据；
     * 3.构建新表数据（老编号已存在新表的幂等跳过）：老 1 条关联订单 → 1 张关联订单卡片，
     *   卡片产品/费用从源单当前最新版本回填；开票明细不生成（V6 校验行数 = 0）；
     * 4.分批落库并返回统计（含差异 warnings，不中断迁移）。
     * <p>接口可重复执行：已迁移的老单据编号跳过，中断后重跑续传。</p>
     */
    public BaseResult<FmsInvoicingApplicationMigrationRespVo> migrate() {
        // ========== 0~2.自动发现备份表（跨环境兼容）、加载老数据与源单快照 ==========
        LoadedSource source = loadOldData();
        if (source == null) {
            FmsInvoicingApplicationMigrationRespVo empty = new FmsInvoicingApplicationMigrationRespVo();
            empty.setWarnings(Collections.singletonList("未发现申请单备份表（fms_invoicing_application_bak_*），无可迁移历史数据"));
            return BaseResult.ofSuccess(empty);
        }
        if (CollUtil.isEmpty(source.applications)) {
            FmsInvoicingApplicationMigrationRespVo empty = new FmsInvoicingApplicationMigrationRespVo();
            empty.setBakTableName(source.bakTable);
            empty.setBakTotal(0);
            empty.setWarnings(Collections.singletonList("备份表" + source.bakTable + "中无待迁移数据（状态=未完成/执行中/已完成）"));
            return BaseResult.ofSuccess(empty);
        }

        // ========== 3.构建新表数据（老编号已存在新表的幂等跳过）==========
        Set<String> existingCodes = new HashSet<>(migrationMapper.getExistingApplicationCodes());

        List<FmsInvoicingApplication> newApplications = new ArrayList<>();
        List<FmsInvoicingApplicationRelationOrderCard> relationCards = new ArrayList<>();
        List<FmsInvoicingApplicationCardProduct> cardProducts = new ArrayList<>();
        List<FmsInvoicingApplicationCardCost> cardCosts = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        int skippedCount = 0;
        int customerMismatchCount = 0;
        int missingSourceCount = 0;

        for (FmsInvoicingApplicationMigrationBakVo bak : source.applications) {
            if (existingCodes.contains(bak.getCode())) {
                skippedCount++;
                continue;
            }
            long newApplicationId = IdWorker.getId();
            FmsInvoicingApplicationInfoVo info = source.infoMap.get(bak.getApplicationId());
            // 客户匹配（V5）：以老客户编码匹配客户主数据，挂接新单客户 ID
            Long customerId = (Long) source.customerMap.get(bak.getOrgId() + "_" + bak.getCustomerCode());
            if (customerId == null) {
                customerMismatchCount++;
                warnings.add(String.format("老申请单[%s]客户编码[%s]未匹配到客户主数据，新单客户ID为空",
                        bak.getCode(), bak.getCustomerCode()));
            }
            List<FmsInvoicingApplicationOrderVo> relOrders = source.orderMap
                    .getOrDefault(bak.getApplicationId(), Collections.emptyList());
            if (CollUtil.isEmpty(relOrders)) {
                warnings.add(String.format("老申请单[%s]无关联订单行，仅迁移主表", bak.getCode()));
            }
            newApplications.add(buildApplication(bak, info, customerId, newApplicationId,
                    source.legacyInvoiceTypeDict, warnings));

            int cardSort = 0;
            for (FmsInvoicingApplicationOrderVo relOrder : relOrders) {
                // 源单订单头（内销/出口），都不存在则标记源单缺失（V7）
                FmsInvoicingApplicationSourceOrderVo sourceOrder = source.domesticOrderMap.get(relOrder.getOrderId());
                Integer sourceOrderType = BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue();
                if (sourceOrder == null) {
                    sourceOrder = source.exportOrderMap.get(relOrder.getOrderId());
                    sourceOrderType = sourceOrder != null ? BizSourceBillTypeEnum.EXPORT_ORDER.getValue() : sourceOrderType;
                }
                if (sourceOrder == null) {
                    missingSourceCount++;
                    warnings.add(String.format("老申请单[%s]关联订单[%s]的源单不存在，卡片订单金额/币别/本位币/制单人/版本未回填",
                            bak.getCode(), relOrder.getOrderCode()));
                }
                List<FmsInvoicingApplicationSourceProductVo> sourceProducts = sourceOrder != null
                        ? (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(sourceOrderType)
                        ? source.exportProductMap.getOrDefault(relOrder.getOrderId(), Collections.emptyList())
                        : source.domesticProductMap.getOrDefault(relOrder.getOrderId(), Collections.emptyList()))
                        : Collections.emptyList();
                List<BizCost> sourceCosts = sourceOrder != null
                        ? source.costMap.getOrDefault(relOrder.getOrderId(), Collections.emptyList())
                        : Collections.emptyList();

                // 关联订单卡片
                FmsInvoicingApplicationRelationOrderCard card = buildRelationCard(bak, relOrder, sourceOrder,
                        sourceOrderType, newApplicationId, cardSort, warnings);
                relationCards.add(card);

                // 卡片产品/费用快照（源单当前最新版本，C8）
                for (FmsInvoicingApplicationSourceProductVo sourceProduct : sourceProducts) {
                    cardProducts.add(buildCardProduct(sourceProduct, card, newApplicationId, cardProducts.size()));
                }
                for (BizCost sourceCost : sourceCosts) {
                    cardCosts.add(buildCardCost(sourceCost, card, newApplicationId, cardCosts.size()));
                }
                if (sourceOrder != null && CollUtil.isEmpty(sourceProducts)) {
                    warnings.add(String.format("老申请单[%s]关联订单[%s]的源单无产品明细行", bak.getCode(), relOrder.getOrderCode()));
                }
                cardSort++;
            }
        }

        // ========== 4.批量落库 + 统计 ==========
        saveInBatches(newApplications, fmsInvoicingApplicationService::saveBatch);
        saveInBatches(relationCards, fmsInvoicingApplicationRelationOrderCardService::saveBatch);
        saveInBatches(cardProducts, fmsInvoicingApplicationCardProductService::saveBatch);
        saveInBatches(cardCosts, fmsInvoicingApplicationCardCostService::saveBatch);

        FmsInvoicingApplicationMigrationRespVo respVo = new FmsInvoicingApplicationMigrationRespVo();
        respVo.setBakTableName(source.bakTable);
        respVo.setBakTotal(source.applications.size());
        respVo.setMigratedCount(source.applications.size() - skippedCount);
        respVo.setSkippedCount(skippedCount);
        respVo.setRelationCardCount(relationCards.size());
        respVo.setCardProductCount(cardProducts.size());
        respVo.setCardCostCount(cardCosts.size());
        respVo.setCustomerMismatchCount(customerMismatchCount);
        respVo.setMissingSourceCount(missingSourceCount);
        respVo.setWarnings(warnings);
        log.info("开票申请单历史数据迁移完成：老库{}张，迁移{}张，跳过{}张，卡片{}个，产品{}行，费用{}行，客户未匹配{}，源单缺失{}，警告{}条",
                source.applications.size(), respVo.getMigratedCount(), skippedCount, relationCards.size(),
                cardProducts.size(), cardCosts.size(), customerMismatchCount, missingSourceCount, warnings.size());
        return BaseResult.ofSuccess(respVo);
    }

    /**
     * 老数据装载结果（备份表名/老数据与源单快照/客户主数据）
     */
    private static class LoadedSource {
        private String bakTable;
        private boolean legacyInvoiceTypeDict;
        private List<FmsInvoicingApplicationMigrationBakVo> applications;
        private Map<Long, FmsInvoicingApplicationInfoVo> infoMap;
        private Map<Long, List<FmsInvoicingApplicationOrderVo>> orderMap;
        private Map<Long, FmsInvoicingApplicationSourceOrderVo> domesticOrderMap;
        private Map<Long, FmsInvoicingApplicationSourceOrderVo> exportOrderMap;
        private Map<Long, List<FmsInvoicingApplicationSourceProductVo>> domesticProductMap;
        private Map<Long, List<FmsInvoicingApplicationSourceProductVo>> exportProductMap;
        private Map<Long, List<BizCost>> costMap;
        private Map<String, Object> customerMap;
    }

    /**
     * 自动发现备份表并装载老数据与源单快照（备份表不存在时返回 null；
     * 各环境申请单老表列名一致，仅表名日期不同，按最新日期自动命中）
     */
    private LoadedSource loadOldData() {
        String bakTable = migrationMapper.findLatestBakTable("fms_invoicing_application_bak_");
        if (bakTable == null) {
            return null;
        }
        log.info("开票申请单迁移：备份表={}", bakTable);
        LoadedSource source = new LoadedSource();
        source.bakTable = bakTable;
        // 老发票类型值域探测：历史仅 0/1 两种票种 → 按老字典映射到新枚举（6 普通 / 5 专用）
        List<Integer> invoiceTypes = migrationMapper.getDistinctInvoiceTypes(bakTable);
        source.legacyInvoiceTypeDict = CollUtil.isNotEmpty(invoiceTypes)
                && invoiceTypes.stream().filter(Objects::nonNull).allMatch(t -> t == 0 || t == 1);
        log.info("开票申请单迁移：备份表发票类型值域={}，按老字典映射={}", invoiceTypes, source.legacyInvoiceTypeDict);
        source.applications = migrationMapper.getAllApplications(bakTable);
        if (CollUtil.isEmpty(source.applications)) {
            return source;
        }
        source.infoMap = queryMap(migrationMapper.getAllInvoicingInfos(),
                FmsInvoicingApplicationInfoVo::getApplicationId);
        List<FmsInvoicingApplicationOrderVo> allOrders = migrationMapper.getAllInvoicingOrders();
        // 老申请单 -> 关联订单行（按行主键升序，保持老单行号顺序）
        source.orderMap = allOrders.stream()
                .filter(o -> o.getApplicationId() != null)
                .collect(Collectors.groupingBy(FmsInvoicingApplicationOrderVo::getApplicationId));

        // 批量加载源单（内销/出口订单）及产品/费用明细、客户主数据
        List<Long> sourceOrderIds = allOrders.stream()
                .filter(o -> o.getOrderId() != null)
                .map(FmsInvoicingApplicationOrderVo::getOrderId).distinct().collect(Collectors.toList());
        source.domesticOrderMap = queryMap(
                migrationMapper.getDomesticOrdersByIds(sourceOrderIds), FmsInvoicingApplicationSourceOrderVo::getOrderId);
        source.exportOrderMap = queryMap(
                migrationMapper.getExportOrdersByIds(sourceOrderIds), FmsInvoicingApplicationSourceOrderVo::getOrderId);
        source.domesticProductMap = queryListMap(
                migrationMapper.getDomesticOrderProductsByIds(sourceOrderIds), FmsInvoicingApplicationSourceProductVo::getOrderId);
        source.exportProductMap = queryListMap(
                migrationMapper.getExportOrderProductsByIds(sourceOrderIds), FmsInvoicingApplicationSourceProductVo::getOrderId);
        source.costMap = queryListMap(
                migrationMapper.getSaleOrderCostsByIds(sourceOrderIds), BizCost::getBillId);
        // 客户主数据（V5）：key = orgId_customerCode
        List<String> customerCodes = source.applications.stream()
                .map(FmsInvoicingApplicationMigrationBakVo::getCustomerCode)
                .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        source.customerMap = new HashMap<>();
        for (Map<String, Object> row : migrationMapper.getCustomersByCodes(customerCodes)) {
            source.customerMap.put(row.get("orgId") + "_" + row.get("customerCode"), row.get("customerId"));
        }
        return source;
    }

    /**
     * 老发票类型 → 新发票类型（FmsInvoiceTypeEnum 1~7）：
     * 老字典（历史仅 0 增值税普通发票 / 1 增值税专用发票）→ 新枚举 6 增值税普通发票 / 5 增值税专用发票；
     * 空值置空并告警；其余值原值迁移并告警，请人工核对
     */
    private Integer mapInvoiceType(Integer oldInvoiceType, boolean legacyDict, String code, List<String> warnings) {
        if (oldInvoiceType == null) {
            warnings.add(String.format("老申请单[%s]发票类型为空，新单发票类型置空，需人工补充", code));
            return null;
        }
        if (!legacyDict) {
            return oldInvoiceType;
        }
        if (oldInvoiceType == 0) {
            return 6;
        }
        if (oldInvoiceType == 1) {
            return 5;
        }
        warnings.add(String.format("老申请单[%s]发票类型[%d]未在映射范围内，已按原值迁移，请人工核对枚举对齐", code, oldInvoiceType));
        return oldInvoiceType;
    }

    /**
     * 新申请单主表：头字段按方案映射；老「审核状态」→ 新「单据状态」（C2，值域一致原值迁移）；
     * 老「开票金额」→ 新「申请开票总额」；开票信息区按同名字段取数（C5）；收票电话置空
     */
    private FmsInvoicingApplication buildApplication(FmsInvoicingApplicationMigrationBakVo bak,
                                                     FmsInvoicingApplicationInfoVo info, Long customerId,
                                                     long newApplicationId, boolean legacyInvoiceTypeDict,
                                                     List<String> warnings) {
        FmsInvoicingApplication application = new FmsInvoicingApplication();
        application.setApplicationId(newApplicationId);
        // 老单据编号原值迁移（不换号），作为迁移映射键
        application.setCode(bak.getCode());
        application.setDocumentDate(bak.getDocumentDate());
        // C2：老「审核状态」→ 新「单据状态」（老单据状态字段不迁移）；值域一致原值迁移
        application.setFlowState(bak.getFlowState());
        if (bak.getFlowState() == null) {
            warnings.add(String.format("老申请单[%s]审核状态为空，新单单据状态置空", bak.getCode()));
        }
        // 发票票种映射：老字典（0 增值税普通发票 / 1 增值税专用发票）→ 新枚举（6 普通 / 5 专用）
        application.setInvoiceType(mapInvoiceType(bak.getInvoiceType(), legacyInvoiceTypeDict, bak.getCode(), warnings));
        // 客户：名称/编码原值迁移，客户ID按编码匹配客户主数据（V5）
        application.setCustomerId(customerId);
        application.setCustomerCode(bak.getCustomerCode());
        application.setCustomerName(bak.getCustomerName());
        application.setDeptId(bak.getDeptId());
        application.setDeptName(bak.getDeptName());
        // 老「开票金额」→ 新「申请开票总额」（V3 校验 = Σ卡片申请开票金额）
        application.setTotalInvoiceAmount(bak.getInvoicingAmount());
        application.setRemark(bak.getRemark());
        // 开票信息区（C5：按新版本同名字段取数；C4：老「开票名称」→ 新「开票名称」）
        if (info != null) {
            application.setBillingName(info.getBillingName());
            application.setTaxpayerNo(info.getTaxpayerNo());
            application.setDepositBankName(info.getBankName());
            application.setDepositBankAccount(info.getBankAccount());
            application.setBillingAddress(info.getBillingAddress());
            application.setContactPhone(info.getTelephone());
            application.setReceiveEmail(info.getInvoicingEmail());
        } else {
            warnings.add(String.format("老申请单[%s]无开票信息记录，开票信息区为空", bak.getCode()));
        }
        // 收票电话：老版本无，置空
        application.setReceivePhone(null);
        // 冻结/版本：迁移单均为正常态
        application.setOrderFreezeStatus(Boolean.FALSE);
        application.setVersion(0);
        // 组织/租户/审计字段沿用老数据（C3：制单人不作为业务字段迁移，仅保留审计归属）
        application.setOrgId(bak.getOrgId());
        application.setTenantId(bak.getTenantId());
        application.setCreateBy(bak.getCreateBy());
        application.setCreateName(bak.getCreateName());
        application.setCreateTime(bak.getCreateTime());
        return application;
    }

    /**
     * 关联订单卡片：老 1 条关联订单 → 新 1 张卡片；
     * 单据编号/单据类型/制单人/订单金额/订单币别原值迁移；
     * 本位币金额取源单、本位币别固定 CNY（系统本位币）；申请开票金额原值迁移；
     * 可收/已开票/未开票金额不迁移（C7）
     */
    private FmsInvoicingApplicationRelationOrderCard buildRelationCard(FmsInvoicingApplicationMigrationBakVo bak,
                                                                       FmsInvoicingApplicationOrderVo relOrder,
                                                                       FmsInvoicingApplicationSourceOrderVo sourceOrder,
                                                                       Integer sourceOrderType, long newApplicationId,
                                                                       int cardSort, List<String> warnings) {
        FmsInvoicingApplicationRelationOrderCard card = new FmsInvoicingApplicationRelationOrderCard();
        card.setId(IdWorker.getId());
        card.setApplicationId(newApplicationId);
        card.setSourceOrderId(relOrder.getOrderId());
        card.setSourceOrderNo(relOrder.getOrderCode());
        card.setSourceOrderType(sourceOrderType);
        card.setApplyInvoiceAmount(relOrder.getInvoicingAmount());
        card.setIsCancel(relOrder.getIsCancel() == null ? 0 : relOrder.getIsCancel());
        card.setIsSourceChanged(0);
        card.setIsSourceRevoke(0);
        card.setIsFreeze(Boolean.TRUE.equals(relOrder.getOrderFreezeStatus()) ? 1 : 0);
        card.setFreezeFrequency(Boolean.TRUE.equals(relOrder.getOrderFreezeStatus()) ? 1 : 0);
        card.setSort(cardSort);
        card.setOrgId(bak.getOrgId());
        card.setTenantId(bak.getTenantId());
        // 源单快照（订单金额/币别/本位币金额/制单人/版本取源单当前最新版本）
        if (sourceOrder != null) {
            card.setOrderAmount(sourceOrder.getTotalOrderAmount());
            card.setOrderCurrency(sourceOrder.getCurrencyType());
            card.setBaseCurrencyAmount(sourceOrder.getBaseCurrencyTotalOrderAmount());
            // 本位币别固定 CNY（系统本位币）
            card.setBaseCurrency("CNY");
            card.setSourceOrderVersion(sourceOrder.getVersion());
            card.setSourceCreatorId(sourceOrder.getSourceCreatorId());
            card.setSourceCreatorName(sourceOrder.getSourceCreatorName());
        }
        return card;
    }

    /**
     * 卡片产品快照（来源：源单产品明细，取源单当前最新版本 C8；
     * 产品型号/规格空则显示「—」由前端处理，此处保留原值）
     */
    private FmsInvoicingApplicationCardProduct buildCardProduct(FmsInvoicingApplicationSourceProductVo sourceProduct,
                                                                FmsInvoicingApplicationRelationOrderCard card,
                                                                long newApplicationId, int sort) {
        FmsInvoicingApplicationCardProduct cardProduct = new FmsInvoicingApplicationCardProduct();
        cardProduct.setId(IdWorker.getId());
        cardProduct.setApplicationId(newApplicationId);
        cardProduct.setOrderCardId(card.getId());
        cardProduct.setSourceOrderId(card.getSourceOrderId());
        cardProduct.setProductId(sourceProduct.getProductId());
        cardProduct.setPdCode(sourceProduct.getPdCode());
        cardProduct.setPdCnName(sourceProduct.getPdCnName());
        cardProduct.setPdEnName(sourceProduct.getPdEnName());
        cardProduct.setSpecsCnName(sourceProduct.getSpecsCnName());
        cardProduct.setSpecsEnName(sourceProduct.getSpecsEnName());
        cardProduct.setPdCnModel(sourceProduct.getPdCnModel());
        cardProduct.setPdEnModel(sourceProduct.getPdEnModel());
        cardProduct.setMeterUnitName(sourceProduct.getMeterUnitName());
        cardProduct.setMeterUnitSymbol(sourceProduct.getMeterUnitSymbol());
        cardProduct.setStandardCount(sourceProduct.getStandardCount());
        cardProduct.setGiveawayCount(sourceProduct.getGiveawayCount());
        cardProduct.setPdUnitPrice(sourceProduct.getPdUnitPrice());
        cardProduct.setPdAmount(sourceProduct.getPdAmount());
        cardProduct.setPdBaseCurrencyAmount(sourceProduct.getPdBaseCurrencyAmount());
        cardProduct.setSort(sort);
        cardProduct.setOrgId(card.getOrgId());
        cardProduct.setTenantId(card.getTenantId());
        return cardProduct;
    }

    /**
     * 卡片费用快照（来源：源单费用明细，含负数费用按现行开票规则处理，不丢弃）
     */
    private FmsInvoicingApplicationCardCost buildCardCost(BizCost sourceCost,
                                                          FmsInvoicingApplicationRelationOrderCard card,
                                                          long newApplicationId, int sort) {
        FmsInvoicingApplicationCardCost cardCost = new FmsInvoicingApplicationCardCost();
        cardCost.setId(IdWorker.getId());
        cardCost.setApplicationId(newApplicationId);
        cardCost.setOrderCardId(card.getId());
        cardCost.setSourceOrderId(card.getSourceOrderId());
        cardCost.setCostId(sourceCost.getCostId());
        cardCost.setCostName(sourceCost.getCostName());
        cardCost.setCostEnName(sourceCost.getCostEnName());
        cardCost.setCostAmount(sourceCost.getCostAmount());
        cardCost.setCurrencyId(sourceCost.getCurrencyId());
        cardCost.setCurrencyName(sourceCost.getCurrencyName());
        cardCost.setCostBaseCurrencyAmount(sourceCost.getBaseCurrencyCostAmount());
        cardCost.setSort(sort);
        cardCost.setOrgId(card.getOrgId());
        cardCost.setTenantId(card.getTenantId());
        return cardCost;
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
