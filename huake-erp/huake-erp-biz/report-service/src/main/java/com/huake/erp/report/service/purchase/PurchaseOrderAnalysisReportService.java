package com.huake.erp.report.service.purchase;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.dao.BizPurchaseOrderBaseMapper;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.enums.PurchaseTypeEnum;
import com.huake.erp.common.tools.util.JHDateComparisonUtils;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.report.vo.req.purchase.PurchaseOrderAnalysisReportReqVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseAnalysisOrderAmountExtVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseAnalysisOrderAmountRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseAnalysisOrderQuantityRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseAnalysisOrderTypeDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseOrderAnalysisReportRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseOrderAnalysisReportTotalRespVO;
import com.huake.erp.report.vo.resp.purchase.PurchaseOrderTrendAnalysisRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.AmountUtil.compareCalculation;
import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-07
 */
@Service
public class PurchaseOrderAnalysisReportService {

    @Resource
    private BizPurchaseOrderBaseMapper purchaseOrderBaseMapper;
    @Resource
    private SysDeptService deptService;

    public BaseResult<PurchaseOrderAnalysisReportTotalRespVO> getPurchaseOrderAnalysisReportTotal(
            PurchaseOrderAnalysisReportReqVo reqVo) {
        setQueryParameters(reqVo);

        PurchaseOrderAnalysisReportTotalRespVO finalResult = purchaseOrderBaseMapper.getPurchaseOrderAnalysisReportTotal(reqVo);

        Date startTime = reqVo.getStartTime();
        Date endTime = reqVo.getEndTime();

        // 计算同比日期
        reqVo.setStartTime(JHDateComparisonUtils.getYearOverYearDate(startTime));
        reqVo.setEndTime(JHDateComparisonUtils.getYearOverYearDate(endTime));
        // 获取同比数据
        PurchaseOrderAnalysisReportTotalRespVO yoyData = purchaseOrderBaseMapper.getPurchaseOrderAnalysisReportTotal(reqVo);

        finalResult.setPurchaseTotalAmountYoy(compareCalculation(finalResult.getPurchaseTotalAmount(), yoyData.getPurchaseTotalAmount()));
        finalResult.setPurchaseOrderTotalCountYoy(compareCalculation(BigDecimal.valueOf(finalResult.getPurchaseOrderTotalCount()),
                BigDecimal.valueOf(yoyData.getPurchaseOrderTotalCount())));

        finalResult.setExportPurchaseTotalAmountYoy(compareCalculation(finalResult.getExportPurchaseTotalAmount(), yoyData.getExportPurchaseTotalAmount()));
        finalResult.setExportPurchaseOrderTotalCountYoy(compareCalculation(BigDecimal.valueOf(finalResult.getExportPurchaseOrderTotalCount()),
                BigDecimal.valueOf(yoyData.getExportPurchaseOrderTotalCount())));

        finalResult.setInSalePurchaseTotalAmountYoy(compareCalculation(finalResult.getInSalePurchaseTotalAmount(), yoyData.getInSalePurchaseTotalAmount()));
        finalResult.setInSalePurchaseOrderTotalCountYoy(compareCalculation(BigDecimal.valueOf(finalResult.getInSalePurchaseOrderTotalCount()),
                BigDecimal.valueOf(yoyData.getInSalePurchaseOrderTotalCount())));

        finalResult.setInventoryPurchaseTotalAmountYoy(compareCalculation(finalResult.getInventoryPurchaseTotalAmount(), yoyData.getInventoryPurchaseTotalAmount()));
        finalResult.setInventoryPurchaseOrderTotalCountYoy(compareCalculation(BigDecimal.valueOf(finalResult.getInventoryPurchaseOrderTotalCount()),
                BigDecimal.valueOf(yoyData.getInventoryPurchaseOrderTotalCount())));

        finalResult.setOtherPurchaseTotalAmountYoy(compareCalculation(finalResult.getOtherPurchaseTotalAmount(), yoyData.getOtherPurchaseTotalAmount()));
        finalResult.setOtherPurchaseOrderTotalCountYoy(compareCalculation(BigDecimal.valueOf(finalResult.getOtherPurchaseOrderTotalCount()),
                BigDecimal.valueOf(yoyData.getOtherPurchaseOrderTotalCount())));

        finalResult.setMergePurchaseTotalAmountYoy(compareCalculation(finalResult.getMergePurchaseTotalAmount(), yoyData.getMergePurchaseTotalAmount()));
        finalResult.setMergePurchaseOrderTotalCountYoy(compareCalculation(BigDecimal.valueOf(finalResult.getMergePurchaseOrderTotalCount()),
                BigDecimal.valueOf(yoyData.getMergePurchaseOrderTotalCount())));

        // 计算环比日期
        reqVo.setStartTime(JHDateComparisonUtils.getMonthOverMonthDate(startTime));
        reqVo.setEndTime(JHDateComparisonUtils.getMonthOverMonthDate(endTime));
        // 获取同比数据
        PurchaseOrderAnalysisReportTotalRespVO ltyData = purchaseOrderBaseMapper.getPurchaseOrderAnalysisReportTotal(reqVo);

        finalResult.setPurchaseTotalAmountLty(compareCalculation(finalResult.getPurchaseTotalAmount(), ltyData.getPurchaseTotalAmount()));
        finalResult.setPurchaseOrderTotalCountLty(compareCalculation(BigDecimal.valueOf(finalResult.getPurchaseOrderTotalCount()),
                BigDecimal.valueOf(ltyData.getPurchaseOrderTotalCount())));

        finalResult.setExportPurchaseTotalAmountLty(compareCalculation(finalResult.getExportPurchaseTotalAmount(), ltyData.getExportPurchaseTotalAmount()));
        finalResult.setExportPurchaseOrderTotalCountLty(compareCalculation(BigDecimal.valueOf(finalResult.getExportPurchaseOrderTotalCount()),
                BigDecimal.valueOf(ltyData.getExportPurchaseOrderTotalCount())));

        finalResult.setInSalePurchaseTotalAmountLty(compareCalculation(finalResult.getInSalePurchaseTotalAmount(), ltyData.getInSalePurchaseTotalAmount()));
        finalResult.setInSalePurchaseOrderTotalCountLty(compareCalculation(BigDecimal.valueOf(finalResult.getInSalePurchaseOrderTotalCount()),
                BigDecimal.valueOf(ltyData.getInSalePurchaseOrderTotalCount())));

        finalResult.setInventoryPurchaseTotalAmountLty(compareCalculation(finalResult.getInventoryPurchaseTotalAmount(), ltyData.getInventoryPurchaseTotalAmount()));
        finalResult.setInventoryPurchaseOrderTotalCountLty(compareCalculation(BigDecimal.valueOf(finalResult.getInventoryPurchaseOrderTotalCount()),
                BigDecimal.valueOf(ltyData.getInventoryPurchaseOrderTotalCount())));

        finalResult.setOtherPurchaseTotalAmountLty(compareCalculation(finalResult.getOtherPurchaseTotalAmount(), ltyData.getOtherPurchaseTotalAmount()));
        finalResult.setOtherPurchaseOrderTotalCountLty(compareCalculation(BigDecimal.valueOf(finalResult.getOtherPurchaseOrderTotalCount()),
                BigDecimal.valueOf(ltyData.getOtherPurchaseOrderTotalCount())));

        finalResult.setMergePurchaseTotalAmountLty(compareCalculation(finalResult.getMergePurchaseTotalAmount(), ltyData.getMergePurchaseTotalAmount()));
        finalResult.setMergePurchaseOrderTotalCountLty(compareCalculation(BigDecimal.valueOf(finalResult.getMergePurchaseOrderTotalCount()),
                BigDecimal.valueOf(ltyData.getMergePurchaseOrderTotalCount())));

        finalResult.setPurchaseTotalAmount(settingAmountFormat(finalResult.getPurchaseTotalAmount()));
        finalResult.setExportPurchaseTotalAmount(settingAmountFormat(finalResult.getExportPurchaseTotalAmount()));
        finalResult.setInSalePurchaseTotalAmount(settingAmountFormat(finalResult.getInSalePurchaseTotalAmount()));
        finalResult.setInventoryPurchaseTotalAmount(settingAmountFormat(finalResult.getInventoryPurchaseTotalAmount()));
        finalResult.setOtherPurchaseTotalAmount(settingAmountFormat(finalResult.getOtherPurchaseTotalAmount()));
        finalResult.setMergePurchaseTotalAmount(settingAmountFormat(finalResult.getMergePurchaseTotalAmount()));
        return BaseResult.ofSuccess(finalResult);
    }

    public BaseResult<PurchaseOrderAnalysisReportRespVo> getPurchaseOrderAnalysisReportTop(PurchaseOrderAnalysisReportReqVo reqVo) {
        setQueryParameters(reqVo);

        Date startTime = reqVo.getStartTime();
        Date endTime = reqVo.getEndTime();
        // 计算同比日期
        Date yoyStartTime = JHDateComparisonUtils.getYearOverYearDate(startTime);
        Date yoyEndTime = JHDateComparisonUtils.getYearOverYearDate(endTime);

        // 计算环比日期
        Date ltyStartTime = JHDateComparisonUtils.getMonthOverMonthDate(startTime);
        Date ltyEndTime = JHDateComparisonUtils.getMonthOverMonthDate(endTime);

        // 获取全部采购订单数据
        List<BizPurchaseOrderBase> purchaseOrders = purchaseOrderBaseMapper.getPurchaseAnalysisOrderData(reqVo);
        PurchaseOrderAnalysisReportRespVo reportRespVo = new PurchaseOrderAnalysisReportRespVo();
        if (CollUtil.isEmpty(purchaseOrders)) {
            reportRespVo.setPurchaseAnalysisOrderQuantityRespVo(new PurchaseAnalysisOrderQuantityRespVo());
            reportRespVo.setPurchaseAnalysisOrderAmountRespVo(new PurchaseAnalysisOrderAmountRespVo());
            return BaseResult.ofSuccess(reportRespVo);
        }

        // 数据处理：将所有金额换算为本位币并计算采购订单总金额
        BigDecimal totalPurchaseOrderAmount = processPurchaseOrders(purchaseOrders);

        // 订单金额数据获取
        PurchaseAnalysisOrderAmountRespVo orderAmountRespVo = new PurchaseAnalysisOrderAmountRespVo();
        PurchaseAnalysisOrderQuantityRespVo orderQuantityRespVo = new PurchaseAnalysisOrderQuantityRespVo();
        orderQuantityRespVo.setTotalPurchaseOrder(purchaseOrders.size());

        // 计算不同类型采购订单的数据
        List<PurchaseAnalysisOrderAmountExtVo> amountExtVos =
                calculateDifferentTypeData(purchaseOrders, totalPurchaseOrderAmount, orderQuantityRespVo);

        // 设置采购订单总额
        orderAmountRespVo.setTotalPurchaseOrderAmount(settingAmountFormat(totalPurchaseOrderAmount));

        // 计算同比数据
        calculateComparisonData(reqVo, yoyStartTime, yoyEndTime, "yoy", orderAmountRespVo, orderQuantityRespVo);

        // 计算环比数据
        calculateComparisonData(reqVo, ltyStartTime, ltyEndTime, "lty", orderAmountRespVo, orderQuantityRespVo);

        // 构建响应对象
        orderAmountRespVo.setOrderAmountExtVo(amountExtVos);
        reportRespVo.setPurchaseAnalysisOrderAmountRespVo(orderAmountRespVo);
        reportRespVo.setPurchaseAnalysisOrderQuantityRespVo(orderQuantityRespVo);
        return BaseResult.ofSuccess(reportRespVo);
    }

    private void calculateComparisonData(PurchaseOrderAnalysisReportReqVo reqVo,
                                         Date startTime,
                                         Date endTime,
                                         String comparisonType,
                                         PurchaseAnalysisOrderAmountRespVo orderAmountRespVo,
                                         PurchaseAnalysisOrderQuantityRespVo orderQuantityRespVo) {

        reqVo.setStartTime(startTime);
        reqVo.setEndTime(endTime);
        List<BizPurchaseOrderBase> comparisonOrders = purchaseOrderBaseMapper.getPurchaseAnalysisOrderData(reqVo);
        if (comparisonOrders == null) {
            comparisonOrders = Collections.emptyList();
        }

        BigDecimal comparisonTotalAmount = BigDecimal.ZERO;
        for (BizPurchaseOrderBase i : comparisonOrders) {
            if (Objects.nonNull(i.getBaseCurrencyAmount())) {
                comparisonTotalAmount = comparisonTotalAmount.add(i.getBaseCurrencyAmount());
            }
        }

        BigDecimal quantityComparison = compareCalculation(BigDecimal.valueOf(orderQuantityRespVo.getTotalPurchaseOrder()),
                BigDecimal.valueOf(comparisonOrders.size()));
        BigDecimal amountComparison = compareCalculation(orderAmountRespVo.getTotalPurchaseOrderAmount(), comparisonTotalAmount);

        if ("yoy".equals(comparisonType)) {
            orderQuantityRespVo.setCompareToYoy(quantityComparison != null ? quantityComparison.toString() : null);
            orderAmountRespVo.setCompareToYoy(amountComparison != null ? amountComparison.toString() : null);
        }
        if ("lty".equals(comparisonType)) {
            orderQuantityRespVo.setCompareToLty(quantityComparison != null ? quantityComparison.toString() : null);
            orderAmountRespVo.setCompareToLty(amountComparison != null ? amountComparison.toString() : null);
        }
    }

    private List<PurchaseAnalysisOrderAmountExtVo> calculateDifferentTypeData(List<BizPurchaseOrderBase> purchaseOrders,
                                                                              BigDecimal totalPurchaseOrderAmount,
                                                                              PurchaseAnalysisOrderQuantityRespVo orderQuantityRespVo) {
        Map<Integer, List<BizPurchaseOrderBase>> typeMap = purchaseOrders.stream()
                .collect(Collectors.groupingBy(order -> Optional.ofNullable(order.getPurchaseType()).orElse(5)));

        List<PurchaseAnalysisOrderAmountExtVo> amountExtVos = new ArrayList<>();
        for (Map.Entry<Integer, List<BizPurchaseOrderBase>> entry : typeMap.entrySet()) {
            Integer purchaseType = entry.getKey();
            List<BizPurchaseOrderBase> orders = entry.getValue();

            PurchaseAnalysisOrderAmountExtVo amountExtVo = new PurchaseAnalysisOrderAmountExtVo();
            BigDecimal purchaseAmount = orders.stream()
                    .map(BizPurchaseOrderBase::getBaseCurrencyAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            if (BigDecimal.ZERO.compareTo(totalPurchaseOrderAmount) != 0) {
                BigDecimal amountProportion = purchaseAmount.divide(totalPurchaseOrderAmount, 2, RoundingMode.HALF_UP)
                        .multiply(BigDecimal.valueOf(NumberConstants.ONE_HUNDRED));
                amountExtVo.setAmountProportion(amountProportion.toString());
            } else {
                amountExtVo.setAmountProportion(null);
            }

            amountExtVo.setPurchaseType(purchaseType);
            amountExtVo.setOrderAmount(settingAmountFormat(purchaseAmount));
            amountExtVo.setOrderNum(orders.size());
            amountExtVos.add(amountExtVo);

            updateOrderQuantityRespVo(orderQuantityRespVo, PurchaseTypeEnum.getByValue(purchaseType), orders.size());
        }
        return amountExtVos;
    }

    private void updateOrderQuantityRespVo(PurchaseAnalysisOrderQuantityRespVo orderQuantityRespVo,
                                           PurchaseTypeEnum purchaseType,
                                           int count) {
        // 根据采购类型设置值，采购类型见枚举 PurchaseTypeEnum
        switch (purchaseType) {
            case DOMESTIC:
                orderQuantityRespVo.setDomesticTypeNum(count);
                break;
            case EXPORT:
                orderQuantityRespVo.setExportTypeNum(count);
                break;
            case INVENTORY:
                orderQuantityRespVo.setInventoryTypeNum(count);
                break;
            case RESTS:
                orderQuantityRespVo.setOtherTypeNum(count);
                break;
            default:
                break;
        }
    }

    @NotNull
    private static BigDecimal processPurchaseOrders(List<BizPurchaseOrderBase> purchaseOrders) {
        BigDecimal totalPurchaseOrderAmount = BigDecimal.ZERO;
        for (BizPurchaseOrderBase i : purchaseOrders) {
            if (Objects.nonNull(i.getBaseCurrencyAmount())) {
                totalPurchaseOrderAmount = totalPurchaseOrderAmount.add(i.getBaseCurrencyAmount());
            }
        }
        return totalPurchaseOrderAmount;
    }

    private void setQueryParameters(PurchaseOrderAnalysisReportReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        // 设置结束时间为最后一天的结束时间
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        // 设置组织id
        reqVo.setOrgId(user.getOrgId());
        // 如果有部门id，则获取部门下所有人的id
        if (CollUtil.isNotEmpty(reqVo.getDeptIds())) {
            List<Long> userIdsByDeptIds = deptService.getUserIdsByDeptIds(reqVo.getDeptIds());
            if (CollUtil.isNotEmpty(reqVo.getCreateIds())) {
                reqVo.getCreateIds().addAll(userIdsByDeptIds);
            } else {
                reqVo.setCreateIds(userIdsByDeptIds);
            }
        }
    }

    public BaseResult<Page<PurchaseAnalysisOrderTypeDetailRespVo>> getPurchaseOrderAnalysisReportMiddle(PurchaseOrderAnalysisReportReqVo reqVo) {
        Page<PurchaseAnalysisOrderTypeDetailRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        if (CollUtil.isNotEmpty(reqVo.getDeptIds())) {
            List<Long> userIdsByDeptIds = deptService.getUserIdsByDeptIds(reqVo.getDeptIds());
            if (CollUtil.isNotEmpty(reqVo.getCreateIds())) {
                reqVo.getCreateIds().addAll(userIdsByDeptIds);
            } else {
                reqVo.setCreateIds(userIdsByDeptIds);
            }
        }
        Page<PurchaseAnalysisOrderTypeDetailRespVo> iPage = purchaseOrderBaseMapper.listOrderTypeDetail(page, reqVo);
        List<PurchaseAnalysisOrderTypeDetailRespVo> records = iPage.getRecords();
        Set<Long> userIds = records.stream().map(PurchaseAnalysisOrderTypeDetailRespVo::getCreateBy).collect(Collectors.toSet());
        List<SysUserDeptRespVo> userDeptByUserIds = deptService.getUserDeptByUserIds(user.getOrgId(), userIds);
        Map<Long, List<SysDept>> userDeptsMap = userDeptByUserIds.stream().collect(Collectors.toMap(SysUserDeptRespVo::getUserId, SysUserDeptRespVo::getDepts));
        records.forEach(i -> {
            if (userDeptsMap.containsKey(i.getCreateBy())) {
                List<SysDept> sysDepts = userDeptsMap.get(i.getCreateBy());
                i.setDeptName(sysDepts.stream().map(SysDept::getDeptName).collect(Collectors.joining(",")));
            }
            i.setTotalOrderAmount(settingAmountFormat(i.getTotalOrderAmount()));
            i.setAverageOrderPrice(settingAmountFormat(i.getAverageOrderPrice()));
            i.setTotalExportPurchases(settingAmountFormat(i.getTotalExportPurchases()));
            i.setAverageExportPurchasePrice(settingAmountFormat(i.getAverageExportPurchasePrice()));
            i.setTotalDomesticPurchases(settingAmountFormat(i.getTotalDomesticPurchases()));
            i.setAverageDomesticPurchasePrice(settingAmountFormat(i.getAverageDomesticPurchasePrice()));
            i.setTotalInventoryPurchases(settingAmountFormat(i.getTotalInventoryPurchases()));
            i.setAverageInventoryPurchasePrice(settingAmountFormat(i.getAverageInventoryPurchasePrice()));
            i.setTotalOtherPurchases(settingAmountFormat(i.getTotalOtherPurchases()));
            i.setAverageOtherPurchasePrice(settingAmountFormat(i.getAverageOtherPurchasePrice()));
        });
        return BaseResult.ofSuccess(iPage);
    }

    private Map<YearMonth, List<BizPurchaseOrderBase>> groupOrdersByMonth(List<BizPurchaseOrderBase> orders) {
        return orders.stream()
                .collect(Collectors.groupingBy(order -> {
                    Calendar calendar = Calendar.getInstance();
                    calendar.setTime(order.getCreateTime());
                    return YearMonth.of(calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH) + 1);
                }));
    }


    private Map<YearMonth, List<BizPurchaseOrderBase>> completeMonths(int year, Map<YearMonth, List<BizPurchaseOrderBase>> groupedByMonth) {
        YearMonth startMonth = YearMonth.of(year, 1);
        YearMonth endMonth = YearMonth.of(year, 12);

        List<YearMonth> allMonths = new ArrayList<>();
        for (int i = 0; i <= endMonth.minusMonths(startMonth.getMonthValue()).getMonthValue(); i++) {
            allMonths.add(startMonth.plusMonths(i));
        }

        return allMonths.stream()
                .collect(Collectors.toMap(
                        month -> month,
                        month -> groupedByMonth.getOrDefault(month, Collections.emptyList())
                ));
    }

    public BaseResult<List<PurchaseOrderTrendAnalysisRespVo>> getPurchaseOrderAnalysisReportBottom(PurchaseOrderAnalysisReportReqVo reqVo) {
        // 获取全部采购订单数据
        List<BizPurchaseOrderBase> purchaseOrders = purchaseOrderBaseMapper.getPurchaseAnalysisOrderData(reqVo);

        // 指定年份
        int year = reqVo.getTrendQueryTime();
        // 按月份分组
        Map<YearMonth, List<BizPurchaseOrderBase>> groupedByMonth = groupOrdersByMonth(purchaseOrders);

        // 补全 12 个月，当前时间范围数据
        Map<YearMonth, List<BizPurchaseOrderBase>> result = completeMonths(year, groupedByMonth);

        // 获取同比订单数据
        reqVo.setTrendQueryTime(year - 1);
        List<BizPurchaseOrderBase> yoyPurchaseOrders = purchaseOrderBaseMapper.getPurchaseAnalysisOrderData(reqVo);

        Map<YearMonth, List<BizPurchaseOrderBase>> groupedByMonthYoy = groupOrdersByMonth(yoyPurchaseOrders);

        List<PurchaseOrderTrendAnalysisRespVo> respVos = new ArrayList<>();

        result.forEach((month, orders) -> {
            PurchaseOrderTrendAnalysisRespVo respVo = createResponseVo(month, orders, groupedByMonthYoy, reqVo.getTrendQueryType(), result);
            respVos.add(respVo);
        });

        return BaseResult.ofSuccess(respVos.stream().sorted(Comparator.comparing(PurchaseOrderTrendAnalysisRespVo::getMonth)).toList());
    }

    private PurchaseOrderTrendAnalysisRespVo createResponseVo(YearMonth month,
                                                              List<BizPurchaseOrderBase> orders,
                                                              Map<YearMonth, List<BizPurchaseOrderBase>> groupedByMonthYoy,
                                                              Integer trendQueryType,
                                                              Map<YearMonth, List<BizPurchaseOrderBase>> currentOrders) {
        PurchaseOrderTrendAnalysisRespVo respVo = new PurchaseOrderTrendAnalysisRespVo();
        // 设置月份
        respVo.setMonth(month.getMonthValue());

        // 分组订单
        Map<Integer, List<BizPurchaseOrderBase>> orderMap =
                orders.stream().collect(Collectors.groupingBy(BizPurchaseOrderBase::getPurchaseType));

        BigDecimal exportTotal = calculateTotal(orderMap.getOrDefault(PurchaseTypeEnum.EXPORT.getVal(), Collections.emptyList()), trendQueryType);
        BigDecimal domesticTotal = calculateTotal(orderMap.getOrDefault(PurchaseTypeEnum.DOMESTIC.getVal(), Collections.emptyList()), trendQueryType);
        BigDecimal inventoryTotal = calculateTotal(orderMap.getOrDefault(PurchaseTypeEnum.INVENTORY.getVal(), Collections.emptyList()), trendQueryType);
        BigDecimal othersTotal = calculateTotal(orderMap.getOrDefault(PurchaseTypeEnum.RESTS.getVal(), Collections.emptyList()), trendQueryType);

        setAmounts(respVo, exportTotal, domesticTotal, inventoryTotal, othersTotal);

        // 同比计算
        calculateYoY(respVo, groupedByMonthYoy.getOrDefault(month.plusYears(-1), Collections.emptyList()), orderMap, trendQueryType);

        // 环比计算
        calculateLTY(respVo, groupedByMonthYoy, month, orderMap, trendQueryType, currentOrders);

        return respVo;
    }

    private void calculateLTY(PurchaseOrderTrendAnalysisRespVo respVo,
                              Map<YearMonth, List<BizPurchaseOrderBase>> groupedByMonthYoy,
                              YearMonth month,
                              Map<Integer, List<BizPurchaseOrderBase>> orderMap,
                              Integer trendQueryType, Map<YearMonth, List<BizPurchaseOrderBase>> currentOrders) {
        String lty = "lty";
        // 特殊处理一月份
        if (month.getMonthValue() == 1) {
            List<BizPurchaseOrderBase> ltyOrders =
                    groupedByMonthYoy.getOrDefault(YearMonth.of(month.getYear() - 1, 12), Collections.emptyList());
            if (!ltyOrders.isEmpty()) {
                Map<Integer, List<BizPurchaseOrderBase>> ltyOrderMap =
                        ltyOrders.stream().collect(Collectors.groupingBy(BizPurchaseOrderBase::getPurchaseType));
                if (NumberConstants.INTEGER_ONE.equals(trendQueryType)) {
                    setComparison(respVo,
                            orderMap.getOrDefault(PurchaseTypeEnum.EXPORT.getVal(), Collections.emptyList()),
                            ltyOrderMap.getOrDefault(PurchaseTypeEnum.EXPORT.getVal(), Collections.emptyList()),
                            PurchaseTypeEnum.EXPORT, lty);
                    setComparison(respVo,
                            orderMap.getOrDefault(PurchaseTypeEnum.DOMESTIC.getVal(), Collections.emptyList()),
                            ltyOrderMap.getOrDefault(PurchaseTypeEnum.DOMESTIC.getVal(), Collections.emptyList()),
                            PurchaseTypeEnum.DOMESTIC, lty);
                    setComparison(respVo,
                            orderMap.getOrDefault(PurchaseTypeEnum.INVENTORY.getVal(), Collections.emptyList()),
                            ltyOrderMap.getOrDefault(PurchaseTypeEnum.INVENTORY.getVal(), Collections.emptyList()),
                            PurchaseTypeEnum.INVENTORY, lty);
                    setComparison(respVo,
                            orderMap.getOrDefault(PurchaseTypeEnum.RESTS.getVal(), Collections.emptyList()),
                            ltyOrderMap.getOrDefault(PurchaseTypeEnum.RESTS.getVal(), Collections.emptyList()),
                            PurchaseTypeEnum.RESTS, lty);
                } else if (NumberConstants.INTEGER_TWO.equals(trendQueryType)) {
                    setComparisonByCount(respVo,
                            orderMap.getOrDefault(PurchaseTypeEnum.EXPORT.getVal(), Collections.emptyList()),
                            ltyOrderMap.getOrDefault(PurchaseTypeEnum.EXPORT.getVal(), Collections.emptyList()),
                            PurchaseTypeEnum.EXPORT, lty);
                    setComparisonByCount(respVo,
                            orderMap.getOrDefault(PurchaseTypeEnum.DOMESTIC.getVal(), Collections.emptyList()),
                            ltyOrderMap.getOrDefault(PurchaseTypeEnum.DOMESTIC.getVal(), Collections.emptyList()),
                            PurchaseTypeEnum.DOMESTIC, lty);
                    setComparisonByCount(respVo,
                            orderMap.getOrDefault(PurchaseTypeEnum.INVENTORY.getVal(), Collections.emptyList()),
                            ltyOrderMap.getOrDefault(PurchaseTypeEnum.INVENTORY.getVal(), Collections.emptyList()),
                            PurchaseTypeEnum.INVENTORY, lty);
                    setComparisonByCount(respVo,
                            orderMap.getOrDefault(PurchaseTypeEnum.RESTS.getVal(), Collections.emptyList()),
                            ltyOrderMap.getOrDefault(PurchaseTypeEnum.RESTS.getVal(), Collections.emptyList()),
                            PurchaseTypeEnum.RESTS, lty);
                }
            }
        } else {
            List<BizPurchaseOrderBase> preMouthOrders =
                    currentOrders.getOrDefault(YearMonth.of(month.getYear(), month.getMonthValue() - 1),
                            Collections.emptyList());
            if (!preMouthOrders.isEmpty()) {
                Map<Integer, List<BizPurchaseOrderBase>> ltyOrderMap =
                        preMouthOrders.stream().collect(Collectors.groupingBy(BizPurchaseOrderBase::getPurchaseType));
                if (NumberConstants.INTEGER_ONE.equals(trendQueryType)) {
                    setComparison(respVo,
                            orderMap.getOrDefault(PurchaseTypeEnum.EXPORT.getVal(), Collections.emptyList()),
                            ltyOrderMap.getOrDefault(PurchaseTypeEnum.EXPORT.getVal(), Collections.emptyList()),
                            PurchaseTypeEnum.EXPORT, lty);
                    setComparison(respVo,
                            orderMap.getOrDefault(PurchaseTypeEnum.DOMESTIC.getVal(), Collections.emptyList()),
                            ltyOrderMap.getOrDefault(PurchaseTypeEnum.DOMESTIC.getVal(), Collections.emptyList()),
                            PurchaseTypeEnum.DOMESTIC, lty);
                    setComparison(respVo,
                            orderMap.getOrDefault(PurchaseTypeEnum.INVENTORY.getVal(), Collections.emptyList()),
                            ltyOrderMap.getOrDefault(PurchaseTypeEnum.INVENTORY.getVal(), Collections.emptyList()),
                            PurchaseTypeEnum.INVENTORY, lty);
                    setComparison(respVo,
                            orderMap.getOrDefault(PurchaseTypeEnum.RESTS.getVal(), Collections.emptyList()),
                            ltyOrderMap.getOrDefault(PurchaseTypeEnum.RESTS.getVal(), Collections.emptyList()),
                            PurchaseTypeEnum.RESTS, lty);
                } else if (NumberConstants.INTEGER_TWO.equals(trendQueryType)) {
                    setComparisonByCount(respVo,
                            orderMap.getOrDefault(PurchaseTypeEnum.EXPORT.getVal(), Collections.emptyList()),
                            ltyOrderMap.getOrDefault(PurchaseTypeEnum.EXPORT.getVal(), Collections.emptyList()),
                            PurchaseTypeEnum.EXPORT, lty);
                    setComparisonByCount(respVo,
                            orderMap.getOrDefault(PurchaseTypeEnum.DOMESTIC.getVal(), Collections.emptyList()),
                            ltyOrderMap.getOrDefault(PurchaseTypeEnum.DOMESTIC.getVal(), Collections.emptyList()),
                            PurchaseTypeEnum.DOMESTIC, lty);
                    setComparisonByCount(respVo,
                            orderMap.getOrDefault(PurchaseTypeEnum.INVENTORY.getVal(), Collections.emptyList()),
                            ltyOrderMap.getOrDefault(PurchaseTypeEnum.INVENTORY.getVal(), Collections.emptyList()),
                            PurchaseTypeEnum.INVENTORY, lty);
                    setComparisonByCount(respVo,
                            orderMap.getOrDefault(PurchaseTypeEnum.RESTS.getVal(), Collections.emptyList()),
                            ltyOrderMap.getOrDefault(PurchaseTypeEnum.RESTS.getVal(), Collections.emptyList()),
                            PurchaseTypeEnum.RESTS, lty);
                }
            }
        }
    }

    private void calculateYoY(PurchaseOrderTrendAnalysisRespVo respVo,
                              List<BizPurchaseOrderBase> yoyOrders,
                              Map<Integer, List<BizPurchaseOrderBase>> orderMap,
                              Integer trendQueryType) {
        if (!yoyOrders.isEmpty()) {
            String yoyStr = "yoy";
            Map<Integer, List<BizPurchaseOrderBase>> yoyOrderMap =
                    yoyOrders.stream().collect(Collectors.groupingBy(BizPurchaseOrderBase::getPurchaseType));

            if (NumberConstants.INTEGER_ONE.equals(trendQueryType)) {
                setComparison(respVo,
                        orderMap.getOrDefault(PurchaseTypeEnum.EXPORT.getVal(), Collections.emptyList()),
                        yoyOrderMap.getOrDefault(PurchaseTypeEnum.EXPORT.getVal(), Collections.emptyList()),
                        PurchaseTypeEnum.EXPORT, yoyStr);
                setComparison(respVo,
                        orderMap.getOrDefault(PurchaseTypeEnum.DOMESTIC.getVal(), Collections.emptyList()),
                        yoyOrderMap.getOrDefault(PurchaseTypeEnum.DOMESTIC.getVal(), Collections.emptyList()),
                        PurchaseTypeEnum.DOMESTIC, yoyStr);
                setComparison(respVo,
                        orderMap.getOrDefault(PurchaseTypeEnum.INVENTORY.getVal(), Collections.emptyList()),
                        yoyOrderMap.getOrDefault(PurchaseTypeEnum.INVENTORY.getVal(), Collections.emptyList()),
                        PurchaseTypeEnum.INVENTORY, yoyStr);
                setComparison(respVo,
                        orderMap.getOrDefault(PurchaseTypeEnum.RESTS.getVal(), Collections.emptyList()),
                        yoyOrderMap.getOrDefault(PurchaseTypeEnum.RESTS.getVal(), Collections.emptyList()),
                        PurchaseTypeEnum.RESTS, yoyStr);
            } else if (NumberConstants.INTEGER_TWO.equals(trendQueryType)) {
                setComparisonByCount(respVo,
                        orderMap.getOrDefault(PurchaseTypeEnum.EXPORT.getVal(), Collections.emptyList()),
                        yoyOrderMap.getOrDefault(PurchaseTypeEnum.EXPORT.getVal(), Collections.emptyList()),
                        PurchaseTypeEnum.EXPORT, yoyStr);
                setComparisonByCount(respVo,
                        orderMap.getOrDefault(PurchaseTypeEnum.DOMESTIC.getVal(), Collections.emptyList()),
                        yoyOrderMap.getOrDefault(PurchaseTypeEnum.DOMESTIC.getVal(), Collections.emptyList()),
                        PurchaseTypeEnum.DOMESTIC, yoyStr);
                setComparisonByCount(respVo,
                        orderMap.getOrDefault(PurchaseTypeEnum.INVENTORY.getVal(), Collections.emptyList()),
                        yoyOrderMap.getOrDefault(PurchaseTypeEnum.INVENTORY.getVal(), Collections.emptyList()),
                        PurchaseTypeEnum.INVENTORY, yoyStr);
                setComparisonByCount(respVo,
                        orderMap.getOrDefault(PurchaseTypeEnum.RESTS.getVal(), Collections.emptyList()),
                        yoyOrderMap.getOrDefault(PurchaseTypeEnum.RESTS.getVal(), Collections.emptyList()),
                        PurchaseTypeEnum.RESTS, yoyStr);
            }
        }
    }

    private void setComparisonByCount(PurchaseOrderTrendAnalysisRespVo respVo,
                                      List<BizPurchaseOrderBase> currentOrders,
                                      List<BizPurchaseOrderBase> previousOrders,
                                      PurchaseTypeEnum purchaseType, String yoyOrLty) {
        BigDecimal currentCount = BigDecimal.valueOf(currentOrders.size());
        BigDecimal previousCount = BigDecimal.valueOf(previousOrders.size());

        BigDecimal comparison = compareCalculation(currentCount, previousCount);
        if (comparison != null) {
            if ("yoy".equals(yoyOrLty)) {
                setCompareToYoy(respVo, purchaseType, comparison);
            }
            if ("lty".equals(yoyOrLty)) {
                setCompareToLty(respVo, purchaseType, comparison);
            }
        }
    }

    private void setComparison(PurchaseOrderTrendAnalysisRespVo respVo,
                               List<BizPurchaseOrderBase> currentOrders,
                               List<BizPurchaseOrderBase> previousOrders,
                               PurchaseTypeEnum purchaseType, String yoyOrLty) {
        BigDecimal currentTotal = currentOrders.stream()
                .map(BizPurchaseOrderBase::getBaseCurrencyAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal previousTotal = previousOrders.stream()
                .map(BizPurchaseOrderBase::getBaseCurrencyAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal comparison = compareCalculation(currentTotal, previousTotal);
        if (comparison != null) {
            if ("yoy".equals(yoyOrLty)) {
                setCompareToYoy(respVo, purchaseType, comparison);
            }
            if ("lty".equals(yoyOrLty)) {
                setCompareToLty(respVo, purchaseType, comparison);
            }
        }
    }

    private static void setCompareToLty(PurchaseOrderTrendAnalysisRespVo respVo,
                                        PurchaseTypeEnum purchaseType,
                                        BigDecimal comparison) {
        switch (purchaseType) {
            case DOMESTIC:
                respVo.setDomesticCompareToLty(comparison.toString());
                break;
            case EXPORT:
                respVo.setExportCompareToLty(comparison.toString());
                break;
            case INVENTORY:
                respVo.setInventoryCompareToLty(comparison.toString());
                break;
            case RESTS:
                respVo.setOtherCompareToLty(comparison.toString());
                break;
            default:
                break;
        }
    }

    private static void setCompareToYoy(PurchaseOrderTrendAnalysisRespVo respVo,
                                        PurchaseTypeEnum purchaseType,
                                        BigDecimal comparison) {
        switch (purchaseType) {
            case DOMESTIC:
                respVo.setDomesticCompareToYoy(comparison.toString());
                break;
            case EXPORT:
                respVo.setExportCompareToYoy(comparison.toString());
                break;
            case INVENTORY:
                respVo.setInventoryCompareToYoy(comparison.toString());
                break;
            case RESTS:
                respVo.setOtherCompareToYoy(comparison.toString());
                break;
            default:
                break;
        }
    }

    private void setAmounts(PurchaseOrderTrendAnalysisRespVo respVo,
                            BigDecimal exportTotal,
                            BigDecimal domesticTotal,
                            BigDecimal inventoryTotal,
                            BigDecimal othersTotal) {
        respVo.setExportType(settingAmountFormat(exportTotal));
        respVo.setDomesticType(settingAmountFormat(domesticTotal));
        respVo.setInventoryType(settingAmountFormat(inventoryTotal));
        respVo.setOtherType(settingAmountFormat(othersTotal));
    }

    private BigDecimal calculateTotal(List<BizPurchaseOrderBase> orders, Integer trendQueryType) {
        // trendQueryType 1：金额，2：数量
        if (NumberConstants.INTEGER_ONE.equals(trendQueryType)) {
            return orders.stream()
                    .map(BizPurchaseOrderBase::getBaseCurrencyAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        } else if (NumberConstants.INTEGER_TWO.equals(trendQueryType)) {
            return BigDecimal.valueOf(orders.size());
        }
        return BigDecimal.ZERO;
    }

    public BaseResult<List<DownListVo>> funnelCreateBy(PurchaseOrderAnalysisReportReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        List<DownListVo> funnelCreateBy = purchaseOrderBaseMapper.funnelCreateBy(reqVo);
        return BaseResult.ofSuccess(funnelCreateBy);
    }

    public BaseResult<List<DownListVo>> funnelDept() {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<DownListVo> funnelDepts = purchaseOrderBaseMapper.funnelDept(user.getOrgId());
        return BaseResult.ofSuccess(funnelDepts);
    }
}
