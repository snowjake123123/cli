package com.huake.erp.report.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.alibaba.excel.EasyExcelFactory;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.alibaba.excel.write.metadata.style.WriteCellStyle;
import com.alibaba.excel.write.style.HorizontalCellStyleStrategy;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.enums.BizInvoicedStatusEnum;
import com.huake.erp.business.enums.BizReceiptStatusEnum;
import com.huake.erp.business.enums.BizShipmentStatusEnum;
import com.huake.erp.business.enums.SalesOrderProductTypeEnum;
import com.huake.erp.business.service.BizSaleOrderService;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.business.vo.req.BizSalesReconciliationOtherDetailsReqVo;
import com.huake.erp.business.vo.req.BizSalesReconciliationStatisticsReqVo;
import com.huake.erp.business.vo.resp.BizSalesReconciliationCollectionDetailRespVo;
import com.huake.erp.business.vo.resp.BizSalesReconciliationOutBoundDetailRespVo;
import com.huake.erp.business.vo.resp.BizSalesReconciliationPdUnitPriceVo;
import com.huake.erp.business.vo.resp.BizSalesReconciliationStatisticsRespVo;
import com.huake.erp.business.vo.resp.report.BizSalesReconciliationExportVo;
import com.huake.erp.business.vo.resp.report.BizSalesReconciliationStatisticVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.entity.FmsOutputInvoice;
import com.huake.erp.fms.entity.FmsOutputInvoiceCardDetail;
import com.huake.erp.fms.service.FmsOutputInvoiceService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.business.util.ReconciliationExportTemplateUtil;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.system.service.SysExchangeRateService.CrossRateDetail;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.util.ExcelUtil;
import com.huake.erp.user.util.JHCellMergeHandler;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * @author jiangzc
 * @since 2025-04-21
 */
@Service
@Slf4j
public class BizSalesReconciliationStatisticsService {

    @Resource
    private BizSaleOrderService saleOrderService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private FmsOutputInvoiceService fmsOutputInvoiceService;
    @Resource
    private SysExchangeRateService exchangeRateService;

    /**
     * 按当前组织本位币统计销售、收款及开票金额。
     *
     * @param reqVo 销售订单筛选条件
     * @return 与列表、导出同口径的汇总
     */
    public BizSalesReconciliationStatisticVo getStatistic(BizSalesReconciliationStatisticsReqVo reqVo) {
        RecordTimeUtil.task("销售对账数据合计统计");
        log.info("销售对账汇总开始，orgId = {}", SecurityUtil.getSimpleUser().getOrgId());
        // 只取关键字及时间选框
        if (ObjectUtil.isNotNull(reqVo.getStartTime())) {
            reqVo.setStartTime(DateUtil.beginOfDay(reqVo.getStartTime()));
        }
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        if (CollUtil.isEmpty(reqVo.getOrderTypes())) {
            reqVo.setOrderTypes(Arrays.asList(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue()));
        }
        BizSalesReconciliationStatisticVo statisticVo = new BizSalesReconciliationStatisticVo();
        statisticVo.setLatestUpdateTime(new Date());
        RecordTimeUtil.start("销售对账-销售订单信息查询");
        List<BizSalesReconciliationStatisticsRespVo> allRecord = saleOrderService.allSalesReconciliation(reqVo, SecurityUtil.getSimpleUser().getOrgId());
        if (CollUtil.isEmpty(allRecord)) {
            return statisticVo;
        }
        RecordTimeUtil.stop();


        // 1. 统一列表、导出与汇总的订单本位币和开票口径。
        Map<Long, BigDecimal> receivedAmounts = loadReceivedAmounts(allRecord);
        BigDecimal receivedAmount = fillReconciliationAmounts(allRecord, receivedAmounts, loadInvoicedAmounts(allRecord));
        // 2. 汇总共用装配后的本位币金额。
        BigDecimal salesAmount = allRecord.stream().map(BizSalesReconciliationStatisticsRespVo::getBaseCurrencyTotalOrderAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        statisticVo.setTotalSalesAmount(settingAmountFormat(salesAmount));

        statisticVo.setTotalReceivedAmount(settingAmountFormat(receivedAmount));
        statisticVo.setTotalUnReceivedAmount(settingAmountFormat(salesAmount.subtract(statisticVo.getTotalReceivedAmount())));
        statisticVo.setTotalWrittenOffAmount(settingAmountFormat(allRecord.stream()
                .map(BizSalesReconciliationStatisticsRespVo::getWrittenOffAmount).reduce(BigDecimal.ZERO, BigDecimal::add)));
        statisticVo.setTotalUnWrittenOffAmount(settingAmountFormat(allRecord.stream()
                .map(BizSalesReconciliationStatisticsRespVo::getUnWrittenOffAmount).reduce(BigDecimal.ZERO, BigDecimal::add)));
        RecordTimeUtil.printAndClear();
        log.info("销售对账汇总完成，orderCount = {}", allRecord.size());
        return statisticVo;
    }

    /**
     * 分页查询销售对账，订单原币列与组织本位币列分别展示。
     *
     * @param reqVo 销售订单筛选条件
     * @return 销售对账分页
     */
    public BaseResult<Page<BizSalesReconciliationStatisticsRespVo>> salesReconciliation(BizSalesReconciliationStatisticsReqVo reqVo) {
        // 1. 复用组织及查询条件取得分页订单。
        RecordTimeUtil.task("销售对账分页查询");
        log.info("销售对账分页查询开始，orgId = {}", SecurityUtil.getSimpleUser().getOrgId());
        if (ObjectUtil.isNotNull(reqVo.getStartTime())) {
            reqVo.setStartTime(DateUtil.beginOfDay(reqVo.getStartTime()));
        }
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        if (CollUtil.isEmpty(reqVo.getOrderTypes())) {
            reqVo.setOrderTypes(Arrays.asList(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue()));
        }
        RecordTimeUtil.start("销售对账-分页-销售订单查询");
        Page<BizSalesReconciliationStatisticsRespVo> reqPage = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<BizSalesReconciliationStatisticsRespVo> respPage = saleOrderService.salesReconciliation(reqVo, reqPage, SecurityUtil.getSimpleUser().getOrgId());
        List<BizSalesReconciliationStatisticsRespVo> records = respPage.getRecords();
        RecordTimeUtil.stop();
        if (CollUtil.isEmpty(records)) {
            RecordTimeUtil.printAndClear();
            return BaseResult.ofSuccess(respPage);
        }

        // 2. 批量装配原币收款、本位币开票及出库展示金额。
        Map<Long, BigDecimal> orderReceivedAmountMap = loadReceivedAmounts(records);
        fillReconciliationAmounts(records, orderReceivedAmountMap, loadInvoicedAmounts(records));

        // 查询 出库金额
        RecordTimeUtil.start("销售对账-分页-出库信息查询");
        List<BizSalesReconciliationOutBoundDetailRespVo> outBoundDetails = saleOrderService.outBoundDetailList(records);
        RecordTimeUtil.stop();
        for (BizSalesReconciliationOutBoundDetailRespVo record : outBoundDetails) {
            record.setOutNum(record.getSendNum().subtract(record.getGiveawayOutboundCount()));
        }
        if (CollUtil.isNotEmpty(outBoundDetails)) {
            fillUnitPriceAndAmount(outBoundDetails);
        }
        // 按 saleOrderId 分组，并求出每个订单对应的 outSaleAmount 总和
        Map<Long, BigDecimal> orderAmountMap = outBoundDetails.stream()
                .collect(Collectors.groupingBy(
                        BizSalesReconciliationOutBoundDetailRespVo::getSaleOrderId,
                        Collectors.mapping(
                                BizSalesReconciliationOutBoundDetailRespVo::getOutSaleAmount,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)
                        )
                ));

        for (BizSalesReconciliationStatisticsRespVo respVo : records) {
            respVo.setOutboundTotalAmount(settingAmountFormat(orderAmountMap.getOrDefault(respVo.getOrderId(), BigDecimal.ZERO)));
            respVo.setOutboundTotalAmountCurrencyType(respVo.getCurrencyType());
        }
        RecordTimeUtil.printAndClear();
        log.info("销售对账分页查询完成，orderCount = {}", records.size());
        return BaseResult.ofSuccess(respPage);
    }

    /**
     * 待开票金额容差处理：绝对值小于等于0.01时归零，避免精度误差导致已开票订单残留±0.01
     */
    private static BigDecimal handleInvoiceTolerance(BigDecimal unWrittenOffAmount) {
        if (ObjectUtil.isNull(unWrittenOffAmount)) {
            return BigDecimal.ZERO;
        }
        return unWrittenOffAmount.abs().compareTo(new BigDecimal("0.01")) <= 0 ? BigDecimal.ZERO : unWrittenOffAmount;
    }

    /**
     * 沿用历史关联明细口径汇总订单收款，兼容旧明细缺少币别标识。
     *
     * @param records 当前组织的销售订单
     * @return 订单原币收款合计
     */
    private Map<Long, BigDecimal> loadReceivedAmounts(List<BizSalesReconciliationStatisticsRespVo> records) {
        List<BizSalesReconciliationCollectionDetailRespVo> details = saleOrderService.collectionDetailList(records);
        return details.stream().collect(Collectors.toMap(BizSalesReconciliationCollectionDetailRespVo::getRelatedOrderId,
                BizSalesReconciliationCollectionDetailRespVo::getTotalAmountReceived, BigDecimal::add));
    }

    /**
     * 批量取得当前组织销售订单的已开票本位币金额，不重复换币。
     *
     * @param records 当前组织的销售订单
     * @return 订单已开票金额合计
     */
    private Map<Long, BigDecimal> loadInvoicedAmounts(List<BizSalesReconciliationStatisticsRespVo> records) {
        List<Long> orderIds = records.stream().map(BizSalesReconciliationStatisticsRespVo::getOrderId).toList();
        List<FmsOutputInvoice> invoices = fmsOutputInvoiceService.getBaseMapper().selectList(new LambdaQueryWrapper<FmsOutputInvoice>()
                .in(FmsOutputInvoice::getSaleOrderId, orderIds)
                .eq(FmsOutputInvoice::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .eq(FmsOutputInvoice::getOrgId, SecurityUtil.getSimpleUser().getOrgId()));
        return invoices.stream().filter(invoice -> invoice.getInvoicedAmount() != null)
                .collect(Collectors.toMap(FmsOutputInvoice::getSaleOrderId,
                        FmsOutputInvoice::getInvoicedAmount, BigDecimal::add));
    }

    /**
     * 共用销售对账金额装配，原币列保持原币，开票列统一为组织本位币。
     *
     * @param records 销售订单
     * @param receivedAmounts 订单原币收款合计
     * @param invoicedAmounts 已开票本位币金额合计
     * @return 使用未格式化订单金额计算的已收本位币合计
     */
    private BigDecimal fillReconciliationAmounts(List<BizSalesReconciliationStatisticsRespVo> records,
                                           Map<Long, BigDecimal> receivedAmounts, Map<Long, BigDecimal> invoicedAmounts) {
        String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();
        Map<String, CrossRateDetail> legacyRates = loadLegacyRates(records, baseCurrency);
        BigDecimal receivedBaseTotal = BigDecimal.ZERO;
        for (BizSalesReconciliationStatisticsRespVo record : records) {
            BigDecimal orderAmount = Objects.requireNonNullElse(record.getTotalOrderAmount(), BigDecimal.ZERO);
            BigDecimal baseAmount = record.getBaseCurrencyTotalOrderAmount();
            if (baseAmount == null) {
                baseAmount = convertLegacyOrderAmount(record, orderAmount, baseCurrency, legacyRates);
            }
            BigDecimal receivedAmount = receivedAmounts.getOrDefault(record.getOrderId(), BigDecimal.ZERO);
            // 汇总先用原始精度计算比例，随后再格式化各展示列。
            BigDecimal receivedBase = orderAmount.signum() == 0
                    ? convertLegacyOrderAmount(record, receivedAmount, baseCurrency, legacyRates)
                    : receivedBaseAmount(orderAmount, baseAmount, receivedAmount);
            receivedBaseTotal = receivedBaseTotal.add(receivedBase);
            baseAmount = settingAmountFormat(baseAmount);
            receivedAmount = settingAmountFormat(receivedAmount);
            BigDecimal invoicedAmount = settingAmountFormat(invoicedAmounts.getOrDefault(record.getOrderId(), BigDecimal.ZERO));
            record.setBaseCurrencyTotalOrderAmount(baseAmount);
            record.setReceivedAmount(receivedAmount);
            record.setReceivedAmountCurrencyType(record.getCurrencyType());
            record.setUnReceivedAmount(settingAmountFormat(orderAmount.subtract(receivedAmount)));
            record.setUnReceivedAmountCurrencyType(record.getCurrencyType());
            record.setWrittenOffAmount(invoicedAmount);
            record.setWrittenOffAmountCurrencyType(baseCurrency);
            record.setUnWrittenOffAmount(settingAmountFormat(handleInvoiceTolerance(baseAmount.subtract(invoicedAmount))));
            record.setUnWrittenOffAmountCurrencyType(baseCurrency);
            record.setTotalOrderAmount(settingAmountFormat(orderAmount));
        }
        return receivedBaseTotal;
    }

    /**
     * 按订单原币与本位币快照折算收款，全额收款直接沿用订单本位币金额。
     *
     * @param orderAmount 订单原币金额
     * @param baseAmount 订单本位币金额或历史回退金额
     * @param receivedAmount 订单原币收款合计
     * @return 与订单估值口径一致的已收本位币金额
     */
    private BigDecimal receivedBaseAmount(BigDecimal orderAmount, BigDecimal baseAmount, BigDecimal receivedAmount) {
        if (receivedAmount.signum() == 0) {
            return BigDecimal.ZERO;
        }
        if (receivedAmount.compareTo(orderAmount) == 0) {
            return settingAmountFormat(baseAmount);
        }
        return AmountUtil.formatDivide(baseAmount.multiply(receivedAmount), orderAmount);
    }

    /**
     * 批量准备缺少金额快照的历史订单汇率，缺失牌价时由金额装配沿用旧口径。
     */
    private Map<String, CrossRateDetail> loadLegacyRates(
            List<BizSalesReconciliationStatisticsRespVo> records, String baseCurrency) {
        Map<String, Set<Date>> rateDates = new HashMap<>();
        for (BizSalesReconciliationStatisticsRespVo record : records) {
            if ((record.getBaseCurrencyTotalOrderAmount() != null && record.getTotalOrderAmount() != null
                    && record.getTotalOrderAmount().signum() != 0)
                    || Objects.equals(record.getCurrencyType(), baseCurrency)) {
                continue;
            }
            Date sourceDate = record.getSubmitDate() == null ? record.getOrderDate() : record.getSubmitDate();
            if (sourceDate == null || record.getCurrencyType() == null) {
                continue;
            }
            Date rateDate = DateUtil.beginOfDay(sourceDate);
            rateDates.computeIfAbsent(record.getCurrencyType(), key -> new HashSet<>()).add(rateDate);
        }
        return rateDates.isEmpty() ? Map.of() : exchangeRateService.findCrossRates(rateDates, baseCurrency);
    }

    /**
     * 沿用历史原币折算口径，缺少币别、日期或汇率时保留旧金额并记录日志。
     */
    private BigDecimal convertLegacyOrderAmount(BizSalesReconciliationStatisticsRespVo record, BigDecimal orderAmount,
                                                String baseCurrency, Map<String, CrossRateDetail> legacyRates) {
        if (orderAmount.signum() == 0 || Objects.equals(record.getCurrencyType(), baseCurrency)) {
            return orderAmount;
        }
        Date sourceDate = record.getSubmitDate() == null ? record.getOrderDate() : record.getSubmitDate();
        Date rateDate = sourceDate == null ? null : DateUtil.beginOfDay(sourceDate);
        CrossRateDetail rate = rateDate == null || record.getCurrencyType() == null ? null
                : legacyRates.get(record.getCurrencyType() + "-" + DateUtil.formatDate(rateDate));
        if (rate == null || rate.getCrossRate() == null || rate.getCrossRate().signum() <= 0) {
            log.warn("销售对账缺少历史本位币金额及汇率，沿用原币金额，orderId = {}", record.getOrderId());
            return orderAmount;
        }
        return AmountUtil.formatMultiply(orderAmount, rate.getCrossRate());
    }

    // 提取订单ID的方法
    List<Long> extractOrderIds(List<BizSalesReconciliationStatisticsRespVo> orders) {
        return CollUtil.isNotEmpty(orders)
                ? orders.stream().map(BizSalesReconciliationStatisticsRespVo::getOrderId).toList()
                : Collections.emptyList();
    }

    public BaseResult<List<SysUser>> creators() {
        return BaseResult.ofSuccess(saleOrderService.creators(SecurityUtil.getSimpleUser().getOrgId()));
    }

    public BaseResult<List<SysDept>> depts() {
        return BaseResult.ofSuccess(saleOrderService.depts(SecurityUtil.getSimpleUser().getOrgId()));
    }

    public BaseResult<Page<BizSalesReconciliationCollectionDetailRespVo>> collectionDetail(BizSalesReconciliationOtherDetailsReqVo reqVo) {
        Page<BizSalesReconciliationCollectionDetailRespVo> reqPage = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(saleOrderService.collectionDetail(reqVo, reqPage));
    }

    public BaseResult<Page<BizSalesReconciliationOutBoundDetailRespVo>> outBoundDetail(BizSalesReconciliationOtherDetailsReqVo reqVo) {
        Page<BizSalesReconciliationOutBoundDetailRespVo> reqPage = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        List<BizSalesReconciliationOutBoundDetailRespVo> detailResp = saleOrderService.outBoundDetail(reqVo);
        if (CollUtil.isEmpty(detailResp)) {
            return BaseResult.ofSuccess(reqPage);
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        List<BizSalesReconciliationOutBoundDetailRespVo> list = new ArrayList<>();

        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        String giftType = i18nConverter.convertConstant(SalesOrderProductTypeEnum.GIFT.getI18nKey(), locale);
        String normType = i18nConverter.convertConstant(SalesOrderProductTypeEnum.STANDARD.getI18nKey(), locale);
        for (BizSalesReconciliationOutBoundDetailRespVo record : detailResp) {
            if (Objects.equals(record.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                record.setCreateName(systemCreator);
            }
            if (ObjectUtil.isNotNull(record.getGiveawayOutboundCount()) && record.getSendNum().compareTo(record.getGiveawayOutboundCount()) > 0) {
                BizSalesReconciliationOutBoundDetailRespVo standards = new BizSalesReconciliationOutBoundDetailRespVo();
                BeanUtil.copyProperties(record, standards);
                standards.setPdType(normType);
                standards.setOutNum(record.getSendNum().subtract(record.getGiveawayOutboundCount()));
                list.add(standards);
            }
            if (ObjectUtil.isNotNull(record.getGiveawayOutboundCount()) && BigDecimal.ZERO.compareTo(record.getGiveawayOutboundCount()) < 0) {
                BizSalesReconciliationOutBoundDetailRespVo giveaway = new BizSalesReconciliationOutBoundDetailRespVo();
                BeanUtil.copyProperties(record, giveaway);
                giveaway.setPdType(giftType);
                giveaway.setOutNum(record.getGiveawayOutboundCount());
                giveaway.setOutSaleUnitPrice(BigDecimal.ZERO);
                giveaway.setOutSaleAmount(BigDecimal.ZERO);
                list.add(giveaway);
            }
        }
        // 按 billDate 倒序排序
        list.sort(
                Comparator
                        .comparing(BizSalesReconciliationOutBoundDetailRespVo::getBillCode)
                        .thenComparing(BizSalesReconciliationOutBoundDetailRespVo::getPdId)
        );

        Page<BizSalesReconciliationOutBoundDetailRespVo> page = PageUtil.getPage(list, reqVo.getPageNum(), reqVo.getPageSize());
        // 填充对应单据的 出库销售单价
        List<BizSalesReconciliationOutBoundDetailRespVo> records = page.getRecords();
        fillUnitPriceAndAmount(records);

        return BaseResult.ofSuccess(page);
    }

    public void fillUnitPriceAndAmount(List<BizSalesReconciliationOutBoundDetailRespVo> records) {
        List<Long> orderIds = records.stream().map(BizSalesReconciliationOutBoundDetailRespVo::getSaleOrderId).toList();
        List<String> pdIds = records.stream().map(BizSalesReconciliationOutBoundDetailRespVo::getPdId).distinct().toList();
        List<BizSalesReconciliationPdUnitPriceVo> pdUnitPrice = saleOrderService.getPdUnitPrice(orderIds, pdIds);
        Map<String, BigDecimal> unitPriceMap = pdUnitPrice.stream()
                .collect(Collectors.toMap(
                        // key: orderId_pdId
                        vo -> vo.getOrderId() + "_" + vo.getPdId(),
                        // value: unitPrice
                        BizSalesReconciliationPdUnitPriceVo::getUnitPrice,
                        (existing, replacement) -> existing
                ));
        Map<String, BigDecimal> countMap = pdUnitPrice.stream()
                .collect(Collectors.toMap(
                        // key: orderId_pdId
                        vo -> vo.getOrderId() + "_" + vo.getPdId(),
                        // value: unitPrice
                        BizSalesReconciliationPdUnitPriceVo::getCount,
                        (existing, replacement) -> existing
                ));
        Map<String, BigDecimal> giveawayCountMap = pdUnitPrice.stream()
                .collect(Collectors.toMap(
                        // key: orderId_pdId
                        vo -> vo.getOrderId() + "_" + vo.getPdId(),
                        // value: unitPrice
                        BizSalesReconciliationPdUnitPriceVo::getGiveawayCount,
                        (existing, replacement) -> existing
                ));
        for (BizSalesReconciliationOutBoundDetailRespVo record : records) {
            if (ObjectUtil.isNull(record.getOutSaleUnitPrice())) {
                record.setOrderNum(countMap.get(record.getSaleOrderId() + "_" + record.getPdId()));
                record.setOutSaleUnitPrice(unitPriceMap.getOrDefault(record.getSaleOrderId() + "_" + record.getPdId(), BigDecimal.ZERO));
                record.setOutSaleAmount(settingAmountFormat(record.getOutNum().multiply(record.getOutSaleUnitPrice())));
            }
            if (BigDecimal.ZERO.compareTo(record.getOutSaleUnitPrice()) == 0) {
                record.setOrderNum(giveawayCountMap.get(record.getSaleOrderId() + "_" + record.getPdId()));
            }
        }
    }

    public BaseResult<List<FmsOutputInvoiceCardDetail>> invoiceDetail(BizSalesReconciliationOtherDetailsReqVo reqVo) {
        return BaseResult.ofSuccess(fmsOutputInvoiceService.getInvoiceDetailItems(reqVo.getOrderId()));
    }

    /**
     * 按列表相同的权限和金额口径导出销售对账。
     *
     * @param reqVo 销售订单筛选条件
     * @param response Excel 文件响应
     * @return 导出结果
     */
    public BaseResult<Object> salesReconciliationExport(BizSalesReconciliationStatisticsReqVo reqVo, HttpServletResponse response) {
        // 1. 沿用列表条件取得全量订单并装配相同金额口径。
        log.info("销售对账导出开始，orgId = {}", SecurityUtil.getSimpleUser().getOrgId());
        if (ObjectUtil.isNotNull(reqVo.getStartTime())) {
            reqVo.setStartTime(DateUtil.beginOfDay(reqVo.getStartTime()));
        }
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        if (CollUtil.isEmpty(reqVo.getOrderTypes())) {
            reqVo.setOrderTypes(Arrays.asList(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue()));
        }
        List<BizSalesReconciliationStatisticsRespVo> allRecord = saleOrderService.allSalesReconciliation(reqVo, SecurityUtil.getSimpleUser().getOrgId());
        if (CollUtil.isEmpty(allRecord)) {
            return BaseResult.ofFail(CommonErrorCode.THERE_IS_NO_DATA_AVAILABLE_FOR_EXPORT_TEMPORARILY);
        }

        fillReconciliationAmounts(allRecord, loadReceivedAmounts(allRecord), loadInvoicedAmounts(allRecord));

        // 2. 本位币表头随组织配置输出，原币列和金额不重复换算。
        String baseCurrency = OrgBaseCurrencyContext.currentBaseCurrency();
        ExcelUtil.setMetaData(response);
        //内容策略
        WriteCellStyle headWriteCellStyle = new WriteCellStyle();
        WriteCellStyle contentWriteCellStyle = new WriteCellStyle();
        //设置 水平居中
        contentWriteCellStyle.setHorizontalAlignment(HorizontalAlignment.CENTER);
        //设置 垂直居中
        contentWriteCellStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        HorizontalCellStyleStrategy horizontalCellStyleStrategy = new HorizontalCellStyleStrategy(headWriteCellStyle, contentWriteCellStyle);
        org.springframework.core.io.Resource resource = new ClassPathResource("templates/salesReconciliationExportExcel.xlsx");

        // 返回数据构造
        List<BizSalesReconciliationExportVo> exportVos = new ArrayList<>();
        AtomicInteger index = new AtomicInteger(1);

        for (BizSalesReconciliationStatisticsRespVo respVo : allRecord) {
            BizSalesReconciliationExportVo exportVo = new BizSalesReconciliationExportVo();
            BeanUtil.copyProperties(respVo, exportVo);
            exportVo.setRowIndex(index.getAndIncrement());
            exportVo.setReceiptStatusStr(BizReceiptStatusEnum.getDescByValue(respVo.getReceiptStatus()));
            exportVo.setShipmentStatusStr(BizShipmentStatusEnum.getDescByValue(respVo.getShipmentStatus()));
            exportVo.setInvoicedStatusStr(BizInvoicedStatusEnum.getDescByValue(respVo.getInvoicedStatus()));
            exportVos.add(exportVo);
        }

        try (InputStream template = ReconciliationExportTemplateUtil.withBaseCurrency(resource.getInputStream(), baseCurrency)) {
            ExcelWriter excelWriter = EasyExcelFactory.write(response.getOutputStream())
                    .registerWriteHandler(horizontalCellStyleStrategy)
                    .registerWriteHandler(new JHCellMergeHandler(0, BizSalesReconciliationExportVo.class))
                    .withTemplate(template)
                    .excelType(ExcelTypeEnum.XLSX)
                    .build();
            ExcelUtil.writeSheet(excelWriter, NumberConstants.ZERO, NumberConstants.ZERO, exportVos);
            ExcelUtil.close(excelWriter, response);
        } catch (IOException e) {
            log.error("销售对账数据-导出失败", e);
            return BaseResult.ofFail(CommonErrorCode.EXPORT_FAILED);
        }

        log.info("销售对账导出完成，orderCount = {}", allRecord.size());
        return BaseResult.ofSuccess(allRecord);
    }


}
