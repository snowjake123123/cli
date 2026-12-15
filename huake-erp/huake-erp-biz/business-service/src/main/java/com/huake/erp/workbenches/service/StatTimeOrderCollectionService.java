package com.huake.erp.workbenches.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.imports.ErpService;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.CrmChargeUserService;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.service.FmsCollectionClaimRelateService;
import com.huake.erp.fms.service.FmsCollectionClaimService;
import com.huake.erp.fms.vo.req.FmsCollectionClaimReqVo;
import com.huake.erp.fms.vo.resp.AmountStatisticsRespVo;
import com.huake.erp.fms.vo.resp.ReceivedAmountRankRespVo;
import com.huake.erp.inter.ErpServiceFactory;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.workbenches.dao.StatTimeOrderCollectionMapper;
import com.huake.erp.workbenches.entity.StatTimeOrderCollection;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toList;

/**
 * 实时收款信息表 服务实现类
 *
 * @author heyangyang
 * @since 2023-07-13
 */
@Slf4j
@Service
public class StatTimeOrderCollectionService extends ServiceImpl<StatTimeOrderCollectionMapper, StatTimeOrderCollection> {

    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private BizExportOrderBaseService bizExportOrderBaseService;
    @Resource
    private BizDomesticOrderBaseService bizDomesticOrderBaseService;
    @Resource
    private CrmChargeUserService crmChargeUserService;
    @Resource
    private ErpServiceFactory erpServiceFactory;
    @Resource
    private FmsCollectionClaimRelateService fmsCollectionClaimRelateService;
    @Resource
    private FmsCollectionClaimService fmsCollectionClaimService;

    /**
     * 到账业绩排行榜【团队】
     *
     * @param request
     * @return
     */
    public List<ReceivedAmountRankRespVo> receivedAmountRankTeam(FmsCollectionClaimReqVo request) {
        if (request.getOrderDateEnd() != null) {
            request.setOrderDateEnd(DateUtil.endOfDay(request.getOrderDateEnd()));
        }

        Date orderDateStart = request.getOrderDateStart();
        Date orderDateEnd = request.getOrderDateEnd();

        List<StatTimeOrderCollection> statTimeOrderCollections = baseMapper.list(request);
        if (CollectionUtils.isEmpty(statTimeOrderCollections)) {
            return Collections.emptyList();
        }

        List<ReceivedAmountRankRespVo> allReceivedAmountRankRespVoList = new ArrayList<>();

        // 按照部门ID进行分组收集数据
        Map<Long, List<StatTimeOrderCollection>> deptUserMap = statTimeOrderCollections.parallelStream()
                .collect(groupingBy(StatTimeOrderCollection::getDeptId));

        // 部门下每一个人的个人统计
        deptUserMap.forEach((deptId, statTimeOrderCollectionList) -> {
            List<Long> userIds = statTimeOrderCollectionList.stream().map(StatTimeOrderCollection::getUserId).distinct().toList();
            request.setOrderDateStart(orderDateStart);
            request.setOrderDateEnd(orderDateEnd);
            request.setClaimantIds(userIds);
            List<ReceivedAmountRankRespVo> receivedAmountRankRespVoList = receivedAmountRankEmployee(request, deptId);
            if (CollectionUtils.isNotEmpty(receivedAmountRankRespVoList)) {
                receivedAmountRankRespVoList.forEach(receivedAmountRankRespVo -> {
                    receivedAmountRankRespVo.setDeptId(deptId);
                    receivedAmountRankRespVo.setDeptName(statTimeOrderCollectionList.get(statTimeOrderCollectionList.size() - NumberConstants.ONE).getDeptName());
                });
                allReceivedAmountRankRespVoList.addAll(receivedAmountRankRespVoList);
            }
        });

        if (CollectionUtils.isEmpty(allReceivedAmountRankRespVoList)) {
            return Collections.emptyList();
        }

        // 按照部门ID进行分组
        Map<Long, List<ReceivedAmountRankRespVo>> deptReceivedAmountRankRespVoListMap = allReceivedAmountRankRespVoList.parallelStream()
                .collect(groupingBy(ReceivedAmountRankRespVo::getDeptId));
        // 对分组后的数据，每个部门的数据集，进行累加之后，按照到账总金额进行降序排序
        List<ReceivedAmountRankRespVo> rankRespVos = deptReceivedAmountRankRespVoListMap.values().stream()
                .map(receivedAmountRankRespVos -> {
                    if (receivedAmountRankRespVos.size() <= 1) {
                        return receivedAmountRankRespVos.get(0);
                    } else {
                        // 使用 reduce 的三参数版本，提供一个初始值
                        return receivedAmountRankRespVos.stream()
                                .reduce(new ReceivedAmountRankRespVo(),
                                        (a, b) -> {
                                            a.setReceivedAmount(a.getReceivedAmount().add(ObjectUtils.isEmpty(b.getReceivedAmount()) ? BigDecimal.ZERO : b.getReceivedAmount()));
                                            a.setArrivalAmount(a.getArrivalAmount().add(ObjectUtils.isEmpty(b.getArrivalAmount()) ? BigDecimal.ZERO : b.getArrivalAmount()));
                                            a.setExportAmount(a.getExportAmount().add(ObjectUtils.isEmpty(b.getExportAmount()) ? BigDecimal.ZERO : b.getExportAmount()));
                                            a.setDomesticAmount(a.getDomesticAmount().add(ObjectUtils.isEmpty(b.getDomesticAmount()) ? BigDecimal.ZERO : b.getDomesticAmount()));
                                            a.setCrossBorderAmount(a.getCrossBorderAmount().add(ObjectUtils.isEmpty(b.getCrossBorderAmount()) ? BigDecimal.ZERO : b.getCrossBorderAmount()));
                                            a.setOnlineAmount(a.getOnlineAmount().add(ObjectUtils.isEmpty(b.getOnlineAmount()) ? BigDecimal.ZERO : b.getOnlineAmount()));
                                            a.setTotalNumberOfExport(a.getTotalNumberOfExport() + (ObjectUtils.isEmpty(b.getTotalNumberOfExport()) ? 0 : b.getTotalNumberOfExport()));
                                            a.setTotalNumberOfDomestic(a.getTotalNumberOfDomestic() + (ObjectUtils.isEmpty(b.getTotalNumberOfDomestic()) ? 0 : b.getTotalNumberOfDomestic()));
                                            a.setTotalNumberOfCrossBorder(a.getTotalNumberOfCrossBorder()
                                                                          + (ObjectUtils.isEmpty(b.getTotalNumberOfCrossBorder()) ? 0 : b.getTotalNumberOfCrossBorder()));
                                            a.setTotalNumberOfOnline(a.getTotalNumberOfOnline() + (ObjectUtils.isEmpty(b.getTotalNumberOfOnline()) ? 0 : b.getTotalNumberOfOnline()));
                                            a.setTotalNumberOfClaim(a.getTotalNumberOfClaim() + (ObjectUtils.isEmpty(b.getTotalNumberOfClaim()) ? 0 : b.getTotalNumberOfClaim()));
                                            a.setCustomerAssets(a.getCustomerAssets().add(ObjectUtils.isEmpty(b.getCustomerAssets()) ? BigDecimal.ZERO : b.getCustomerAssets()));
                                            a.setRealIncomeAmountYoY(a.getRealIncomeAmountYoY().add(ObjectUtils.isEmpty(b.getRealIncomeAmountYoY()) ? BigDecimal.ZERO : b.getRealIncomeAmountYoY()));
                                            a.setRealIncomeAmountMoM(a.getRealIncomeAmountMoM().add(ObjectUtils.isEmpty(b.getRealIncomeAmountMoM()) ? BigDecimal.ZERO : b.getRealIncomeAmountMoM()));
                                            a.setDeptId(b.getDeptId());
                                            a.setDeptName(b.getDeptName());
                                            return a;
                                        },
                                        (a, b) -> a);
                    }
                })
                .sorted(Comparator.comparing(ReceivedAmountRankRespVo::getReceivedAmount).reversed())
                .toList();
        rankRespVos.forEach(n -> {
            n.setReceivedAmount(settingAmountFormat(n.getReceivedAmount()));
            n.setArrivalAmount(settingAmountFormat(n.getArrivalAmount()));
            n.setExportAmount(settingAmountFormat(n.getExportAmount()));
            n.setDomesticAmount(settingAmountFormat(n.getDomesticAmount()));
            n.setCustomerAssets(settingAmountFormat(n.getCustomerAssets()));
        });
        return rankRespVos.stream().peek(n -> {
            if (ObjectUtils.isNotEmpty(n.getRealIncomeAmountYoY()) && BigDecimal.ZERO.compareTo(n.getRealIncomeAmountYoY()) == NumberConstants.ZERO) {
                n.setRealIncomeAmountYoY(null);
            }

            if (ObjectUtils.isNotEmpty(n.getRealIncomeAmountMoM()) && BigDecimal.ZERO.compareTo(n.getRealIncomeAmountMoM()) == NumberConstants.ZERO) {
                n.setRealIncomeAmountMoM(null);
            }
        }).collect(toList());
    }

    /**
     * 到账业绩排行榜【员工】
     *
     * @param request
     * @return
     */
    public List<ReceivedAmountRankRespVo> receivedAmountRankEmployee(FmsCollectionClaimReqVo request, Long deptId) {
        if (request.getOrderDateEnd() != null) {
            request.setOrderDateEnd(DateUtil.endOfDay(request.getOrderDateEnd()));
        }
        if (ObjectUtils.isNotEmpty(deptId)) {
            request.setDeptIds(Collections.singletonList(deptId));
        }

        Date orderDateStart = request.getOrderDateStart();
        Date orderDateEnd = request.getOrderDateEnd();

        // 条件获取收款认领单
        List<StatTimeOrderCollection> statTimeOrderCollections = baseMapper.list(request);
        if (CollectionUtils.isEmpty(statTimeOrderCollections)) {
            return null;
        }

        // 用认领人ID进行分组
        Map<Long, List<StatTimeOrderCollection>> claimantUserIdGroupByMap;
        // 根据实际情况调整阈值
        if (statTimeOrderCollections.size() > NumberConstants.ONE_THOUSAND) {
            claimantUserIdGroupByMap = statTimeOrderCollections.parallelStream()
                    .collect(Collectors.groupingBy(StatTimeOrderCollection::getUserId));
        } else {
            claimantUserIdGroupByMap = statTimeOrderCollections.stream()
                    .collect(Collectors.groupingBy(StatTimeOrderCollection::getUserId));
        }

        List<ReceivedAmountRankRespVo> receivedAmountRankRespVoList = new ArrayList<>();

        claimantUserIdGroupByMap.forEach((key, statTimeOrderCollectionList) -> {
            // 统计到账总金额累加
            List<Long> collectionClaimOrderIds = statTimeOrderCollectionList.stream().map(StatTimeOrderCollection::getCollectionClaimOrderId).distinct().collect(toList());
            List<List<Long>> collectionClaimOrderIdsPartition = Lists.partition(collectionClaimOrderIds, NumberConstants.FIVE_HUNDRED);
            AtomicReference<BigDecimal> receivedAmountTotal = new AtomicReference<>(BigDecimal.ZERO);
            collectionClaimOrderIdsPartition.forEach(collectionClaimOrderIdsPartitionTmp -> {
                BigDecimal receivedAmount = fmsCollectionClaimService.totalReceivedAmountRmb(collectionClaimOrderIdsPartitionTmp);
                receivedAmountTotal.set(receivedAmountTotal.get().add(receivedAmount));
            });

            // 上年到账总金额累加
            DateTime orderDateStartLastYear = DateUtil.offset(orderDateStart, DateField.YEAR, NumberConstants.MINUS_ONE);
            DateTime orderDateEndLastYear = DateUtil.offset(orderDateEnd, DateField.YEAR, NumberConstants.MINUS_ONE);
            request.setOrderDateStart(orderDateStartLastYear);
            request.setOrderDateEnd(orderDateEndLastYear);
            request.setClaimantIds(Collections.singletonList(key));
            BigDecimal receivedAmountLastYear = totalReceivedAmount(request);

            // 上月到账总金额累加
            DateTime orderDateStartLastMonth = DateUtil.offset(orderDateStart, DateField.MONTH, NumberConstants.MINUS_ONE);
            DateTime orderDateEndLastMonth = DateUtil.offset(orderDateEnd, DateField.MONTH, NumberConstants.MINUS_ONE);
            request.setOrderDateStart(orderDateStartLastMonth);
            request.setOrderDateEnd(orderDateEndLastMonth);
            BigDecimal receivedAmountLastMonth = totalReceivedAmount(request);

            // 统计结汇总金额
            BigDecimal arrivalAmountTotal = statTimeOrderCollectionList.stream().map(StatTimeOrderCollection::getArrivalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

            // 通过销售订单类型进行过滤分组
            Map<Integer, List<StatTimeOrderCollection>> saleOrderTypeGroupByMap = statTimeOrderCollectionList.stream().collect(Collectors.groupingBy(StatTimeOrderCollection::getSaleOrderType));
            List<StatTimeOrderCollection> exportOrders = saleOrderTypeGroupByMap.getOrDefault(BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), new ArrayList<>());
            List<StatTimeOrderCollection> domesticOrders = saleOrderTypeGroupByMap.getOrDefault(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), new ArrayList<>());
            List<StatTimeOrderCollection> crossBorderOrders = saleOrderTypeGroupByMap.getOrDefault(BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue(), new ArrayList<>());
            List<StatTimeOrderCollection> onlineOrders = saleOrderTypeGroupByMap.getOrDefault(BizSourceBillTypeEnum.ONLINE_ORDER.getValue(), new ArrayList<>());
            List<StatTimeOrderCollection> afterSalesOrders = saleOrderTypeGroupByMap.getOrDefault(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue(), new ArrayList<>());

            // 统计出口总金额
            BigDecimal exportAmountTotal = exportOrders.stream().map(StatTimeOrderCollection::getArrivalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            // 统计内销总金额
            BigDecimal domesticAmountTotal = domesticOrders.stream().map(StatTimeOrderCollection::getArrivalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            // 统计跨境总金额
            BigDecimal crossBorderAmountTotal = crossBorderOrders.stream().map(StatTimeOrderCollection::getArrivalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            // 统计线上总金额
            BigDecimal onlineAmountTotal = onlineOrders.stream().map(StatTimeOrderCollection::getArrivalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

            // 统计售后总金额
            BigDecimal afterSalesAmountTotal = afterSalesOrders.stream().map(StatTimeOrderCollection::getArrivalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

            // 实收总金额，实际含义 == 到账总金额
            // 到账总金额同比
            BigDecimal receivedAmountYoY = null;
            if (BigDecimal.ZERO.compareTo(receivedAmountLastYear) != NumberConstants.ZERO) {
                receivedAmountYoY = (receivedAmountTotal.get().subtract(receivedAmountLastYear))
                        .divide(receivedAmountLastYear, NumberConstants.SEVEN, RoundingMode.DOWN)
                        .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.SEVEN, RoundingMode.DOWN);
            }

            // 到账总金额环比
            BigDecimal receivedAmountMoM = null;
            if (BigDecimal.ZERO.compareTo(receivedAmountLastMonth) != NumberConstants.ZERO) {
                receivedAmountMoM = (receivedAmountTotal.get().subtract(receivedAmountLastMonth))
                        .divide(receivedAmountLastMonth, NumberConstants.SEVEN, RoundingMode.DOWN)
                        .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.SEVEN, RoundingMode.DOWN);
            }

            //获取时间范围内收款认领单关联的所属部门
            SecurityUserInfo user = SecurityUtil.getUser();
            ErpService erpService = (ErpService) erpServiceFactory.getErpService(PvEnum.parseValue(user.getPvId()).name());
            List<StatTimeOrderCollection> effectiveInfos = erpService.employeeDailyReport(orderDateStart, orderDateEnd);
            if (CollectionUtils.isEmpty(effectiveInfos)) {
                return;
            }
            Map<Long, List<StatTimeOrderCollection>> todayMap = effectiveInfos.stream().collect(groupingBy(StatTimeOrderCollection::getUserId));
            String deptName = todayMap.getOrDefault(key, new ArrayList<>()).stream().map(StatTimeOrderCollection::getDeptName).distinct().collect(Collectors.joining(StrPool.COMMA));

            // 获取客户资产
            BigDecimal customerAssets = sumClaimUserPrivateCustomerAssets(orderDateStartLastYear, orderDateEndLastYear, key);

            // 组装返回数据值
            ReceivedAmountRankRespVo receivedAmountRankRespVo = new ReceivedAmountRankRespVo();
            receivedAmountRankRespVo.setClaimantId(key);
            receivedAmountRankRespVo.setClaimantName(statTimeOrderCollectionList.get(statTimeOrderCollectionList.size() - NumberConstants.ONE).getUserName());
            receivedAmountRankRespVo.setDeptName(deptName);
            receivedAmountRankRespVo.setReceivedAmount(settingAmountFormat(receivedAmountTotal.get()));
            receivedAmountRankRespVo.setArrivalAmount(settingAmountFormat(arrivalAmountTotal));
            receivedAmountRankRespVo.setExportAmount(settingAmountFormat(exportAmountTotal));
            receivedAmountRankRespVo.setDomesticAmount(settingAmountFormat(domesticAmountTotal));
            receivedAmountRankRespVo.setCrossBorderAmount(settingAmountFormat(crossBorderAmountTotal));
            receivedAmountRankRespVo.setOnlineAmount(settingAmountFormat(onlineAmountTotal));
            receivedAmountRankRespVo.setAfterSalesAmount(settingAmountFormat(afterSalesAmountTotal));
            receivedAmountRankRespVo.setTotalNumberOfExport(exportOrders.size());
            receivedAmountRankRespVo.setTotalNumberOfDomestic(domesticOrders.size());
            receivedAmountRankRespVo.setTotalNumberOfCrossBorder(crossBorderOrders.size());
            receivedAmountRankRespVo.setTotalNumberOfOnline(onlineOrders.size());
            receivedAmountRankRespVo.setTotalNumberOfAfterSales(afterSalesOrders.size());
            receivedAmountRankRespVo.setTotalNumberOfClaim(statTimeOrderCollectionList.size());
            receivedAmountRankRespVo.setRealIncomeAmountYoY(receivedAmountYoY);
            receivedAmountRankRespVo.setRealIncomeAmountMoM(receivedAmountMoM);
            receivedAmountRankRespVo.setCustomerAssets(ObjectUtils.isEmpty(customerAssets) ? BigDecimal.ZERO
                    : settingAmountFormat(customerAssets));
            receivedAmountRankRespVoList.add(receivedAmountRankRespVo);
        });

        return receivedAmountRankRespVoList.stream().sorted(Comparator.comparing(ReceivedAmountRankRespVo::getReceivedAmount).reversed()).collect(toList());
    }

    /**
     * 获取指定人的私海客户资产
     *
     * @param beginDate
     * @param endDate
     * @param userId
     * @return
     */
    private BigDecimal sumClaimUserPrivateCustomerAssets(Date beginDate, Date endDate, Long userId) {
        // 通过认领人ID，获取私海客户
        List<Long> privateCustomerIds = crmChargeUserService.listPrivateCustomerIdsByUserIds(userId);

        SecurityUserInfo user = SecurityUtil.getUser();
        // 通过私海客户，获取所有的销售订单【内销、出口】的本位币总金额
        CompletableFuture<BigDecimal> domesticOrderFuture = CompletableFuture.supplyAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                BigDecimal domesticOrderBaseCurrencyOrderAmountTotal = bizDomesticOrderBaseService.sumBaseCurrencyOrderAmount(
                        privateCustomerIds, beginDate, endDate,
                        Arrays.asList(BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue())
                );
                return BigDecimal.ZERO.add(domesticOrderBaseCurrencyOrderAmountTotal);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }, threadPoolTaskExecutor);

        CompletableFuture<BigDecimal> exportOrderFuture = CompletableFuture.supplyAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                BigDecimal domesticOrderBaseCurrencyOrderAmountTotal = bizExportOrderBaseService.sumBaseCurrencyOrderAmount(
                        privateCustomerIds, beginDate, endDate,
                        Arrays.asList(BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue())
                );
                return BigDecimal.ZERO.add(domesticOrderBaseCurrencyOrderAmountTotal);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        }, threadPoolTaskExecutor);

        try {
            BigDecimal assets = domesticOrderFuture.thenCombine(exportOrderFuture, BigDecimal::add).get();
            return ObjectUtils.isEmpty(assets) ? BigDecimal.ZERO : assets;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("sumClaimUserPrivateCustomerAssets interrupted while waiting for CompletableFuture", e);
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            } else {
                throw new RuntimeException("sumClaimUserPrivateCustomerAssets Error executing CompletableFuture", cause);
            }
        }
    }


    /**
     * 收款认领统计-金额统计【三】
     * <pre>
     *     1. 收汇手续费总金额
     *     2. 收汇手续费总金额同比
     *     3. 收汇手续费总金额环比
     *     4. 结汇手续费总金额
     *     5. 结汇手续费总金额同比
     *     6. 结汇手续费总金额环比
     *     7. 手续费总金额
     *     8. 手续费总金额同比
     *     9. 手续费总金额环比
     * </pre>
     *
     * @param request
     * @return
     */
    public AmountStatisticsRespVo amountStatisticsThree(FmsCollectionClaimReqVo request) {
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        if (request.getOrderDateEnd() != null) {
            request.setOrderDateEnd(DateUtil.endOfDay(request.getOrderDateEnd()));
        }

        Date orderDateStart = request.getOrderDateStart();
        Date orderDateEnd = request.getOrderDateEnd();

        // 1. 本期：收汇手续费总金额
        BigDecimal foreignExchangeCollectionFeeAmount = totalForeignExchangeCollectionFeeAmount(request);

        // 2. 上年：收汇手续费总金额
        DateTime orderDateStartLastYear = DateUtil.offset(orderDateStart, DateField.YEAR, NumberConstants.MINUS_ONE);
        DateTime orderDateEndLastYear = DateUtil.offset(orderDateEnd, DateField.YEAR, NumberConstants.MINUS_ONE);
        request.setOrderDateStart(orderDateStartLastYear);
        request.setOrderDateEnd(orderDateEndLastYear);
        BigDecimal foreignExchangeCollectionFeeAmountLastYear = totalForeignExchangeCollectionFeeAmount(request);

        // 3. 上月：收汇手续费总金额
        DateTime orderDateStartLastMonth = DateUtil.offset(orderDateStart, DateField.MONTH, NumberConstants.MINUS_ONE);
        DateTime orderDateEndLastMonth = DateUtil.offset(orderDateEnd, DateField.MONTH, NumberConstants.MINUS_ONE);
        request.setOrderDateStart(orderDateStartLastMonth);
        request.setOrderDateEnd(orderDateEndLastMonth);
        BigDecimal foreignExchangeCollectionFeeAmountLastMonth = totalForeignExchangeCollectionFeeAmount(request);

        // 4. 上月：结汇手续费总金额
        BigDecimal foreignExchangeSettlementFeeAmountLastMonth = totalForeignExchangeSettlementFeeAmount(request);

        // 5. 上年：结汇手续费总金额
        request.setOrderDateStart(orderDateStartLastYear);
        request.setOrderDateEnd(orderDateEndLastYear);
        BigDecimal foreignExchangeSettlementFeeAmountLastYear = totalForeignExchangeSettlementFeeAmount(request);

        // 6. 本期：结汇手续费总金额
        request.setOrderDateStart(orderDateStart);
        request.setOrderDateEnd(orderDateEnd);
        BigDecimal foreignExchangeSettlementFeeAmount = totalForeignExchangeSettlementFeeAmount(request);

        // 7. 本期：手续费总金额
        BigDecimal troubleChargeAmount = foreignExchangeCollectionFeeAmount.add(foreignExchangeSettlementFeeAmount);

        // 8. 上年：手续费总金额
        BigDecimal troubleChargeAmountLastYear = foreignExchangeCollectionFeeAmountLastYear.add(foreignExchangeSettlementFeeAmountLastYear);

        // 9. 上月：手续费总金额
        BigDecimal troubleChargeAmountLastMonth = foreignExchangeCollectionFeeAmountLastMonth.add(foreignExchangeSettlementFeeAmountLastMonth);

        // 10. 收汇手续费总金额同比
        BigDecimal foreignExchangeCollectionFeeAmountYoY = null;
        if (BigDecimal.ZERO.compareTo(foreignExchangeCollectionFeeAmountLastYear) != NumberConstants.ZERO) {
            foreignExchangeCollectionFeeAmountYoY = (foreignExchangeCollectionFeeAmount.subtract(foreignExchangeCollectionFeeAmountLastYear))
                    .divide(foreignExchangeCollectionFeeAmountLastYear, NumberConstants.FOUR, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        }

        // 11. 收汇手续费总金额环比
        BigDecimal foreignExchangeCollectionFeeAmountMoM = null;
        if (BigDecimal.ZERO.compareTo(foreignExchangeCollectionFeeAmountLastMonth) != NumberConstants.ZERO) {
            foreignExchangeCollectionFeeAmountMoM = (foreignExchangeCollectionFeeAmount.subtract(foreignExchangeCollectionFeeAmountLastMonth))
                    .divide(foreignExchangeCollectionFeeAmountLastMonth, NumberConstants.FOUR, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        }

        // 12. 结汇手续费总金额同比
        BigDecimal foreignExchangeSettlementFeeAmountYoY = null;
        if (BigDecimal.ZERO.compareTo(foreignExchangeSettlementFeeAmountLastYear) != NumberConstants.ZERO) {
            foreignExchangeSettlementFeeAmountYoY = (foreignExchangeSettlementFeeAmount.subtract(foreignExchangeSettlementFeeAmountLastYear))
                    .divide(foreignExchangeSettlementFeeAmountLastYear, NumberConstants.FOUR, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        }

        // 13. 结汇手续费总金额环比
        BigDecimal foreignExchangeSettlementFeeAmountMoM = null;
        if (BigDecimal.ZERO.compareTo(foreignExchangeSettlementFeeAmountLastMonth) != NumberConstants.ZERO) {
            foreignExchangeSettlementFeeAmountMoM = (foreignExchangeSettlementFeeAmount.subtract(foreignExchangeSettlementFeeAmountLastMonth))
                    .divide(foreignExchangeSettlementFeeAmountLastMonth, NumberConstants.FOUR, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        }

        // 14. 手续费总金额同比
        BigDecimal troubleChargeAmountYoY = null;
        if (BigDecimal.ZERO.compareTo(troubleChargeAmountLastYear) != NumberConstants.ZERO) {
            troubleChargeAmountYoY = (troubleChargeAmount.subtract(troubleChargeAmountLastYear))
                    .divide(troubleChargeAmountLastYear, NumberConstants.FOUR, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        }

        // 15. 手续费总金额环比
        BigDecimal troubleChargeAmountMoM = null;
        if (BigDecimal.ZERO.compareTo(troubleChargeAmountLastMonth) != NumberConstants.ZERO) {
            troubleChargeAmountMoM = (troubleChargeAmount.subtract(troubleChargeAmountLastMonth))
                    .divide(troubleChargeAmountLastMonth, NumberConstants.FOUR, RoundingMode.HALF_UP)
                    .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
        }

        // 组装返回值
        // todo 返回的最终数据进行格式化 已适配
        AmountStatisticsRespVo amountStatisticsRespVo = new AmountStatisticsRespVo();
        amountStatisticsRespVo.setForeignExchangeCollectionFeeAmount(settingAmountFormat(foreignExchangeCollectionFeeAmount));
        amountStatisticsRespVo.setForeignExchangeCollectionFeeAmountYoY(foreignExchangeCollectionFeeAmountYoY);
        amountStatisticsRespVo.setForeignExchangeCollectionFeeAmountMoM(foreignExchangeCollectionFeeAmountMoM);
        amountStatisticsRespVo.setForeignExchangeSettlementFeeAmount(settingAmountFormat(foreignExchangeSettlementFeeAmount));
        amountStatisticsRespVo.setForeignExchangeSettlementFeeAmountYoY(foreignExchangeSettlementFeeAmountYoY);
        amountStatisticsRespVo.setForeignExchangeSettlementFeeAmountMoM(foreignExchangeSettlementFeeAmountMoM);
        amountStatisticsRespVo.setTroubleChargeAmount(settingAmountFormat(troubleChargeAmount));
        amountStatisticsRespVo.setTroubleChargeAmountYoY(troubleChargeAmountYoY);
        amountStatisticsRespVo.setTroubleChargeAmountMoM(troubleChargeAmountMoM);

        return amountStatisticsRespVo;
    }

    /**
     * 统计结汇手续费总金额
     *
     * @param request
     * @return
     */
    private BigDecimal totalForeignExchangeSettlementFeeAmount(FmsCollectionClaimReqVo request) {
        List<Long> collectionClaimOrderIds = baseMapper.listCollectionClaimOrderId(request);
        return Optional.ofNullable(fmsCollectionClaimRelateService.totalForeignExchangeSettlementFeeAmountRmb(collectionClaimOrderIds)).orElse(BigDecimal.ZERO);
    }

    /**
     * 统计收汇手续费总金额
     *
     * @param request
     * @return
     */
    private BigDecimal totalForeignExchangeCollectionFeeAmount(FmsCollectionClaimReqVo request) {
        List<Long> collectionClaimOrderIds = baseMapper.listCollectionClaimOrderId(request);
        return Optional.ofNullable(fmsCollectionClaimRelateService.totalForeignExchangeCollectionFeeAmountRmb(collectionClaimOrderIds)).orElse(BigDecimal.ZERO);
    }

    /**
     * 收款认领统计-金额统计【二】
     * <pre>
     *     1. 出口总金额
     *     2. 出口总金额同比
     *     3. 出口总金额环比
     *     4. 内销总金额
     *     5. 内销总金额同比
     *     6. 内销总金额环比
     * </pre>
     *
     * @param request
     * @return
     */
    public AmountStatisticsRespVo amountStatisticsTwo(FmsCollectionClaimReqVo request) {
        // 1. 初始化基础参数
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        if (request.getOrderDateEnd() != null) {
            request.setOrderDateEnd(DateUtil.endOfDay(request.getOrderDateEnd()));
        }

        // 2. 组装返回对象
        AmountStatisticsRespVo respVo = new AmountStatisticsRespVo();
        // 3. 按业务类型循环处理，消除重复代码
        processOrderType(BizSourceBillTypeEnum.EXPORT_ORDER, request, respVo::setExportAmount, respVo::setExportAmountYoY, respVo::setExportAmountMoM);

        processOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER, request, respVo::setDomesticAmount,
                respVo::setDomesticAmountYoY, respVo::setDomesticAmountMoM);

        processOrderType(BizSourceBillTypeEnum.CROSS_BORDER_ORDER, request, respVo::setCrossBorderOrderAmount,
                respVo::setCrossBorderOrderAmountYoY, respVo::setCrossBorderOrderAmountMoM);

        processOrderType(BizSourceBillTypeEnum.ONLINE_ORDER, request, respVo::setOnlineOrderAmount,
                respVo::setOnlineOrderAmountYoY, respVo::setOnlineOrderAmountMoM);

        return respVo;
    }

    /**
     * 抽取公共逻辑：计算某订单类型的本期、同比、环比金额并设置到返回对象中
     *
     * @param billTypeEnum  单据类型
     * @param request       请求参数
     * @param currentSetter 总金额设置
     * @param yoySetter     同比设置
     * @param momSetter     环比设置
     */
    private void processOrderType(
            BizSourceBillTypeEnum billTypeEnum, FmsCollectionClaimReqVo request,
            Consumer<BigDecimal> currentSetter, Consumer<BigDecimal> yoySetter, Consumer<BigDecimal> momSetter) {

        Date currStart = request.getOrderDateStart();
        Date currEnd = request.getOrderDateEnd();

        // 预计算上年与上月的日期
        Date lastYearStart = DateUtil.offset(currStart, DateField.YEAR, NumberConstants.MINUS_ONE);
        Date lastYearEnd = DateUtil.offset(currEnd, DateField.YEAR, NumberConstants.MINUS_ONE);
        Date lastMonthStart = DateUtil.offset(currStart, DateField.MONTH, NumberConstants.MINUS_ONE);
        Date lastMonthEnd = DateUtil.offset(currEnd, DateField.MONTH, NumberConstants.MINUS_ONE);

        // 保存原始的 SourceOrderTypes，防止污染外层 request 状态（防御性编程）
        List<Long> originalSourceOrderTypes = request.getSourceOrderTypes();

        try {
            request.setSourceOrderTypes(Collections.singletonList(Long.valueOf(billTypeEnum.getValue())));

            // 本期金额
            BigDecimal currentAmount = queryAmount(request, currStart, currEnd);
            currentSetter.accept(currentAmount);

            // 上年金额
            BigDecimal lastYearAmount = queryAmount(request, lastYearStart, lastYearEnd);

            // 上月金额
            BigDecimal lastMonthAmount = queryAmount(request, lastMonthStart, lastMonthEnd);

            // 同比与环比
            yoySetter.accept(percentage(currentAmount, lastYearAmount));
            momSetter.accept(percentage(currentAmount, lastMonthAmount));
        } finally {
            // 恢复原始状态
            request.setOrderDateStart(currStart);
            request.setOrderDateEnd(currEnd);
            request.setSourceOrderTypes(originalSourceOrderTypes);
        }
    }

    /**
     * 抽取公共逻辑：设置时间区间并查询金额
     */
    private BigDecimal queryAmount(FmsCollectionClaimReqVo request, Date startDate, Date endDate) {
        request.setOrderDateStart(startDate);
        request.setOrderDateEnd(endDate);
        return Optional.ofNullable(baseMapper.totalArrivalAmount(request)).orElse(BigDecimal.ZERO);
    }

    /**
     * 百分比计算数据 (原逻辑保持不变)
     */
    private BigDecimal percentage(BigDecimal totalAmount, BigDecimal totalPercentageAmount) {
        if (BigDecimal.ZERO.compareTo(totalPercentageAmount) == NumberConstants.ZERO) {
            return null;
        }
        return (totalAmount.subtract(totalPercentageAmount))
                .divide(totalPercentageAmount, NumberConstants.FOUR, RoundingMode.HALF_UP)
                .multiply(new BigDecimal(NumberConstants.ONE_HUNDRED)).setScale(NumberConstants.TWO, RoundingMode.HALF_UP);
    }

    /**
     * 收款认领统计-金额统计【一】
     * <pre>
     *     1. 到账总金额
     *     2. 到账总金额同比
     *     3. 到账总金额环比
     *     4. 结汇总金额
     *     5. 结汇总金额同比
     *     6. 结汇总金额环比
     *     7. 实收总金额
     *     8. 实收总金额同比
     *     9. 实收总金额环比
     * </pre>
     *
     * @param request
     * @return
     */
    public AmountStatisticsRespVo amountStatisticsOne(FmsCollectionClaimReqVo request) {
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        if (request.getOrderDateEnd() != null) {
            request.setOrderDateEnd(DateUtil.endOfDay(request.getOrderDateEnd()));
        }

        Date orderDateStart = request.getOrderDateStart();
        Date orderDateEnd = request.getOrderDateEnd();

        // 1. 本期：到账总金额
        // TODO: 2024/11/28 需要去掉已作废单据的到账份额，产品和测试说先不改
        BigDecimal totalReceivedAmount = totalReceivedAmount(request);
        // 2. 本期：结汇总金额
        BigDecimal totalArrivalAmount = Optional.ofNullable(baseMapper.totalArrivalAmount(request)).orElse(BigDecimal.ZERO);

        // 3.本期： 实收金额
        BigDecimal totalRmbRealIncomeAmount = fundsReceived(request);

        // 3. 上年：到账总金额
        DateTime orderDateStartLastYear = DateUtil.offset(orderDateStart, DateField.YEAR, NumberConstants.MINUS_ONE);
        DateTime orderDateEndLastYear = DateUtil.offset(orderDateEnd, DateField.YEAR, NumberConstants.MINUS_ONE);
        request.setOrderDateStart(orderDateStartLastYear);
        request.setOrderDateEnd(orderDateEndLastYear);
        BigDecimal totalReceivedAmountLastYear = totalReceivedAmount(request);
        // 4. 上年：结汇总金额
        BigDecimal totalArrivalAmountLastYear = Optional.ofNullable(baseMapper.totalArrivalAmount(request)).orElse(BigDecimal.ZERO);

        // 4. 上年： 实收金额
        BigDecimal totalRmbRealIncomeAmountLastYear = fundsReceived(request);

        // 3. 上月：到账总金额
        DateTime orderDateStartLastMonth = DateUtil.offset(orderDateStart, DateField.MONTH, NumberConstants.MINUS_ONE);
        DateTime orderDateEndLastMonth = DateUtil.offset(orderDateEnd, DateField.MONTH, NumberConstants.MINUS_ONE);
        request.setOrderDateStart(orderDateStartLastMonth);
        request.setOrderDateEnd(orderDateEndLastMonth);
        BigDecimal totalReceivedAmountLastMonth = totalReceivedAmount(request);
        // 5. 上月：结汇总金额
        BigDecimal totalArrivalAmountLastMonth = Optional.ofNullable(baseMapper.totalArrivalAmount(request)).orElse(BigDecimal.ZERO);

        // 4. 上年： 实收金额
        BigDecimal totalRmbRealIncomeAmountLastMonth = fundsReceived(request);

        // 6. 实收总金额，实际含义 == 到账总金额

        // 7. 到账总金额同比
        BigDecimal receivedAmountYoY = percentage(totalReceivedAmount, totalReceivedAmountLastYear);

        // 8. 到账总金额环比
        BigDecimal receivedAmountMoM = percentage(totalReceivedAmount, totalReceivedAmountLastMonth);

        // 9. 结汇总金额同比
        BigDecimal arrivalAmountYoY = percentage(totalArrivalAmount, totalArrivalAmountLastYear);

        // 10. 结汇总金额环比
        BigDecimal arrivalAmountMoM = percentage(totalArrivalAmount, totalArrivalAmountLastMonth);

        // 11. 实收总金额同比
        BigDecimal realIncomeAmountYoY = percentage(totalRmbRealIncomeAmount, totalRmbRealIncomeAmountLastYear);
        // 12. 实收总金额环比
        BigDecimal realIncomeAmountMoM = percentage(totalRmbRealIncomeAmount, totalRmbRealIncomeAmountLastMonth);

        // 组装返回值
        AmountStatisticsRespVo amountStatisticsRespVo = new AmountStatisticsRespVo();
        amountStatisticsRespVo.setReceivedAmount(totalReceivedAmount);
        amountStatisticsRespVo.setReceivedAmountYoY(receivedAmountYoY);
        amountStatisticsRespVo.setReceivedAmountMoM(receivedAmountMoM);
        amountStatisticsRespVo.setArrivalAmount(totalArrivalAmount);
        amountStatisticsRespVo.setArrivalAmountYoY(arrivalAmountYoY);
        amountStatisticsRespVo.setArrivalAmountMoM(arrivalAmountMoM);
        amountStatisticsRespVo.setRealIncomeAmount(totalRmbRealIncomeAmount);
        amountStatisticsRespVo.setRealIncomeAmountYoY(realIncomeAmountYoY);
        amountStatisticsRespVo.setRealIncomeAmountMoM(realIncomeAmountMoM);

        return amountStatisticsRespVo;
    }

    private BigDecimal fundsReceived(FmsCollectionClaimReqVo request) {
        BigDecimal totalRmbRealIncomeAmount = BigDecimal.ZERO;
        // 查询对应的收款认领单id列表
        List<Long> collectionClaimOrderIds = baseMapper.listCollectionClaimOrderId(request);
        if (CollUtil.isEmpty(collectionClaimOrderIds)) {
            return totalRmbRealIncomeAmount;
        }
        // 查询出已完成的外汇到账单
        List<FmsCollectionClaim> doneCollectionClaims = fmsCollectionClaimService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<FmsCollectionClaim>()
                        .in(FmsCollectionClaim::getSourceBillId, collectionClaimOrderIds)
                        .eq(FmsCollectionClaim::getOrderType, BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue())
                        .eq(FmsCollectionClaim::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isNotEmpty(doneCollectionClaims)) {
            // 查询出已完成的外汇到账单对应的未作废的关联单据
            List<Long> foreignOrderIds = doneCollectionClaims.stream().map(FmsCollectionClaim::getOrderId).toList();
            List<FmsCollectionClaimRelate> foreignRelates = fmsCollectionClaimRelateService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<FmsCollectionClaimRelate>()
                            .in(FmsCollectionClaimRelate::getOrderId, foreignOrderIds)
                            .eq(FmsCollectionClaimRelate::getIsCancel, BizOrderIsCancelEnum.NORMAL.getValue()));
            // 外汇到账单的实收金额总和
            BigDecimal foreignTotalRmbRealIncomeAmount = foreignRelates.stream()
                    .map(FmsCollectionClaimRelate::getRealIncomeAmount)
                    .filter(ObjectUtil::isNotNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            totalRmbRealIncomeAmount = AmountUtil.addSevenPlaces(totalRmbRealIncomeAmount, foreignTotalRmbRealIncomeAmount);
            // 过滤掉出已生成生成外汇到账单，且外汇到账单已完成的的收款认领单id
            List<Long> hasForeignOrderIds = doneCollectionClaims.stream().map(FmsCollectionClaim::getSourceBillId).toList();
            CollUtil.disjunction(collectionClaimOrderIds, hasForeignOrderIds);
        }
        // 查询出未完成的外汇到账单，排除掉外汇到账单未完成的收款认领单id
        List<FmsCollectionClaim> todoCollectionClaims = fmsCollectionClaimService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<FmsCollectionClaim>()
                        .in(FmsCollectionClaim::getSourceBillId, collectionClaimOrderIds)
                        .eq(FmsCollectionClaim::getOrderType, BizSourceBillTypeEnum.FOREIGN_EXCHANGE_TO_BILL.getValue())
                        .ne(FmsCollectionClaim::getOrderStatus, BizOrderStatusEnum.COMPLETED.getValue()));
        if (CollUtil.isNotEmpty(todoCollectionClaims)) {
            CollUtil.disjunction(collectionClaimOrderIds, todoCollectionClaims.stream().map(FmsCollectionClaim::getSourceBillId).toList());
        }
        //collectionClaimOrderIds 剩余的都是未生成外汇到账单的收款认领单id
        //查询对应的收款认领单实收金额总和
        List<FmsCollectionClaimRelate> fmsCollectionClaimRelates = fmsCollectionClaimRelateService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<FmsCollectionClaimRelate>()
                        .in(FmsCollectionClaimRelate::getOrderId, collectionClaimOrderIds)
                        .eq(FmsCollectionClaimRelate::getIsCancel, BizOrderIsCancelEnum.NORMAL.getValue()));
        if (CollUtil.isNotEmpty(fmsCollectionClaimRelates)) {
            BigDecimal claimTotalRealIncomeAmount = fmsCollectionClaimRelates.stream()
                    .map(FmsCollectionClaimRelate::getRealIncomeAmount)
                    .filter(ObjectUtil::isNotNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            totalRmbRealIncomeAmount = AmountUtil.addSevenPlaces(totalRmbRealIncomeAmount, claimTotalRealIncomeAmount);
        }
        return totalRmbRealIncomeAmount;
    }

    /**
     * 统计累计到账总金额
     *
     * @param request
     * @return
     */
    private BigDecimal totalReceivedAmount(FmsCollectionClaimReqVo request) {
        List<Long> collectionClaimOrderIds = baseMapper.listCollectionClaimOrderId(request);
        BigDecimal totalReceivedAmountRmb = fmsCollectionClaimService.totalReceivedAmountRmb(collectionClaimOrderIds);
        return ObjectUtils.isEmpty(totalReceivedAmountRmb) ? BigDecimal.ZERO : totalReceivedAmountRmb;
    }

    /**
     * 收款认领统计-漏斗【认领人】
     *
     * @param request
     * @return
     */
    public List<SysUserListVo> listClaimantIdName(FmsCollectionClaimReqVo request) {
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        if (request.getOrderDateEnd() != null) {
            request.setOrderDateEnd(DateUtil.endOfDay(request.getOrderDateEnd()));
        }
        return baseMapper.listClaimantIdName(request);
    }

    /**
     * 收款认领统计-漏斗【所属部门】
     *
     * @param request
     * @return
     */
    public List<DeptIdName> listDept(FmsCollectionClaimReqVo request) {
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        if (request.getOrderDateEnd() != null) {
            request.setOrderDateEnd(DateUtil.endOfDay(request.getOrderDateEnd()));
        }
        return baseMapper.listDept(request);
    }

    /**
     * 收款认领统计-漏斗【国家】
     *
     * @param request
     * @return
     */
    public List<String> listCountryName(FmsCollectionClaimReqVo request) {
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        if (request.getOrderDateEnd() != null) {
            request.setOrderDateEnd(DateUtil.endOfDay(request.getOrderDateEnd()));
        }
        return baseMapper.listCountryName(request);
    }

    /**
     * 收款认领统计-漏斗【客户名称】
     *
     * @param request
     * @return
     */
    public List<String> listSaleOrderCustomerName(FmsCollectionClaimReqVo request) {
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        if (request.getOrderDateEnd() != null) {
            request.setOrderDateEnd(DateUtil.endOfDay(request.getOrderDateEnd()));
        }
        return baseMapper.listSaleOrderCustomerName(request);
    }

    /**
     * 新增实时到账信息
     *
     * @param statTimeOrderCollections 实时到账信息
     */
    public void insertBatch(List<StatTimeOrderCollection> statTimeOrderCollections) {
        // 同步入库实时收款信息
        saveBatch(statTimeOrderCollections);
    }

    /**
     * 收款认领统计表查询接口
     *
     * @param request
     * @return
     */
    public Page<StatTimeOrderCollection> collectionClaim(FmsCollectionClaimReqVo request) {
        if (request.getOrderDateEnd() != null) {
            request.setOrderDateEnd(DateUtil.endOfDay(request.getOrderDateEnd()));
        }
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        return baseMapper.collectionClaim(request, new Page<>(request.getPageNum(), request.getPageSize()));
    }

    public List<SysUserListVo> createUser(FmsCollectionClaimReqVo request) {
        request.setOrgId(SecurityUtil.getUser().getOrgId());
        return baseMapper.createUser(request);
    }
}
