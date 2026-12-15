package com.huake.erp.fms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.NumberUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.enums.BizPdSupplyEnum;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.business.vo.resp.supply.BizSupplyPdList;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsReconciliationStatisticsMapper;
import com.huake.erp.fms.vo.req.FmsInvReconciliationStatisticsReqVo;
import com.huake.erp.fms.vo.req.FmsInventoryReconciliationBuildStatusReqVo;
import com.huake.erp.fms.vo.req.FmsInventoryReconciliationPrepareReqVo;
import com.huake.erp.fms.vo.req.FmsInventoryReconciliationReqVo;
import com.huake.erp.fms.vo.resp.FmsInvReconciliationStatisticsListVo;
import com.huake.erp.fms.vo.resp.FmsInvReconciliationStatisticsRespVo;
import com.huake.erp.fms.vo.resp.FmsInventoryReconciliationBuildRespVo;
import com.huake.erp.fms.vo.resp.FmsOutboundReconciliationStatisticsListVo;
import com.huake.erp.fms.vo.resp.FmsOutboundReconciliationStatisticsPageVo;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.business.util.ReconciliationExportTemplateUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.system.util.DecimalFormatUtil;
import com.huake.erp.system.util.SystemConfigCache;
import com.huake.erp.user.util.ExcelUtil;
import com.huake.erp.user.util.JHCellMergeHandler;
import com.huake.erp.user.vo.resp.SysDecimalRespVo;
import com.huake.erp.wms.api.dto.ActualShipmentBatchQueryReqDto;
import com.huake.erp.wms.api.dto.ActualShipmentQueryItemDto;
import com.huake.erp.wms.api.dto.ActualShipmentRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.entity.WmsInventoryCostSettlement;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.service.inv.WmsInventoryCostSettlementService;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.jetbrains.annotations.NotNull;
import org.springframework.core.io.ClassPathResource;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.setBigDecimalScale;

/**
 * 对账业务
 *
 * @author kimi
 * @since 2024-04-16
 **/
@Service
@Slf4j
public class FmsReconciliationStatisticsService {

    @Resource
    private FmsInventoryReconciliationBuildService inventoryReconciliationBuildService;

    @Resource
    private FmsInventoryReconciliationQueryService inventoryReconciliationQueryService;
    // 核心常量：每批处理2000条
    private static final int BATCH_SIZE = NumberConstants.TWO_THOUSAND;
    private static final int COST_METHOD_MWAM = 0;
    private static final int COST_SCOPE_PUBLIC = 0;
    private static final int SETTLEMENT_TYPE_OUTBOUND = 1;
    private static final int SETTLEMENT_STATUS_COMPLETED = 2;
    private static final int SELECTED_FLAG_YES = 1;
    private static final int WMS_QUERY_BATCH_SIZE = 500;
    @Resource(name = "threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private BizSupplyPlanService supplyPlanService;
    @Resource
    private FmsReconciliationStatisticsMapper statisticsMapper;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsInventoryCostSettlementService wmsInventoryCostSettlementService;

    private static void buildReconciliationStatisticsListResult(List<FmsOutboundReconciliationStatisticsListVo> result,
                                                                FmsOutboundReconciliationStatisticsPageVo r,
                                                                FmsOutboundReconciliationStatisticsPageVo.FmsSalePdListVo p) {
        List<FmsOutboundReconciliationStatisticsPageVo.FmsOutboundOrderInfoVo> outboundInfos = p.getOutboundInfos();
        List<FmsOutboundReconciliationStatisticsPageVo.FmsSupplyInfoVo> supplyInfos = p.getSupplyInfos();
        // 没有供货的产品
        if (CollUtil.isEmpty(supplyInfos)) {
            FmsOutboundReconciliationStatisticsListVo statisticsListVo = new FmsOutboundReconciliationStatisticsListVo();
            BeanUtil.copyProperties(r, statisticsListVo);
            BeanUtil.copyProperties(p, statisticsListVo);
            result.add(statisticsListVo);
            return;
        }
        // 未出库的产品
        if (CollUtil.isEmpty(outboundInfos)) {
            supplyInfos.forEach(s -> {
                FmsOutboundReconciliationStatisticsListVo statisticsListVo = new FmsOutboundReconciliationStatisticsListVo();
                BeanUtil.copyProperties(r, statisticsListVo);
                BeanUtil.copyProperties(p, statisticsListVo);
                BeanUtil.copyProperties(s, statisticsListVo);
                result.add(statisticsListVo);
            });
            return;
        }
        // 仅有1条供货记录
        FmsOutboundReconciliationStatisticsPageVo.FmsSupplyInfoVo fmsSupplyInfoVo = supplyInfos.get(0);
        int supplySize = supplyInfos.size();
        if (supplySize == 1) {
            CollUtil.sort(outboundInfos, Comparator.comparing(FmsOutboundReconciliationStatisticsPageVo.FmsOutboundOrderInfoVo::getOutboundId).reversed());
            outboundInfos.forEach(o -> {
                FmsOutboundReconciliationStatisticsListVo statisticsListVo = new FmsOutboundReconciliationStatisticsListVo();
                BeanUtil.copyProperties(r, statisticsListVo);
                BeanUtil.copyProperties(p, statisticsListVo);
                BeanUtil.copyProperties(fmsSupplyInfoVo, statisticsListVo);
                BeanUtil.copyProperties(o, statisticsListVo);
                result.add(statisticsListVo);
            });
            return;
        }
        // 多条供货记录
        int outboundSize = outboundInfos.size();
        int rowNum = NumberUtil.multiple(outboundSize, supplySize);
        for (int i = 0; i < rowNum / outboundSize - 1; i++) {
            outboundInfos.addAll(BeanUtil.copyToList(outboundInfos, FmsOutboundReconciliationStatisticsPageVo.FmsOutboundOrderInfoVo.class));
        }
        CollUtil.sort(outboundInfos, Comparator
                .comparing(FmsOutboundReconciliationStatisticsPageVo.FmsOutboundOrderInfoVo::getShippingDate).reversed()
                .thenComparing(FmsOutboundReconciliationStatisticsPageVo.FmsOutboundOrderInfoVo::getOutboundId));
        for (int i = 0; i < rowNum / supplySize - 1; i++) {
            supplyInfos.addAll(BeanUtil.copyToList(supplyInfos, FmsOutboundReconciliationStatisticsPageVo.FmsSupplyInfoVo.class));
        }
        CollUtil.sort(supplyInfos, Comparator.comparing(FmsOutboundReconciliationStatisticsPageVo.FmsSupplyInfoVo::getSupplyType));
        for (int i = 0; i < rowNum; i++) {
            FmsOutboundReconciliationStatisticsListVo statisticsListVo = new FmsOutboundReconciliationStatisticsListVo();
            BeanUtil.copyProperties(r, statisticsListVo);
            BeanUtil.copyProperties(supplyInfos.get(i), statisticsListVo);
            BeanUtil.copyProperties(outboundInfos.get(i), statisticsListVo);
            result.add(statisticsListVo);
        }
    }

    private void buildPdInfo(Map<String, BigDecimal> supplyPriceMap, Map<String, BigDecimal> invPdEntryPriceMap,
                             Map<String, List<FmsOutboundReconciliationStatisticsPageVo.FmsSupplyInfoVo>> supplyMap,
                             Map<String, List<FmsOutboundReconciliationStatisticsPageVo.FmsOutboundOrderInfoVo>> outboundMap,
                             List<FmsOutboundReconciliationStatisticsPageVo.FmsSalePdListVo> pdInfos,
                             Map<String, List<BizSupplyPdList>> pdStockUpMap, SysDecimalRespVo config, Locale locale) {
        pdInfos.forEach(pdInfo -> {
            pdInfo.setPdUnitPrice(setBigDecimalScale(pdInfo.getPdUnitPrice(), config));
            String groupSalePdKey = pdInfo.getGroupSalePd();
            List<BizSupplyPdList> bizSupplyPdLists = pdStockUpMap.get(groupSalePdKey);
            if (CollUtil.isEmpty(bizSupplyPdLists)) {
                return;
            }
            //出库信息
            if (outboundMap.containsKey(groupSalePdKey)) {
                List<FmsOutboundReconciliationStatisticsPageVo.FmsOutboundOrderInfoVo> outboundInfos = outboundMap.get(groupSalePdKey);
                outboundInfos.forEach(outboundInfo -> {
                    outboundInfo.setOutboundCost(setBigDecimalScale(outboundInfo.getOutboundCost(), config));
                    outboundInfo.setOutboundUnitPrice(setBigDecimalScale(outboundInfo.getOutboundUnitPrice(), config));
                });
                pdInfo.setOutboundInfos(outboundInfos);
            } else {
                pdInfo.setOutboundInfos(CollUtil.newArrayList());
            }
            BigDecimal inventoryQuantity = bizSupplyPdLists.stream()
                    .filter(item -> BizPdStockUpEnum.EXIST_REPERTORY_TYPE.contains(item.getStockUp()))
                    .map(BizSupplyPdList::getLockQuantity)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            List<FmsOutboundReconciliationStatisticsPageVo.FmsSupplyInfoVo> supplyInfos = new ArrayList<>(2);
            //含有库存的备货方式，多一条库存订单
            if (CollUtil.isNotEmpty(CollUtil.intersection(BizPdStockUpEnum.EXIST_REPERTORY_TYPE,
                    bizSupplyPdLists.stream().map(BizSupplyPdList::getStockUp).toList()))) {
                FmsOutboundReconciliationStatisticsPageVo.FmsSupplyInfoVo fmsSupplyInfoVo = new FmsOutboundReconciliationStatisticsPageVo.FmsSupplyInfoVo();
                fmsSupplyInfoVo.setSupplyId(0L);
                fmsSupplyInfoVo.setSupplyType(BizPdSupplyEnum.REPERTORY.getStockUp());
                fmsSupplyInfoVo.setSupplyTypeStr(i18nConverter.convertConstant(BizPdSupplyEnum.REPERTORY.getI18nKey(), locale));
                fmsSupplyInfoVo.setSupplyCount(inventoryQuantity);
                fmsSupplyInfoVo.setSupplyCode(StrPool.SLASH);
                BigDecimal inventoryUnitPrice = invPdEntryPriceMap.get(groupSalePdKey);
                if (inventoryUnitPrice != null) {
                    fmsSupplyInfoVo.setSupplyUnitPrice(setBigDecimalScale(inventoryUnitPrice, config));
                    BigDecimal supplyAmount = AmountUtil.multiplySevenPlaces(inventoryUnitPrice, inventoryQuantity);
                    fmsSupplyInfoVo.setSupplyAmount(setBigDecimalScale(supplyAmount, config));
                }
                supplyInfos.add(fmsSupplyInfoVo);
            }
            //已经提交供货合同的，多一条供货订单
            if (supplyMap.containsKey(groupSalePdKey)) {
                List<FmsOutboundReconciliationStatisticsPageVo.FmsSupplyInfoVo> supplyInfoVos = supplyMap.get(groupSalePdKey);
                supplyInfoVos.forEach(supplyInfo -> {
                    supplyInfo.setSupplyTypeStr(i18nConverter.convertConstant(BizPdSupplyEnum.getI18nKeyByType(supplyInfo.getSupplyType()), locale));
                    if (supplyPriceMap.containsKey(supplyInfo.groupSupplyPd())) {
                        supplyInfo.setSupplyUnitPrice(setBigDecimalScale(supplyPriceMap.get(supplyInfo.groupSupplyPd()), config));
                        BigDecimal supplyAmount = AmountUtil.multiplySevenPlaces(supplyInfo.getSupplyUnitPrice(), supplyInfo.getSupplyCount());
                        supplyInfo.setSupplyAmount(setBigDecimalScale(supplyAmount, config));
                    } else {
                        BigDecimal supplyUnitPrice = AmountUtil.divideSevenPlaces(supplyInfo.getSupplyAmount(), supplyInfo.getSupplyCount());
                        supplyInfo.setSupplyUnitPrice(setBigDecimalScale(supplyUnitPrice, config));
                    }
                    supplyInfos.add(supplyInfo);
                });
            }
            pdInfo.setSupplyInfos(supplyInfos);
        });
    }

    public Page<FmsOutboundReconciliationStatisticsPageVo> outboundReconciliationResp(FmsInvReconciliationStatisticsReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        reqVo.setOrgId(orgId);
        Page<FmsOutboundReconciliationStatisticsPageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        //查询满足条件的销售订单id
        RecordTimeUtil.task("出库对账task");
        RecordTimeUtil.start("查询销售订单");
        Page<Long> saleIdPage = statisticsMapper.queryObdSaleIds(reqVo, page);
        RecordTimeUtil.stop();
        List<Long> saleIds = saleIdPage.getRecords();
        if (CollUtil.isEmpty(saleIds)) {
            return page;
        }
        List<FmsOutboundReconciliationStatisticsPageVo> saleInfos = queryStatisticsList(saleIds, user);
        page.setRecords(saleInfos);
        page.setTotal(saleIdPage.getTotal());
        page.setPages(saleIdPage.getPages());
        page.setCurrent(saleIdPage.getCurrent());
        page.setSize(saleIdPage.getSize());
        RecordTimeUtil.printAndClear();
        return page;
    }

    public List<FmsOutboundReconciliationStatisticsListVo> outboundReconciliationList(FmsInvReconciliationStatisticsReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        reqVo.setOrgId(orgId);
        //查询满足条件的销售订单id
        RecordTimeUtil.task("出库对账导出task");
        RecordTimeUtil.start("查询销售订单");
        List<Long> saleIds = statisticsMapper.queryObdSaleIds(reqVo);
        RecordTimeUtil.stop();
        if (CollUtil.isEmpty(saleIds)) {
            return CollUtil.newArrayList();
        }
        List<FmsOutboundReconciliationStatisticsListVo> result = new ArrayList<>();
        List<FmsOutboundReconciliationStatisticsPageVo> saleInfos = queryStatisticsList(saleIds, user);
        if (CollUtil.isEmpty(saleInfos)) {
            return CollUtil.newArrayList();
        }
        saleInfos.forEach(r -> r.getPdInfos().forEach(p -> buildReconciliationStatisticsListResult(result, r, p)));
        RecordTimeUtil.printAndClear();
        return result;
    }

    @NotNull
    private List<FmsOutboundReconciliationStatisticsPageVo> queryStatisticsList(List<Long> saleIds, SecurityUserInfo user) {
        RecordTimeUtil.start("select saleInfos pdStockUp supplyInfo outboundInfo queryPublicInventoryPrice supplyPriceMap");
        Locale locale = UserLocaleContextHolder.getLocale();
        //查询销售订单信息
        // 1.1 查询销售订单主信息（核心主数据）
        CompletableFuture<List<FmsOutboundReconciliationStatisticsPageVo>> saleInfosFuture = CompletableFuture.supplyAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                List<FmsOutboundReconciliationStatisticsPageVo> pageVos = statisticsMapper.querySaleInfos(saleIds);
                if (CollUtil.isNotEmpty(pageVos)) {
                    pageVos.forEach(p -> p.setSaleTypeStr(i18nConverter.convertConstant(p.getSaleType(), locale)));
                }
                return pageVos;
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }, threadPoolTaskExecutor);
        // 1.2 查询销售订单采购合同（无依赖，并行）
        CompletableFuture<Map<String, List<BizSupplyPdList>>> pdStockUpMapFuture = CompletableFuture.supplyAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                return supplyPlanService.selectPdStockUpBySaleIds(saleIds);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }, threadPoolTaskExecutor);
        // 1.3 查询供货信息（无依赖，并行）
        CompletableFuture<List<FmsOutboundReconciliationStatisticsPageVo.FmsSalePdListVo>> supplyListVosFuture = CompletableFuture.supplyAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                return statisticsMapper.querySupplyInfoBySaleIds(saleIds, user.getOrgId());
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }, threadPoolTaskExecutor);
        // 1.4 查询出库信息（无依赖，并行）
        CompletableFuture<List<FmsOutboundReconciliationStatisticsPageVo.FmsSalePdListVo>> outboundInfosFuture = CompletableFuture.supplyAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                return statisticsMapper.queryOutboundInfoBySaleIds(saleIds);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }, threadPoolTaskExecutor);
        // 1.5 查询库存冻结入库记录（无依赖，并行）
        // ========== 步骤2：等待并行查询完成 ==========
        CompletableFuture<Void> allFuture = CompletableFuture.allOf(saleInfosFuture, pdStockUpMapFuture,
                supplyListVosFuture, outboundInfosFuture);
        allFuture.join();
        // ========== 步骤3：获取所有异步任务结果（此时任务已完成，join()无阻塞） ==========
        List<FmsOutboundReconciliationStatisticsPageVo> saleInfos = saleInfosFuture.join();
        Map<String, List<BizSupplyPdList>> pdStockUpMap = pdStockUpMapFuture.join();
        Map<String, BigDecimal> supplyPriceMap = new HashMap<>();
        List<FmsOutboundReconciliationStatisticsPageVo.FmsSalePdListVo> outboundInfos = outboundInfosFuture.join();
        List<FmsOutboundReconciliationStatisticsPageVo.FmsSalePdListVo> supplyListVos = supplyListVosFuture.join();
        Map<String, BigDecimal> invPdEntryPriceMap = queryPublicInventoryPrice(saleInfos, user.getOrgId());
        RecordTimeUtil.stop();
        Map<String, List<FmsOutboundReconciliationStatisticsPageVo.FmsSupplyInfoVo>> supplyMap = supplyListVos.stream()
                .collect(Collectors.toMap(
                        FmsOutboundReconciliationStatisticsPageVo.FmsSalePdListVo::getGroupSalePd,
                        FmsOutboundReconciliationStatisticsPageVo.FmsSalePdListVo::getSupplyInfos,
                        (existing, replacement) -> {
                            existing.addAll(replacement);
                            return existing;
                        }
                ));
        Map<String, List<FmsOutboundReconciliationStatisticsPageVo.FmsOutboundOrderInfoVo>> outboundMap = outboundInfos.stream()
                .collect(Collectors.toMap(
                        FmsOutboundReconciliationStatisticsPageVo.FmsSalePdListVo::getGroupSalePd,
                        FmsOutboundReconciliationStatisticsPageVo.FmsSalePdListVo::getOutboundInfos,
                        (existing, replacement) -> {
                            existing.addAll(replacement);
                            return existing;
                        }
                ));
        //封装数据
        RecordTimeUtil.start("buildPdInfo");
        resultHandle(saleInfos, pdStockUpMap, supplyPriceMap, invPdEntryPriceMap, supplyMap, outboundMap, locale);
        RecordTimeUtil.stop();
        return saleInfos;
    }

    private void resultHandle(List<FmsOutboundReconciliationStatisticsPageVo> saleInfos,
                              Map<String, List<BizSupplyPdList>> pdStockUpMap,
                              Map<String, BigDecimal> supplyPriceMap,
                              Map<String, BigDecimal> invPdEntryPriceMap,
                              Map<String, List<FmsOutboundReconciliationStatisticsPageVo.FmsSupplyInfoVo>> supplyMap,
                              Map<String, List<FmsOutboundReconciliationStatisticsPageVo.FmsOutboundOrderInfoVo>> outboundMap,
                              Locale locale) {
        // 2. 按2000条切片拆分saleInfos
        List<List<FmsOutboundReconciliationStatisticsPageVo>> batchList = ListUtil.split(saleInfos, BATCH_SIZE);
        log.info("开始异步处理销售订单数据，共{}条，拆分为{}批，每批{}条",
                saleInfos.size(), batchList.size(), BATCH_SIZE);

        // 获取系统配置
        SysDecimalRespVo config = SystemConfigCache.getConfig(DecimalFormatUtil.AMOUNT_SETTING_KEY);  // 3. 为每个切片创建异步处理任务
        List<CompletableFuture<Void>> futureList = new ArrayList<>();
        // 组织本位币：本位币订单的外币金额列展示"/"
        final String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();
        // 1. 全局行号起始为1（符合业务习惯）
        int baseIndex = 1;
        for (int batchIndex = 0; batchIndex < batchList.size(); batchIndex++) {
            List<FmsOutboundReconciliationStatisticsPageVo> batch = batchList.get(batchIndex);
            // 关键：为当前批次分配「起始行号」（原子性获取，保证批次区间不重叠）
            // 1. 全局行号计数器（保证rowIndex唯一）
            int startIndex = baseIndex + batchIndex * BATCH_SIZE;
            final int batchStartIndex = startIndex;
            CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                        int currentIndex = batchStartIndex;  // 处理当前批次的每条数据
                        for (FmsOutboundReconciliationStatisticsPageVo saleInfo : batch) {
                            // ========== 原有业务逻辑 ==========
                            saleInfo.setSaleRmbAmount(setBigDecimalScale(saleInfo.getSaleRmbAmount(), config));
                            saleInfo.setSaleForeignAmount(setBigDecimalScale(saleInfo.getSaleForeignAmount(), config));
                            saleInfo.setSaleForeignAmountStr(saleInfo.getSaleForeignAmount().toString());
                            if (Objects.equals(saleInfo.getCurrencyName(), baseCurrency)) {
                                saleInfo.setSaleForeignAmount(BigDecimal.ZERO);
                                saleInfo.setSaleForeignAmountStr(StrPool.SLASH);
                            }
                            saleInfo.setRowIndex(currentIndex);
                            currentIndex++;
                            List<FmsOutboundReconciliationStatisticsPageVo.FmsSalePdListVo> pdInfos = saleInfo.getPdInfos();
                            if (CollUtil.isEmpty(pdInfos)) {
                                return;
                            }
                            // 调用原有buildPdInfo方法（映射表为只读，无线程安全问题）
                            buildPdInfo(supplyPriceMap, invPdEntryPriceMap, supplyMap, outboundMap, pdInfos, pdStockUpMap, config, locale);
                        }
                    }, threadPoolTaskExecutor)
                    // 单个批次任务异常兜底：避免单个批次失败导致整体中断
                    .exceptionally(e -> {
                        log.error("销售订单数据异步处理批次失败", e);
                        return null;
                    });
            futureList.add(future);
        }

        // 4. 等待所有批次处理完成（加超时控制，避免无限阻塞）
        CompletableFuture<Void> allDataFuture = CompletableFuture.allOf(futureList.toArray(new CompletableFuture[0]));
        allDataFuture.join();
    }

    @NotNull
    private Map<String, BigDecimal> queryPublicInventoryPrice(
            List<FmsOutboundReconciliationStatisticsPageVo> saleInfos, Long orgId) {
        if (CollUtil.isEmpty(saleInfos)) {
            return new HashMap<>();
        }
        List<ActualShipmentRespDto> facts = new ArrayList<>();
        for (List<FmsOutboundReconciliationStatisticsPageVo> batch : CollUtil.split(saleInfos, WMS_QUERY_BATCH_SIZE)) {
            ActualShipmentBatchQueryReqDto request = new ActualShipmentBatchQueryReqDto();
            request.setOrgId(orgId);
            request.setItems(batch.stream().map(this::buildShipmentQueryItem).toList());
            List<ActualShipmentRespDto> batchFacts = wmsInvRemoteQueryService.actualShipmentBatchQuery(request);
            if (CollUtil.isNotEmpty(batchFacts)) {
                facts.addAll(batchFacts);
            }
        }
        if (CollUtil.isEmpty(facts)) {
            return new HashMap<>();
        }
        List<String> settlementKeys = facts.stream().filter(this::isPublicPositiveShipment)
                .flatMap(fact -> wmsInventoryCostSettlementService.settlementOrderKeyCandidates(
                        fact.getOperationId(), fact.getCostFactKey()).stream()).distinct().toList();
        Map<String, WmsInventoryCostSettlement> settlements = wmsInventoryCostSettlementService
                .findCurrentByOrderKeys(settlementKeys).stream()
                .filter(this::isCompletedMwamPublicOutbound)
                .collect(Collectors.toMap(WmsInventoryCostSettlement::getSettlementOrderKey, item -> item,
                        (left, right) -> left));
        Map<String, BigDecimal> amountMap = new HashMap<>();
        Map<String, BigDecimal> quantityMap = new HashMap<>();
        Map<String, Boolean> completeMap = new HashMap<>();
        for (ActualShipmentRespDto fact : facts) {
            if (!isPublicPositiveShipment(fact)) {
                continue;
            }
            String groupKey = fact.getRequestKey() + fact.getPdId();
            WmsInventoryCostSettlement settlement = wmsInventoryCostSettlementService
                    .settlementOrderKeyCandidates(fact.getOperationId(), fact.getCostFactKey()).stream()
                    .map(settlements::get).filter(Objects::nonNull).findFirst().orElse(null);
            if (settlement == null) {
                completeMap.put(groupKey, false);
                continue;
            }
            if (settlement.getInventoryCostAmount() == null || settlement.getQuantity() == null
                    || fact.getQuantity() == null || settlement.getQuantity().compareTo(fact.getQuantity().abs()) != 0) {
                completeMap.put(groupKey, false);
                continue;
            }
            amountMap.merge(groupKey, settlement.getInventoryCostAmount(), BigDecimal::add);
            quantityMap.merge(groupKey, settlement.getQuantity(), BigDecimal::add);
            completeMap.putIfAbsent(groupKey, true);
        }
        Map<String, BigDecimal> result = new HashMap<>();
        amountMap.forEach((groupKey, amount) -> {
            if (!Boolean.FALSE.equals(completeMap.get(groupKey))) {
                BigDecimal quantity = quantityMap.get(groupKey);
                if (quantity != null && quantity.signum() > 0) {
                    result.put(groupKey, amount.divide(quantity, 7, RoundingMode.HALF_UP));
                }
            }
        });
        return result;
    }

    private ActualShipmentQueryItemDto buildShipmentQueryItem(
            FmsOutboundReconciliationStatisticsPageVo saleInfo) {
        ActualShipmentQueryItemDto item = new ActualShipmentQueryItemDto();
        item.setRequestKey(String.valueOf(saleInfo.getSaleId()));
        BusinessBillInfoDto sourceBill = new BusinessBillInfoDto();
        sourceBill.setBusinessBillType(saleInfo.getSaleType());
        sourceBill.setBusinessBillId(saleInfo.getSaleId());
        sourceBill.setBusinessBillCode(saleInfo.getSaleCode());
        sourceBill.setBusinessBillCreatorId(0L);
        item.setSourceBill(sourceBill);
        return item;
    }

    private boolean isPublicPositiveShipment(ActualShipmentRespDto fact) {
        return fact != null && Boolean.TRUE.equals(fact.getFound()) && Objects.equals(fact.getActionType(), 9)
                && Objects.equals(fact.getCostScopeType(), COST_SCOPE_PUBLIC);
    }

    private boolean isCompletedMwamPublicOutbound(WmsInventoryCostSettlement settlement) {
        return Objects.equals(settlement.getCostMethod(), COST_METHOD_MWAM)
                && Objects.equals(settlement.getCostScopeType(), COST_SCOPE_PUBLIC)
                && Objects.equals(settlement.getSettlementType(), SETTLEMENT_TYPE_OUTBOUND)
                && Objects.equals(settlement.getSelectedFlag(), SELECTED_FLAG_YES)
                && Objects.equals(settlement.getStatus(), SETTLEMENT_STATUS_COMPLETED);
    }


    public BaseResult<FmsInventoryReconciliationBuildRespVo> invReconciliationPrepare(
            FmsInventoryReconciliationPrepareReqVo reqVo) {
        return inventoryReconciliationBuildService.prepare(reqVo);
    }

    public FmsInventoryReconciliationBuildRespVo invReconciliationBuildStatus(
            FmsInventoryReconciliationBuildStatusReqVo reqVo) {
        if (reqVo == null || reqVo.getBuildId() == null) {
            throw new ServiceException(FmsErrorCode.INVENTORY_RECONCILIATION_BUILD_ID_REQUIRED);
        }
        return inventoryReconciliationBuildService.status(reqVo.getBuildId());
    }

    /**
     * 库存对账
     *
     * @param reqVo 请求数据
     * @return 库存对账
     */
    public BaseResult<FmsInvReconciliationStatisticsRespVo> invReconciliationTop(FmsInventoryReconciliationReqVo reqVo) {
        return inventoryReconciliationQueryService.summary(reqVo);
    }

    /**
     * 库存对账
     *
     * @param reqVo 请求数据
     * @return 库存对账
     */
    public BaseResult<Page<FmsInvReconciliationStatisticsListVo>> invReconciliation(FmsInventoryReconciliationReqVo reqVo) {
        return inventoryReconciliationQueryService.page(reqVo);
    }

    @SneakyThrows
    public BaseResult<Object> invReconciliationExport(FmsInventoryReconciliationReqVo reqVo,
                                                      HttpServletResponse response) {
        return inventoryReconciliationQueryService.export(reqVo, response);
    }

    public BaseResult<Page<FmsOutboundReconciliationStatisticsPageVo>> outboundReconciliation(FmsInvReconciliationStatisticsReqVo reqVo) {
        return BaseResult.ofSuccess(outboundReconciliationResp(reqVo));
    }

    /**
     * 导出出库对账，销售本位币金额表头随组织配置显示实际币别代码。
     *
     * @param reqVo 查询条件
     * @param response 导出响应
     * @return 导出结果
     */
    @SneakyThrows
    public BaseResult<Object> outboundReconciliationExport(FmsInvReconciliationStatisticsReqVo reqVo, HttpServletResponse response) {
        // 1. 读取组织本位币并按原查询范围组装报表。
        String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();
        log.info("出库对账导出开始，baseCurrency = {}", baseCurrency);
        if (reqVo.getStartTime() == null || reqVo.getEndTime() == null) {
            reqVo.setStartTime(DateUtil.offsetMonth(new Date(), -12));
            reqVo.setEndTime(new Date());
        }
        ExcelUtil.setMetaData(response);
        //报表信息
        List<FmsOutboundReconciliationStatisticsListVo> records = outboundReconciliationList(reqVo);
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofFail(CommonErrorCode.THERE_IS_NO_DATA_AVAILABLE_FOR_EXPORT_TEMPORARILY);
        }
        //内容策略
        WriteCellStyle headWriteCellStyle = new WriteCellStyle();
        WriteCellStyle contentWriteCellStyle = new WriteCellStyle();
        //设置 水平居中
        contentWriteCellStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
        //设置 垂直居中
        contentWriteCellStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        HorizontalCellStyleStrategy horizontalCellStyleStrategy = new HorizontalCellStyleStrategy(headWriteCellStyle, contentWriteCellStyle);
        // 2. 仅替换本位币表头，金额沿用订单已保存的本位币金额。
        ClassPathResource resource = new ClassPathResource("templates/outboundReconciliationStatisticsExportExcel.xlsx");
        try (InputStream template = ReconciliationExportTemplateUtil.withBaseCurrency(resource.getInputStream(), baseCurrency)) {
            ExcelWriter excelWriter = EasyExcelFactory.write(response.getOutputStream())
                    .registerWriteHandler(horizontalCellStyleStrategy)
                    .registerWriteHandler(new JHCellMergeHandler(0, FmsOutboundReconciliationStatisticsListVo.class))
                    .withTemplate(template)
                    .excelType(ExcelTypeEnum.XLSX)
                    .build();
            ExcelUtil.writeSheet(excelWriter, NumberConstants.ZERO, NumberConstants.ZERO, records);
            ExcelUtil.close(excelWriter, response);
        }
        log.info("出库对账导出完成，rowCount = {}，baseCurrency = {}", records.size(), baseCurrency);
        return BaseResult.ofSuccess(records);
    }
}
