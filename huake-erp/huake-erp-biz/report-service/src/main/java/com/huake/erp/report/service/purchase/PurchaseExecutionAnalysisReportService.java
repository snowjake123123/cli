package com.huake.erp.report.service.purchase;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizPurchaseOrderBaseMapper;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHDateComparisonUtils;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsInputInvoiceRelationOrder;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.fms.service.FmsInputInvoiceRelationOrderService;
import com.huake.erp.fms.service.FmsPaymentApplyBillService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.ProductErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.report.vo.req.purchase.PurchaseExecutionAnalysisReportReqVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseExecutionAnalysisTotalRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseOrderStatusDetailRespRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseOrderStatusPercentRespRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchasePayStatusDetailRespRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchasePayStatusPercentRespRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchasePdCategoryDetailRespVo;
import com.huake.erp.report.vo.resp.purchase.PurchasePdCategoryPercentRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * @author lw
 * @date 2025/04/14
 */
@Service
public class PurchaseExecutionAnalysisReportService {

    @Resource
    private BizPurchaseOrderBaseMapper purchaseOrderBaseMapper;
    @Resource
    private SysDeptService deptService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private FmsInputInvoiceRelationOrderService inputInvoiceRelationOrderService;
    @Resource
    private FmsPaymentApplyBillService paymentApplyBillService;
    @Autowired
    private SysUserQueryService sysUserQueryService;

    public BaseResult<PurchaseExecutionAnalysisTotalRespVo> getPurchaseOrderAnalysisReportTotal(PurchaseExecutionAnalysisReportReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setQueryParameters(reqVo, user);

        Date startTime = reqVo.getStartTime();
        Date endTime = DateUtil.endOfDay(reqVo.getEndTime());
        // 计算本期数据
        CompletableFuture<PurchaseExecutionAnalysisTotalRespVo> currentFuture = calculateTotalData(reqVo, user);
        // 计算同比日期
        Date yoyStartTime = JHDateComparisonUtils.getYearOverYearDate(startTime);
        Date yoyEndTime = JHDateComparisonUtils.getYearOverYearDate(endTime);
        PurchaseExecutionAnalysisReportReqVo yearReqVo = new PurchaseExecutionAnalysisReportReqVo();
        BeanUtil.copyProperties(reqVo, yearReqVo);
        yearReqVo.setStartTime(yoyStartTime);
        yearReqVo.setEndTime(yoyEndTime);
        CompletableFuture<PurchaseExecutionAnalysisTotalRespVo> yearFuture = calculateTotalData(yearReqVo, user);
        // 计算环比日期
        Date chainStartTime = JHDateComparisonUtils.getMonthOverMonthDate(startTime);
        Date chainEndTime = JHDateComparisonUtils.getMonthOverMonthDate(endTime);
        PurchaseExecutionAnalysisReportReqVo chainReqVo = new PurchaseExecutionAnalysisReportReqVo();
        BeanUtil.copyProperties(reqVo, chainReqVo);
        chainReqVo.setStartTime(chainStartTime);
        chainReqVo.setEndTime(chainEndTime);
        CompletableFuture<PurchaseExecutionAnalysisTotalRespVo> chainFuture = calculateTotalData(chainReqVo, user);
        // 获取全部采购订单数据
        CompletableFuture<Void> allFuturesCombined = CompletableFuture.allOf(currentFuture, yearFuture, chainFuture);
        // 使用 thenApply 组合结果
        CompletableFuture<PurchaseExecutionAnalysisTotalRespVo> combinedFuture = allFuturesCombined.thenApply(v -> {
            PurchaseExecutionAnalysisTotalRespVo result = new PurchaseExecutionAnalysisTotalRespVo();
            PurchaseExecutionAnalysisTotalRespVo purchaseCurrentSum = currentFuture.join();
            PurchaseExecutionAnalysisTotalRespVo purchaseYearSum = yearFuture.join();
            PurchaseExecutionAnalysisTotalRespVo purchaseChainSum = chainFuture.join();
            BeanUtils.copyProperties(purchaseCurrentSum, result);
            BigDecimal purchaseAmount = purchaseCurrentSum.getPurchaseAmount();
            Integer purchaseNum = purchaseCurrentSum.getPurchaseNum();
            BigDecimal purchasePrice = purchaseCurrentSum.getPurchasePrice();
            BigDecimal unPayAmount = purchaseCurrentSum.getUnPayAmount();
            BigDecimal unInvoiceAmount = purchaseCurrentSum.getUnInvoiceAmount();
            // 同比
            BigDecimal purchaseAmountYear = purchaseYearSum.getPurchaseAmount();
            Integer purchaseNumYear = purchaseYearSum.getPurchaseNum();
            BigDecimal purchasePriceYear = purchaseYearSum.getPurchasePrice();
            BigDecimal unPayAmountYear = purchaseYearSum.getUnPayAmount();
            BigDecimal unInvoiceAmountYear = purchaseYearSum.getUnInvoiceAmount();
            result.setPurchaseAmountYear(calculateBigDecimalPercent(purchaseAmount.subtract(purchaseAmountYear), purchaseAmountYear));
            result.setPurchaseNumYear(calculateIntPercent(purchaseNum - purchaseNumYear, purchaseNumYear));
            result.setPurchasePriceYear(calculateBigDecimalPercent(purchasePrice.subtract(purchasePriceYear), purchasePriceYear));
            result.setUnPayAmountYear(calculateBigDecimalPercent(unPayAmount.subtract(unPayAmountYear), unPayAmountYear));
            result.setUnInvoiceAmountYear(calculateBigDecimalPercent(unInvoiceAmount.subtract(unInvoiceAmountYear), unInvoiceAmountYear));
            // 环比
            BigDecimal purchaseAmountChain = purchaseChainSum.getPurchaseAmount();
            Integer purchaseNumChain = purchaseChainSum.getPurchaseNum();
            BigDecimal purchasePriceChain = purchaseChainSum.getPurchasePrice();
            BigDecimal unPayAmountChain = purchaseChainSum.getUnPayAmount();
            BigDecimal unInvoiceAmountChain = purchaseChainSum.getUnInvoiceAmount();
            result.setPurchaseAmountChain(calculateBigDecimalPercent(purchaseAmount.subtract(purchaseAmountChain), purchaseAmountChain));
            result.setPurchaseNumChain(calculateIntPercent(purchaseNum - purchaseNumChain, purchaseNumChain));
            result.setPurchasePriceChain(calculateBigDecimalPercent(purchasePrice.subtract(purchasePriceChain), purchasePriceChain));
            result.setUnPayAmountChain(calculateBigDecimalPercent(unPayAmount.subtract(unPayAmountChain), unPayAmountChain));
            result.setUnInvoiceAmountChain(calculateBigDecimalPercent(unInvoiceAmount.subtract(unInvoiceAmountChain), unInvoiceAmountChain));
            return result;
        });
        PurchaseExecutionAnalysisTotalRespVo finalResult;
        try {
            finalResult = combinedFuture.get();
        } catch (InterruptedException | ExecutionException e) {
            e.printStackTrace();
            return BaseResult.ofFail(BusinessCenterErrorCode.STATISTIC_ERROR_CODE_REPEAT);
        }
        return BaseResult.ofSuccess(finalResult);
    }

    /**
     * 多线程获取并统计
     *
     * @param reqVo 请求参数
     * @param user  用户信息
     * @return {@link CompletableFuture }<{@link PurchaseExecutionAnalysisTotalRespVo }>
     */
    private CompletableFuture<PurchaseExecutionAnalysisTotalRespVo> calculateTotalData(PurchaseExecutionAnalysisReportReqVo reqVo, SecurityUserInfo user) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                // 获取全部采购订单数据
                List<BizPurchaseOrderBase> purchaseOrders = purchaseOrderBaseMapper.getPurchaseExecutionAnalysisOrderData(reqVo);
                List<Long> purchaseIds = new ArrayList<>();
                BigDecimal purchaseAmount = BigDecimal.ZERO;
                // 未付款金额
                BigDecimal unPayAmount = BigDecimal.ZERO;
                // 部分收款金额
                BigDecimal partPayAmount = BigDecimal.ZERO;
                // 部分收款单据id
                List<Long> partPayOrderIds = new ArrayList<>();
                BigDecimal unInvoiceAmount = BigDecimal.ZERO;
                if (CollUtil.isNotEmpty(purchaseOrders)) {
                    for (BizPurchaseOrderBase orderBase : purchaseOrders) {
                        purchaseIds.add(orderBase.getOrderId());
                        if (Objects.isNull(orderBase.getBaseCurrencyAmount())) {
                            continue;
                        }
                        purchaseAmount = purchaseAmount.add(orderBase.getBaseCurrencyAmount());
                        if (FmsPaymentStatusEnum.PARTIAL_PAYMENT.getVal().equals(orderBase.getPaymentStatus())) {
                            partPayAmount = partPayAmount.add(orderBase.getBaseCurrencyAmount());
                            partPayOrderIds.add(orderBase.getOrderId());
                        }
                        if (FmsPaymentStatusEnum.UNPAID.getVal().equals(orderBase.getPaymentStatus())) {
                            unPayAmount = unPayAmount.add(orderBase.getBaseCurrencyAmount());
                        }
                    }
                    // 查询所有的付款单金额
                    BigDecimal payAmount = BigDecimal.ZERO;
                    if (CollUtil.isNotEmpty(partPayOrderIds)) {
                        List<FmsApplyBillRelationOrder> fmsApplyBillRelationOrders = paymentApplyBillService.getPaymentAmountByPurchaseId(partPayOrderIds);
                        if (CollUtil.isNotEmpty(fmsApplyBillRelationOrders)) {
                            for (FmsApplyBillRelationOrder fmsApplyBillRelationOrder : fmsApplyBillRelationOrders) {
                                payAmount = payAmount.add(CurrencyRateConvertUtil.convert(fmsApplyBillRelationOrder.getRelationCurrency(), fmsApplyBillRelationOrder.getApplyAmount()));
                            }
                        }
                        unPayAmount = unPayAmount.add(partPayAmount.subtract(payAmount));
                    }
                    // 查询待收票金额
                    List<FmsInputInvoiceRelationOrder> inputInvoiceRelationOrders = inputInvoiceRelationOrderService.list(
                            new LambdaQueryWrapper<FmsInputInvoiceRelationOrder>()
                                    .in(FmsInputInvoiceRelationOrder::getSourceOrderId, purchaseIds)
                                    .eq(FmsInputInvoiceRelationOrder::getSourceOrderType, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue()));
                    if (CollUtil.isNotEmpty(inputInvoiceRelationOrders)) {
                        for (FmsInputInvoiceRelationOrder inputInvoiceRelationOrder : inputInvoiceRelationOrders) {
                            BigDecimal convert = CurrencyRateConvertUtil.convert(inputInvoiceRelationOrder.getCurrencyType(), inputInvoiceRelationOrder.getPendingAmount());
                            unInvoiceAmount = unInvoiceAmount.add(convert);
                        }
                    }
                }
                PurchaseExecutionAnalysisTotalRespVo reportRespVo = new PurchaseExecutionAnalysisTotalRespVo();
                reportRespVo.setPurchaseAmount(settingAmountFormat(purchaseAmount));
                reportRespVo.setPurchaseNum(purchaseOrders.size());
                reportRespVo.setPurchasePrice(settingAmountFormat(divideWithScale(purchaseAmount, BigDecimal.valueOf(purchaseOrders.size()), NumberConstants.SEVEN)));
                reportRespVo.setUnPayAmount(settingAmountFormat(unPayAmount));
                reportRespVo.setUnInvoiceAmount(settingAmountFormat(unInvoiceAmount));
                return reportRespVo;
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }, threadPoolTaskExecutor);
    }

    private void setQueryParameters(PurchaseExecutionAnalysisReportReqVo reqVo, SecurityUserInfo user) {
        if (Objects.nonNull(reqVo.getStartTime())) {
            reqVo.setStartTime(DateUtil.beginOfDay(reqVo.getStartTime()));
        }
        // 设置结束时间为最后一天的结束时间
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        // 设置组织id
        reqVo.setOrgId(user.getOrgId());
        // 如果有部门id，则获取部门下所有人的id
        if (Objects.nonNull(reqVo.getDeptIds())) {
            List<Long> userIdsByDeptIds = deptService.getUserIdsByDeptIds(reqVo.getDeptIds());
            if (Objects.nonNull(reqVo.getCreateIds())) {
                reqVo.getCreateIds().addAll(userIdsByDeptIds);
            } else {
                reqVo.setCreateIds(userIdsByDeptIds);
            }
        }
    }

    public BaseResult<List<DownListVo>> funnelCreateBy(PurchaseExecutionAnalysisReportReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setPageParam(reqVo, user.getOrgId());
        // 查询所有的分类
        Set<String> allPurchasePdCategory = purchaseOrderBaseMapper.getAllPurchasePdCategory(reqVo);
        if (CollUtil.isEmpty(allPurchasePdCategory)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        // 校验排序的分类是否在所有分类中
        if (Objects.nonNull(reqVo.getSortCategory()) && StrUtil.isNotEmpty((String) reqVo.getSortCategory()) &&
                !allPurchasePdCategory.contains((String) reqVo.getSortCategory())) {
            return BaseResult.ofFail(ProductErrorCode.E59311);
        }
        // 分组统计全部的详细数据
        List<PurchasePdCategoryDetailRespVo> purchasePdCategoryDetailData = purchaseOrderBaseMapper.getPurchasePdCategoryDetail(reqVo);
        Set<Long> userIds = purchasePdCategoryDetailData.stream().map(PurchasePdCategoryDetailRespVo::getCreateBy).collect(Collectors.toSet());
        List<SysUserListVo> userListByIds = sysUserQueryService.getUserListByIds(userIds);

        List<DownListVo> funnelCreateBy = new ArrayList<>();
        userListByIds.forEach(i -> funnelCreateBy.add(new DownListVo(i.getUserId(), i.getRealName())));
        return BaseResult.ofSuccess(funnelCreateBy);
    }

    public BaseResult<List<DownListVo>> funnelDept() {
        SecurityUserInfo user = SecurityUtil.getUser();
        List<DownListVo> funnelDepts = purchaseOrderBaseMapper.funnelDept(user.getOrgId());
        return BaseResult.ofSuccess(funnelDepts);
    }

    public BaseResult<List<PurchasePdCategoryPercentRespVo>> getPurchaseAnalysisReportCategoryPercent(PurchaseExecutionAnalysisReportReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setQueryParameters(reqVo, user);
        List<PurchasePdCategoryPercentRespVo> purchaseExecutionByPdCategory = purchaseOrderBaseMapper.getPurchaseExecutionByPdCategory(reqVo);
        purchaseExecutionByPdCategory.forEach(i -> i.setOrderAmount(settingAmountFormat(i.getOrderAmount())));
        return BaseResult.ofSuccess(purchaseExecutionByPdCategory);
    }

    public BaseResult<List<PurchaseOrderStatusPercentRespRespVo>> getPurchaseAnalysisReportOrderPercent(PurchaseExecutionAnalysisReportReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setQueryParameters(reqVo, user);
        List<PurchaseOrderStatusPercentRespRespVo> purchaseExecutionByOrderStatus = purchaseOrderBaseMapper.getPurchaseExecutionByOrderStatus(reqVo);
        Map<Integer, PurchaseOrderStatusPercentRespRespVo> purchaseExecutionMap = new HashMap<>();
        if (CollUtil.isNotEmpty(purchaseExecutionByOrderStatus)) {
            purchaseExecutionMap = purchaseExecutionByOrderStatus.stream()
                    .collect(Collectors.toMap(PurchaseOrderStatusPercentRespRespVo::getOrderStatus, Function.identity()));
        }
        List<Integer> orderStatuses = Lists.newArrayList(BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.EXECUTE.getValue(),
                BizOrderStatusEnum.COMPLETED.getValue(), BizOrderStatusEnum.CANCELLED.getValue(), BizOrderStatusEnum.CLOSED.getValue(),
                BizOrderStatusEnum.TO_CANCEL.getValue(), BizOrderStatusEnum.TO_CLOSE.getValue());
        LinkedList<PurchaseOrderStatusPercentRespRespVo> result = new LinkedList<>();
        for (int i = 0; i < orderStatuses.size(); i++) {
            PurchaseOrderStatusPercentRespRespVo purchaseOrderStatusPercentRespRespVo;
            if (purchaseExecutionMap.containsKey(orderStatuses.get(i))) {
                purchaseOrderStatusPercentRespRespVo = purchaseExecutionMap.get(orderStatuses.get(i));
                purchaseOrderStatusPercentRespRespVo.setOrderAmount(settingAmountFormat(purchaseOrderStatusPercentRespRespVo.getOrderAmount()));
            } else {
                purchaseOrderStatusPercentRespRespVo = new PurchaseOrderStatusPercentRespRespVo();
                purchaseOrderStatusPercentRespRespVo.setOrderStatus(orderStatuses.get(i));
                purchaseOrderStatusPercentRespRespVo.setOrderAmount(BigDecimal.ZERO);
                purchaseOrderStatusPercentRespRespVo.setOrderNum(BigDecimal.ZERO);
                purchaseOrderStatusPercentRespRespVo.setOrderAmountPercent(BigDecimal.ZERO);
                purchaseOrderStatusPercentRespRespVo.setOrderNumPercent(BigDecimal.ZERO);
            }
            result.add(i, purchaseOrderStatusPercentRespRespVo);
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 查询采购执行付款状态占比，包含无需付款订单，无数据分类补零。
     *
     * @param reqVo 当前报表筛选条件及金额/数量统计方式
     * @return 各付款状态的订单金额或数量及其占比
     */
    public BaseResult<List<PurchasePayStatusPercentRespRespVo>> getPurchaseAnalysisReportPayPercent(PurchaseExecutionAnalysisReportReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        setQueryParameters(reqVo, user);
        List<PurchasePayStatusPercentRespRespVo> purchaseExecutionByPayStatus = purchaseOrderBaseMapper.getPurchaseExecutionByPayStatus(reqVo);
        Map<Integer, PurchasePayStatusPercentRespRespVo> purchaseExecutionMap = new HashMap<>();
        if (CollUtil.isNotEmpty(purchaseExecutionByPayStatus)) {
            purchaseExecutionMap = purchaseExecutionByPayStatus.stream()
                    .collect(Collectors.toMap(PurchasePayStatusPercentRespRespVo::getPayStatus, Function.identity()));
        }
        // 保留原有付款状态顺序，在末尾补充无需付款；即使数量为零也返回该分类。
        List<Integer> payStatuses = Lists.newArrayList(FmsPaymentStatusEnum.PAID.getVal(), FmsPaymentStatusEnum.UNPAID.getVal(),
                FmsPaymentStatusEnum.PARTIAL_PAYMENT.getVal(), FmsPaymentStatusEnum.NO_PAYMENT_REQUIRED.getVal());
        LinkedList<PurchasePayStatusPercentRespRespVo> result = new LinkedList<>();
        for (int i = 0; i < payStatuses.size(); i++) {
            PurchasePayStatusPercentRespRespVo payStatusPercentRespRespVo;
            if (purchaseExecutionMap.containsKey(payStatuses.get(i))) {
                payStatusPercentRespRespVo = purchaseExecutionMap.get(payStatuses.get(i));
                payStatusPercentRespRespVo.setOrderAmount(settingAmountFormat(payStatusPercentRespRespVo.getOrderAmount()));
                // 筛选结果全为零金额订单时，金额占比无分母，统一返回0。
                if (Objects.isNull(payStatusPercentRespRespVo.getOrderAmountPercent())) {
                    payStatusPercentRespRespVo.setOrderAmountPercent(BigDecimal.ZERO);
                }
            } else {
                payStatusPercentRespRespVo = new PurchasePayStatusPercentRespRespVo();
                payStatusPercentRespRespVo.setPayStatus(payStatuses.get(i));
                payStatusPercentRespRespVo.setOrderAmount(BigDecimal.ZERO);
                payStatusPercentRespRespVo.setOrderNum(BigDecimal.ZERO);
                payStatusPercentRespRespVo.setOrderAmountPercent(BigDecimal.ZERO);
                payStatusPercentRespRespVo.setOrderNumPercent(BigDecimal.ZERO);
            }
            result.add(i, payStatusPercentRespRespVo);
        }
        return BaseResult.ofSuccess(result);
    }

    public BaseResult<Page<PurchasePdCategoryDetailRespVo>> getPurchaseAnalysisReportCategoryDetail(PurchaseExecutionAnalysisReportReqVo reqVo) {
        Page<PurchasePdCategoryDetailRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        setPageParam(reqVo, user.getOrgId());
        // 查询所有的分类
        Set<String> allPurchasePdCategory = purchaseOrderBaseMapper.getAllPurchasePdCategory(reqVo);
        if (CollUtil.isEmpty(allPurchasePdCategory)) {
            return BaseResult.ofSuccess(page);
        }
        // 校验排序的分类是否在所有分类中
        if (Objects.nonNull(reqVo.getSortCategory()) && StrUtil.isNotEmpty((String) reqVo.getSortCategory()) &&
                !allPurchasePdCategory.contains((String) reqVo.getSortCategory())) {
            return BaseResult.ofFail(ProductErrorCode.E59311);
        }
        // 分组统计全部的详细数据
        List<PurchasePdCategoryDetailRespVo> purchasePdCategoryDetailData = purchaseOrderBaseMapper.getPurchasePdCategoryDetail(reqVo);
        Set<Long> userIds = purchasePdCategoryDetailData.stream().map(PurchasePdCategoryDetailRespVo::getCreateBy).collect(Collectors.toSet());
        // 查询制单人的部门信息
        List<SysUserDeptRespVo> userDeptByUserIds = deptService.getUserDeptByUserIds(user.getOrgId(), userIds);
        Map<Long, String> userDeptsMap = userDeptByUserIds.stream()
                .filter(vo -> CollUtil.isNotEmpty(vo.getDepts()))
                .collect(Collectors.toMap(SysUserDeptRespVo::getUserId,
                        vo -> vo.getDepts().stream().map(SysDept::getDeptName).collect(Collectors.joining(",")),
                        (existing, replacement) -> existing));
        // 拼装人员的全部分类数据
        for (PurchasePdCategoryDetailRespVo purchasePdCategoryDetailRespVo : purchasePdCategoryDetailData) {
            Long createBy = purchasePdCategoryDetailRespVo.getCreateBy();
            if (CollUtil.isNotEmpty(userDeptsMap) && userDeptsMap.containsKey(createBy)) {
                purchasePdCategoryDetailRespVo.setDeptName(userDeptsMap.get(purchasePdCategoryDetailRespVo.getCreateBy()));
            }
            List<String> pdCategorys = purchasePdCategoryDetailRespVo.getPdCategoryPercentList().stream()
                    .map(PurchasePdCategoryPercentRespVo::getPdCategory).toList();
            for (String pdCategory : allPurchasePdCategory) {
                if (!pdCategorys.contains(pdCategory)) {
                    PurchasePdCategoryPercentRespVo pdCategoryPercentRespVo = new PurchasePdCategoryPercentRespVo();
                    pdCategoryPercentRespVo.setPdCategory(pdCategory);
                    pdCategoryPercentRespVo.setOrderAmount(BigDecimal.ZERO);
                    pdCategoryPercentRespVo.setOrderNum(BigDecimal.ZERO);
                    purchasePdCategoryDetailRespVo.getPdCategoryPercentList().add(pdCategoryPercentRespVo);
                }
            }
        }
        // 排序
        if (Objects.nonNull(reqVo.getSortCategory()) && StrUtil.isNotEmpty(reqVo.getSortField()) && StrUtil.isNotEmpty(reqVo.getSortMark())) {
            purchasePdCategoryDetailData = purchasePdCategoryDetailData.parallelStream()
                    .sorted(sortByCategory((String) reqVo.getSortCategory(), reqVo.getSortField(), reqVo.getSortMark()))
                    .collect(Collectors.toList());
        }
        // 分页
        page = PageUtil.getPage(purchasePdCategoryDetailData, reqVo.getPageNum(), reqVo.getPageSize());
        List<PurchasePdCategoryDetailRespVo> records = page.getRecords();
        records.forEach(i -> i.getPdCategoryPercentList()
                .forEach(o -> o.setOrderAmount(settingAmountFormat(o.getOrderAmount()))));
        return BaseResult.ofSuccess(page);
    }

    public BaseResult<Page<PurchaseOrderStatusDetailRespRespVo>> getPurchaseAnalysisReportOrderDetail(PurchaseExecutionAnalysisReportReqVo reqVo) {
        Page<PurchaseExecutionAnalysisReportReqVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        setPageParam(reqVo, user.getOrgId());
        Page<PurchaseOrderStatusDetailRespRespVo> purchaseOrderStatusDetail = purchaseOrderBaseMapper.getPurchaseOrderStatusDetail(page, reqVo);
        List<PurchaseOrderStatusDetailRespRespVo> records = purchaseOrderStatusDetail.getRecords();
        Set<Long> userIds = records.stream().map(PurchaseOrderStatusDetailRespRespVo::getCreateBy).collect(Collectors.toSet());
        setDeptNames(records, PurchaseOrderStatusDetailRespRespVo::getCreateBy, PurchaseOrderStatusDetailRespRespVo::setDeptName, userIds, user.getOrgId());
        records.forEach(i -> {
            i.setUnCompletedAmount(settingAmountFormat(i.getUnCompletedAmount()));
            i.setExecuteAmount(settingAmountFormat(i.getExecuteAmount()));
            i.setCompletedAmount(settingAmountFormat(i.getCompletedAmount()));
            i.setCancelledAmount(settingAmountFormat(i.getCancelledAmount()));
            i.setClosedAmount(settingAmountFormat(i.getClosedAmount()));
            i.setToCancelAmount(settingAmountFormat(i.getToCancelAmount()));
            i.setToCloseAmount(settingAmountFormat(i.getToCloseAmount()));
        });
        return BaseResult.ofSuccess(purchaseOrderStatusDetail);
    }

    public BaseResult<Page<PurchasePayStatusDetailRespRespVo>> getPurchaseAnalysisReportPayDetail(PurchaseExecutionAnalysisReportReqVo reqVo) {
        Page<PurchaseExecutionAnalysisReportReqVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        SecurityUserInfo user = SecurityUtil.getUser();
        setPageParam(reqVo, user.getOrgId());
        Page<PurchasePayStatusDetailRespRespVo> purchasePayStatusDetail = purchaseOrderBaseMapper.getPurchasePayStatusDetail(page, reqVo);
        List<PurchasePayStatusDetailRespRespVo> records = purchasePayStatusDetail.getRecords();
        Set<Long> userIds = records.stream().map(PurchasePayStatusDetailRespRespVo::getCreateBy).collect(Collectors.toSet());
        setDeptNames(records, PurchasePayStatusDetailRespRespVo::getCreateBy, PurchasePayStatusDetailRespRespVo::setDeptName, userIds, user.getOrgId());
        records.forEach(i -> {
            i.setPaidAmount(settingAmountFormat(i.getPaidAmount()));
            i.setPartPayAmount(settingAmountFormat(i.getPartPayAmount()));
            i.setUnPayAmount(settingAmountFormat(i.getUnPayAmount()));
        });
        return BaseResult.ofSuccess(purchasePayStatusDetail);
    }

    private Comparator<PurchasePdCategoryDetailRespVo> sortByCategory(String categoryName, String sortField, String sortOrder) {
        boolean asc = "asc".equalsIgnoreCase(sortOrder);
        return (vo1, vo2) -> {
            BigDecimal value1 = getValue(vo1, categoryName, sortField);
            BigDecimal value2 = getValue(vo2, categoryName, sortField);
            int result = value1.compareTo(value2);
            return asc ? result : -result;
        };
    }

    private static BigDecimal getValue(PurchasePdCategoryDetailRespVo vo, String categoryName, String sortField) {
        return vo.getPdCategoryPercentList().stream()
                .filter(item -> categoryName.equals(item.getPdCategory()))
                .findFirst()
                .map(item -> "Amount".equals(sortField) ? item.getOrderAmount() : item.getOrderNum())
                .orElse(BigDecimal.ZERO);
    }

    private void setPageParam(PurchaseExecutionAnalysisReportReqVo reqVo, Long orgId) {
        if (Objects.nonNull(reqVo.getStartTime())) {
            reqVo.setStartTime(DateUtil.beginOfDay(reqVo.getStartTime()));
        }
        if (Objects.nonNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(orgId);
        if (CollUtil.isNotEmpty(reqVo.getFunnelCreateIds())) {
            reqVo.setCreateIds(reqVo.getFunnelCreateIds());
        }
        if (CollUtil.isNotEmpty(reqVo.getFunnelDeptIds())) {
            reqVo.setDeptIds(reqVo.getFunnelDeptIds());
        }
        if (CollUtil.isNotEmpty(reqVo.getDeptIds())) {
            List<Long> userIdsByDeptIds = deptService.getUserIdsByDeptIds(reqVo.getDeptIds());
            if (Objects.nonNull(reqVo.getCreateIds())) {
                reqVo.getCreateIds().addAll(userIdsByDeptIds);
            } else {
                reqVo.setCreateIds(userIdsByDeptIds);
            }
        }
    }

    private <T> void setDeptNames(List<T> records, ToLongFunction<T> createIdFunction, BiConsumer<T, String> deptNameFunction, Set<Long> userIds, Long orgId) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<SysUserDeptRespVo> userDeptByUserIds = deptService.getUserDeptByUserIds(orgId, userIds);
        Map<Long, List<SysDept>> userDeptsMap = userDeptByUserIds.stream().collect(Collectors.toMap(SysUserDeptRespVo::getUserId, SysUserDeptRespVo::getDepts));
        for (T record : records) {
            if (userDeptsMap.containsKey(createIdFunction.applyAsLong(record))) {
                List<SysDept> depts = userDeptsMap.get(createIdFunction.applyAsLong(record));
                String deptNames = depts.stream().map(SysDept::getDeptName).collect(Collectors.joining(","));
                deptNameFunction.accept(record, deptNames);
            }
        }
    }

    private BigDecimal divideWithNoScale(BigDecimal numerator, BigDecimal denominator) {
        return numerator.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : (denominator.compareTo(BigDecimal.ZERO) == 0 ?
                null : numerator.divide(denominator));
    }

    private BigDecimal divideWithScale(BigDecimal numerator, BigDecimal denominator, int scale) {
        return numerator.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : (denominator.compareTo(BigDecimal.ZERO) == 0 ?
                null : numerator.divide(denominator, scale, RoundingMode.HALF_UP));
    }

    private BigDecimal calculateBigDecimalPercent(BigDecimal numerator, BigDecimal denominator) {
        return numerator.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : (denominator.compareTo(BigDecimal.ZERO) == 0 ?
                null : numerator.divide(denominator, NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.TWO, RoundingMode.HALF_UP));
    }

    private BigDecimal calculateIntPercent(int numerator, int denominator) {
        return numerator == NumberConstants.ZERO ? BigDecimal.ZERO :
                (denominator == NumberConstants.ZERO ? null : new BigDecimal(numerator)
                        .divide(new BigDecimal(denominator), NumberConstants.FOUR, RoundingMode.HALF_UP)
                        .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.TWO, RoundingMode.HALF_UP));
    }
}
