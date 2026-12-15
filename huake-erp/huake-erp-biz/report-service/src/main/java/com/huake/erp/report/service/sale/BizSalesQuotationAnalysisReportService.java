package com.huake.erp.report.service.sale;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSaleQuotationSheetBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.SaleQuotationTypeEnum;
import com.huake.erp.business.service.BizSaleQuotationSheetService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHDateComparisonUtils;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.enums.SupportCurrencyEnum;
import com.huake.erp.report.enums.BizSalesQuotationAnalysisSortFieldEnum;
import com.huake.erp.report.vo.req.sale.BizSalesQuotationAnalysisReportReqVO;
import com.huake.erp.report.vo.resp.purchase.UserDeptKey;
import com.huake.erp.report.vo.resp.sale.BizSalesQuotationAnalysisDetailRespVO;
import com.huake.erp.report.vo.resp.sale.BizSalesQuotationAnalysisMiddleHistogramRespVO;
import com.huake.erp.report.vo.resp.sale.BizSalesQuotationAnalysisStatisticsRespVO;
import com.huake.erp.report.vo.resp.sale.BizSalesQuotationAnalysisTopTotalRespVO;
import com.huake.erp.report.vo.resp.sale.BizSalesQuotationSaleOrderRespVO;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysExchangeRateService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.resp.SysDeptListVo;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 销售报价分析表服务实现类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-05-09
 */
@Slf4j
@Service
public class BizSalesQuotationAnalysisReportService {

    @Resource
    private BizSaleQuotationSheetService saleQuotationSheetService;
    @Resource
    private SysExchangeRateService exchangeRateService;
    @Resource
    private SysUserService userService;
    @Resource
    private SysDeptService sysDeptService;


    public BizSalesQuotationAnalysisStatisticsRespVO getSalesQuotationAnalysisStatistics(BizSalesQuotationAnalysisReportReqVO reqVO) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(reqVO.getEndTime())) {
            reqVO.setEndTime(DateUtil.endOfDay(reqVO.getEndTime()));
        }
        reqVO.setOrgId(user.getOrgId());
        // 获取搜索条件范围内所有的报价单集合
        List<BizSaleQuotationSheetBase> quotationSheetBases = saleQuotationSheetService.getBaseMapper().listByAnalysisReport(reqVO);
        if (CollUtil.isEmpty(quotationSheetBases)) {
            return new BizSalesQuotationAnalysisStatisticsRespVO();
        }

        // 获取汇率
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        Set<String> currencyNames = quotationSheetBases.stream().map(BizSaleQuotationSheetBase::getCurrencyName)
                .filter(CharSequenceUtil::isNotBlank).collect(Collectors.toSet());
        Set<String> submitDates = quotationSheetBases.stream().map(BizSaleQuotationSheetBase::getSubmitDate)
                .filter(Objects::nonNull).map(sdf::format).collect(Collectors.toSet());
        submitDates.add(sdf.format(new Date()));
        if (CollUtil.isEmpty(currencyNames)) {
            throw new ServiceException(BusinessCenterErrorCode.E39402);
        }
        Map<String, BigDecimal> rateMap = exchangeRateService.listBySubmitDateAndCurrency(submitDates, currencyNames);

        Date startTime = reqVO.getStartTime();
        Date endTime = reqVO.getEndTime();
        // 计算同比日期
        Date yoyStartTime = JHDateComparisonUtils.getYearOverYearDate(startTime);
        Date yoyEndTime = JHDateComparisonUtils.getYearOverYearDate(endTime);
        // 获取同比日期数据
        reqVO.setStartTime(yoyStartTime);
        reqVO.setEndTime(yoyEndTime);
        List<BizSaleQuotationSheetBase> yoyQuotationSheetBases = saleQuotationSheetService.getBaseMapper().listByAnalysisReport(reqVO);

        // 计算环比日期
        Date ltyStartTime = JHDateComparisonUtils.getMonthOverMonthDate(startTime);
        Date ltyEndTime = JHDateComparisonUtils.getMonthOverMonthDate(endTime);
        // 获取环比日期数据
        reqVO.setStartTime(ltyStartTime);
        reqVO.setEndTime(ltyEndTime);
        List<BizSaleQuotationSheetBase> ltyQuotationSheetBases = saleQuotationSheetService.getBaseMapper().listByAnalysisReport(reqVO);

        BizSalesQuotationAnalysisStatisticsRespVO respVo = new BizSalesQuotationAnalysisStatisticsRespVO();
        BizSalesQuotationAnalysisTopTotalRespVO topTotal = new BizSalesQuotationAnalysisTopTotalRespVO();

        // 出口报价顶部数据处理
        exportTopDataHandle(quotationSheetBases, sdf, rateMap, topTotal, yoyQuotationSheetBases, ltyQuotationSheetBases);

        // 内销报价顶部数据处理
        domesticTopDataHandle(quotationSheetBases, sdf, rateMap, topTotal, yoyQuotationSheetBases, ltyQuotationSheetBases);

        // 报价转化率计算 (已完成数量 / 报价总数) * 100
        BigDecimal conversionRate = conversionRateCalculation(quotationSheetBases);
        topTotal.setQuotationConversionRate(conversionRate);
        // 报价转化率同比计算
        BigDecimal yoyConversionRate = conversionRateCalculation(yoyQuotationSheetBases);
        topTotal.setQuotationConversionRateYoy(JHDateComparisonUtils.compareCalculation(conversionRate, yoyConversionRate));
        // 报价转化率环比计算
        BigDecimal ltyConversionRate = conversionRateCalculation(ltyQuotationSheetBases);
        topTotal.setQuotationConversionRateLty(JHDateComparisonUtils.compareCalculation(conversionRate, ltyConversionRate));

        // 横向柱状图数据统计
        // 报价次数/报价总额-top10客户
        List<BizSalesQuotationAnalysisMiddleHistogramRespVO> crmQuotationCount = new ArrayList<>();
        List<BizSalesQuotationAnalysisMiddleHistogramRespVO> crmQuotationTotal = new ArrayList<>();
        crmTopTenDataHandle(quotationSheetBases, crmQuotationCount, crmQuotationTotal, sdf, rateMap);

        // 报价次数/报价总额-top国家
        List<BizSalesQuotationAnalysisMiddleHistogramRespVO> countryQuotationCount = new ArrayList<>();
        List<BizSalesQuotationAnalysisMiddleHistogramRespVO> countryQuotationTotal = new ArrayList<>();
        countryTopTenDataHandle(quotationSheetBases, countryQuotationCount, countryQuotationTotal, sdf, rateMap);

        respVo.setTopTotal(topTotal);
        respVo.setCrmQuotationCount(crmQuotationCount.stream()
                .sorted(Comparator.comparing(BizSalesQuotationAnalysisMiddleHistogramRespVO::getValue).reversed())
                .limit(10).toList());
        respVo.setCrmQuotationTotal(crmQuotationTotal.stream()
                .sorted(Comparator.comparing(BizSalesQuotationAnalysisMiddleHistogramRespVO::getValue).reversed())
                .limit(10).toList());
        respVo.setCountryQuotationTotal(countryQuotationTotal.stream()
                .sorted(Comparator.comparing(BizSalesQuotationAnalysisMiddleHistogramRespVO::getValue).reversed())
                .limit(10).toList());
        respVo.setCountryQuotationCount(countryQuotationCount.stream()
                .sorted(Comparator.comparing(BizSalesQuotationAnalysisMiddleHistogramRespVO::getValue).reversed())
                .limit(10).toList());
        return respVo;
    }

    private static void countryTopTenDataHandle(List<BizSaleQuotationSheetBase> quotationSheetBases,
                                                List<BizSalesQuotationAnalysisMiddleHistogramRespVO> countryQuotationCount,
                                                List<BizSalesQuotationAnalysisMiddleHistogramRespVO> countryQuotationTotal,
                                                SimpleDateFormat sdf, Map<String, BigDecimal> rateMap) {
        Map<String, List<BizSaleQuotationSheetBase>> countryQuotationSheets = quotationSheetBases.stream()
                .collect(Collectors.groupingBy(BizSaleQuotationSheetBase::getCountryName));
        countryQuotationSheets.forEach((k, v) -> {
            BizSalesQuotationAnalysisMiddleHistogramRespVO quotationCount = new BizSalesQuotationAnalysisMiddleHistogramRespVO();
            BizSalesQuotationAnalysisMiddleHistogramRespVO quotationTotal = new BizSalesQuotationAnalysisMiddleHistogramRespVO();
            BigDecimal count = BigDecimal.ZERO;
            BigDecimal total = BigDecimal.ZERO;
            quotationCount.setName(k);
            quotationTotal.setName(k);
            for (BizSaleQuotationSheetBase i : v) {
                total = total.add(i.getBaseCurrencyAmount());
                count = count.add(BigDecimal.ONE);
            }
            quotationCount.setValue(count);
            quotationTotal.setValue(settingAmountFormat(total));
            countryQuotationCount.add(quotationCount);
            countryQuotationTotal.add(quotationTotal);
        });
    }

    private static void crmTopTenDataHandle(List<BizSaleQuotationSheetBase> quotationSheetBases,
                                            List<BizSalesQuotationAnalysisMiddleHistogramRespVO> crmQuotationCount,
                                            List<BizSalesQuotationAnalysisMiddleHistogramRespVO> crmQuotationTotal,
                                            SimpleDateFormat sdf, Map<String, BigDecimal> rateMap) {
        Map<Long, List<BizSaleQuotationSheetBase>> crmQuotationSheets = quotationSheetBases.stream()
                .collect(Collectors.groupingBy(BizSaleQuotationSheetBase::getCustomerId));
        for (Map.Entry<Long, List<BizSaleQuotationSheetBase>> entry : crmQuotationSheets.entrySet()) {
            BizSalesQuotationAnalysisMiddleHistogramRespVO quotationCount = new BizSalesQuotationAnalysisMiddleHistogramRespVO();
            BizSalesQuotationAnalysisMiddleHistogramRespVO quotationTotal = new BizSalesQuotationAnalysisMiddleHistogramRespVO();
            BigDecimal count = BigDecimal.ZERO;
            BigDecimal total = BigDecimal.ZERO;
            quotationCount.setId(entry.getKey());
            quotationTotal.setId(entry.getKey());
            if (!entry.getValue().isEmpty()) {
                quotationCount.setName(entry.getValue().get(0).getCustomerName());
                quotationTotal.setName(entry.getValue().get(0).getCustomerName());
                for (BizSaleQuotationSheetBase i : entry.getValue()) {
                    total = total.add(i.getBaseCurrencyAmount());
                    count = count.add(BigDecimal.ONE);
                }
            }
            quotationCount.setValue(count);
            quotationTotal.setValue(settingAmountFormat(total));
            crmQuotationCount.add(quotationCount);
            crmQuotationTotal.add(quotationTotal);
        }
    }

    private static void domesticTopDataHandle(List<BizSaleQuotationSheetBase> quotationSheetBases,
                                              SimpleDateFormat sdf, Map<String, BigDecimal> rateMap,
                                              BizSalesQuotationAnalysisTopTotalRespVO topTotal,
                                              List<BizSaleQuotationSheetBase> yoyQuotationSheetBases,
                                              List<BizSaleQuotationSheetBase> ltyQuotationSheetBases) {
        // 获取内销报价总额(本期)
        List<BizSaleQuotationSheetBase> domesticQuotationSheets = quotationSheetBases.stream()
                .filter(i -> SaleQuotationTypeEnum.DOMESTIC.getVal().equals(i.getQuotationType())).toList();
        BigDecimal domesticQuotationTotal = domesticQuotationSheets.stream().map(BizSaleQuotationSheetBase::getBaseCurrencyAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        topTotal.setDomesticQuotationTotal(settingAmountFormat(domesticQuotationTotal));

        // 内销报价数(本期)
        topTotal.setDomesticQuotationCount(domesticQuotationSheets.size());
        BigDecimal domesticQuotationCount = BigDecimal.valueOf(domesticQuotationSheets.size());

        // 内销同比计算
        yoyCalculationOfDomestic(yoyQuotationSheetBases, sdf, rateMap, domesticQuotationTotal, topTotal, domesticQuotationCount);

        // 内销环比计算
        momCalculationOfDomestic(ltyQuotationSheetBases, sdf, rateMap, domesticQuotationTotal, topTotal, domesticQuotationCount);
    }

    private static void exportTopDataHandle(List<BizSaleQuotationSheetBase> quotationSheetBases,
                                            SimpleDateFormat sdf, Map<String, BigDecimal> rateMap,
                                            BizSalesQuotationAnalysisTopTotalRespVO topTotal,
                                            List<BizSaleQuotationSheetBase> yoyQuotationSheetBases,
                                            List<BizSaleQuotationSheetBase> ltyQuotationSheetBases) {
        // 计算出口报价总额(本期)
        List<BizSaleQuotationSheetBase> exportQuotationSheets = quotationSheetBases.stream()
                .filter(i -> SaleQuotationTypeEnum.EXPORT.getVal().equals(i.getQuotationType())).toList();
        BigDecimal exportQuotationTotal = exportQuotationSheets.stream().map(BizSaleQuotationSheetBase::getBaseCurrencyAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        topTotal.setExportQuotationTotal(settingAmountFormat(exportQuotationTotal));

        // 出口报价数(本期)
        topTotal.setExportQuotationCount(exportQuotationSheets.size());
        BigDecimal exportQuotationCount = BigDecimal.valueOf(exportQuotationSheets.size());

        // 出口同比计算
        yoyCalculationOfExports(yoyQuotationSheetBases, sdf, rateMap, exportQuotationTotal, topTotal, exportQuotationCount);

        // 出口环比计算
        momCalculationOfExports(ltyQuotationSheetBases, sdf, rateMap, exportQuotationTotal, topTotal, exportQuotationCount);
    }

    @NotNull
    private static BigDecimal conversionRateCalculation(List<BizSaleQuotationSheetBase> quotationSheetBases) {
        Set<BizSaleQuotationSheetBase> completedQuotationSheets = quotationSheetBases.stream()
                .filter(i -> BizOrderStatusEnum.COMPLETED.getValue().equals(i.getSheetStatus())).collect(Collectors.toSet());
        BigDecimal completeCount = new BigDecimal(completedQuotationSheets.size());
        if (quotationSheetBases.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return completeCount.divide(BigDecimal.valueOf(quotationSheetBases.size()), 4, RoundingMode.HALF_UP)
                .multiply(NumberConstants.DECIMAL_ONE_HUNDRED);
    }

    private static void momCalculationOfDomestic(List<BizSaleQuotationSheetBase> ltyQuotationSheetBases,
                                                 SimpleDateFormat sdf, Map<String, BigDecimal> rateMap,
                                                 BigDecimal domesticQuotationTotal,
                                                 BizSalesQuotationAnalysisTopTotalRespVO topTotal,
                                                 BigDecimal domesticQuotationCount) {
        // 获取内销报价总额环比计算(往期)
        List<BizSaleQuotationSheetBase> ltyDomesticQuotationSheets = ltyQuotationSheetBases.stream()
                .filter(i -> SaleQuotationTypeEnum.DOMESTIC.getVal().equals(i.getQuotationType())).toList();
        BigDecimal ltyDomesticQuotationTotal = ltyDomesticQuotationSheets.stream().map(BizSaleQuotationSheetBase::getBaseCurrencyAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal ltyDomesticTotal = JHDateComparisonUtils.compareCalculation(domesticQuotationTotal, ltyDomesticQuotationTotal);
        topTotal.setDomesticQuotationLty(ltyDomesticTotal);
        // 内销报价数环比计算
        BigDecimal ltyDomesticQuotationCount = JHDateComparisonUtils.compareCalculation(domesticQuotationCount, BigDecimal.valueOf(ltyDomesticQuotationSheets.size()));
        topTotal.setDomesticQuotationCountLty(ltyDomesticQuotationCount);
    }

    private static void yoyCalculationOfDomestic(List<BizSaleQuotationSheetBase> yoyQuotationSheetBases,
                                                 SimpleDateFormat sdf, Map<String, BigDecimal> rateMap,
                                                 BigDecimal domesticQuotationTotal,
                                                 BizSalesQuotationAnalysisTopTotalRespVO topTotal,
                                                 BigDecimal domesticQuotationCount) {
        // 获取内销报价总额同比计算(去年)
        List<BizSaleQuotationSheetBase> yoyDomesticQuotationSheets = yoyQuotationSheetBases.stream()
                .filter(i -> SaleQuotationTypeEnum.DOMESTIC.getVal().equals(i.getQuotationType())).toList();
        BigDecimal yoyDomesticQuotationTotal = yoyDomesticQuotationSheets.stream().map(BizSaleQuotationSheetBase::getBaseCurrencyAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal yoyDomesticTotal = JHDateComparisonUtils.compareCalculation(domesticQuotationTotal, yoyDomesticQuotationTotal);
        topTotal.setDomesticQuotationYoy(yoyDomesticTotal);
        // 内销报价数同比计算
        BigDecimal yoyDomesticQuotationCount = JHDateComparisonUtils.compareCalculation(domesticQuotationCount, BigDecimal.valueOf(yoyDomesticQuotationSheets.size()));
        topTotal.setDomesticQuotationCountYoy(yoyDomesticQuotationCount);
    }

    private static void momCalculationOfExports(List<BizSaleQuotationSheetBase> ltyQuotationSheetBases,
                                                SimpleDateFormat sdf, Map<String, BigDecimal> rateMap,
                                                BigDecimal exportQuotationTotal,
                                                BizSalesQuotationAnalysisTopTotalRespVO topTotal,
                                                BigDecimal exportQuotationCount) {
        // 出口报价总额环比计算(往期)
        List<BizSaleQuotationSheetBase> ltyExportQuotationSheets = ltyQuotationSheetBases.stream()
                .filter(i -> SaleQuotationTypeEnum.EXPORT.getVal().equals(i.getQuotationType())).toList();
        BigDecimal ltyExportQuotationTotal = ltyExportQuotationSheets.stream().map(BizSaleQuotationSheetBase::getBaseCurrencyAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        // （本期 - 往期） / 往期 * 100
        BigDecimal ltyExportTotal = JHDateComparisonUtils.compareCalculation(exportQuotationTotal, ltyExportQuotationTotal);
        topTotal.setLtyExportQuotationTotal(ltyExportTotal);
        // 出口报价数环比计算
        BigDecimal ltyExportCount = JHDateComparisonUtils.compareCalculation(exportQuotationCount, BigDecimal.valueOf(ltyExportQuotationSheets.size()));
        topTotal.setExportQuotationCountLty(ltyExportCount);
    }

    private static void yoyCalculationOfExports(List<BizSaleQuotationSheetBase> yoyQuotationSheetBases,
                                                SimpleDateFormat sdf, Map<String, BigDecimal> rateMap,
                                                BigDecimal exportQuotationTotal,
                                                BizSalesQuotationAnalysisTopTotalRespVO topTotal,
                                                BigDecimal exportQuotationCount) {
        // 出口报价总额同比计算(去年)
        List<BizSaleQuotationSheetBase> yoyExportQuotationSheets = yoyQuotationSheetBases.stream()
                .filter(i -> SaleQuotationTypeEnum.EXPORT.getVal().equals(i.getQuotationType())).toList();
        BigDecimal yoyExportQuotationTotal = yoyExportQuotationSheets.stream().map(BizSaleQuotationSheetBase::getBaseCurrencyAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        // （本期 - 去年） / 去年 * 100
        BigDecimal yoyExportTotal = JHDateComparisonUtils.compareCalculation(exportQuotationTotal, yoyExportQuotationTotal);
        topTotal.setYoyExportQuotationTotal(yoyExportTotal);
        // 出口报价数同比计算
        BigDecimal yoyExportCount = JHDateComparisonUtils.compareCalculation(exportQuotationCount, BigDecimal.valueOf(yoyExportQuotationSheets.size()));
        topTotal.setExportQuotationCountYoy(yoyExportCount);
    }

    @NotNull
    private static BigDecimal calculateTotalAmount(List<BizSaleQuotationSheetBase> exportQuotationSheets,
                                                   SimpleDateFormat sdf,
                                                   Map<String, BigDecimal> rateMap) {
        BigDecimal exportQuotationTotal = BigDecimal.ZERO;
        for (BizSaleQuotationSheetBase i : exportQuotationSheets) {
            if (Objects.isNull(i.getSubmitDate())) {
                // 如果没有提交时间，取当前时间为提交时间
                i.setSubmitDate(new Date());
            }
            String formatDate = sdf.format(i.getSubmitDate());
            String key = i.getCurrencyName() + "-" + formatDate;
            if (rateMap.containsKey(key)) {
                BigDecimal rate = rateMap.getOrDefault(key, BigDecimal.ONE);
                BigDecimal baseCurrency = i.getTotalOrderAmount().multiply(rate).setScale(2, RoundingMode.HALF_UP);
                exportQuotationTotal = exportQuotationTotal.add(baseCurrency);
            } else if (SupportCurrencyEnum.CNY.getCurrencyNameEn().equals(i.getCurrencyName())) {
                exportQuotationTotal = exportQuotationTotal.add(i.getTotalOrderAmount());
            } else {
                log.warn("Unsupported currency types：{}, sale quotation orderId: {}", i.getCurrencyName(), i.getQuotationId());
                exportQuotationTotal = exportQuotationTotal.add(i.getTotalOrderAmount());
            }
        }
        return exportQuotationTotal;
    }

    /**
     * 按组织本位币展示报价及关联销售成交金额。
     *
     * @param reqVO 报价分析筛选条件
     * @return 报价分析明细分页
     */
    public Page<BizSalesQuotationAnalysisDetailRespVO> getSalesQuotationAnalysisDetail(BizSalesQuotationAnalysisReportReqVO reqVO) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(reqVO.getEndTime())) {
            reqVO.setEndTime(DateUtil.endOfDay(reqVO.getEndTime()));
        }
        reqVO.setOrgId(user.getOrgId());
        // 获取搜索条件范围内所有的报价单集合
        List<BizSaleQuotationSheetBase> quotationSheetBases = saleQuotationSheetService.getBaseMapper().listByAnalysisReport(reqVO);
        if (CollUtil.isEmpty(quotationSheetBases)) {
            return new Page<>();
        }

        // 获取已完成报价单对应销售订单的订单金额
        List<Long> quotationIds = quotationSheetBases.stream().filter(i -> BizOrderStatusEnum.COMPLETED.getValue().equals(i.getSheetStatus()))
                .map(BizSaleQuotationSheetBase::getQuotationId).toList();
        List<BizSalesQuotationSaleOrderRespVO> saleOrderBases = new ArrayList<>();
        if (CollUtil.isNotEmpty(quotationIds)) {
            saleOrderBases = saleQuotationSheetService.getBaseMapper().listSaleByQuotationIds(quotationIds, user.getOrgId());
        }

        // 销售金额已由源单按组织本位币保存，不能再次按人民币牌价换算。
        Map<Long, BigDecimal> saleMap = saleOrderBases.stream().collect(Collectors.toMap(
                BizSalesQuotationSaleOrderRespVO::getQuotationId, sale -> {
                    if (sale.getSaleOrderTotal() == null) {
                        log.warn("报价分析关联销售订单本位币金额缺失，orderId = {}", sale.getSaleOrderId());
                        throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
                    }
                    return sale.getSaleOrderTotal();
                }, BigDecimal::add));

        Map<UserDeptKey, List<BizSaleQuotationSheetBase>> dataMap = quotationSheetBases.stream().collect(Collectors.groupingBy(
                i -> new UserDeptKey(i.getPreparedBy(), i.getQuotationDeptId(), i.getQuotationType())
        ));
        List<BizSalesQuotationAnalysisDetailRespVO> detailRespVOS = new ArrayList<>();
        dataMap.forEach((key, value) -> {
            BizSalesQuotationAnalysisDetailRespVO respVO = new BizSalesQuotationAnalysisDetailRespVO();
            if (!value.isEmpty()) {
                respVO.setDeptName(value.get(0).getQuotationDeptName());
                respVO.setCreatorName(value.get(0).getPreparedName());
                respVO.setQuotationType(value.get(0).getQuotationType());
            }
            // 单据数量
            long orderCount = value.stream().map(BizSaleQuotationSheetBase::getQuotationId).distinct().count();
            respVO.setOrderCount(orderCount);
            // 客户数
            long crmCount = value.stream().map(BizSaleQuotationSheetBase::getCustomerId).distinct().count();
            respVO.setCrmCount(crmCount);
            // 国家数
            long countryCount = value.stream().map(BizSaleQuotationSheetBase::getCountryName).distinct().count();
            respVO.setCountryCount(countryCount);
            // 报价转化率
            BigDecimal quotationConversionRate = BigDecimal.ZERO;
            Set<BizSaleQuotationSheetBase> completedSheets = value.stream()
                    .filter(i -> BizOrderStatusEnum.COMPLETED.getValue().equals(i.getSheetStatus()))
                    .collect(Collectors.toSet());
            if (CollUtil.isNotEmpty(completedSheets)) {
                quotationConversionRate = BigDecimal.valueOf(completedSheets.size()).divide(BigDecimal.valueOf(value.size()), 2, RoundingMode.HALF_UP)
                        .multiply(NumberConstants.DECIMAL_ONE_HUNDRED);
            }
            respVO.setQuotationConversionRate(quotationConversionRate);
            // 报价总额
            BigDecimal quotationTotal = BigDecimal.ZERO;
            // 实际成交额
            BigDecimal actualDealTotal = BigDecimal.ZERO;
            for (BizSaleQuotationSheetBase i : value) {
                quotationTotal = quotationTotal.add(i.getBaseCurrencyAmount());
                if (saleMap.containsKey(i.getQuotationId())) {
                    actualDealTotal = actualDealTotal.add(saleMap.get(i.getQuotationId()));
                }
            }
            respVO.setQuotationTotal(settingAmountFormat(quotationTotal));
            respVO.setActualDealTotal(settingAmountFormat(actualDealTotal));
            detailRespVOS.add(respVO);
        });

        resultSorted(reqVO, detailRespVOS);

        return PageUtil.getPage(detailRespVOS, reqVO.getPageNum(), reqVO.getPageSize());
    }

    private static void resultSorted(BizSalesQuotationAnalysisReportReqVO reqVO, List<BizSalesQuotationAnalysisDetailRespVO> detailRespVOS) {
        BizSalesQuotationAnalysisSortFieldEnum sortFieldEnum = BizSalesQuotationAnalysisSortFieldEnum.getEnumByValue(reqVO.getSortFields());
        switch (sortFieldEnum) {
            case ORDER_NUMBER:
                if (CharSequenceUtil.isBlank(reqVO.getSortMark()) || "DESC".equals(reqVO.getSortMark())) {
                    detailRespVOS.sort(Comparator.comparing(BizSalesQuotationAnalysisDetailRespVO::getOrderCount).reversed());
                }
                if ("ASC".equals(reqVO.getSortMark())) {
                    detailRespVOS.sort(Comparator.comparing(BizSalesQuotationAnalysisDetailRespVO::getOrderCount));
                }
                break;
            case CUSTOMER_NUMBER:
                if (CharSequenceUtil.isBlank(reqVO.getSortMark()) || "DESC".equals(reqVO.getSortMark())) {
                    detailRespVOS.sort(Comparator.comparing(BizSalesQuotationAnalysisDetailRespVO::getCrmCount).reversed());
                }
                if ("ASC".equals(reqVO.getSortMark())) {
                    detailRespVOS.sort(Comparator.comparing(BizSalesQuotationAnalysisDetailRespVO::getCrmCount));
                }
                break;
            case COUNTRY_NUMBER:
                if (CharSequenceUtil.isBlank(reqVO.getSortMark()) || "DESC".equals(reqVO.getSortMark())) {
                    detailRespVOS.sort(Comparator.comparing(BizSalesQuotationAnalysisDetailRespVO::getCountryCount).reversed());
                }
                if ("ASC".equals(reqVO.getSortMark())) {
                    detailRespVOS.sort(Comparator.comparing(BizSalesQuotationAnalysisDetailRespVO::getCountryCount));
                }
                break;
            case QUOTATION_CONVERSION_RATE:
                if (CharSequenceUtil.isBlank(reqVO.getSortMark()) || "DESC".equals(reqVO.getSortMark())) {
                    detailRespVOS.sort(Comparator.comparing(BizSalesQuotationAnalysisDetailRespVO::getQuotationConversionRate).reversed());
                }
                if ("ASC".equals(reqVO.getSortMark())) {
                    detailRespVOS
                            .sort(Comparator.comparing(BizSalesQuotationAnalysisDetailRespVO::getQuotationConversionRate));
                }
                break;
            case QUOTATION_TOTAL:
                if (CharSequenceUtil.isBlank(reqVO.getSortMark()) || "DESC".equals(reqVO.getSortMark())) {
                    detailRespVOS.sort(Comparator.comparing(BizSalesQuotationAnalysisDetailRespVO::getQuotationTotal).reversed());
                }
                if ("ASC".equals(reqVO.getSortMark())) {
                    detailRespVOS.sort(Comparator.comparing(BizSalesQuotationAnalysisDetailRespVO::getQuotationTotal));
                }
                break;
            case ACTUAL_DEAL_TOTAL:
                if (CharSequenceUtil.isBlank(reqVO.getSortMark()) || "DESC".equals(reqVO.getSortMark())) {
                    detailRespVOS.sort(Comparator.comparing(BizSalesQuotationAnalysisDetailRespVO::getActualDealTotal).reversed());
                }
                if ("ASC".equals(reqVO.getSortMark())) {
                    detailRespVOS.sort(Comparator.comparing(BizSalesQuotationAnalysisDetailRespVO::getActualDealTotal));
                }
                break;
            default:
                break;
        }
    }

    public List<UserIdName> userDropDownBox(BizSalesQuotationAnalysisReportReqVO reqVO) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(reqVO.getEndTime())) {
            reqVO.setEndTime(DateUtil.endOfDay(reqVO.getEndTime()));
        }
        reqVO.setOrgId(user.getOrgId());
        // 获取搜索条件范围内所有的报价单集合
        List<BizSaleQuotationSheetBase> quotationSheetBases = saleQuotationSheetService.getBaseMapper().listByAnalysisReport(reqVO);
        if (Objects.isNull(quotationSheetBases)) {
            return new ArrayList<>();
        }

        List<Long> userIds = quotationSheetBases.stream().map(BizSaleQuotationSheetBase::getPreparedBy).toList();
        List<SysUser> userInfo = userService.getEnableWithinTheCurrentTime(userIds, reqVO.getStartTime(), reqVO.getEndTime());
        if (CollUtil.isNotEmpty(userInfo)) {
            return userInfo.stream().map(i -> new UserIdName(i.getUserId(), i.getRealName())).distinct().toList();
        }
        return new ArrayList<>();
    }

    public List<DeptIdName> deptDropDownBox(BizSalesQuotationAnalysisReportReqVO reqVO) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(reqVO.getEndTime())) {
            reqVO.setEndTime(DateUtil.endOfDay(reqVO.getEndTime()));
        }
        reqVO.setOrgId(user.getOrgId());
        // 获取搜索条件范围内所有的报价单集合
        List<BizSaleQuotationSheetBase> quotationSheetBases = saleQuotationSheetService.getBaseMapper().listByAnalysisReport(reqVO);
        if (Objects.isNull(quotationSheetBases)) {
            return new ArrayList<>();
        }
        Set<Long> deptIds = quotationSheetBases.stream().map(BizSaleQuotationSheetBase::getQuotationDeptId).collect(Collectors.toSet());
        List<SysDeptListVo> deptInfo = sysDeptService.getDeptListByIds(deptIds);
        if (CollUtil.isNotEmpty(deptInfo)) {
            return deptInfo.stream().map(i -> new DeptIdName(i.getDeptId(), i.getDeptName())).distinct().toList();
        }
        return new ArrayList<>();
    }
}
