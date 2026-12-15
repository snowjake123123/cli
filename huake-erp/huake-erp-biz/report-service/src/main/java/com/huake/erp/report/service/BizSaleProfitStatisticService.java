package com.huake.erp.report.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.vo.req.BizSaleProfitStatisticPageReq;
import com.huake.erp.business.vo.req.BizSaleProfitStatisticSumReq;
import com.huake.erp.business.vo.resp.BizClaimAndArrivesInfosForSaleProfitDTO;
import com.huake.erp.business.vo.resp.BizInventoryInfosForSaleProfitDTO;
import com.huake.erp.business.vo.resp.BizProductionInfosForSaleProfitDTO;
import com.huake.erp.business.vo.resp.BizPurchaseInfosForSaleProfitDTO;
import com.huake.erp.business.vo.resp.BizRefundApplyInfosForSaleProfitDTO;
import com.huake.erp.business.vo.resp.BizSettlementInfosForSaleProfitDTO;
import com.huake.erp.business.vo.resp.report.BizSaleProfitStatisticData;
import com.huake.erp.business.vo.resp.report.BizSaleProfitStatisticExportVo;
import com.huake.erp.business.vo.resp.report.BizSaleProfitStatisticPageResp;
import com.huake.erp.business.vo.resp.report.BizSaleProfitStatisticSaleInfoResp;
import com.huake.erp.business.vo.resp.report.BizSaleProfitStatisticSumResp;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.entity.FmsPaymentBillBase;
import com.huake.erp.fms.service.FmsCollectionClaimService;
import com.huake.erp.fms.service.FmsCollectionService;
import com.huake.erp.fms.service.FmsExpenseApplyService;
import com.huake.erp.fms.service.FmsPaymentApplyBillService;
import com.huake.erp.fms.service.FmsPaymentBillBaseService;
import com.huake.erp.fms.service.FmsRefundApplyBillService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.report.dao.BizSaleProfitStatisticMapper;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.OrgBaseCurrencyService;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.system.service.SysExchangeRateService.CrossRateDetail;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.util.ExcelUtil;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsOutboundDeliveryBaseService;
import com.huake.erp.wms.service.WmsSettlementBaseService;
import com.huake.erp.wms.service.inv.SaleOutboundCostQueryService;
import com.huake.erp.wms.vo.resp.WmsSaleOutboundCostRowVo;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.BeanUtils;
import org.springframework.core.io.ClassPathResource;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;
import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormatForPrint;

/**
 * 销售订单利润的本位币金额取数、计算与导出。
 *
 * @author jiangzc
 * @since 2024-10-30
 */
@Service
@Slf4j
public class BizSaleProfitStatisticService {

    @Resource
    private BizSaleProfitStatisticMapper saleProfitStatisticMapper;

    @Resource
    private BizPurchaseOrderService purchaseOrderService;

    @Resource
    private BizProductionOrderBaseService productionOrderBaseService;

    @Resource
    private WmsSettlementBaseService settlementBaseService;

    @Resource
    private FmsRefundApplyBillService refundApplyBillService;

    @Resource
    private FmsPaymentApplyBillService paymentApplyBillService;

    @Resource
    private FmsExpenseApplyService expenseApplyService;

    @Resource
    private FmsCollectionClaimService collectionClaimService;

    @Resource
    private SysExchangeRateService exchangeRateService;

    @Resource
    private OrgBaseCurrencyService orgBaseCurrencyService;

    @Resource
    private WmsOutboundDeliveryBaseService wmsOutboundDeliveryBaseService;

    @Resource
    private FmsCollectionService fmsCollectionService;

    @Resource
    private FmsPaymentBillBaseService fmsPaymentBillBaseService;

    @Resource
    private WmsOrderTraceService orderTraceService;

    @Resource
    private SaleOutboundCostQueryService saleOutboundCostQueryService;

    @Resource
    private SysUserService sysUserService;

    @Resource(name = "threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 查询权限范围内销售订单的本位币利润分页。
     *
     * @param request 分页及筛选条件
     * @return 销售利润分页
     */
    public BaseResult<Page<BizSaleProfitStatisticPageResp>> getSaleProfitOperationStatistic(BizSaleProfitStatisticPageReq request) {
        log.debug("查询销售利润分页，pageNum = {}，pageSize = {}", request.getPageNum(), request.getPageSize());
        String baseCurrency = orgBaseCurrencyService.getCurrentOrgBaseCurrency();
        // 根据条件筛选权限范围内可见的内销订单及出口订单
        Page<BizSaleProfitStatisticPageResp> result = new Page<>(request.getPageNum(), request.getPageSize());
        if (paramPreHandler(request))  {
            return BaseResult.ofSuccess(result);
        }

        // 查询销售订单列表
        Page<BizSaleProfitStatisticSaleInfoResp> reqPage = new Page<>(request.getPageNum(), request.getPageSize());
        Page<BizSaleProfitStatisticSaleInfoResp> respPage = saleProfitStatisticMapper.accessibleSaleInfoPage(request, reqPage);
        List<BizSaleProfitStatisticSaleInfoResp> saleInfos = respPage.getRecords();
        if (CollUtil.isEmpty(saleInfos)) {
            return BaseResult.ofSuccess(result);
        }

        // 复制分页等信息
        BeanUtils.copyProperties(respPage, result);

        // 通过不同线程查询不同模块的数据，可参考SupplyChainReportStatisticService.threadOne  threadTwo  threadThree等逻辑
        List<BizSaleProfitStatisticPageResp> resultDatas = getBizSaleProfitStatisticPageResps(saleInfos, baseCurrency);
        result.setRecords(resultDatas);
        log.debug("销售利润分页计算完成，size = {}", resultDatas.size());
        return BaseResult.ofSuccess(result);
    }

    private boolean paramPreHandler(BizSaleProfitStatisticPageReq request) {
        if (ObjectUtil.isNotNull(request.getStartTime())) {
            request.setStartTime(DateUtil.beginOfDay(request.getStartTime()));
        }
        if (ObjectUtil.isNotNull(request.getEndTime())) {
            request.setEndTime(DateUtil.endOfDay(request.getEndTime()));
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        request.setOrgId(orgId);
        // 根据日期控件类型，获取对应的销售订单列表
        if (request.getTimeSearchType() == null) {
            request.setTimeSearchType(0);
        }

        if (request.getTimeSearchType() == 1) {
            // 出库日期：则有已完成 销售出库单且出运日期在相应时间段内销售订单（执行中、已完成、作废中、关闭中）
            Map<Integer, List<Long>> saleOrderIdsByOutboundDate = wmsOutboundDeliveryBaseService.getSaleOrderIdsByOutboundDate(request.getStartTime(), request.getEndTime(), request.getOrgId());
            if (CollUtil.isNotEmpty(saleOrderIdsByOutboundDate)) {
                List<Long> domesticOrderIds = saleOrderIdsByOutboundDate.get(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
                if (CollUtil.isNotEmpty(domesticOrderIds)) {
                    request.setSelectedDomesticOrderIds(domesticOrderIds);
                }
                List<Long> exportOrderIds = saleOrderIdsByOutboundDate.get(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                if (CollUtil.isNotEmpty(exportOrderIds)) {
                    request.setSelectedExportOrderIds(exportOrderIds);
                }
            } else {
                return true;
            }
        } else if (request.getTimeSearchType() == 3) {
            // 收款日期：则有已完成 收款单且到账日期在相应时间段内销售订单（执行中、已完成、作废中、关闭中）
            Map<Integer, List<Long>> saleOrderIdsByReceiveDate = fmsCollectionService.getSaleOrderIdsByReceiveDate(request.getStartTime(), request.getEndTime(), request.getOrgId());
            if (CollUtil.isNotEmpty(saleOrderIdsByReceiveDate)) {
                List<Long> domesticOrderIds = saleOrderIdsByReceiveDate.get(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
                if (CollUtil.isNotEmpty(domesticOrderIds)) {
                    request.setSelectedDomesticOrderIds(domesticOrderIds);
                }
                List<Long> exportOrderIds = saleOrderIdsByReceiveDate.get(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                if (CollUtil.isNotEmpty(exportOrderIds)) {
                    request.setSelectedExportOrderIds(exportOrderIds);
                }
            } else {
                return true;
            }
        } else if (request.getTimeSearchType() == 2) {
            // 付款日期：则有已完成 付款单且付款日期在相应时间段内销售订单（执行中、已完成、作废中、关闭中）
            List<FmsPaymentBillBase> paymentBillsByPaymentDate = fmsPaymentBillBaseService.getPaymentBillsByPaymentDate(request.getStartTime(), request.getEndTime(), request.getOrgId());
            if (CollUtil.isNotEmpty(paymentBillsByPaymentDate)) {
                List<Long> paymentBillIds = paymentBillsByPaymentDate.stream().map(FmsPaymentBillBase::getBillId).toList();
                // 通过溯源信息获取对应的销售订单id
                List<WmsOrderTrace> orderTraces = orderTraceService.queryTrace(WmsOrderTraceDirectionEnum.FORWARD.getValue(),
                        CollUtil.toList(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(),
                                BizSourceBillTypeEnum.EXPORT_ORDER.getValue()),
                        paymentBillIds);
                if (CollUtil.isNotEmpty(orderTraces)) {
                    Map<Integer, List<Long>> saleOrderIdsMap = orderTraces.stream()
                            .collect(Collectors.groupingBy(
                                    WmsOrderTrace::getOrderType,
                                    Collectors.mapping(WmsOrderTrace::getOrderId, Collectors.toList())
                            ));

                    if (CollUtil.isNotEmpty(saleOrderIdsMap)) {
                        List<Long> domesticOrderIds = saleOrderIdsMap.get(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
                        if (CollUtil.isNotEmpty(domesticOrderIds)) {
                            request.setSelectedDomesticOrderIds(domesticOrderIds);
                        }
                        List<Long> exportOrderIds = saleOrderIdsMap.get(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                        if (CollUtil.isNotEmpty(exportOrderIds)) {
                            request.setSelectedExportOrderIds(exportOrderIds);
                        }
                    }
                } else {
                    return true;
                }
            } else {
                return true;
            }
        }
        return false;
    }

    private static void doProcessingOtherData(List<BizSaleProfitStatisticPageResp> resultDatas) {
        for (BizSaleProfitStatisticPageResp resultData : resultDatas) {
            BigDecimal salesVolume = resultData.getSalesVolume();

            //初级毛利润
            List<BizSaleProfitStatisticPageResp.SupplyOrderInfo> supplyOrderInfoList = resultData.getSupplyOrderInfoList();
            if (CollUtil.isNotEmpty(supplyOrderInfoList)) {
                BigDecimal supplyAmount = supplyOrderInfoList.stream()
                        .map(BizSaleProfitStatisticPageResp.SupplyOrderInfo::getSupplyAmount)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                resultData.setPrimaryGrossProfit(AmountUtil.subtractSevenPlaces(salesVolume, supplyAmount));
            } else {
                resultData.setPrimaryGrossProfit(salesVolume);
            }
            //利润占比
            if (salesVolume.signum() == 0) {
                resultData.setProfitRatio(null);
            } else {
                // todo 百分比不进行格式化
                BigDecimal divide = AmountUtil.divideSevenPlaces(resultData.getPrimaryGrossProfit(), salesVolume);
                resultData.setProfitRatio(AmountUtil.multiply(divide, new BigDecimal(NumberConstants.ONE_HUNDRED)));
            }

            //毛利润
            BigDecimal primaryGrossProfit = resultData.getPrimaryGrossProfit();
            BigDecimal transportCost = resultData.getTransportCost();
            BigDecimal afterSalesCost = resultData.getAfterSalesCost();
            BigDecimal otherCost = resultData.getOtherCost();
            BigDecimal bankHandlingFee = resultData.getBankHandlingFee();
            BigDecimal subtract = AmountUtil.subtractSevenPlaces(primaryGrossProfit, transportCost, afterSalesCost, otherCost, bankHandlingFee);
            resultData.setGrossProfit(subtract);
            //毛利润占比
            if (salesVolume.signum() == 0) {
                resultData.setGrossProfitRatio(null);
            } else {
                // todo 百分比不进行格式化
                BigDecimal divide = AmountUtil.divideSevenPlaces(subtract, salesVolume);
                resultData.setGrossProfitRatio(AmountUtil.multiply(divide, new BigDecimal(NumberConstants.ONE_HUNDRED)));
            }
        }
    }

    /**
     * 实收已经是组织本位币；按销售单优先取收款单，无有效金额时取外汇到账单一次。
     */
    private static void doProcessingActualReceiptData(List<BizSaleProfitStatisticPageResp> resultDatas,
                                                      List<BizClaimAndArrivesInfosForSaleProfitDTO> receiptAndArrivesInfos) {
        Map<Long, List<BizClaimAndArrivesInfosForSaleProfitDTO>> receiptsBySale = receiptAndArrivesInfos.stream()
                .filter(dto -> dto.getRelatedOrderId() != null)
                .collect(Collectors.groupingBy(BizClaimAndArrivesInfosForSaleProfitDTO::getRelatedOrderId));
        for (BizSaleProfitStatisticPageResp resultData : resultDatas) {
            List<BizClaimAndArrivesInfosForSaleProfitDTO> receipts = receiptsBySale.get(resultData.getSaleOrderId());
            if (CollUtil.isEmpty(receipts)) {
                continue;
            }
            List<BigDecimal> amounts = receipts.stream().filter(dto -> Objects.equals(dto.getOrderType(), 36))
                    .map(BizClaimAndArrivesInfosForSaleProfitDTO::getActualStandardCurrencyAmount)
                    .filter(Objects::nonNull).toList();
            if (amounts.isEmpty()) {
                amounts = receipts.stream().filter(dto -> Objects.equals(dto.getOrderType(), 35))
                        .map(BizClaimAndArrivesInfosForSaleProfitDTO::getActualStandardCurrencyAmount)
                        .filter(Objects::nonNull).toList();
            }
            resultData.setActualReceiptTotal(amounts.stream().reduce(BigDecimal.ZERO, BigDecimal::add));
        }
    }

    /**
     * 优先读取手续费本位币快照，快照缺失时沿旧汇率路径回退。
     */
    private static void doProcessingBankHandlingData(Map<String, CrossRateDetail> exchangeRateMap,
                                                      List<BizSaleProfitStatisticPageResp> resultDatas,
                                                      List<BizClaimAndArrivesInfosForSaleProfitDTO> claimAndArrivesInfos) {
        if (claimAndArrivesInfos.isEmpty()) {
            return;
        }
        Map<Long, BigDecimal> orderAmountMap = new HashMap<>();
        for (BizClaimAndArrivesInfosForSaleProfitDTO dto : claimAndArrivesInfos) {
            BigDecimal fee = dto.getFee();
            if (fee == null) {
                fee = dto.getLegacyFee() == null ? BigDecimal.ZERO : toBaseAmount(dto.getLegacyFee(), null,
                        dto.getCurrencyName(), dto.getSubmitTime(), exchangeRateMap, dto.getOrderId());
            }
            if (JHLongUtil.isNotNullOrZero(dto.getRelatedOrderId())) {
                orderAmountMap.merge(dto.getRelatedOrderId(), fee, BigDecimal::add);
            }
        }
        for (BizSaleProfitStatisticPageResp resultData : resultDatas) {
            resultData.setBankHandlingFee(orderAmountMap.getOrDefault(resultData.getSaleOrderId(), BigDecimal.ZERO));
        }
    }

    private static void doProcessingAfterSaleData(Map<String, CrossRateDetail> exchangeRateMap,
                                                  List<BizSaleProfitStatisticPageResp> resultDatas,
                                                  List<BizRefundApplyInfosForSaleProfitDTO> refundApplyInfos) {
        if (!refundApplyInfos.isEmpty()) {
            for (BizRefundApplyInfosForSaleProfitDTO dto : refundApplyInfos) {
                dto.setActualStandardCurrencyAmount(toBaseAmount(dto.getRelationAmount(), null,
                        dto.getCurrencyName(), dto.getSubmitDate(), exchangeRateMap, dto.getBillId()));
            }

            Map<Long, BigDecimal> orderAmountMap = refundApplyInfos.stream()
                    .filter(dto -> dto.getRelationId() != null && dto.getActualStandardCurrencyAmount() != null)
                    .collect(Collectors.groupingBy(
                            BizRefundApplyInfosForSaleProfitDTO::getRelationId,
                            Collectors.reducing(BigDecimal.ZERO,
                                    BizRefundApplyInfosForSaleProfitDTO::getActualStandardCurrencyAmount,
                                    BigDecimal::add)
                    ));

            for (BizSaleProfitStatisticPageResp resultData : resultDatas) {
                resultData.setAfterSalesCost(orderAmountMap.getOrDefault(resultData.getSaleOrderId(), BigDecimal.ZERO));
            }
        }
    }

    private static void doProcessingOtherSaleData(Map<String, CrossRateDetail> exchangeRateMap,
                                                  List<BizSaleProfitStatisticPageResp> resultDatas,
                                                  List<BizRefundApplyInfosForSaleProfitDTO> salePaymentApplyInfos,
                                                  List<BizRefundApplyInfosForSaleProfitDTO> saleExpenseApplyInfos) {
        if (!salePaymentApplyInfos.isEmpty() || !saleExpenseApplyInfos.isEmpty()) {
            for (BizRefundApplyInfosForSaleProfitDTO dto : salePaymentApplyInfos) {
                dto.setActualStandardCurrencyAmount(toBaseAmount(dto.getRelationAmount(), null,
                        dto.getCurrencyName(), dto.getSubmitDate(), exchangeRateMap, dto.getBillId()));
            }

            Map<Long, BigDecimal> paymentApplyAmountMap = salePaymentApplyInfos.stream()
                    .filter(dto -> dto.getRelationId() != null && dto.getActualStandardCurrencyAmount() != null)
                    .collect(Collectors.groupingBy(
                            BizRefundApplyInfosForSaleProfitDTO::getRelationId,
                            Collectors.reducing(BigDecimal.ZERO,
                                    BizRefundApplyInfosForSaleProfitDTO::getActualStandardCurrencyAmount,
                                    BigDecimal::add)
                    ));

            // 费用报销单获取的是本位币，无需转换
            Map<Long, BigDecimal> expenseApplyAmountMap = saleExpenseApplyInfos.stream()
                    .filter(dto -> dto.getRelationId() != null)
                    .collect(Collectors.groupingBy(
                            BizRefundApplyInfosForSaleProfitDTO::getRelationId,
                            Collectors.reducing(BigDecimal.ZERO,
                    dto -> Objects.requireNonNullElse(dto.getRelationAmount(), BigDecimal.ZERO),
                                    BigDecimal::add)
                    ));


            for (BizSaleProfitStatisticPageResp resultData : resultDatas) {
                BigDecimal paymentApplyAmount = expenseApplyAmountMap.getOrDefault(resultData.getSaleOrderId(), BigDecimal.ZERO);
                BigDecimal expenseApplyAmount = paymentApplyAmountMap.getOrDefault(resultData.getSaleOrderId(), BigDecimal.ZERO);

                resultData.setOtherCost(AmountUtil.add(paymentApplyAmount, expenseApplyAmount));
            }
        }
    }

    private static void doProcessingTransportData(Map<String, CrossRateDetail> exchangeRateMap,
                                                  List<BizSaleProfitStatisticPageResp> resultDatas,
                                                  List<BizSettlementInfosForSaleProfitDTO> settlementInfos,
                                                  Map<Long, Long> purchaseSaleIdMap,
                                                  Map<Long, Long> productionSaleIdMap) {
        if (!settlementInfos.isEmpty()) {
            for (BizSettlementInfosForSaleProfitDTO dto : settlementInfos) {
                dto.setActualStandardCurrencyAmount(toBaseAmount(dto.getSettlementAmount(), dto.getActualStandardCurrencyAmount(),
                        dto.getCurrencyName(), dto.getSubmitDate(), exchangeRateMap, dto.getSettlementId()));
            }

            //根据订单类型填充对应的销售订单编码
            for (BizSettlementInfosForSaleProfitDTO settlementInfo : settlementInfos) {
                settlementInfo.setSaleOrderId(settlementInfo.getOrderId());
                if (settlementInfo.getOrderType().equals(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
                    settlementInfo.setSaleOrderId(purchaseSaleIdMap.get(settlementInfo.getOrderId()));
                }
                if (settlementInfo.getOrderType().equals(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue())) {
                    settlementInfo.setSaleOrderId(productionSaleIdMap.get(settlementInfo.getOrderId()));
                }
            }

            Map<Long, BigDecimal> orderAmountMap = settlementInfos.stream()
                    .filter(dto -> dto.getSaleOrderId() != null && dto.getActualStandardCurrencyAmount() != null)
                    .collect(Collectors.groupingBy(
                            BizSettlementInfosForSaleProfitDTO::getSaleOrderId,
                            Collectors.reducing(BigDecimal.ZERO,
                                    BizSettlementInfosForSaleProfitDTO::getActualStandardCurrencyAmount,
                                    BigDecimal::add)
                    ));

            for (BizSaleProfitStatisticPageResp resultData : resultDatas) {
                resultData.setTransportCost(orderAmountMap.getOrDefault(resultData.getSaleOrderId(), BigDecimal.ZERO));
            }
        }
    }

    private static void doProcessingInventoryData(List<BizSaleProfitStatisticPageResp> resultDatas,
                                                   List<BizInventoryInfosForSaleProfitDTO> inventoryInfos) {
        if (!inventoryInfos.isEmpty()) {
            Map<Long, List<BizInventoryInfosForSaleProfitDTO>> orderList = inventoryInfos.stream()
                    .collect(Collectors.groupingBy(BizInventoryInfosForSaleProfitDTO::getOrderId));
            Map<Long, BigDecimal> orderAmountMap = inventoryInfos.stream()
                    .filter(dto -> dto.getOrderId() != null && dto.getSupplyAmount() != null)
                    .collect(Collectors.groupingBy(
                            BizInventoryInfosForSaleProfitDTO::getOrderId,
                            Collectors.reducing(BigDecimal.ZERO,
                                    BizInventoryInfosForSaleProfitDTO::getSupplyAmount,
                                    BigDecimal::add)
                    ));
            for (BizSaleProfitStatisticPageResp resultData : resultDatas) {
                List<BizSaleProfitStatisticPageResp.SupplyOrderInfo> supplyOrderInfoList = resultData.getSupplyOrderInfoList();
                List<BizInventoryInfosForSaleProfitDTO> dtos = orderList.get(resultData.getSaleOrderId());
                if (CollUtil.isNotEmpty(dtos)) {
                    BizSaleProfitStatisticPageResp.SupplyOrderInfo supplyOrderInfo = new BizSaleProfitStatisticPageResp.SupplyOrderInfo();
                    supplyOrderInfo.setSupplyAmount(orderAmountMap.get(resultData.getSaleOrderId()));
                    supplyOrderInfo.setDocumentType("库存");
                    // 使用 Stream API 处理重复的 supplyOrderId
                    List<BizSaleProfitStatisticPageResp.SupplyOrderIdAndCode> purchaseInfo = dtos.stream()
                            .map(dto -> {
                                BizSaleProfitStatisticPageResp.SupplyOrderIdAndCode supplyOrderIdAndCode =
                                        new BizSaleProfitStatisticPageResp.SupplyOrderIdAndCode();
                                supplyOrderIdAndCode.setSupplyOrderId(dto.getSupplyOrderId());
                                supplyOrderIdAndCode.setSupplyOrderCode(dto.getSupplyOrderCode());
                                supplyOrderIdAndCode.setSupplyCreator(dto.getSupplyOrderCreateName());
                                supplyOrderIdAndCode.setSupplyOrderType(dto.getSupplyOrderType());
                                return supplyOrderIdAndCode;
                            })
                            .distinct()
                            .toList();
                    supplyOrderInfo.setSupplyOrderBaseInfos(purchaseInfo);
                    supplyOrderInfoList.add(supplyOrderInfo);
                    resultData.setSupplyOrderInfoList(supplyOrderInfoList);
                }
            }
        }
    }

    private static void doProcessingProductionData(List<BizSaleProfitStatisticPageResp> resultDatas,
                                                   List<BizProductionInfosForSaleProfitDTO> productionInfos,
                                                   Map<Long, Long> productionSaleIdMap,
                                                   String productionOrderName, String systemCreator) {
        if (!productionInfos.isEmpty()) {
            Map<Long, List<BizProductionInfosForSaleProfitDTO>> orderList = productionInfos.stream()
                    .collect(Collectors.groupingBy(BizProductionInfosForSaleProfitDTO::getSaleId));
            Map<Long, BigDecimal> orderAmountMap = productionInfos.stream()
                    .filter(dto -> dto.getSaleId() != null && dto.getOrderAmount() != null)
                    .collect(Collectors.groupingBy(
                            BizProductionInfosForSaleProfitDTO::getSaleId,
                            Collectors.reducing(BigDecimal.ZERO,
                                    BizProductionInfosForSaleProfitDTO::getOrderAmount,
                                    BigDecimal::add)
                    ));
            for (BizSaleProfitStatisticPageResp resultData : resultDatas) {
                List<BizSaleProfitStatisticPageResp.SupplyOrderInfo> supplyOrderInfoList = resultData.getSupplyOrderInfoList();
                List<BizProductionInfosForSaleProfitDTO> dtos = orderList.get(resultData.getSaleOrderId());
                if (CollUtil.isNotEmpty(dtos)) {
                    BizSaleProfitStatisticPageResp.SupplyOrderInfo supplyOrderInfo = new BizSaleProfitStatisticPageResp.SupplyOrderInfo();
                    supplyOrderInfo.setSupplyAmount(orderAmountMap.get(resultData.getSaleOrderId()));
                    supplyOrderInfo.setDocumentType(productionOrderName);
                    // 使用 Stream API 处理重复的 supplyOrderId
                    List<BizSaleProfitStatisticPageResp.SupplyOrderIdAndCode> purchaseInfo = dtos.stream()
                            .map(dto -> {
                                productionSaleIdMap.put(dto.getId(), resultData.getSaleOrderId());

                                BizSaleProfitStatisticPageResp.SupplyOrderIdAndCode supplyOrderIdAndCode =
                                        new BizSaleProfitStatisticPageResp.SupplyOrderIdAndCode();
                                supplyOrderIdAndCode.setSupplyOrderId(dto.getId());
                                supplyOrderIdAndCode.setSupplyOrderCode(dto.getOrderCode());
                                if (Objects.equals(CommonConstants.SYSTEM_BY, dto.getPreparedBy())) {
                                    supplyOrderIdAndCode.setSupplyCreator(systemCreator);
                                } else {
                                    supplyOrderIdAndCode.setSupplyCreator(dto.getPreparedName());
                                }
                                supplyOrderIdAndCode.setSupplyOrderType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
                                return supplyOrderIdAndCode;
                            })
                            .distinct()
                            .toList();
                    supplyOrderInfo.setSupplyOrderBaseInfos(purchaseInfo);
                    supplyOrderInfoList.add(supplyOrderInfo);
                    resultData.setSupplyOrderInfoList(supplyOrderInfoList);
                }
            }
        }
    }

    private static void doProcessingPurchaseData(List<BizSaleProfitStatisticPageResp> resultDatas,
                                                 List<BizPurchaseInfosForSaleProfitDTO> purchaseInfos,
                                                 List<BizPurchaseInfosForSaleProfitDTO> purchaseCosts,
                                                 Map<Long, Long> purchaseSaleIdMap,
                                                 String purchaseOrderName, String systemCreator) {
        if (!purchaseInfos.isEmpty()) {
            Map<Long, List<BizPurchaseInfosForSaleProfitDTO>> orderList = purchaseInfos.stream()
                    .collect(Collectors.groupingBy(BizPurchaseInfosForSaleProfitDTO::getSaleOrderId));
            Map<Long, BigDecimal> orderAmountMap = purchaseInfos.stream()
                    .filter(dto -> dto.getSaleOrderId() != null && dto.getActualStandardCurrencyAmount() != null)
                    .collect(Collectors.groupingBy(
                            BizPurchaseInfosForSaleProfitDTO::getSaleOrderId,
                            Collectors.reducing(BigDecimal.ZERO,
                                    BizPurchaseInfosForSaleProfitDTO::getActualStandardCurrencyAmount,
                                    BigDecimal::add)
                    ));

            Map<Long, BigDecimal> orderCostAmountMap = purchaseCosts.stream()
                    .filter(dto -> dto.getSaleOrderId() != null && dto.getActualStandardCurrencyAmount() != null)
                    .collect(Collectors.groupingBy(
                            BizPurchaseInfosForSaleProfitDTO::getSaleOrderId,
                            Collectors.reducing(BigDecimal.ZERO,
                                    BizPurchaseInfosForSaleProfitDTO::getActualStandardCurrencyAmount,
                                    BigDecimal::add)
                    ));
            for (BizSaleProfitStatisticPageResp resultData : resultDatas) {
                List<BizPurchaseInfosForSaleProfitDTO> bizPurchaseInfosForSaleProfitDTOS = orderList.get(resultData.getSaleOrderId());
                List<BizSaleProfitStatisticPageResp.SupplyOrderInfo> supplyOrderInfoList = resultData.getSupplyOrderInfoList();

                if (CollUtil.isNotEmpty(bizPurchaseInfosForSaleProfitDTOS)) {
                    BizSaleProfitStatisticPageResp.SupplyOrderInfo supplyOrderInfo = new BizSaleProfitStatisticPageResp.SupplyOrderInfo();
                    BigDecimal productAmount = orderAmountMap.get(resultData.getSaleOrderId());
                    BigDecimal costAmount = orderCostAmountMap.get(resultData.getSaleOrderId());
                    supplyOrderInfo.setSupplyAmount(AmountUtil.addSevenPlaces(productAmount, costAmount));
                    supplyOrderInfo.setDocumentType(purchaseOrderName);

                    // 使用 Stream API 处理重复的 supplyOrderId
                    List<BizSaleProfitStatisticPageResp.SupplyOrderIdAndCode> purchaseInfo = bizPurchaseInfosForSaleProfitDTOS.stream()
                            .map(dto -> {
                                purchaseSaleIdMap.put(dto.getOrderId(), resultData.getSaleOrderId());

                                BizSaleProfitStatisticPageResp.SupplyOrderIdAndCode supplyOrderIdAndCode =
                                        new BizSaleProfitStatisticPageResp.SupplyOrderIdAndCode();
                                supplyOrderIdAndCode.setSupplyOrderId(dto.getOrderId());
                                supplyOrderIdAndCode.setSupplyOrderCode(dto.getOrderCode());
                                if (Objects.equals(CommonConstants.SYSTEM_BY, dto.getPreparedBy())) {
                                    supplyOrderIdAndCode.setSupplyCreator(systemCreator);
                                } else {
                                    supplyOrderIdAndCode.setSupplyCreator(dto.getPreparedName());
                                }
                                supplyOrderIdAndCode.setSupplyOrderType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
                                return supplyOrderIdAndCode;
                            })
                            .distinct()
                            .toList();
                    supplyOrderInfo.setSupplyOrderBaseInfos(purchaseInfo);
                    supplyOrderInfoList.add(supplyOrderInfo);
                    resultData.setSupplyOrderInfoList(supplyOrderInfoList);
                }
            }
        }
    }

    /**
     * 优先使用销售单已记账、已重述的三项本位币金额，历史缺值才按原估值日期换算。
     */
    private static void doProcessingSalesData(List<BizSaleProfitStatisticSaleInfoResp> saleInfos,
                                              Map<String, CrossRateDetail> exchangeRateMap,
                                              List<BizSaleProfitStatisticPageResp> resultDatas) {
        for (BizSaleProfitStatisticSaleInfoResp saleInfo : saleInfos) {
            BizSaleProfitStatisticPageResp resultData = new BizSaleProfitStatisticPageResp();
            resultData.setSaleOrderId(saleInfo.getSalesOrderId());
            resultData.setSaleOrderCode(saleInfo.getSalesOrderCode());
            resultData.setOrderType(saleInfo.getOrderType());
            resultData.setDepartment(saleInfo.getDepartment());
            resultData.setSalesCreatorName(saleInfo.getSalesCreatorName());
            resultData.setSaleCurrencyName(saleInfo.getCurrencyType());
            resultData.setShipmentStatus(saleInfo.getShipmentStatus());
            resultData.setReceiptStatus(saleInfo.getReceiptStatus());
            resultData.setPaymentStatus(saleInfo.getPaymentStatus());
            resultData.setSupplyOrderInfoList(new ArrayList<>());
            resultData.setProductAmount(toBaseAmount(saleInfo.getProductAmount(), saleInfo.getActualProductCurrencyAmount(),
                    saleInfo.getCurrencyType(), saleInfo.getSubmitDate(), exchangeRateMap, saleInfo.getSalesOrderId()));
            resultData.setFeeAmount(toBaseAmount(saleInfo.getFeeAmount(), saleInfo.getActualFeeCurrencyAmount(),
                    saleInfo.getCurrencyType(), saleInfo.getSubmitDate(), exchangeRateMap, saleInfo.getSalesOrderId()));
            BigDecimal salesVolume = toBaseAmount(saleInfo.getSalesVolume(), saleInfo.getActualStandardCurrencyAmount(),
                    saleInfo.getCurrencyType(), saleInfo.getSubmitDate(), exchangeRateMap, saleInfo.getSalesOrderId());
            resultData.setSalesVolume(salesVolume);
            // 展示实际记账比率，避免展示牌价与已重述的销售额不一致；零原币总额无可推导比率。
            BigDecimal orderAmount = saleInfo.getSalesVolume();
            resultData.setSaleExchangeRate(orderAmount == null || orderAmount.signum() == 0 ? null
                    : AmountUtil.divideSevenPlaces(salesVolume, orderAmount));
            resultDatas.add(resultData);
        }
    }


    /**
     * 查询销售订单的公共库存供货信息，订单专项成本沿用采购、生产等供货金额。
     * 数量与出库事实取 WMS 实际出库，金额取 ERP 成本结转净额（仅已出库口径）；
     * 未出库占用的预计成本待财务确认口径后另行补充，不再沿用旧冻结数量乘旧入库单价的口径。
     *
     * @param saleInfos 销售订单基础信息
     * @return 库存供货行
     */
    @Nullable
    private List<BizInventoryInfosForSaleProfitDTO> getBizInventoryInfosForSaleProfitDTOS(
            List<BizSaleProfitStatisticSaleInfoResp> saleInfos) {
        List<BusinessBillInfoDto> saleOrders = new ArrayList<>();
        for (BizSaleProfitStatisticSaleInfoResp saleInfo : saleInfos) {
            if (saleInfo.getOrderType() == null || !JHLongUtil.isNotNullOrZero(saleInfo.getSalesOrderId())
                    || ObjectUtil.isEmpty(saleInfo.getSalesOrderCode())
                    || !JHLongUtil.isNotNullOrZero(saleInfo.getSalesCreatorId())) {
                log.warn("销售利润库存供货查询跳过身份不完整订单，salesOrderId={}", saleInfo.getSalesOrderId());
                continue;
            }
            BusinessBillInfoDto sourceBill = new BusinessBillInfoDto();
            sourceBill.setBusinessBillType(saleInfo.getOrderType());
            sourceBill.setBusinessBillId(saleInfo.getSalesOrderId());
            sourceBill.setBusinessBillCode(saleInfo.getSalesOrderCode());
            sourceBill.setBusinessBillCreatorId(saleInfo.getSalesCreatorId());
            saleOrders.add(sourceBill);
        }
        if (CollUtil.isEmpty(saleOrders)) {
            return new ArrayList<>();
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<WmsSaleOutboundCostRowVo> rows =
                saleOutboundCostQueryService.queryOutboundCostBySaleOrders(user.getOrgId(), saleOrders);
        Map<Long, String> creatorNameMap = queryExecutionCreatorNames(rows);
        List<BizInventoryInfosForSaleProfitDTO> inventoryInfos = new ArrayList<>(rows.size());
        for (WmsSaleOutboundCostRowVo row : rows) {
            BizInventoryInfosForSaleProfitDTO inventoryInfo = new BizInventoryInfosForSaleProfitDTO();
            inventoryInfo.setOrderId(row.getSaleOrderId());
            inventoryInfo.setSupplyOrderId(row.getExecutionBillId());
            inventoryInfo.setSupplyOrderCode(row.getExecutionBillCode());
            inventoryInfo.setSupplyOrderType(row.getExecutionBillType());
            inventoryInfo.setSupplyOrderCreateName(creatorNameMap.get(row.getExecutionBillCreatorId()));
            inventoryInfo.setOperateCount(row.getNetOutboundQty());
            // 供货金额直接取已出库的 ERP 成本结转净额
            inventoryInfo.setSupplyAmount(Objects.requireNonNullElse(row.getCostAmount(), BigDecimal.ZERO));
            inventoryInfos.add(inventoryInfo);
        }
        return inventoryInfos;
    }

    /**
     * 批量查询实际出库单制单人姓名。
     *
     * @param rows 销售订单出库成本行
     * @return 制单人 ID 到姓名的映射
     */
    private Map<Long, String> queryExecutionCreatorNames(List<WmsSaleOutboundCostRowVo> rows) {
        List<Long> creatorIds = rows.stream()
                .map(WmsSaleOutboundCostRowVo::getExecutionBillCreatorId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(creatorIds)) {
            return new HashMap<>();
        }
        Map<Long, String> creatorNameMap = new HashMap<>();
        for (SysUser sysUser : sysUserService.listByIds(creatorIds)) {
            creatorNameMap.put(sysUser.getUserId(), sysUser.getRealName());
        }
        return creatorNameMap;
    }

    /**
     * 先统一本位币，再沿用采购产品的赠品数量分摊规则。
     */
    private static void fillPurchaseAmounts(List<BizPurchaseInfosForSaleProfitDTO> purchaseInfos,
                                            List<BizPurchaseInfosForSaleProfitDTO> purchaseCosts,
                                            Map<String, CrossRateDetail> rates) {
        for (BizPurchaseInfosForSaleProfitDTO dto : purchaseInfos) {
            BigDecimal amount = toBaseAmount(dto.getOrderPrice(), dto.getActualStandardCurrencyAmount(),
                    dto.getCurrencyName(), dto.getSubmitDate(), rates, dto.getOrderId());
            if (dto.getGiveawayNum() != null && dto.getGiveawayNum().signum() != 0) {
                BigDecimal allNums = AmountUtil.addSevenPlaces(dto.getPurchaseNum(), dto.getGiveawayNum());
                BigDecimal saleNum = dto.getSaleNum();
                if (allNums.signum() > 0 && saleNum != null && saleNum.compareTo(allNums) != 0) {
                    amount = AmountUtil.multiplySevenPlaces(AmountUtil.divideSevenPlaces(amount, allNums), saleNum);
                }
            }
            dto.setActualStandardCurrencyAmount(amount);
        }
        for (BizPurchaseInfosForSaleProfitDTO dto : purchaseCosts) {
            dto.setActualStandardCurrencyAmount(toBaseAmount(dto.getOrderPrice(), dto.getActualStandardCurrencyAmount(),
                    dto.getCurrencyName(), dto.getSubmitDate(), rates, dto.getOrderId()));
        }
    }

    /**
     * 金额计算完成后才按组织展示精度格式化，顶部汇总直接累计同一批展示行。
     */
    private static void formatResultAmounts(List<BizSaleProfitStatisticPageResp> rows) {
        for (BizSaleProfitStatisticPageResp row : rows) {
            row.setProductAmount(settingAmountFormat(row.getProductAmount()));
            row.setFeeAmount(settingAmountFormat(row.getFeeAmount()));
            row.setSalesVolume(settingAmountFormat(row.getSalesVolume()));
            row.setPrimaryGrossProfit(settingAmountFormat(row.getPrimaryGrossProfit()));
            row.setGrossProfit(settingAmountFormat(row.getGrossProfit()));
            row.setTransportCost(settingAmountFormat(row.getTransportCost()));
            row.setAfterSalesCost(settingAmountFormat(row.getAfterSalesCost()));
            row.setOtherCost(settingAmountFormat(row.getOtherCost()));
            row.setBankHandlingFee(settingAmountFormat(row.getBankHandlingFee()));
            row.setActualReceiptTotal(settingAmountFormat(row.getActualReceiptTotal()));
            for (BizSaleProfitStatisticPageResp.SupplyOrderInfo supply : row.getSupplyOrderInfoList()) {
                supply.setSupplyAmount(settingAmountFormat(supply.getSupplyAmount()));
            }
        }
    }

    /**
     * 按业务日期批量准备所需交叉汇率，复用牌价服务的历史回退规则。
     */
    private Map<String, CrossRateDetail> getUsefulRates(String baseCurrency,
                                                  List<BizSaleProfitStatisticSaleInfoResp> saleInfos,
                                                  List<BizPurchaseInfosForSaleProfitDTO> purchaseInfos,
                                                  List<BizSettlementInfosForSaleProfitDTO> settlementInfos,
                                                  List<BizRefundApplyInfosForSaleProfitDTO> refundApplyInfos,
                                                  List<BizClaimAndArrivesInfosForSaleProfitDTO> bankFeeInfos) {
        Map<String, Set<Date>> rateDates = new HashMap<>();
        for (BizSaleProfitStatisticSaleInfoResp dto : saleInfos) {
            addRateDate(rateDates, dto.getCurrencyType(), dto.getSubmitDate(),
                    dto.getProductAmount(), dto.getActualProductCurrencyAmount(), dto.getSalesOrderId());
            addRateDate(rateDates, dto.getCurrencyType(), dto.getSubmitDate(),
                    dto.getFeeAmount(), dto.getActualFeeCurrencyAmount(), dto.getSalesOrderId());
            addRateDate(rateDates, dto.getCurrencyType(), dto.getSubmitDate(),
                    dto.getSalesVolume(), dto.getActualStandardCurrencyAmount(), dto.getSalesOrderId());
        }
        for (BizPurchaseInfosForSaleProfitDTO dto : purchaseInfos) {
            addRateDate(rateDates, dto.getCurrencyName(), dto.getSubmitDate(),
                    dto.getOrderPrice(), dto.getActualStandardCurrencyAmount(), dto.getOrderId());
        }
        for (BizSettlementInfosForSaleProfitDTO dto : settlementInfos) {
            addRateDate(rateDates, dto.getCurrencyName(), dto.getSubmitDate(),
                    dto.getSettlementAmount(), dto.getActualStandardCurrencyAmount(), dto.getSettlementId());
        }
        for (BizRefundApplyInfosForSaleProfitDTO dto : refundApplyInfos) {
            addRateDate(rateDates, dto.getCurrencyName(), dto.getSubmitDate(), dto.getRelationAmount(), null, dto.getBillId());
        }
        for (BizClaimAndArrivesInfosForSaleProfitDTO dto : bankFeeInfos) {
            if (dto.getFee() == null) {
                addRateDate(rateDates, dto.getCurrencyName(), dto.getSubmitTime(),
                        dto.getLegacyFee(), null, dto.getOrderId());
            }
        }
        return exchangeRateService.findCrossRates(rateDates, baseCurrency);
    }

    /**
     * 仅为缺少本位币快照的非零金额查询牌价，缺少估值依据时保留历史金额。
     */
    private static void addRateDate(Map<String, Set<Date>> rateDates, String currency, Date date,
                                    BigDecimal amount, BigDecimal baseAmount, Long billId) {
        if (baseAmount != null || Objects.requireNonNullElse(amount, BigDecimal.ZERO).signum() == 0) {
            return;
        }
        if (currency == null || currency.isBlank() || date == null) {
            log.warn("销售利润缺少金额估值依据，沿用原币金额，billId = {}，currency = {}，date = {}",
                    billId, currency, date);
            return;
        }
        rateDates.computeIfAbsent(currency, key -> new HashSet<>()).add(date);
    }

    /**
     * 已重述本位币直接使用，其余金额按已批量查询的七位交叉汇率折算。
     */
    private static BigDecimal toBaseAmount(BigDecimal amount, BigDecimal baseAmount, String currency,
                                          Date date, Map<String, CrossRateDetail> rates, Long billId) {
        if (baseAmount != null) {
            return baseAmount;
        }
        amount = Objects.requireNonNullElse(amount, BigDecimal.ZERO);
        if (amount.signum() == 0) {
            return BigDecimal.ZERO;
        }
        if (currency == null || currency.isBlank() || date == null) {
            log.warn("销售利润缺少历史估值日期或币别，沿用原币金额，billId = {}，currency = {}，date = {}",
                    billId, currency, date);
            return amount;
        }
        CrossRateDetail rate = rates.get(currency + "-" + DateUtil.formatDate(date));
        if (rate == null || rate.getFromToCny() == null || rate.getToToCny() == null
                || rate.getFromToCny().signum() <= 0 || rate.getToToCny().signum() <= 0) {
            log.warn("销售利润缺少历史汇率，沿用原币金额，billId = {}，currency = {}，date = {}",
                    billId, currency, date);
            return amount;
        }
        // 先乘原始源牌价再除目标牌价，避免七位交叉率先舍入导致700/7不等于100。
        return amount.multiply(rate.getFromToCny()).divide(rate.getToToCny(), 7, RoundingMode.DOWN);
    }

    /**
     * 按同一本位币汇总销售利润及同比、环比。
     *
     * @param request 统计范围
     * @return 销售利润汇总
     */
    public BaseResult<BizSaleProfitStatisticSumResp> sum(BizSaleProfitStatisticSumReq request) {
        log.debug("汇总销售利润，startTime = {}，endTime = {}", request.getStartTime(), request.getEndTime());
        // 1. 固定目标本位币并筛选可见订单。
        String baseCurrency = orgBaseCurrencyService.getCurrentOrgBaseCurrency();
        // 查询对应时间段内的数值
        // 根据条件筛选权限范围内可见的内销订单及出口订单
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();

        if (ObjectUtil.isNotNull(request.getStartTime())) {
            request.setStartTime(DateUtil.beginOfDay(request.getStartTime()));
        }
        if (ObjectUtil.isNotNull(request.getEndTime())) {
            request.setEndTime(DateUtil.endOfDay(request.getEndTime()));
        }
        request.setOrgId(orgId);

        if (getSelectedSaleOrderIds(request)) {
            return BaseResult.ofSuccess(new BizSaleProfitStatisticSumResp());
        }

        // 2. 本期与比较期复用同一金额装配及利润公式。
        BizSaleProfitStatisticData inRangeData = usefulDataExtraction(request, baseCurrency);
        if (inRangeData == null) {
            return BaseResult.ofSuccess(new BizSaleProfitStatisticSumResp());
        }
        log.debug("销售利润本期汇总完成，grossProfit = {}", inRangeData.getGrossProfit());
        // 获取环比数据
        if (ObjectUtil.isNotNull(request.getStartTime()) && ObjectUtil.isNotNull(request.getEndTime())) {
            DateTime offsetMonthStartTime = DateUtil.offset(request.getStartTime(), DateField.MONTH, -1);
            DateTime offsetMonthEndTime = DateUtil.offset(request.getEndTime(), DateField.MONTH, -1);

            BizSaleProfitStatisticSumReq offsetMonthReq = new BizSaleProfitStatisticSumReq(
                    DateUtil.beginOfDay(offsetMonthStartTime), DateUtil.endOfDay(offsetMonthEndTime), orgId);
            BizSaleProfitStatisticData offsetMonthData = usefulDataExtraction(offsetMonthReq, baseCurrency);

            // 获取同比数据
            DateTime offsetYearStartTime = DateUtil.offset(request.getStartTime(), DateField.YEAR, -1);
            DateTime offsetYearEndTime = DateUtil.offset(request.getEndTime(), DateField.YEAR, -1);
            BizSaleProfitStatisticSumReq offsetYearReq = new BizSaleProfitStatisticSumReq(
                    DateUtil.beginOfDay(offsetYearStartTime), DateUtil.endOfDay(offsetYearEndTime), orgId);
            BizSaleProfitStatisticData offsetYearData = usefulDataExtraction(offsetYearReq, baseCurrency);
            // 等待所有任务完成并获取结果
            //组装数据
            return BaseResult.ofSuccess(processingSumData(inRangeData, offsetMonthData, offsetYearData));
        } else {
            return BaseResult.ofSuccess(processingSumData(inRangeData, null, null));
        }
    }

    private boolean getSelectedSaleOrderIds(BizSaleProfitStatisticSumReq request) {
        if (request.getTimeSearchType() == null) {
            request.setTimeSearchType(0);
        }

        if (request.getTimeSearchType() == 1) {
            // 出库日期：则有已完成 销售出库单且出运日期在相应时间段内销售订单（执行中、已完成、作废中、关闭中）
            Map<Integer, List<Long>> saleOrderIdsByOutboundDate = wmsOutboundDeliveryBaseService.getSaleOrderIdsByOutboundDate(request.getStartTime(), request.getEndTime(), request.getOrgId());
            if (CollUtil.isNotEmpty(saleOrderIdsByOutboundDate)) {
                List<Long> domesticOrderIds = saleOrderIdsByOutboundDate.get(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
                if (CollUtil.isNotEmpty(domesticOrderIds)) {
                    request.setSelectedDomesticOrderIds(domesticOrderIds);
                }
                List<Long> exportOrderIds = saleOrderIdsByOutboundDate.get(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                if (CollUtil.isNotEmpty(exportOrderIds)) {
                    request.setSelectedExportOrderIds(exportOrderIds);
                }
            } else {
                return true;
            }
        } else if (request.getTimeSearchType() == 3) {
            // 收款日期：则有已完成 收款单且到账日期在相应时间段内销售订单（执行中、已完成、作废中、关闭中）
            Map<Integer, List<Long>> saleOrderIdsByReceiveDate = fmsCollectionService.getSaleOrderIdsByReceiveDate(request.getStartTime(), request.getEndTime(), request.getOrgId());
            if (CollUtil.isNotEmpty(saleOrderIdsByReceiveDate)) {
                List<Long> domesticOrderIds = saleOrderIdsByReceiveDate.get(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
                if (CollUtil.isNotEmpty(domesticOrderIds)) {
                    request.setSelectedDomesticOrderIds(domesticOrderIds);
                }
                List<Long> exportOrderIds = saleOrderIdsByReceiveDate.get(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                if (CollUtil.isNotEmpty(exportOrderIds)) {
                    request.setSelectedExportOrderIds(exportOrderIds);
                }
            } else {
                return true;
            }
        } else if (request.getTimeSearchType() == 2) {
            // 付款日期：则有已完成 付款单且付款日期在相应时间段内销售订单（执行中、已完成、作废中、关闭中）
            List<FmsPaymentBillBase> paymentBillsByPaymentDate = fmsPaymentBillBaseService.getPaymentBillsByPaymentDate(request.getStartTime(), request.getEndTime(), request.getOrgId());
            if (CollUtil.isNotEmpty(paymentBillsByPaymentDate)) {
                List<Long> paymentBillIds = paymentBillsByPaymentDate.stream().map(FmsPaymentBillBase::getBillId).toList();
                // 通过溯源信息获取对应的销售订单id
                List<WmsOrderTrace> orderTraces = orderTraceService.queryTrace(WmsOrderTraceDirectionEnum.FORWARD.getValue(),
                        CollUtil.toList(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(),
                                BizSourceBillTypeEnum.EXPORT_ORDER.getValue()),
                        paymentBillIds);
                if (CollUtil.isNotEmpty(orderTraces)) {
                    Map<Integer, List<Long>> saleOrderIdsMap = orderTraces.stream()
                            .collect(Collectors.groupingBy(
                                    WmsOrderTrace::getOrderType,
                                    Collectors.mapping(WmsOrderTrace::getOrderId, Collectors.toList())
                            ));

                    if (CollUtil.isNotEmpty(saleOrderIdsMap)) {
                        List<Long> domesticOrderIds = saleOrderIdsMap.get(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
                        if (CollUtil.isNotEmpty(domesticOrderIds)) {
                            request.setSelectedDomesticOrderIds(domesticOrderIds);
                        }
                        List<Long> exportOrderIds = saleOrderIdsMap.get(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                        if (CollUtil.isNotEmpty(exportOrderIds)) {
                            request.setSelectedExportOrderIds(exportOrderIds);
                        }
                    }
                } else {
                    return true;
                }
            } else {
                return true;
            }
        }
        return false;
    }

    private BizSaleProfitStatisticSumResp processingSumData(BizSaleProfitStatisticData inRangeData,
                                                            BizSaleProfitStatisticData offsetMonthData,
                                                            BizSaleProfitStatisticData offsetYearData) {
        BizSaleProfitStatisticSumResp sumResp = new BizSaleProfitStatisticSumResp();
        if (ObjectUtil.isNotNull(inRangeData)) {
            BeanUtils.copyProperties(inRangeData, sumResp);
        }
        if (offsetMonthData != null) {
            buildPercentageRate(offsetMonthData, sumResp);
        }
        if (offsetYearData != null) {
            buildPercentageRate(offsetYearData, sumResp);
        }
        return sumResp;

    }

    private void buildPercentageRate(BizSaleProfitStatisticData offsetMonthData, BizSaleProfitStatisticSumResp sumResp) {
        if (ObjectUtil.isNotNull(offsetMonthData)) {
            sumResp.setProductTotalAmountChain(percentageRateFormula(sumResp.getProductTotalAmount(), offsetMonthData.getProductTotalAmount()));
            sumResp.setCostTotalAmountChain(percentageRateFormula(sumResp.getCostTotalAmount(), offsetMonthData.getCostTotalAmount()));
            sumResp.setSalesTotalAmountChain(percentageRateFormula(sumResp.getSalesTotalAmount(), offsetMonthData.getSalesTotalAmount()));
            sumResp.setSupplyTotalAmountChain(percentageRateFormula(sumResp.getSupplyTotalAmount(), offsetMonthData.getSupplyTotalAmount()));
            sumResp.setInitialGrossProfitChain(percentageRateFormula(sumResp.getInitialGrossProfit(), offsetMonthData.getInitialGrossProfit()));
            sumResp.setTransportationCostChain(percentageRateFormula(sumResp.getTransportationCost(), offsetMonthData.getTransportationCost()));
            sumResp.setAfterSalesCostChain(percentageRateFormula(sumResp.getAfterSalesCost(), offsetMonthData.getAfterSalesCost()));
            sumResp.setGrossProfitChain(percentageRateFormula(sumResp.getGrossProfit(), offsetMonthData.getGrossProfit()));
        }
    }

    /**
     * 增长率：（本期数-上期数）/上期数 * 100
     *
     * @param currentPeriod
     * @param offsetPeriod
     * @return
     */
    private BigDecimal percentageRateFormula(BigDecimal currentPeriod, BigDecimal offsetPeriod) {
        if (ObjectUtil.isNull(offsetPeriod) || BigDecimal.ZERO.compareTo(offsetPeriod) == 0) {
            return null;
        }
        BigDecimal differenceValue = AmountUtil.subtractSevenPlaces(currentPeriod, offsetPeriod);
        if (BigDecimal.ZERO.compareTo(differenceValue) == 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal divide = AmountUtil.divideSevenPlaces(differenceValue, offsetPeriod);
        return AmountUtil.multiplySevenPlaces(divide, BigDecimal.valueOf(NumberConstants.ONE_HUNDRED));
    }

    private BizSaleProfitStatisticData usefulDataExtraction(BizSaleProfitStatisticSumReq request, String baseCurrency) {
        List<BizSaleProfitStatisticSaleInfoResp> saleInfos = saleProfitStatisticMapper.accessibleSaleInfos(request);
        if (CollUtil.isEmpty(saleInfos)) {
            return null;
        }
        List<BizSaleProfitStatisticPageResp> resultDatas = getBizSaleProfitStatisticPageResps(saleInfos, baseCurrency);
        return this.assemblyData(resultDatas);
    }

    @NotNull
    private List<BizSaleProfitStatisticPageResp> getBizSaleProfitStatisticPageResps(
            List<BizSaleProfitStatisticSaleInfoResp> saleInfos, String baseCurrency) {
        RecordTimeUtil.task("其余数据查询");
        // 通过不同线程查询不同模块的数据，可参考SupplyChainReportStatisticService.threadOne  threadTwo  threadThree等逻辑
        List<Long> saleIds = saleInfos.stream().map(BizSaleProfitStatisticSaleInfoResp::getSalesOrderId).toList();
        if (CollUtil.isEmpty(saleIds)) {
            return  new ArrayList<>();
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        RecordTimeUtil.start("采购订单查询");
        // 查询销售订单对应的采购订单产品信息
        List<BizPurchaseInfosForSaleProfitDTO> purchaseInfos = purchaseOrderService.selectSupplierBySaleIds(saleIds);
        // 采购订单 费用信息
        List<BizPurchaseInfosForSaleProfitDTO> purchaseCosts = purchaseOrderService.selectSupplierCostsBySaleIds(saleIds);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("生产任务单查询");
        // 查询销售订单对应的生产任务单(无需转换金额)
        List<BizProductionInfosForSaleProfitDTO> productionInfos = productionOrderBaseService.selectProductionInfoBySaleId(saleIds);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("库存的数据查询");
        // 查询销售订单对应产品走库存的数据：WMS 实际出库 + ERP 成本结转（无需转换金额）
        List<BizInventoryInfosForSaleProfitDTO> inventoryInfos = getBizInventoryInfosForSaleProfitDTOS(saleInfos);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("运输费用查询");
        // 运输费用:
        // 查询相关的物流结算单中结算金额之和
        List<Long> purchaseIds = purchaseInfos.stream().map(BizPurchaseInfosForSaleProfitDTO::getOrderId).toList();
        List<Long> productionIds = productionInfos.stream().map(BizProductionInfosForSaleProfitDTO::getId).toList();
        //注: 此处需要根据反参中的源单类型去寻找不同的销售单
        List<BizSettlementInfosForSaleProfitDTO> settlementInfos = settlementBaseService.selectSettlementInfosBySaleId(purchaseIds, productionIds, saleIds);
        RecordTimeUtil.stop();

        RecordTimeUtil.start("售后费用查询");
        // 售后费用:
        // 查询退款申请单相关金额
        List<BizRefundApplyInfosForSaleProfitDTO> refundApplyInfos = refundApplyBillService.selectRefundApplyInfosBySaleId(saleIds);
        // 查询付款申请单中相关金额
        List<BizRefundApplyInfosForSaleProfitDTO> paymentApplyInfos = paymentApplyBillService.selectPaymentApplyInfosBySaleId(saleIds);
        if (CollUtil.isNotEmpty(paymentApplyInfos)) {
            refundApplyInfos.addAll(paymentApplyInfos);
        }
        RecordTimeUtil.stop();

        // 其他费用：
        // 其他费用=销售订单关联的付款申请单实付金额之和
        RecordTimeUtil.start("其他费用查询");
        // 查询付款申请单的源单类型是销售订单单的申请金额
        List<BizRefundApplyInfosForSaleProfitDTO> salePaymentApplyInfos = paymentApplyBillService.selectSaleSourceBySaleId(saleIds);

        // 查询费用报销单的源单类型是销售订单单的报销金额
        List<BizRefundApplyInfosForSaleProfitDTO> saleExpenseApplyInfos = expenseApplyService.selectSaleSourceBySaleId(saleIds);

        RecordTimeUtil.stop();

        RecordTimeUtil.start("银行手续费查询");
        // 银行手续费取收款认领关联明细的本位币快照。
        List<BizClaimAndArrivesInfosForSaleProfitDTO> claimAndArrivesInfos = collectionClaimService.selectClaimAndArrivesInfosBySaleId(saleIds);
        RecordTimeUtil.stop();

        RecordTimeUtil.start("实收总额查询");
        // 实收总额：查询对应的收款单，如果收款单没有数据，则取销售订单对应的外汇到账单的实收金额；
        List<BizClaimAndArrivesInfosForSaleProfitDTO> receiptAndArrivesInfos = collectionClaimService.selectReceiptAndArrivesInfosBySaleId(saleIds);
        RecordTimeUtil.stop();

        RecordTimeUtil.start("汇率查询");
        List<BizPurchaseInfosForSaleProfitDTO> allPurchaseInfos = new ArrayList<>(purchaseInfos);
        allPurchaseInfos.addAll(purchaseCosts);
        List<BizRefundApplyInfosForSaleProfitDTO> allRefundInfos = new ArrayList<>(refundApplyInfos);
        allRefundInfos.addAll(salePaymentApplyInfos);
        Map<String, CrossRateDetail> exchangeRateMap = getUsefulRates(baseCurrency, saleInfos, allPurchaseInfos,
                settlementInfos, allRefundInfos, claimAndArrivesInfos);
        RecordTimeUtil.stop();
        //整理反参数据
        List<BizSaleProfitStatisticPageResp> resultDatas = new ArrayList<>();
        // 处理销售订单相关金额
        doProcessingSalesData(saleInfos, exchangeRateMap, resultDatas);

        // 处理采购订单相关金额
        Map<Long, Long> purchaseSaleIdMap = new HashMap<>();
        String purchaseOrderName = i18nConverter.convertConstant(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(), locale);
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        fillPurchaseAmounts(purchaseInfos, purchaseCosts, exchangeRateMap);
        doProcessingPurchaseData(resultDatas, purchaseInfos, purchaseCosts, purchaseSaleIdMap, purchaseOrderName, systemCreator);

        // 生产订单相关金额
        Map<Long, Long> productionSaleIdMap = new HashMap<>();
        String productionOrderName = i18nConverter.convertConstant(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), locale);
        doProcessingProductionData(resultDatas, productionInfos, productionSaleIdMap, productionOrderName, systemCreator);

        // 走库存相关金额
        doProcessingInventoryData(resultDatas, inventoryInfos);

        // 运输费用
        doProcessingTransportData(exchangeRateMap, resultDatas, settlementInfos, purchaseSaleIdMap, productionSaleIdMap);

        // 售后费用
        doProcessingAfterSaleData(exchangeRateMap, resultDatas, refundApplyInfos);

        // 其它费用
        doProcessingOtherSaleData(exchangeRateMap, resultDatas, salePaymentApplyInfos, saleExpenseApplyInfos);

        // 银行手续费
        doProcessingBankHandlingData(exchangeRateMap, resultDatas, claimAndArrivesInfos);

        // 实收总额
        doProcessingActualReceiptData(resultDatas, receiptAndArrivesInfos);

        //处理剩余数据
        doProcessingOtherData(resultDatas);
        formatResultAmounts(resultDatas);

        RecordTimeUtil.printAndClear();
        return resultDatas;
    }

    /**
     * 有用数据数据提取
     *
     * @param resultDatas
     * @return
     */
    private BizSaleProfitStatisticData assemblyData(List<BizSaleProfitStatisticPageResp> resultDatas) {
        BizSaleProfitStatisticData data = new BizSaleProfitStatisticData();
        data.setProductTotalAmount(resultDatas.stream().map(BizSaleProfitStatisticPageResp::getProductAmount)
                .filter(ObjectUtil::isNotNull).reduce(BigDecimal::add).orElse(BigDecimal.ZERO));
        data.setCostTotalAmount(resultDatas.stream().map(BizSaleProfitStatisticPageResp::getFeeAmount)
                .filter(ObjectUtil::isNotNull).reduce(BigDecimal::add).orElse(BigDecimal.ZERO));
        data.setSalesTotalAmount(resultDatas.stream().map(BizSaleProfitStatisticPageResp::getSalesVolume)
                .filter(ObjectUtil::isNotNull).reduce(BigDecimal::add).orElse(BigDecimal.ZERO));
        data.setSupplyTotalAmount(resultDatas.stream().map(BizSaleProfitStatisticPageResp::getSupplyOrderInfoList)
                .flatMap(Collection::stream).map(BizSaleProfitStatisticPageResp.SupplyOrderInfo::getSupplyAmount)
                .filter(ObjectUtil::isNotNull)
                .reduce(BigDecimal::add).orElse(BigDecimal.ZERO));
        data.setInitialGrossProfit(resultDatas.stream().map(BizSaleProfitStatisticPageResp::getPrimaryGrossProfit)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        data.setTransportationCost(resultDatas.stream().map(BizSaleProfitStatisticPageResp::getTransportCost)
                .filter(ObjectUtil::isNotNull).reduce(BigDecimal::add).orElse(BigDecimal.ZERO));
        data.setAfterSalesCost(resultDatas.stream().map(BizSaleProfitStatisticPageResp::getAfterSalesCost)
                .filter(ObjectUtil::isNotNull).reduce(BigDecimal::add).orElse(BigDecimal.ZERO));
        // 与列表共用已扣供货、运输、售后、其他费用和手续费的毛利润。
        data.setGrossProfit(resultDatas.stream().map(BizSaleProfitStatisticPageResp::getGrossProfit)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        return data;
    }

    public BaseResult<List<DownListVo>> creators(BizSaleProfitStatisticSumReq req) {
        if (ObjectUtil.isNotNull(req.getStartTime())) {
            req.setStartTime(DateUtil.beginOfDay(req.getStartTime()));
        }
        if (ObjectUtil.isNotNull(req.getEndTime())) {
            req.setEndTime(DateUtil.endOfDay(req.getEndTime()));
        }
        req.setOrgId(SecurityUtil.getUser().getOrgId());
        if (getSelectedSaleOrderIds(req)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        return BaseResult.ofSuccess(saleProfitStatisticMapper.selectCreatorsBySaleIds(req));
    }

    public BaseResult<List<DownListVo>> depts(BizSaleProfitStatisticSumReq req) {
        if (ObjectUtil.isNotNull(req.getStartTime())) {
            req.setStartTime(DateUtil.beginOfDay(req.getStartTime()));
        }
        if (ObjectUtil.isNotNull(req.getEndTime())) {
            req.setEndTime(DateUtil.endOfDay(req.getEndTime()));
        }
        req.setOrgId(SecurityUtil.getUser().getOrgId());
        if (getSelectedSaleOrderIds(req)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        return BaseResult.ofSuccess(saleProfitStatisticMapper.selectDeptBySaleIds(req));
    }

    /**
     * 导出权限范围内的销售利润，复用分页金额装配。
     *
     * @param reqVo 导出筛选条件
     * @param response 文件响应
     * @throws ServiceException 金额或历史估值依据缺失，或文件导出失败
     */
    public void excelExport(BizSaleProfitStatisticPageReq reqVo, HttpServletResponse response) {
        log.debug("导出销售利润，startTime = {}，endTime = {}", reqVo.getStartTime(), reqVo.getEndTime());
        // 1. 按权限与日期筛选订单，空筛选结果不扩大导出范围。
        String baseCurrency = orgBaseCurrencyService.getCurrentOrgBaseCurrency();
        boolean empty = paramPreHandler(reqVo);

        List<BizSaleProfitStatisticSaleInfoResp> saleInfos = empty ? new ArrayList<>()
                : saleProfitStatisticMapper.accessibleSaleInfoList(reqVo);
        // 通过不同线程查询不同模块的数据，可参考SupplyChainReportStatisticService.threadOne  threadTwo  threadThree等逻辑
        List<BizSaleProfitStatisticPageResp> saleProfitOperationStatistic = getBizSaleProfitStatisticPageResps(saleInfos, baseCurrency);

        // 2. 复用本位币金额后按模板格式导出。
        List<BizSaleProfitStatisticExportVo> exportVos = new ArrayList<>();
        Locale locale = UserLocaleContextHolder.getLocale();
        buildExportVos(saleProfitOperationStatistic, locale, exportVos);

        // 金额格式化
        for (BizSaleProfitStatisticExportVo exportVo : exportVos) {
            // 销售订单
            exportVo.setProductAmountStr(formatPrintAmountToStr(exportVo.getProductAmount()));
            exportVo.setFeeAmountStr(formatPrintAmountToStr(exportVo.getFeeAmount()));
            exportVo.setSalesVolumeStr(formatPrintAmountToStr(exportVo.getSalesVolume()));

            // 供货订单
            exportVo.setSupplyAmountStr(formatPrintAmountToStr(exportVo.getSupplyAmount()));

            // 初级毛利润
            exportVo.setPrimaryGrossProfitStr(formatPrintAmountToStr(exportVo.getPrimaryGrossProfit()));

            // 销售费用
            exportVo.setTransportCostStr(formatPrintAmountToStr(exportVo.getTransportCost()));
            exportVo.setAfterSalesCostStr(formatPrintAmountToStr(exportVo.getAfterSalesCost()));
            exportVo.setOtherCostStr(formatPrintAmountToStr(exportVo.getOtherCost()));
            exportVo.setBankHandlingFeeStr(formatPrintAmountToStr(exportVo.getBankHandlingFee()));

            // 毛利润及实收总额
            exportVo.setGrossProfitStr(formatPrintAmountToStr(exportVo.getGrossProfit()));
            exportVo.setActualReceiptTotalStr(formatPrintAmountToStr(exportVo.getActualReceiptTotal()));
        }

        try {
            String language = locale.getLanguage();
            if (language.equals("zh")) {
                buildCnStr(exportVos);
                ExcelUtil.setMetaDataAndFileName(response, "销售订单利润表");
                org.springframework.core.io.Resource resource = new ClassPathResource("templates/saleProfitReportExportExcelCn.xlsx");
                //内容策略
                WriteCellStyle headWriteCellStyle = new WriteCellStyle();
                WriteCellStyle contentWriteCellStyle = new WriteCellStyle();
                HorizontalCellStyleStrategy horizontalCellStyleStrategy = new HorizontalCellStyleStrategy(headWriteCellStyle, contentWriteCellStyle);
                ExcelWriter excelWriter = EasyExcelFactory.write(response.getOutputStream())
                        .registerWriteHandler(horizontalCellStyleStrategy)
                        .withTemplate(resource.getInputStream())
                        .excelType(ExcelTypeEnum.XLSX).build();
                ExcelUtil.writeSheet(excelWriter, 0, 0, exportVos);
                excelWriter.finish();
                ExcelUtil.close(excelWriter, response);
            } else if (language.equals("en")) {
                buildEnStr(exportVos);

                ExcelUtil.setMetaDataAndFileName(response, "Sales Order Profit Report");
                org.springframework.core.io.Resource resource = new ClassPathResource("templates/saleProfitReportExportExcelEn.xlsx");
                //内容策略
                WriteCellStyle headWriteCellStyle = new WriteCellStyle();
                WriteCellStyle contentWriteCellStyle = new WriteCellStyle();
                HorizontalCellStyleStrategy horizontalCellStyleStrategy = new HorizontalCellStyleStrategy(headWriteCellStyle, contentWriteCellStyle);
                ExcelWriter excelWriter = EasyExcelFactory.write(response.getOutputStream())
                        .registerWriteHandler(horizontalCellStyleStrategy)
                        .withTemplate(resource.getInputStream())
                        .excelType(ExcelTypeEnum.XLSX).build();
                ExcelUtil.writeSheet(excelWriter, 0, 0, exportVos);
                excelWriter.finish();
                ExcelUtil.close(excelWriter, response);
            }
        } catch (IOException e) {
            log.error("perfEvaluation exportWithTemplate error{}", e.getMessage());
            throw new ServiceException(HrErrorCode.E72446);
        }
    }

    @NotNull
    private static String formatPrintAmountToStr(BigDecimal amount) {
        if (amount == null) {
            amount = BigDecimal.ZERO;
        }
        BigDecimal formatAmount = settingAmountFormatForPrint(amount);
        if (formatAmount == null) {
            return "-";
        } else {
            return formatAmount.toPlainString();
        }
    }

    private static void buildEnStr(List<BizSaleProfitStatisticExportVo> exportVos) {
        if (CollUtil.isNotEmpty(exportVos)) {
            for (BizSaleProfitStatisticExportVo exportVo : exportVos) {
                BigDecimal profitRatio = exportVo.getProfitRatio();
                if (profitRatio != null) {
                    String formatted = profitRatio
                            .setScale(2, RoundingMode.HALF_UP)
                            .toPlainString(); // 避免科学计数法，且保留小数位
                    exportVo.setProfitRatioStr(formatted + " %");
                } else {
                    exportVo.setProfitRatioStr("0.00 %");
                }

                BigDecimal grossProfitRatio = exportVo.getGrossProfitRatio();
                if (grossProfitRatio != null) {
                    String formatted = grossProfitRatio
                            .setScale(2, RoundingMode.HALF_UP)
                            .toPlainString(); // 避免科学计数法，且保留小数位
                    exportVo.setGrossProfitRatioStr(formatted + " %");
                } else {
                    exportVo.setGrossProfitRatioStr("0.00 %");
                }

                if (0 == exportVo.getShipmentStatus()) {
                    exportVo.setShipmentStatusStr("Not Shipped");
                } else if (1 == exportVo.getShipmentStatus()) {
                    exportVo.setShipmentStatusStr("Partially Shipped");
                } else if (2 == exportVo.getShipmentStatus()) {
                    exportVo.setShipmentStatusStr("Shipped");
                }

                if (0 == exportVo.getReceiptStatus()) {
                    exportVo.setReceiptStatusStr("Unreceived");
                } else if (1 == exportVo.getReceiptStatus()) {
                    exportVo.setReceiptStatusStr("Partially Received");
                } else if (2 == exportVo.getReceiptStatus()) {
                    exportVo.setReceiptStatusStr("Received");
                }

                if (0 == exportVo.getPaymentStatus()) {
                    exportVo.setPaymentStatusStr("Unpaid");
                } else if (1 == exportVo.getPaymentStatus()) {
                    exportVo.setPaymentStatusStr("Partially Paidment");
                } else if (2 == exportVo.getPaymentStatus()) {
                    exportVo.setPaymentStatusStr("Paid");
                }
            }
        }
    }

    private static void buildCnStr(List<BizSaleProfitStatisticExportVo> exportVos) {
        if (CollUtil.isNotEmpty(exportVos)) {
            for (BizSaleProfitStatisticExportVo exportVo : exportVos) {
                BigDecimal profitRatio = exportVo.getProfitRatio();
                if (profitRatio != null) {
                    String formatted = profitRatio
                            .setScale(2, RoundingMode.HALF_UP)
                            .toPlainString(); // 避免科学计数法，且保留小数位
                    exportVo.setProfitRatioStr(formatted + " %");
                } else {
                    exportVo.setProfitRatioStr("0.00 %");
                }

                BigDecimal grossProfitRatio = exportVo.getGrossProfitRatio();
                if (grossProfitRatio != null) {
                    String formatted = grossProfitRatio
                            .setScale(2, RoundingMode.HALF_UP)
                            .toPlainString(); // 避免科学计数法，且保留小数位
                    exportVo.setGrossProfitRatioStr(formatted + " %");
                } else {
                    exportVo.setGrossProfitRatioStr("0.00 %");
                }


                if (0 == exportVo.getShipmentStatus()) {
                    exportVo.setShipmentStatusStr("未出运");
                } else if (1 == exportVo.getShipmentStatus()) {
                    exportVo.setShipmentStatusStr("部分出运");
                } else if (2 == exportVo.getShipmentStatus()) {
                    exportVo.setShipmentStatusStr("全部出运");
                }

                if (0 == exportVo.getReceiptStatus()) {
                    exportVo.setReceiptStatusStr("未收款");
                } else if (1 == exportVo.getReceiptStatus()) {
                    exportVo.setReceiptStatusStr("部分收款");
                } else if (2 == exportVo.getReceiptStatus()) {
                    exportVo.setReceiptStatusStr("全部收款");
                } else if (3 == exportVo.getReceiptStatus()) {
                    exportVo.setReceiptStatusStr("无需收款");
                }

                if (0 == exportVo.getPaymentStatus()) {
                    exportVo.setPaymentStatusStr("未付款");
                } else if (1 == exportVo.getPaymentStatus()) {
                    exportVo.setPaymentStatusStr("部分付款");
                } else if (2 == exportVo.getPaymentStatus()) {
                    exportVo.setPaymentStatusStr("全部付款");
                }
            }
        }
    }

    private void buildExportVos(List<BizSaleProfitStatisticPageResp> saleProfitOperationStatistic,
                                Locale locale,
                                List<BizSaleProfitStatisticExportVo> exportVos) {
        if (!saleProfitOperationStatistic.isEmpty()) {
            for (BizSaleProfitStatisticPageResp record : saleProfitOperationStatistic) {
                List<BizSaleProfitStatisticPageResp.SupplyOrderInfo> supplyOrderInfoList = record.getSupplyOrderInfoList();
                if (CollUtil.isNotEmpty(supplyOrderInfoList)) {
                    for (BizSaleProfitStatisticPageResp.SupplyOrderInfo supplyOrderInfo : supplyOrderInfoList) {
                        for (BizSaleProfitStatisticPageResp.SupplyOrderIdAndCode supplyOrderBaseInfo : supplyOrderInfo.getSupplyOrderBaseInfos()) {
                            BizSaleProfitStatisticExportVo exportVo = new BizSaleProfitStatisticExportVo();
                            BeanUtil.copyProperties(record, exportVo);
                            exportVo.setOrderTypeStr(i18nConverter.convertConstant(BizSourceBillTypeEnum.getByValue(exportVo.getOrderType()).getI18nKey(), locale));
                            exportVo.setSupplyOrderCode(supplyOrderBaseInfo.getSupplyOrderCode());
                            exportVo.setSupplyAmount(supplyOrderInfo.getSupplyAmount());
                            exportVo.setSupplyDocumentType(supplyOrderInfo.getDocumentType());
                            exportVo.setSupplyCreator(supplyOrderBaseInfo.getSupplyCreator());
                            exportVos.add(exportVo);
                        }
                    }
                } else {
                    BizSaleProfitStatisticExportVo exportVo = new BizSaleProfitStatisticExportVo();
                    BeanUtil.copyProperties(record, exportVo);
                    exportVo.setOrderTypeStr(i18nConverter.convertConstant(BizSourceBillTypeEnum.getByValue(exportVo.getOrderType()).getI18nKey(), locale));
                    exportVo.setSupplyOrderCode("—");
                    exportVo.setSupplyAmount(BigDecimal.ZERO);
                    exportVo.setSupplyDocumentType("—");
                    exportVo.setSupplyCreator("—");
                    exportVos.add(exportVo);
                }
            }
        }
    }
}
