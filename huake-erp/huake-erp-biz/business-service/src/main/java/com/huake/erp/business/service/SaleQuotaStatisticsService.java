package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.business.entity.SaleQuotaCompany;
import com.huake.erp.business.entity.SaleQuotaDept;
import com.huake.erp.business.entity.SaleQuotaEmp;
import com.huake.erp.business.enums.SaleQuotaEmpType;
import com.huake.erp.business.vo.req.SaleQuotaEmpPageReqVo;
import com.huake.erp.business.vo.resp.SaleQuotaCompanyStatisticsRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaDeptStatisticsRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaDeptTrendRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaDetailTopRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaEmpMonthStatisticsRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaEmpPageRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaEmpStatisticsRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaInternalVo;
import com.huake.erp.business.vo.resp.SaleQuotaOverviewTopRespVo;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHDateComparisonUtils;
import com.huake.erp.common.tools.util.PageUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.model.base.vo.SortVO;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.report.vo.req.quota.SaleQuotaStatisticsReqVo;
import com.huake.erp.report.vo.resp.purchase.PurchaseExecutionAnalysisTotalRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.entity.SysPost;
import com.huake.erp.user.service.SysUserPostService;
import com.huake.erp.user.vo.req.SysUserDeptParamReqVo;
import com.huake.erp.user.vo.resp.SysUserPostVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 目标相关报表
 *
 * @author kimi
 * @since 2025-11-24
 **/
@Service
@Slf4j
public class SaleQuotaStatisticsService {
    @Resource
    private SaleQuotaDeptService saleQuotaDeptService;
    @Resource
    private SaleQuotaCompanyService saleQuotaCompanyService;
    @Resource
    private SaleQuotaEmpService saleQuotaEmpService;
    @Resource
    private SaleOrderDataService saleOrderDataService;
    @Resource
    private ReceivedDataService receivedDataService;
    @Resource
    private SaleQuotaDeptQueryService saleQuotaDeptQueryService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private SysUserPostService sysUserPostService;

    public List<DeptIdName> queryOverviewDept(Integer year) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return saleQuotaEmpService.selectDataScopeDeptByYear(year, user.getOrgId());
    }

    public List<UserIdName> queryOverviewUser(Integer year, Long deptId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Set<Long> deptIds = Sets.newHashSet();
        if (!deptId.equals(NumberConstants.LONG_ZERO)) {
            deptIds.add(deptId);
            Long companyId = saleQuotaCompanyService.queryVersionId(year);
            if (Objects.nonNull(companyId)) {
                List<Long> subDeptIds = saleQuotaDeptService.querySubDeptIds(deptId, companyId);
                if (CollUtil.isNotEmpty(subDeptIds)) {
                    deptIds.addAll(subDeptIds);
                }
            }
        }
        return saleQuotaEmpService.selectDataScopeUserByYear(year, deptIds, user.getOrgId());
    }

    /**
     * 销售目标概览顶部统计
     *
     * @param reqVo 请求参数
     * @return {@link SaleQuotaOverviewTopRespVo }
     */
    public BaseResult<SaleQuotaOverviewTopRespVo> queryOverviewTop(SaleQuotaStatisticsReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        Integer year = reqVo.getYear();
        Date startTime = DateUtil.parse(year + "-01-01 00:00:00", DatePattern.NORM_DATETIME_PATTERN);
        Date endTime = DateUtil.parse(year + "-12-31 23:59:59", DatePattern.NORM_DATETIME_PATTERN);
        reqVo.setStartTime(startTime);
        reqVo.setEndTime(endTime);
        HttpServletRequest request = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
        // 计算本期数据
        CompletableFuture<SaleQuotaOverviewTopRespVo> currentFuture = getOverviewTopData(reqVo, user, request);
        // 计算同比日期
        Integer lastYear = year - 1;
        Date yearStartTime = DateUtil.parse(lastYear + "-01-01 00:00:00", DatePattern.NORM_DATETIME_PATTERN);
        Date yearEndTime = DateUtil.parse(lastYear + "-12-31 23:59:59", DatePattern.NORM_DATETIME_PATTERN);
        SaleQuotaStatisticsReqVo yearReqVo = new SaleQuotaStatisticsReqVo();
        BeanUtil.copyProperties(reqVo, yearReqVo);
        yearReqVo.setYear(lastYear);
        yearReqVo.setStartTime(yearStartTime);
        yearReqVo.setEndTime(yearEndTime);
        CompletableFuture<SaleQuotaOverviewTopRespVo> yearFuture = getOverviewTopData(yearReqVo, user, request);
        // 获取全部采购订单数据
        CompletableFuture<Void> allFuturesCombined = CompletableFuture.allOf(currentFuture, yearFuture);
        // 使用 thenApply 组合结果
        CompletableFuture<SaleQuotaOverviewTopRespVo> combinedFuture = allFuturesCombined.thenApply(v -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                HuakeSecurityContextHolder.setRequestContext(request);
                SaleQuotaOverviewTopRespVo result = new SaleQuotaOverviewTopRespVo();
                SaleQuotaOverviewTopRespVo currentSum = currentFuture.join();
                SaleQuotaOverviewTopRespVo yearSum = yearFuture.join();
                BeanUtils.copyProperties(currentSum, result);
                BigDecimal currentSumPerformanceQuota = currentSum.getPerformanceQuota();
                BigDecimal currentSumReceiveTotal = currentSum.getReceiveTotal();
                BigDecimal currentSumChallengeQuota = currentSum.getChallengeQuota();
                BigDecimal currentSumDeptAvgPerformanceQuota = currentSum.getDeptAvgPerformanceQuota();
                BigDecimal currentSumEmpAvgPerformanceQuota = currentSum.getEmpAvgPerformanceQuota();
                // 完成率
                result.setPerformanceCompleteRate(AmountUtil.compareCompleteRate(currentSumReceiveTotal, currentSumPerformanceQuota));
                result.setReceiveTotalYearRate(result.getPerformanceCompleteRate());
                result.setChallengeCompleteRate(AmountUtil.compareCompleteRate(currentSumReceiveTotal, currentSumChallengeQuota));
                // 同比
                BigDecimal yearSumPerformanceQuota = yearSum.getPerformanceQuota();
                BigDecimal yearSumReceiveTotal = yearSum.getReceiveTotal();
                BigDecimal yearSumDeptAvgPerformanceQuota = yearSum.getDeptAvgPerformanceQuota();
                BigDecimal yearSumEmpAvgPerformanceQuota = yearSum.getEmpAvgPerformanceQuota();
                // 计算
                result.setPerformanceQuotaYear(AmountUtil.compareCalculation(currentSumPerformanceQuota, yearSumPerformanceQuota));
                result.setReceiveTotalYear(AmountUtil.compareCalculation(currentSumReceiveTotal, yearSumReceiveTotal));
                // 挑战较年度业绩年度挑战系数百分比
                result.setChallengeQuotaYear(AmountUtil.compareCalculation(currentSumChallengeQuota, currentSumPerformanceQuota));
                result.setDeptAvgPerformanceQuotaYear(AmountUtil.compareCalculation(currentSumDeptAvgPerformanceQuota, yearSumDeptAvgPerformanceQuota));
                result.setEmpAvgPerformanceQuotaYear(AmountUtil.compareCalculation(currentSumEmpAvgPerformanceQuota, yearSumEmpAvgPerformanceQuota));
                return result;
            } finally {
                HuakeSecurityContextHolder.clearContext();
                HuakeSecurityContextHolder.clearRequestContext();
            }
        });
        SaleQuotaOverviewTopRespVo finalResult;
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
    private CompletableFuture<SaleQuotaOverviewTopRespVo> getOverviewTopData(SaleQuotaStatisticsReqVo reqVo, SecurityUserInfo user, HttpServletRequest request) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                HuakeSecurityContextHolder.setRequestContext(request);
                SaleQuotaOverviewTopRespVo result = new SaleQuotaOverviewTopRespVo();
                Long companyId = saleQuotaCompanyService.queryVersionId(reqVo.getYear());
                if (Objects.isNull(companyId)) {
                    return result;
                }
                if (Objects.isNull(reqVo.getDeptId())) {
                    return result;
                }
                if (Objects.equals(reqVo.getDeptId(), NumberConstants.LONG_ZERO)) {
                    companyRespHandle(reqVo, result, companyId);
                    return result;
                }
                deptRespHandle(reqVo, result, companyId);
                return result;
            } finally {
                HuakeSecurityContextHolder.clearContext();
                HuakeSecurityContextHolder.clearRequestContext();
            }
        }, threadPoolTaskExecutor);
    }

    private void deptRespHandle(SaleQuotaStatisticsReqVo reqVo, SaleQuotaOverviewTopRespVo result, Long companyId) {
        //年度业绩、挑战目标、年度未分配
        setDeptQuotaYear(reqVo, result, companyId);
        // 部门平均业绩目标、部门平均业绩目标完成率、总实收
        setDeptReceivedAndAvgQuota(reqVo, result, companyId);
        List<SaleQuotaEmp> empQuotas;
        // 查所有子节点id，向下穿透各级
        List<Long> subIds = saleQuotaDeptService.querySubDeptIds(reqVo.getDeptId(), companyId);
        if (CollUtil.isNotEmpty(subIds)) {
            empQuotas = saleQuotaEmpService.queryEmpListByDeptIdsAndYear(subIds, reqVo.getYear(), reqVo.getOrgId());
        } else {
            empQuotas = saleQuotaEmpService.queryEmpListByDeptIdsAndYear(CollUtil.toList(reqVo.getDeptId()), reqVo.getYear(), reqVo.getOrgId());
        }
        // 员工平均业绩目标、员工平均业绩目标完成率
        setEmpAvgQuota(reqVo, result, empQuotas);
    }

    private static void setLeafData(Map<String, List<SaleQuotaInternalVo.DeptReceivedAmount>> finalReceivedAmountDeptsMap,
                                    Map<String, List<SaleQuotaInternalVo.YearMonthQuota>> finalEmpQuotaDeptsMap,
                                    SaleQuotaDeptStatisticsRespVo respVo, String key) {
        // 季度目标组装
        if (finalEmpQuotaDeptsMap.containsKey(key)) {
            List<SaleQuotaInternalVo.YearMonthQuota> empQuotas = finalEmpQuotaDeptsMap.get(key);
            respVo.setQ1PerformanceQuota(empQuotas.stream().filter(v -> v.getMonth() <= 3)
                    .map(SaleQuotaInternalVo.YearMonthQuota::getPerformanceQuota)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            respVo.setQ2PerformanceQuota(empQuotas.stream().filter(v -> v.getMonth() > 3 && v.getMonth() <= 6)
                    .map(SaleQuotaInternalVo.YearMonthQuota::getPerformanceQuota)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            respVo.setQ3PerformanceQuota(empQuotas.stream().filter(v -> v.getMonth() > 6 && v.getMonth() <= 9)
                    .map(SaleQuotaInternalVo.YearMonthQuota::getPerformanceQuota)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            respVo.setQ4PerformanceQuota(empQuotas.stream().filter(v -> v.getMonth() > 9 && v.getMonth() <= 12)
                    .map(SaleQuotaInternalVo.YearMonthQuota::getPerformanceQuota)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
        }
        // 实收金额组装
        if (finalReceivedAmountDeptsMap.containsKey(key)) {
            List<SaleQuotaInternalVo.DeptReceivedAmount> receivedAmounts = finalReceivedAmountDeptsMap.get(key);
            BigDecimal receiveTotal = receivedAmounts.stream().map(SaleQuotaInternalVo.DeptReceivedAmount::getReceivedAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            respVo.setReceiveTotal(AmountUtil.yuanToWanFormatThenBackToYuan(receiveTotal));
            respVo.setQ1ReceiveTotal(AmountUtil.yuanToWanFormatThenBackToYuan(receivedAmounts.stream().filter(v -> v.getMonth() <= 3)
                    .map(SaleQuotaInternalVo.DeptReceivedAmount::getReceivedAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)));
            respVo.setQ2ReceiveTotal(AmountUtil.yuanToWanFormatThenBackToYuan(receivedAmounts.stream().filter(v -> v.getMonth() > 3 && v.getMonth() <= 6)
                    .map(SaleQuotaInternalVo.DeptReceivedAmount::getReceivedAmount)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add)));
            respVo.setQ3ReceiveTotal(AmountUtil.yuanToWanFormatThenBackToYuan(receivedAmounts.stream().filter(v -> v.getMonth() > 6 && v.getMonth() <= 9)
                    .map(SaleQuotaInternalVo.DeptReceivedAmount::getReceivedAmount).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)));
            respVo.setQ4ReceiveTotal(receivedAmounts.stream().filter(v -> v.getMonth() > 9 && v.getMonth() <= 12)
                    .map(SaleQuotaInternalVo.DeptReceivedAmount::getReceivedAmount).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
        }
    }

    /**
     * 部门年度业绩、年度挑战、年度未分配业绩
     */
    private void setDeptQuotaYear(SaleQuotaStatisticsReqVo reqVo, SaleQuotaOverviewTopRespVo result, Long companyId) {
        // 以当前部门为父节点查询
        SaleQuotaDept parentDept = saleQuotaDeptService.getBaseMapper().selectOne(new LambdaQueryWrapper<SaleQuotaDept>()
                .eq(SaleQuotaDept::getDeptId, reqVo.getDeptId())
                .eq(SaleQuotaDept::getIsLeaf, Boolean.FALSE)
                .eq(SaleQuotaDept::getCompanyQuotaId, companyId)
                .last("LIMIT 1"));
        if (Objects.nonNull(parentDept)) {
            result.setPerformanceQuota(parentDept.getPerformanceQuotaCal());
            result.setChallengeQuota(parentDept.getChallengeQuotaCal());
            // 查询直接子节点，包含自己的本部（自己本部parentId==自己的deptId）
            // 但不含子节点的本部（子节点本部parentId==子节点的deptId）
            // 因此直接查询以自己的deptId为父节点的数据即可
            List<SaleQuotaDept> subDepts = saleQuotaDeptService.list(new LambdaQueryWrapper<SaleQuotaDept>()
                    .eq(SaleQuotaDept::getParentId, reqVo.getDeptId())
                    .eq(SaleQuotaDept::getCompanyQuotaId, companyId));
            //父节点未分配==父节点业绩减去子节点的的业绩和
            result.setUnassignedQuota(AmountUtil.subtractSevenPlaces(parentDept.getPerformanceQuotaCal(),
                    subDepts.stream().map(SaleQuotaDept::getPerformanceQuotaCal)
                            .filter(Objects::nonNull)
                            .reduce(BigDecimal::add).orElse(BigDecimal.ZERO)));
        } else {
            // 若当前部门不是父节点，则查询他作为子节点的数据
            SaleQuotaDept quotaDept = saleQuotaDeptService.getBaseMapper().selectOne(new LambdaQueryWrapper<SaleQuotaDept>()
                    .eq(SaleQuotaDept::getDeptId, reqVo.getDeptId())
                    .eq(SaleQuotaDept::getIsLeaf, Boolean.TRUE)
                    .eq(SaleQuotaDept::getCompanyQuotaId, companyId)
                    .last("LIMIT 1"));
            if (Objects.nonNull(quotaDept)) {
                // 获取本部门下的所有员工
                List<SaleQuotaEmp> quotaEmps = saleQuotaEmpService.list(new LambdaQueryWrapper<SaleQuotaEmp>()
                        .eq(SaleQuotaEmp::getDeptId, reqVo.getDeptId())
                        .eq(SaleQuotaEmp::getYear, reqVo.getYear())
                        .eq(SaleQuotaEmp::getType, NumberConstants.ONE));
                // 子节点未分配目标=本部门业绩-本部门所有员工的业绩和
                result.setPerformanceQuota(quotaDept.getPerformanceQuotaCal());
                result.setChallengeQuota(quotaDept.getChallengeQuotaCal());
                result.setUnassignedQuota(AmountUtil.subtractSevenPlaces(quotaDept.getPerformanceQuotaCal(),
                        quotaEmps.stream().map(SaleQuotaEmp::getPerformanceQuotaCal)
                                .filter(Objects::nonNull)
                                .reduce(BigDecimal::add).orElse(BigDecimal.ZERO)));
            }

        }
    }

    /**
     * 递归计算部门实收金额
     *
     * @param currentNode           当前节点
     * @param deptReceivedAmountMap 部门实收金额map
     */
    private void recursiveCalculate(List<SaleQuotaDept> currentNode, Map<Long, BigDecimal> deptReceivedAmountMap) {
        for (SaleQuotaDept node : currentNode) {
            calculate(node, deptReceivedAmountMap);
        }
    }

    private void calculate(SaleQuotaDept currentNode, Map<Long, BigDecimal> deptReceivedAmountMap) {
        // 终止条件：叶子节点处理（递归到最底层）
        if (Boolean.TRUE.equals(currentNode.getIsLeaf()) && CollUtil.isEmpty(currentNode.getChildren())) {
            currentNode.setLastYearReceiveTotal(deptReceivedAmountMap.getOrDefault(currentNode.getDeptId(), BigDecimal.ZERO));
            return;
        }
        if (CollUtil.isNotEmpty(currentNode.getChildren())) {
            for (SaleQuotaDept child : currentNode.getChildren()) {
                calculate(child, deptReceivedAmountMap);
            }
            currentNode.setLastYearReceiveTotal(currentNode.getChildren().stream()
                    .map(SaleQuotaDept::getLastYearReceiveTotal)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
        }
    }

    /**
     * 计算员工平均业绩目标、员工平均业绩完成率
     */
    private void setEmpAvgQuota(SaleQuotaStatisticsReqVo reqVo,
                                SaleQuotaOverviewTopRespVo result,
                                List<SaleQuotaEmp> empQuotas) {
        if (CollUtil.isEmpty(empQuotas)) {
            return;
        }
        result.setEmpAvgPerformanceQuota(AmountUtil.divideOutZero(NumberConstants.SEVEN, RoundingMode.HALF_UP,
                empQuotas.stream()
                        .map(SaleQuotaEmp::getPerformanceQuotaCal)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add), BigDecimal.valueOf(empQuotas.size())));
        // 根据员工和部门查询实收金额
        List<SysUserDeptParamReqVo> userList = empQuotas.stream().map(v -> {
            SysUserDeptParamReqVo user = new SysUserDeptParamReqVo();
            user.setUserId(v.getUserId());
            user.setDeptId(v.getDeptId());
            return user;
        }).distinct().toList();
        List<SaleQuotaInternalVo.DeptReceivedAmount> receivedAmounts =
                receivedDataService.queryUserDeptReceivedAmount(reqVo.getYear(), userList);
        if (CollUtil.isNotEmpty(receivedAmounts)) {
            Map<String, SaleQuotaInternalVo.DeptReceivedAmount> receivedAmountDeptsMap = receivedAmounts.stream()
                    .collect(Collectors.toMap(v -> v.getDeptId() + "_" + v.getUserId(), v -> v));
            BigDecimal decimal = empQuotas.stream().map(v -> AmountUtil.compareCompleteRate(
                            receivedAmountDeptsMap.getOrDefault(v.groupByDeptIdAndUserId(),
                                    new SaleQuotaInternalVo.DeptReceivedAmount()).getReceivedAmount(), v.getPerformanceQuotaCal()))
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);

            result.setEmpAvgPerformanceQuotaRate(AmountUtil.divideOutZero(NumberConstants.TWO, RoundingMode.HALF_UP,
                    decimal, BigDecimal.valueOf(empQuotas.size())));
        }
    }

    private void companyRespHandle(SaleQuotaStatisticsReqVo reqVo, SaleQuotaOverviewTopRespVo result, Long companyId) {
        List<SaleQuotaDept> firstDeptQuotas = saleQuotaDeptQueryService.queryFirstDeptQuota(companyId);
        if (CollUtil.isEmpty(firstDeptQuotas)) {
            return;
        }
        Map<Long, BigDecimal> deptReceivedAmountMap = receivedDataService.queryReceivedAmountGroupByDept(reqVo.getOrgId(), reqVo.getYear());
        // 总实收总额
        if (CollUtil.isNotEmpty(deptReceivedAmountMap)) {
            result.setReceiveTotal(AmountUtil.yuanToWanFormatThenBackToYuan(deptReceivedAmountMap.values()
                    .stream().reduce(BigDecimal::add).orElse(BigDecimal.ZERO)));
        }
        result.setCompletedPerformanceQuota(result.getReceiveTotal());
        BaseResult<SaleQuotaCompany> queryCompany = saleQuotaCompanyService.queryCompany(reqVo.getYear(), companyId, true);
        // 公司目标
        if (queryCompany.isSuccess()) {
            SaleQuotaCompany company = queryCompany.getData();
            result.setPerformanceQuota(company.getTotalPerformanceQuotaCal());
            result.setChallengeQuota(company.getTotalChallengeQuotaCal());
            result.setUnassignedQuota(company.getUnassignedTaskQuota());
        }
        // 部门平均目标
        result.setDeptAvgPerformanceQuota(AmountUtil.divideOutZero(NumberConstants.SEVEN, RoundingMode.HALF_UP, firstDeptQuotas.stream()
                .map(SaleQuotaDept::getPerformanceQuotaCal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add), BigDecimal.valueOf(firstDeptQuotas.size())));
        // 以当前部门为父节点查询树形结构
        List<SaleQuotaDept> deptTree = saleQuotaDeptQueryService.queryDeptTree(reqVo.getDeptId(), companyId);
        recursiveCalculate(deptTree, deptReceivedAmountMap);
        List<SaleQuotaDept> subDepts = deptTree.stream()
                .filter(d -> !Objects.equals(d.getDeptId(), d.getParentId())).toList();
        result.setDeptAvgPerformanceQuotaRate(AmountUtil.divideSevenPlaces(subDepts.stream()
                .map(d -> AmountUtil.compareCompleteRate(d.getLastYearReceiveTotal(), d.getPerformanceQuotaCal()))
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add), BigDecimal.valueOf(subDepts.size())));
        List<SaleQuotaEmp> empQuotas = saleQuotaEmpService.getBaseMapper().queryQuota(reqVo.getOrgId(),
                reqVo.getYear());
        setEmpAvgQuota(reqVo, result, empQuotas);
    }

    /**
     * 计算部门年度实收、部门平均业绩目标、部门平均业绩目标完成率
     */
    private void setDeptReceivedAndAvgQuota(SaleQuotaStatisticsReqVo reqVo, SaleQuotaOverviewTopRespVo result, Long companyId) {
        Map<Long, BigDecimal> deptReceivedAmountMap = receivedDataService.queryReceivedAmountGroupByDept(reqVo.getOrgId(), reqVo.getYear());
        List<SaleQuotaDept> quotaDepts = saleQuotaDeptService.list(new LambdaQueryWrapper<SaleQuotaDept>()
                .eq(SaleQuotaDept::getParentId, reqVo.getDeptId())
                // 过滤掉父部门自身本部目标
                .ne(SaleQuotaDept::getDeptId, reqVo.getDeptId())
                .eq(SaleQuotaDept::getCompanyQuotaId, companyId));
        if (CollUtil.isNotEmpty(quotaDepts)) {
            result.setDeptAvgPerformanceQuota(AmountUtil.divideOutZero(NumberConstants.SEVEN, RoundingMode.HALF_UP, quotaDepts.stream()
                    .map(SaleQuotaDept::getPerformanceQuotaCal)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add), BigDecimal.valueOf(quotaDepts.size())));
            // 以当前部门为父节点查询树形结构
            SaleQuotaDept deptTree = saleQuotaDeptQueryService.queryDeptTree(reqVo.getDeptId(), companyId).get(0);
            calculate(deptTree, deptReceivedAmountMap);
            result.setReceiveTotal(AmountUtil.yuanToWanFormatThenBackToYuan(deptTree.getLastYearReceiveTotal()));
            List<SaleQuotaDept> subDepts = deptTree.getChildren().stream()
                    .filter(d -> !Objects.equals(d.getDeptId(), d.getParentId())).toList();
            result.setDeptAvgPerformanceQuotaRate(AmountUtil.divideSevenPlaces(subDepts.stream()
                    .map(d -> AmountUtil.compareCompleteRate(d.getLastYearReceiveTotal(), d.getPerformanceQuotaCal()))
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add), BigDecimal.valueOf(subDepts.size())));
        } else {
            result.setReceiveTotal(AmountUtil.yuanToWanFormatThenBackToYuan(deptReceivedAmountMap
                    .getOrDefault(reqVo.getDeptId(), BigDecimal.ZERO)));

        }
        result.setCompletedPerformanceQuota(result.getReceiveTotal());
    }

    /**
     * 公司级目标统计
     *
     * @param pageVO 分页参数
     * @return Page<SaleQuotaCompanyStatisticsRespVo> 公司级目标统计
     */
    public BaseResult<Page<SaleQuotaCompanyStatisticsRespVo>> queryCompanyStatistics(PageVO pageVO) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        pageVO.setOrgId(orgId);
        // 查询年份
        Page<Integer> yearsPage = saleQuotaCompanyService.queryYears(pageVO);
        if (yearsPage.getTotal() == 0) {
            return BaseResult.ofSuccess();
        }
        List<Integer> years = yearsPage.getRecords();
        // 查询公司级目标列表,每个年度都取最新的版本
        List<SaleQuotaCompany> companyList = saleQuotaCompanyService.queryLatestPerYearCompanyQuotaList(years, orgId);
        Map<Integer, SaleQuotaCompany> companyMap = new HashMap<>(years.size());
        if (CollUtil.isNotEmpty(companyList)) {
            companyMap = companyList.stream().collect(Collectors.toMap(SaleQuotaCompany::getYear, v -> v));
        }
        // 根据年份查询公司实收金额
        List<SaleQuotaInternalVo.YearMonthReceivedAmount> receivedAmountYears = receivedDataService.queryReceivedAmountYears(orgId, years);
        Map<Integer, List<SaleQuotaInternalVo.YearMonthReceivedAmount>> receivedAmountYearsMap = new HashMap<>(years.size() * 12);
        if (CollUtil.isNotEmpty(receivedAmountYears)) {
            receivedAmountYearsMap = receivedAmountYears.stream()
                    .collect(Collectors.groupingBy(SaleQuotaInternalVo.YearMonthReceivedAmount::getYear));
        }
        // 根据年份查询员工目标
        List<SaleQuotaInternalVo.YearMonthQuota> empQuotaYears = saleQuotaEmpService.queryEmpQuotaYears(orgId, years);
        Map<Integer, List<SaleQuotaInternalVo.YearMonthQuota>> empQuotaYearsMap = new HashMap<>(years.size() * 12);
        if (CollUtil.isNotEmpty(empQuotaYears)) {
            empQuotaYearsMap = empQuotaYears.stream()
                    .collect(Collectors.groupingBy(SaleQuotaInternalVo.YearMonthQuota::getYear));
        }
        Page<SaleQuotaCompanyStatisticsRespVo> result = new Page<>();
        result.setTotal(yearsPage.getTotal());
        result.setCurrent(yearsPage.getCurrent());
        result.setSize(yearsPage.getSize());
        Map<Integer, SaleQuotaCompany> finalCompanyMap = companyMap;
        Map<Integer, List<SaleQuotaInternalVo.YearMonthReceivedAmount>> finalReceivedAmountYearsMap = receivedAmountYearsMap;
        Map<Integer, List<SaleQuotaInternalVo.YearMonthQuota>> finalEmpQuotaYearsMap = empQuotaYearsMap;
        result.setRecords(years.stream().map(year -> {
            SaleQuotaCompanyStatisticsRespVo respVo = new SaleQuotaCompanyStatisticsRespVo();
            respVo.setYear(year);
            // 公司目标组装
            if (finalCompanyMap.containsKey(year)) {
                SaleQuotaCompany company = finalCompanyMap.get(year);
                respVo.setId(company.getId());
                respVo.setChallengeQuota(company.getTotalChallengeQuota());
                respVo.setPerformanceQuota(company.getTotalPerformanceQuota());
            }
            // 季度目标组装
            if (finalEmpQuotaYearsMap.containsKey(year)) {
                List<SaleQuotaInternalVo.YearMonthQuota> empQuotas = finalEmpQuotaYearsMap.get(year);
                respVo.setQ1PerformanceQuota(empQuotas.stream().filter(v -> v.getMonth() <= 3)
                        .map(SaleQuotaInternalVo.YearMonthQuota::getPerformanceQuota)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
                respVo.setQ2PerformanceQuota(empQuotas.stream().filter(v -> v.getMonth() > 3 && v.getMonth() <= 6)
                        .map(SaleQuotaInternalVo.YearMonthQuota::getPerformanceQuota)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
                respVo.setQ3PerformanceQuota(empQuotas.stream().filter(v -> v.getMonth() > 6 && v.getMonth() <= 9)
                        .map(SaleQuotaInternalVo.YearMonthQuota::getPerformanceQuota)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
                respVo.setQ4PerformanceQuota(empQuotas.stream().filter(v -> v.getMonth() > 9 && v.getMonth() <= 12)
                        .map(SaleQuotaInternalVo.YearMonthQuota::getPerformanceQuota)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
            }
            // 公司实收金额组装
            if (finalReceivedAmountYearsMap.containsKey(year)) {
                List<SaleQuotaInternalVo.YearMonthReceivedAmount> receivedAmounts = finalReceivedAmountYearsMap.get(year);
                BigDecimal receiveTotal = receivedAmounts.stream().map(SaleQuotaInternalVo.YearMonthReceivedAmount::getReceivedAmount)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                respVo.setReceiveTotal(AmountUtil.yuanToWanFormatThenBackToYuan(receiveTotal));
                respVo.setQ1ReceiveTotal(receivedAmounts.stream().filter(v -> v.getMonth() <= 3)
                        .map(SaleQuotaInternalVo.YearMonthReceivedAmount::getReceivedAmount)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
                respVo.setQ2ReceiveTotal(receivedAmounts.stream().filter(v -> v.getMonth() > 3 && v.getMonth() <= 6)
                        .map(SaleQuotaInternalVo.YearMonthReceivedAmount::getReceivedAmount)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
                respVo.setQ3ReceiveTotal(receivedAmounts.stream().filter(v -> v.getMonth() > 6 && v.getMonth() <= 9)
                        .map(SaleQuotaInternalVo.YearMonthReceivedAmount::getReceivedAmount)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
                respVo.setQ4ReceiveTotal(receivedAmounts.stream().filter(v -> v.getMonth() > 9 && v.getMonth() <= 12)
                        .map(SaleQuotaInternalVo.YearMonthReceivedAmount::getReceivedAmount)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
            }
            // 完成率计算
            respVo.setPerformanceCompleteRate(AmountUtil
                    .compareCompleteRate(respVo.getReceiveTotal(), respVo.getPerformanceQuota()));
            return respVo;
        }).toList());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 部门级目标统计
     *
     * @param pageVO 分页参数
     * @return Page<SaleQuotaDeptStatisticsRespVo> 部门级目标统计
     */
    public BaseResult<Page<SaleQuotaDeptStatisticsRespVo>> queryDeptStatistics(SaleQuotaStatisticsReqVo pageVO) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        pageVO.setOrgId(orgId);
        Long versionId = saleQuotaCompanyService.queryVersionId(pageVO.getYear());
        if (versionId == null) {
            return BaseResult.ofSuccess(new Page<>());
        }
        // 查询叶子节点部门id信息
        Page<SaleQuotaDept> deptPage = saleQuotaDeptService.queryLeafs(pageVO, versionId);
        List<SaleQuotaDept> records = deptPage.getRecords();
        if (CollUtil.isEmpty(records)) {
            return BaseResult.ofSuccess(new Page<>());
        }
        List<Long> deptIds = records.stream().map(SaleQuotaDept::getDeptId).toList();
        // 查询部门级目标列表,每个年度都取最新的版本
        Integer year = pageVO.getYear();
        List<SaleQuotaDept> quotaDepts = saleQuotaDeptService.queryLatestPerYearDeptQuotaList(deptIds, versionId);
        Map<String, SaleQuotaDept> quotaDeptMap = new HashMap<>(deptIds.size());
        if (CollUtil.isNotEmpty(quotaDepts)) {
            quotaDeptMap = quotaDepts.stream().collect(Collectors.toMap(q -> "" + q.getYear() + q.getDeptId() + q.getIsLeaf(), v -> v));
        }
        List<SaleQuotaDept> subDepts = saleQuotaDeptService.querySubDepts(deptIds, versionId);
        if (CollUtil.isEmpty(subDepts)) {
            return BaseResult.ofSuccess();
        }
        // 根据部门查询员工目标
        List<Long> subIds = subDepts
                .stream().map(SaleQuotaDept::getDeptId).toList();
        List<SaleQuotaInternalVo.YearMonthQuota> empQuotaDepts = saleQuotaEmpService.queryEmpQuotaDepts(subIds, year);
        Map<String, List<SaleQuotaInternalVo.YearMonthQuota>> empQuotaDeptsMap = new HashMap<>(deptIds.size() * 12);
        if (CollUtil.isNotEmpty(empQuotaDepts)) {
            empQuotaDeptsMap = empQuotaDepts.stream()
                    .collect(Collectors.groupingBy(q -> "" + q.getYear() + q.getDeptId()));
        }
        // 根据部门查询公司实收金额
        List<SaleQuotaInternalVo.DeptReceivedAmount> receivedAmountDepts = receivedDataService.queryReceivedAmountDepts(subIds, year);
        Map<String, List<SaleQuotaInternalVo.DeptReceivedAmount>> receivedAmountDeptsMap = new HashMap<>(deptIds.size() * 12);
        if (CollUtil.isNotEmpty(receivedAmountDepts)) {
            receivedAmountDeptsMap = receivedAmountDepts.stream()
                    .collect(Collectors.groupingBy(q -> "" + q.getYear() + q.getDeptId()));
        }
        List<SaleQuotaDept> subDeptTree = saleQuotaDeptQueryService.buildMultiLevelDeptTree(subDepts);
        // 部门月度总数据汇算
        Map<String, List<SaleQuotaInternalVo.QuarterData>> quotaData =
                deptRootMouthQuotaHandler(subDeptTree, empQuotaDeptsMap, receivedAmountDeptsMap);
        Page<SaleQuotaDeptStatisticsRespVo> result = new Page<>();
        result.setTotal(deptPage.getTotal());
        result.setCurrent(deptPage.getCurrent());
        result.setSize(deptPage.getSize());
        Map<String, SaleQuotaDept> finalQuotaDeptMap = quotaDeptMap;
        Map<String, List<SaleQuotaInternalVo.DeptReceivedAmount>> finalReceivedAmountDeptsMap = receivedAmountDeptsMap;
        Map<String, List<SaleQuotaInternalVo.YearMonthQuota>> finalEmpQuotaDeptsMap = empQuotaDeptsMap;
        List<SaleQuotaDeptStatisticsRespVo> respVoList = records.stream().map(dept -> {
            SaleQuotaDeptStatisticsRespVo respVo = new SaleQuotaDeptStatisticsRespVo();
            respVo.setDeptId(dept.getDeptId());
            respVo.setYear(dept.getYear());
            respVo.setDeptName(dept.getDeptName());
            respVo.setLeaderId(dept.getDeptLeader());
            respVo.setLeaderName(dept.getLeaderName());
            String key = "" + dept.getYear() + dept.getDeptId();
            // 部门目标组装
            if (finalQuotaDeptMap.containsKey(key + dept.getIsLeaf())) {
                SaleQuotaDept quotaDept = finalQuotaDeptMap.get(key + dept.getIsLeaf());
                respVo.setId(quotaDept.getId());
                respVo.setChallengeQuota(quotaDept.getChallengeQuotaCal());
                respVo.setPerformanceQuota(quotaDept.getPerformanceQuotaCal());
                respVo.setUnassignedQuota(quotaDept.getUnassignedTaskQuota());
                respVo.setIsJump(quotaDept.getIsLeaf());
            }
            if (Boolean.TRUE.equals(dept.getIsLeaf())) {
                setLeafData(finalReceivedAmountDeptsMap, finalEmpQuotaDeptsMap, respVo, key);
            } else {
                setRootData(quotaData, respVo);
            }
            // 完成率计算
            respVo.setPerformanceCompleteRate(AmountUtil
                    .compareCompleteRate(respVo.getReceiveTotal(), respVo.getPerformanceQuota()));
            return respVo;
        }).toList();
        result.setRecords(sortDeptStatisticsRespVoList(respVoList, pageVO));
        return BaseResult.ofSuccess(result);
    }

    private void setRootData(Map<String, List<SaleQuotaInternalVo.QuarterData>> rootMouthQuotaHandler,
                             SaleQuotaDeptStatisticsRespVo respVo) {
        // 1. 获取季度数据列表，判空直接返回
        List<SaleQuotaInternalVo.QuarterData> quarterDataList = rootMouthQuotaHandler.get("" + respVo.getDeptId() + respVo.getIsJump());
        if (CollUtil.isEmpty(quarterDataList)) {
            return;
        }
        // 2. 预缓存：将季度数据转为 Map<季度, 季度数据>，仅遍历1次，提升性能
        Map<Integer, SaleQuotaInternalVo.QuarterData> quarterDataMap = quarterDataList.stream()
                .collect(Collectors.toMap(
                        SaleQuotaInternalVo.QuarterData::getQuarter,  // key：季度（1-4）
                        data -> data,                                // value：季度数据
                        (existing, replacement) -> existing           // 处理重复季度：保留第一个
                ));
        // 3. 批量设置各季度数据（消除重复赋值，简化逻辑）
        setQuarterData(respVo, quarterDataMap.get(1), 1);
        setQuarterData(respVo, quarterDataMap.get(2), 2);
        setQuarterData(respVo, quarterDataMap.get(3), 3);
        setQuarterData(respVo, quarterDataMap.get(4), 4);
        // 4. 计算总回款金额（流式求和，保留原逻辑）
        respVo.setReceiveTotal(AmountUtil.yuanToWanFormatThenBackToYuan(quarterDataList.stream()
                .map(SaleQuotaInternalVo.QuarterData::getReceivedAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));

    }

    /**
     * 通用设置季度数据（避免重复 if/set 逻辑）
     *
     * @param respVo      响应VO
     * @param quarterData 季度数据（可能为null）
     * @param quarter     季度（1-4）
     */
    private void setQuarterData(SaleQuotaDeptStatisticsRespVo respVo, SaleQuotaInternalVo.QuarterData quarterData, int quarter) {
        if (Objects.isNull(quarterData)) {
            return;
        }
        switch (quarter) {
            case 1:
                respVo.setQ1PerformanceQuota(quarterData.getPerformanceQuota());
                respVo.setQ1ReceiveTotal(quarterData.getReceivedAmount());
                break;
            case 2:
                respVo.setQ2PerformanceQuota(quarterData.getPerformanceQuota());
                respVo.setQ2ReceiveTotal(quarterData.getReceivedAmount());
                break;
            case 3:
                respVo.setQ3PerformanceQuota(quarterData.getPerformanceQuota());
                respVo.setQ3ReceiveTotal(quarterData.getReceivedAmount());
                break;
            case 4:
                respVo.setQ4PerformanceQuota(quarterData.getPerformanceQuota());
                respVo.setQ4ReceiveTotal(quarterData.getReceivedAmount());
                break;
            default:
                // 异常季度，可日志告警
                log.warn("无效的季度值：{}", quarter);
        }
    }

    private Map<String, List<SaleQuotaInternalVo.QuarterData>> deptRootMouthQuotaHandler(List<SaleQuotaDept> subDeptTree,
                                                                                         Map<String, List<SaleQuotaInternalVo.YearMonthQuota>> finalQuotaDeptMap,
                                                                                         Map<String, List<SaleQuotaInternalVo.DeptReceivedAmount>> finalReceivedAmountDeptsMap) {
        Map<String, List<SaleQuotaInternalVo.QuarterData>> quarterDataMap = new HashMap<>(subDeptTree.size());
        if (CollUtil.isEmpty(subDeptTree)) {
            return quarterDataMap;
        }
        for (SaleQuotaDept node : subDeptTree) {
            cal(node, finalQuotaDeptMap, finalReceivedAmountDeptsMap, quarterDataMap);
        }
        return quarterDataMap;

    }

    private void cal(SaleQuotaDept node,
                     Map<String, List<SaleQuotaInternalVo.YearMonthQuota>> finalQuotaDeptMap,
                     Map<String, List<SaleQuotaInternalVo.DeptReceivedAmount>> finalReceivedAmountDeptsMap,
                     Map<String, List<SaleQuotaInternalVo.QuarterData>> quarterDataMap) {
        String key = "" + node.getYear() + node.getDeptId();
        List<SaleQuotaDept> children = node.getChildren();
        if (CollUtil.isEmpty(children)) {
            List<SaleQuotaInternalVo.QuarterData> quarterDataList = new ArrayList<>();
            for (int i = 1; i <= 4; i++) {
                SaleQuotaInternalVo.QuarterData quarterData = new SaleQuotaInternalVo.QuarterData();
                quarterData.setQuarter(i);
                quarterData.setYear(node.getYear());
                quarterData.setDeptId(node.getDeptId());
                List<SaleQuotaInternalVo.YearMonthQuota> yearMonthQuotas = finalQuotaDeptMap.get(key);
                int finalI = i;
                if (CollUtil.isNotEmpty(yearMonthQuotas)) {
                    quarterData.setPerformanceQuota(yearMonthQuotas.stream().filter(v -> v.getMonth() <= finalI * 3
                                    && v.getMonth() > (finalI - 1) * 3)
                            .map(SaleQuotaInternalVo.YearMonthQuota::getPerformanceQuota)
                            .filter(Objects::nonNull)
                            .reduce(BigDecimal.ZERO, BigDecimal::add));
                }
                List<SaleQuotaInternalVo.DeptReceivedAmount> receivedAmounts = finalReceivedAmountDeptsMap.get(key);
                if (CollUtil.isNotEmpty(receivedAmounts)) {
                    quarterData.setReceivedAmount(receivedAmounts.stream().filter(v -> v.getMonth() <= finalI * 3
                                    && v.getMonth() > (finalI - 1) * 3)
                            .map(SaleQuotaInternalVo.DeptReceivedAmount::getReceivedAmount)
                            .filter(Objects::nonNull)
                            .reduce(BigDecimal.ZERO, BigDecimal::add));
                }
                quarterDataList.add(quarterData);
            }

            quarterDataMap.put("" + node.getDeptId() + node.getIsLeaf(), quarterDataList);
            return;
        }
        if (CollUtil.isNotEmpty(children)) {
            for (SaleQuotaDept child : children) {
                cal(child, finalQuotaDeptMap, finalReceivedAmountDeptsMap, quarterDataMap);
            }
            List<String> childIds = children.stream().map(c -> "" + c.getDeptId() + c.getIsLeaf()).toList();
            List<SaleQuotaInternalVo.QuarterData> quarterDataList = MapUtil.valuesOfKeys(quarterDataMap, childIds.stream().iterator())
                    .stream().flatMap(List::stream).toList();
            List<SaleQuotaInternalVo.QuarterData> nodeQuarterDataList = new ArrayList<>(4);
            for (int i = 1; i <= 4; i++) {
                SaleQuotaInternalVo.QuarterData quarterData = new SaleQuotaInternalVo.QuarterData();
                quarterData.setQuarter(i);
                quarterData.setYear(node.getYear());
                quarterData.setDeptId(node.getDeptId());
                int finalI = i;
                quarterData.setPerformanceQuota(quarterDataList.stream().filter(v -> v.getQuarter() == finalI)
                        .map(SaleQuotaInternalVo.QuarterData::getPerformanceQuota)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
                quarterData.setReceivedAmount(quarterDataList.stream().filter(v -> v.getQuarter() == finalI)
                        .map(SaleQuotaInternalVo.QuarterData::getReceivedAmount)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
                nodeQuarterDataList.add(quarterData);
            }
            quarterDataMap.put("" + node.getDeptId() + node.getIsLeaf(), nodeQuarterDataList);
        }
    }


    private <T extends Comparable<T>> Comparator<? super SaleQuotaDeptStatisticsRespVo> getDeptComparator(Integer sortMark,
                                                                                                          Function<SaleQuotaDeptStatisticsRespVo, T> keyExtractor) {
        return sortMark == 0 ?
                Comparator.comparing(keyExtractor, Comparator.nullsLast(Comparator.reverseOrder())) :
                Comparator.comparing(keyExtractor, Comparator.nullsFirst(Comparator.naturalOrder()));
    }

    private List<SaleQuotaDeptStatisticsRespVo> sortDeptStatisticsRespVoList(List<SaleQuotaDeptStatisticsRespVo> respVoList,
                                                                             SaleQuotaStatisticsReqVo pageVO) {
        if (CollUtil.isEmpty(respVoList)) {
            return new ArrayList<>();
        }
        List<SaleQuotaDeptStatisticsRespVo> sortedList;
        if (pageVO.getPerformanceCompleteRateSort() != null) {
            sortedList = respVoList.stream().sorted(getDeptComparator(pageVO.getPerformanceCompleteRateSort(),
                    SaleQuotaDeptStatisticsRespVo::getPerformanceCompleteRate)).toList();
        } else if (pageVO.getReceiveTotalSort() != null) {
            sortedList = respVoList.stream().sorted(getDeptComparator(pageVO.getReceiveTotalSort(),
                    SaleQuotaDeptStatisticsRespVo::getReceiveTotal)).toList();
        } else if (pageVO.getPerformanceQuotaSort() != null) {
            sortedList = respVoList.stream().sorted(getDeptComparator(pageVO.getPerformanceQuotaSort(),
                    SaleQuotaDeptStatisticsRespVo::getPerformanceQuota)).toList();
        } else if (pageVO.getChallengeQuotaSort() != null) {
            sortedList = respVoList.stream().sorted(getDeptComparator(pageVO.getChallengeQuotaSort(),
                    SaleQuotaDeptStatisticsRespVo::getChallengeQuota)).toList();
        } else if (pageVO.getUnassignedQuotaSort() != null) {
            sortedList = respVoList.stream().sorted(getDeptComparator(pageVO.getUnassignedQuotaSort(),
                    SaleQuotaDeptStatisticsRespVo::getUnassignedQuota)).toList();
        } else {
            sortedList = respVoList.stream().sorted(Comparator
                    .comparing(SaleQuotaDeptStatisticsRespVo::getReceiveTotal).reversed()).toList();

        }
        return sortedList;

    }

    /**
     * 员工级目标统计
     *
     * @param pageVO 分页参数
     * @return Page<SaleQuotaEmpStatisticsRespVo> 员工级目标统计
     */
    public BaseResult<Page<SaleQuotaEmpStatisticsRespVo>> queryEmpStatistics(SaleQuotaStatisticsReqVo pageVO) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        pageVO.setOrgId(orgId);
        Set<Long> deptIds = Sets.newHashSet();
        if (Objects.nonNull(pageVO.getDeptId()) && !Objects.equals(pageVO.getDeptId(), NumberConstants.LONG_ZERO)) {
            deptIds.add(pageVO.getDeptId());
            Long companyId = saleQuotaCompanyService.queryVersionId(pageVO.getYear());
            if (Objects.nonNull(companyId)) {
                List<Long> subDeptIds = saleQuotaDeptService.querySubDeptIds(pageVO.getDeptId(), companyId);
                if (CollUtil.isNotEmpty(subDeptIds)) {
                    deptIds.addAll(subDeptIds);
                }
            }
        }
        pageVO.setDeptIds(deptIds);
        if (CollUtil.isEmpty(pageVO.getUserIds())) {
            List<UserIdName> userIdNames = saleQuotaEmpService.selectDataScopeUserByYear(pageVO.getYear(), deptIds, orgId);
            if (CollUtil.isNotEmpty(userIdNames)) {
                pageVO.setUserIds(userIdNames.stream().map(UserIdName::getUserId).toList());
            }
        }
        Page<SaleQuotaEmpStatisticsRespVo> result = saleQuotaEmpService.queryEmpStatistics(pageVO);
        if (result.getTotal() == 0) {
            return BaseResult.ofSuccess(result);
        }
        // 根据员工和部门查询实收金额
        List<SysUserDeptParamReqVo> userList = result.getRecords().stream().map(v -> {
            SysUserDeptParamReqVo user = new SysUserDeptParamReqVo();
            user.setUserId(v.getUserId());
            user.setDeptId(v.getDeptId());
            return user;
        }).distinct().toList();
        List<SaleQuotaInternalVo.DeptReceivedAmount> receivedAmounts =
                receivedDataService.queryUserDeptReceivedAmount(pageVO.getYear(), userList);
        Map<String, SaleQuotaInternalVo.DeptReceivedAmount> receivedAmountDeptsMap = new HashMap<>(userList.size());
        if (CollUtil.isNotEmpty(receivedAmounts)) {
            receivedAmountDeptsMap = receivedAmounts.stream().collect(Collectors.toMap(v -> v.getDeptId() + "_" + v.getUserId(), v -> v));
        }
        Map<String, SaleQuotaInternalVo.DeptReceivedAmount> finalReceivedAmountDeptsMap = receivedAmountDeptsMap;
        result.getRecords().forEach(v -> {
            String key = v.getDeptId() + "_" + v.getUserId();
            SaleQuotaInternalVo.DeptReceivedAmount receivedAmount = finalReceivedAmountDeptsMap.get(key);
            if (receivedAmount != null) {
                v.setReceiveTotal(receivedAmount.getReceivedAmount());
                v.setPerformanceCompleteRate(AmountUtil.compareCompleteRate(v.getReceiveTotal(), v.getPerformanceQuota()));
                v.setChallengeCompleteRate(AmountUtil.compareCompleteRate(v.getReceiveTotal(), v.getChallengeQuota()));
            }
        });
        result.setRecords(sortEmpStatisticsRespVoList(result.getRecords(), pageVO));
        return BaseResult.ofSuccess(result);
    }

    private <T extends Comparable<T>> Comparator<? super SaleQuotaEmpStatisticsRespVo> getComparator(Integer sortMark,
                                                                                                     Function<SaleQuotaEmpStatisticsRespVo, T> keyExtractor) {
        return sortMark == 0 ?
                Comparator.comparing(keyExtractor, Comparator.nullsLast(Comparator.reverseOrder())) :
                Comparator.comparing(keyExtractor, Comparator.nullsFirst(Comparator.naturalOrder()));
    }

    private List<SaleQuotaEmpStatisticsRespVo> sortEmpStatisticsRespVoList(List<SaleQuotaEmpStatisticsRespVo> records, SaleQuotaStatisticsReqVo pageVO) {
        if (CollUtil.isEmpty(records)) {
            return new ArrayList<>();
        }
        List<SaleQuotaEmpStatisticsRespVo> sortedList;
        if (pageVO.getPerformanceCompleteRateSort() != null) {
            sortedList = records.stream().sorted(getComparator(pageVO.getPerformanceCompleteRateSort(),
                    SaleQuotaEmpStatisticsRespVo::getPerformanceCompleteRate)).toList();
        } else if (pageVO.getChallengeCompleteRateSort() != null) {
            sortedList = records.stream().sorted(getComparator(pageVO.getChallengeCompleteRateSort(),
                    SaleQuotaEmpStatisticsRespVo::getChallengeCompleteRate)).toList();
        } else if (pageVO.getReceiveTotalSort() != null) {
            sortedList = records.stream().sorted(getComparator(pageVO.getReceiveTotalSort(),
                    SaleQuotaEmpStatisticsRespVo::getReceiveTotal)).toList();
        } else if (pageVO.getPerformanceQuotaSort() != null) {
            sortedList = records.stream().sorted(getComparator(pageVO.getPerformanceQuotaSort(),
                    SaleQuotaEmpStatisticsRespVo::getPerformanceQuota)).toList();
        } else if (pageVO.getChallengeQuotaSort() != null) {
            sortedList = records.stream().sorted(getComparator(pageVO.getChallengeQuotaSort(),
                    SaleQuotaEmpStatisticsRespVo::getChallengeQuota)).toList();
        } else if (pageVO.getCostQuotaSort() != null) {
            sortedList = records.stream().sorted(getComparator(pageVO.getCostQuotaSort(),
                    SaleQuotaEmpStatisticsRespVo::getCostQuota)).toList();
        } else {
            sortedList = records.stream().sorted(Comparator
                    .comparing(SaleQuotaEmpStatisticsRespVo::getReceiveTotal).reversed()).toList();

        }
        return sortedList;
    }

    /**
     * 销售目标概览达成趋势
     *
     * @param reqVo 查询参数
     * @return {@link BaseResult }<{@link List }<{@link SaleQuotaDeptTrendRespVo }>>
     */
    public List<SaleQuotaDeptTrendRespVo> queryOverviewStatisticsTrend(SaleQuotaStatisticsReqVo reqVo) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        reqVo.setOrgId(orgId);
        List<SaleQuotaDeptTrendRespVo> result = new ArrayList<>();
        Integer year = reqVo.getYear();
        Long deptId = reqVo.getDeptId();
        if (Objects.isNull(deptId)) {
            return result;
        }
        // 根据部门查询员工目标
        List<SaleQuotaInternalVo.UserMonthQuota> userMonthQuotas;
        if (deptId.equals(NumberConstants.LONG_ZERO)) {
            userMonthQuotas = saleQuotaEmpService.queryUserMonthEmps(year, null, null, null, orgId);
        } else {
            Long companyId = saleQuotaCompanyService.queryVersionId(year);
            // 查所有子节点id，向下穿透各级
            List<Long> subIds = saleQuotaDeptService.querySubDeptIds(reqVo.getDeptId(), companyId);
            if (CollUtil.isEmpty(subIds)) {
                subIds.add(deptId);
            }
            userMonthQuotas = saleQuotaEmpService.queryUserMonthEmps(year, subIds, null, null, orgId);
        }
        if (CollUtil.isEmpty(userMonthQuotas)) {
            return result;
        }
        Map<Integer, BigDecimal> empQuotaMap = userMonthQuotas.stream().collect(Collectors.groupingBy(SaleQuotaInternalVo.UserMonthQuota::getMonth,
                Collectors.reducing(BigDecimal.ZERO, SaleQuotaInternalVo.UserMonthQuota::getPerformanceQuota, BigDecimal::add)));
        List<Long> userIds = userMonthQuotas.stream().map(SaleQuotaInternalVo.UserMonthQuota::getUserId).distinct().collect(Collectors.toList());
        List<Long> deptIds = userMonthQuotas.stream().map(SaleQuotaInternalVo.UserMonthQuota::getDeptId).distinct().collect(Collectors.toList());
        Set<String> userDeptSet = userMonthQuotas.stream().map(v -> v.getUserId() + "_" + v.getDeptId()).collect(Collectors.toSet());
        // 根据部门查询公司销售金额
        List<SaleQuotaInternalVo.UserMonthSaleAmount> deptMonthSaleAmounts = saleOrderDataService.querySaleAmountGroupByUserMonth(orgId, year, userIds, deptIds, null, null);
        Map<Integer, BigDecimal> saleAmountAmountDeptsMap = new HashMap<>();
        if (CollUtil.isNotEmpty(deptMonthSaleAmounts)) {
            saleAmountAmountDeptsMap = deptMonthSaleAmounts.stream().filter(s -> userDeptSet.contains(s.getUserId() + "_" + s.getDeptId()))
                    .collect(Collectors.groupingBy(SaleQuotaInternalVo.UserMonthSaleAmount::getMonth,
                            Collectors.reducing(BigDecimal.ZERO, SaleQuotaInternalVo.UserMonthSaleAmount::getSaleAmount, BigDecimal::add)));
        }
        // 根据部门查询公司实收金额
        List<SaleQuotaInternalVo.DeptReceivedAmount> receivedAmountDepts = receivedDataService.queryUserMonthReceivedAmount(year, userIds, deptIds, orgId, null, null);
        Map<Integer, BigDecimal> receivedAmountDeptsMap = new HashMap<>();
        if (CollUtil.isNotEmpty(receivedAmountDepts)) {
            receivedAmountDeptsMap = receivedAmountDepts.stream().filter(r -> userDeptSet.contains(r.getUserId() + "_" + r.getDeptId()))
                    .collect(Collectors.groupingBy(SaleQuotaInternalVo.DeptReceivedAmount::getMonth,
                            Collectors.reducing(BigDecimal.ZERO, SaleQuotaInternalVo.DeptReceivedAmount::getReceivedAmount, BigDecimal::add)));
        }
        for (int i = 1; i <= 12; i++) {
            SaleQuotaDeptTrendRespVo respVo = new SaleQuotaDeptTrendRespVo();
            // 月度目标组装
            respVo.setMonth(i);
            if (empQuotaMap.containsKey(i)) {
                BigDecimal performanceQuota = empQuotaMap.get(i);
                respVo.setPerformanceQuota(performanceQuota);
            }
            // 月度销售金额组装
            if (saleAmountAmountDeptsMap.containsKey(i)) {
                BigDecimal challengeQuota = saleAmountAmountDeptsMap.get(i);
                respVo.setSaleTotal(challengeQuota);
            }
            // 月度实收金额组装
            if (receivedAmountDeptsMap.containsKey(i)) {
                BigDecimal receiveTotal = receivedAmountDeptsMap.get(i);
                respVo.setReceiveTotal(receiveTotal);
            }
            // 月度目标完成率组装
            BigDecimal performanceComplete = AmountUtil.divideOutZero(NumberConstants.FOUR, RoundingMode.HALF_UP,
                    AmountUtil.yuanToWanFormatThenBackToYuan(respVo.getReceiveTotal()),
                    AmountUtil.yuanToWanFormatThenBackToYuan(respVo.getPerformanceQuota()));
            if (Objects.nonNull(performanceComplete)) {
                respVo.setPerformanceCompleteRate(performanceComplete.multiply(new BigDecimal("100")));
            }
            result.add(respVo);
        }
        return result;
    }

    public BaseResult<SaleQuotaDetailTopRespVo> queryDetailTop(SaleQuotaStatisticsReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        Long deptId = reqVo.getDeptId();
        Integer year = reqVo.getYear();
        Integer lastYear = year - 1;
        SaleQuotaDetailTopRespVo finalResult = new SaleQuotaDetailTopRespVo();
        if (Objects.isNull(deptId)) {
            return BaseResult.ofSuccess(finalResult);
        }
        List<CompletableFuture<SaleQuotaDetailTopRespVo>> futures = new ArrayList<>();
        Date startTime;
        Date endTime;
        if (Objects.equals(reqVo.getMonth(), NumberConstants.ZERO)) {
            startTime = DateUtil.parse(year + "-01-01 00:00:00", DatePattern.NORM_DATETIME_PATTERN);
            endTime = DateUtil.parse(year + "-12-31 23:59:59", DatePattern.NORM_DATETIME_PATTERN);
        } else {
            startTime = DateUtil.parse(year + "-" + reqVo.getMonth() + "-01 00:00:00", DatePattern.NORM_DATETIME_PATTERN);
            endTime = DateUtil.parse(year + "-" + reqVo.getMonth() + "-" + DateUtil.getLastDayOfMonth(startTime) + " 23:59:59", DatePattern.NORM_DATETIME_PATTERN);
        }
        reqVo.setStartTime(startTime);
        reqVo.setEndTime(endTime);
        HttpServletRequest request = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
        // 计算本期数据
        CompletableFuture<SaleQuotaDetailTopRespVo> currentFuture = getDetailTopData(reqVo, user, request);
        futures.add(currentFuture);
        // 计算同比日期
        SaleQuotaStatisticsReqVo yearReqVo = new SaleQuotaStatisticsReqVo();
        BeanUtil.copyProperties(reqVo, yearReqVo);
        yearReqVo.setYear(lastYear);
        Date yearStartTime = JHDateComparisonUtils.getYearOverYearDate(startTime);
        Date yearEndTime = JHDateComparisonUtils.getYearOverYearDate(endTime);
        yearReqVo.setStartTime(yearStartTime);
        yearReqVo.setEndTime(yearEndTime);
        CompletableFuture<SaleQuotaDetailTopRespVo> yearFuture = getDetailTopData(yearReqVo, user, request);
        futures.add(yearFuture);
        // 计算环比日期
        CompletableFuture<SaleQuotaDetailTopRespVo> chainFuture;
        if (!Objects.equals(reqVo.getMonth(), NumberConstants.ZERO)) {
            Date chainStartDate = JHDateComparisonUtils.getMonthOverMonthDate(startTime);
            Date chainEndDate = JHDateComparisonUtils.getMonthOverMonthDate(endTime);
            SaleQuotaStatisticsReqVo chainReportVo = new SaleQuotaStatisticsReqVo();
            BeanUtil.copyProperties(reqVo, chainReportVo);
            chainReportVo.setStartTime(chainStartDate);
            chainReportVo.setEndTime(chainEndDate);
            chainReportVo.setYear(DateUtil.year(chainStartDate));
            chainReportVo.setMonth(DateUtil.month(chainStartDate) + 1);
            chainFuture = getDetailTopData(chainReportVo, user, request);
            futures.add(chainFuture);
        } else {
            chainFuture = null;
        }
        // 获取全部数据
        CompletableFuture<Void> allFuturesCombined = CompletableFuture.allOf(futures.toArray(new CompletableFuture[futures.size()]));
        // 使用 thenApply 组合结果
        CompletableFuture<SaleQuotaDetailTopRespVo> combinedFuture = allFuturesCombined.thenApply(v -> {
            try {
                HuakeSecurityContextHolder.setRequestContext(request);
                HuakeSecurityContextHolder.setContext(user);
                SaleQuotaDetailTopRespVo result = new SaleQuotaDetailTopRespVo();
                SaleQuotaDetailTopRespVo currentSum = currentFuture.join();
                SaleQuotaDetailTopRespVo yearSum = yearFuture.join();
                BeanUtils.copyProperties(currentSum, result);
                BigDecimal currentSumPerformanceQuota = AmountUtil.yuanToWanFormatThenBackToYuan(currentSum.getPerformanceQuota());
                BigDecimal currentSumOrderAmount = AmountUtil.yuanToWanFormatThenBackToYuan(currentSum.getOrderAmount());
                BigDecimal currentSumReceiveAmount = AmountUtil.yuanToWanFormatThenBackToYuan(currentSum.getReceiveAmount());
                Long currentSumAchievedNum = currentSum.getAchievedNum();
                BigDecimal currentSumAvgCompleteRate = currentSum.getAvgCompleteRate();
                BigDecimal currentSumUnassignedQuota = AmountUtil.yuanToWanFormatThenBackToYuan(currentSum.getUnassignedQuota());
                // 同比
                result.setPerformanceQuotaYear(AmountUtil.compareCalculation(currentSumPerformanceQuota,
                        AmountUtil.yuanToWanFormatThenBackToYuan(yearSum.getPerformanceQuota())));
                result.setOrderAmountYear(AmountUtil.compareCalculation(currentSumOrderAmount,
                        AmountUtil.yuanToWanFormatThenBackToYuan(yearSum.getOrderAmount())));
                result.setReceiveAmountYear(AmountUtil.compareCalculation(currentSumReceiveAmount,
                        AmountUtil.yuanToWanFormatThenBackToYuan(yearSum.getReceiveAmount())));
                result.setAchievedNumYear(AmountUtil.multiply100(AmountUtil.divideOutZero(NumberConstants.FOUR, RoundingMode.HALF_UP,
                        AmountUtil.subtractLongContainNull(currentSumAchievedNum, yearSum.getAchievedNum()),
                        Objects.isNull(yearSum.getAchievedNum()) ? null : new BigDecimal(yearSum.getAchievedNum()))));
                result.setAvgCompleteRateYear(AmountUtil.compareCalculation(currentSumAvgCompleteRate, yearSum.getAvgCompleteRate()));
                result.setUnassignedQuotaYear(AmountUtil.compareCalculation(currentSumUnassignedQuota,
                        AmountUtil.yuanToWanFormatThenBackToYuan(yearSum.getUnassignedQuota())));
                // 环比（上月同期，仅当月份不为0时）
                // 计算环比（上月同期，仅当月份不为0时）
                if (Objects.nonNull(chainFuture)) {
                    SaleQuotaDetailTopRespVo chainSum = chainFuture.join();
                    result.setPerformanceQuotaChain(AmountUtil.compareCalculation(currentSumPerformanceQuota,
                            AmountUtil.yuanToWanFormatThenBackToYuan(chainSum.getPerformanceQuota())));
                    result.setOrderAmountChain(AmountUtil.compareCalculation(currentSumOrderAmount,
                            AmountUtil.yuanToWanFormatThenBackToYuan(chainSum.getOrderAmount())));
                    result.setReceiveAmountChain(AmountUtil.compareCalculation(currentSumReceiveAmount,
                            AmountUtil.yuanToWanFormatThenBackToYuan(chainSum.getReceiveAmount())));
                    result.setAchievedNumChain(AmountUtil.multiply100(AmountUtil.divideOutZero(NumberConstants.FOUR, RoundingMode.HALF_UP,
                            AmountUtil.subtractLongContainNull(currentSumAchievedNum, chainSum.getAchievedNum()),
                            Objects.isNull(chainSum.getAchievedNum()) ? null : new BigDecimal(chainSum.getAchievedNum()))));
                    result.setAvgCompleteRateChain(AmountUtil.compareCalculation(currentSumAvgCompleteRate, chainSum.getAvgCompleteRate()));
                    result.setUnassignedQuotaChain(AmountUtil.compareCalculation(currentSumUnassignedQuota,
                            AmountUtil.yuanToWanFormatThenBackToYuan(chainSum.getUnassignedQuota())));
                }
                return result;
            } finally {
                HuakeSecurityContextHolder.clearContext();
                HuakeSecurityContextHolder.clearRequestContext();
            }
        });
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
    private CompletableFuture<SaleQuotaDetailTopRespVo> getDetailTopData(SaleQuotaStatisticsReqVo reqVo, SecurityUserInfo user, HttpServletRequest request) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                HuakeSecurityContextHolder.setRequestContext(request);
                HuakeSecurityContextHolder.setContext(user);
                SaleQuotaDetailTopRespVo result = new SaleQuotaDetailTopRespVo();
                List<SaleQuotaInternalVo.UserMonthQuota> userMonthQuotas;
                if (Objects.equals(reqVo.getMonth(), NumberConstants.ZERO)) {
                    userMonthQuotas = statisticsYearEmpData(reqVo, user);
                    BigDecimal unassignedQuota = userMonthQuotas.stream().map(SaleQuotaInternalVo.UserMonthQuota::getUnassignedQuota)
                            .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
                    result.setUnassignedQuota(unassignedQuota);
                } else {
                    userMonthQuotas = statisticsMonthEmpData(reqVo, user);
                }
                if (CollUtil.isEmpty(userMonthQuotas)) {
                    return result;
                }
                BigDecimal performanceQuota = userMonthQuotas.stream().map(SaleQuotaInternalVo.UserMonthQuota::getPerformanceQuota)
                        .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
                result.setPerformanceQuota(performanceQuota);
                setEmpAvgCompleteRate(reqVo, result, userMonthQuotas, user);
                return result;
            } finally {
                HuakeSecurityContextHolder.clearContext();
                HuakeSecurityContextHolder.clearRequestContext();
            }
        }, threadPoolTaskExecutor);
    }

    /**
     * 销售目标明细达成趋势
     *
     * @param reqVo 请求参数
     * @return {@link List }<{@link SaleQuotaDeptTrendRespVo }>
     */
    public List<SaleQuotaDeptTrendRespVo> queryDetailStatisticsTrend(SaleQuotaStatisticsReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        reqVo.setOrgId(orgId);
        List<SaleQuotaDeptTrendRespVo> result = new ArrayList<>();
        Integer year = reqVo.getYear();
        Long deptId = reqVo.getDeptId();
        if (Objects.isNull(deptId)) {
            return result;
        }
        // 查询员工目标数据
        Long userId = reqVo.getUserId();
        List<SaleQuotaInternalVo.UserMonthQuota> userMonthQuotas;
        if (Objects.equals(deptId, NumberConstants.LONG_ZERO)) {
            if (Objects.isNull(userId) || Objects.equals(userId, NumberConstants.LONG_ZERO)) {
                userMonthQuotas = saleQuotaEmpService.queryDataScopeUserMonthEmps(year, null, null, null, orgId);
            } else {
                userMonthQuotas = saleQuotaEmpService.queryDataScopeUserMonthEmps(year, null, userId, null, orgId);
            }
        } else {
            Long companyId = saleQuotaCompanyService.queryVersionId(year);
            List<Long> subIds = saleQuotaDeptService.querySubDeptIds(reqVo.getDeptId(), companyId);
            if (CollUtil.isEmpty(subIds)) {
                subIds.add(deptId);
            }
            if (Objects.isNull(userId) || Objects.equals(userId, NumberConstants.LONG_ZERO)) {
                userMonthQuotas = saleQuotaEmpService.queryDataScopeUserMonthEmps(year, subIds, null, null, orgId);
            } else {
                userMonthQuotas = saleQuotaEmpService.queryDataScopeUserMonthEmps(year, subIds, userId, null, orgId);
            }
        }

        if (CollUtil.isEmpty(userMonthQuotas)) {
            return result;
        }
        Map<Integer, BigDecimal> empQuotaMap = userMonthQuotas.stream().collect(Collectors.groupingBy(SaleQuotaInternalVo.UserMonthQuota::getMonth,
                Collectors.reducing(BigDecimal.ZERO, SaleQuotaInternalVo.UserMonthQuota::getPerformanceQuota, BigDecimal::add)));
        List<Long> userIds = userMonthQuotas.stream().map(SaleQuotaInternalVo.UserMonthQuota::getUserId).distinct().collect(Collectors.toList());
        List<Long> deptIds = userMonthQuotas.stream().map(SaleQuotaInternalVo.UserMonthQuota::getDeptId).distinct().collect(Collectors.toList());
        Set<String> userDeptSet = userMonthQuotas.stream().map(v -> v.getUserId() + "_" + v.getDeptId()).collect(Collectors.toSet());
        // 查询员工销售金额
        Map<Integer, BigDecimal> saleDataMap = new HashMap<>();
        List<SaleQuotaInternalVo.UserMonthSaleAmount> saleData = saleOrderDataService.querySaleAmountGroupByUserMonth(orgId, year, userIds, deptIds, null, null);
        if (CollUtil.isNotEmpty(saleData)) {
            saleDataMap = saleData.stream().filter(s -> userDeptSet.contains(s.getUserId() + "_" + s.getDeptId()))
                    .collect(Collectors.groupingBy(SaleQuotaInternalVo.UserMonthSaleAmount::getMonth,
                            Collectors.reducing(BigDecimal.ZERO, SaleQuotaInternalVo.UserMonthSaleAmount::getSaleAmount, BigDecimal::add)));
        }
        // 查询员工实收金额
        Map<Integer, BigDecimal> receivedDataMap = new HashMap<>();
        List<SaleQuotaInternalVo.DeptReceivedAmount> receivedData = receivedDataService.queryUserMonthReceivedAmount(year, userIds, deptIds, orgId, null, null);
        if (CollUtil.isNotEmpty(receivedData)) {
            receivedDataMap = receivedData.stream().filter(r -> userDeptSet.contains(r.getUserId() + "_" + r.getDeptId()))
                    .collect(Collectors.groupingBy(SaleQuotaInternalVo.DeptReceivedAmount::getMonth,
                            Collectors.reducing(BigDecimal.ZERO, SaleQuotaInternalVo.DeptReceivedAmount::getReceivedAmount, BigDecimal::add)));
        }
        // 组装返回数据
        for (int i = 1; i <= 12; i++) {
            SaleQuotaDeptTrendRespVo respVo = new SaleQuotaDeptTrendRespVo();
            // 月度目标组装
            respVo.setMonth(i);
            if (empQuotaMap.containsKey(i)) {
                respVo.setPerformanceQuota(empQuotaMap.get(i));
            }
            // 月度销售金额组装
            if (saleDataMap.containsKey(i)) {
                respVo.setSaleTotal(saleDataMap.get(i));
            }
            // 月度实收金额组装
            if (receivedDataMap.containsKey(i)) {
                respVo.setReceiveTotal(receivedDataMap.get(i));
            }
            // 月度目标完成率组装
            BigDecimal performanceComplete = AmountUtil.divideOutZero(NumberConstants.FOUR, RoundingMode.HALF_UP,
                    AmountUtil.yuanToWanFormatThenBackToYuan(respVo.getReceiveTotal()),
                    AmountUtil.yuanToWanFormatThenBackToYuan(respVo.getPerformanceQuota()));
            if (Objects.nonNull(performanceComplete)) {
                respVo.setPerformanceCompleteRate(performanceComplete.multiply(new BigDecimal("100")));
            }
            result.add(respVo);
        }
        return result;
    }

    /**
     * 销售目标明细列表
     *
     * @param reqVo 销售目标明细查询请求参数
     * @return {@link Page }<{@link SaleQuotaEmpMonthStatisticsRespVo }>
     */
    public Page<SaleQuotaEmpMonthStatisticsRespVo> queryDetailUserMonthPerformanceQuota(SaleQuotaStatisticsReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        reqVo.setOrgId(orgId);
        Page<SaleQuotaEmpMonthStatisticsRespVo> result = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Integer year = reqVo.getYear();
        Long deptId = reqVo.getDeptId();
        if (Objects.isNull(deptId)) {
            return result;
        }
        Long userId = reqVo.getUserId();
        SaleQuotaEmpPageReqVo empPageReqVo = new SaleQuotaEmpPageReqVo();
        empPageReqVo.setOrgId(orgId);
        empPageReqVo.setYear(year);
        empPageReqVo.setPageNum(reqVo.getPageNum());
        empPageReqVo.setPageSize(reqVo.getPageSize());
        empPageReqVo.setEmpStatuses(reqVo.getEmpStatuses());
        if (!Objects.equals(deptId, NumberConstants.LONG_ZERO)) {
            Long companyId = saleQuotaCompanyService.queryVersionId(year);
            List<Long> subIds = saleQuotaDeptService.querySubDeptIds(deptId, companyId);
            if (CollUtil.isEmpty(subIds)) {
                subIds.add(deptId);
            }
            empPageReqVo.setDeptIds(subIds);
        }
        if (Objects.nonNull(userId) && !Objects.equals(userId, NumberConstants.LONG_ZERO)) {
            empPageReqVo.setUserIds(Lists.newArrayList(userId));
        }
        // 查询员工目标数据
        List<SaleQuotaEmpPageRespVo> empList = saleQuotaEmpService.getEmpList(empPageReqVo);
        if (CollUtil.isEmpty(empList)) {
            return result;
        }
        // 过滤出员工月度目标数据
        Map<Boolean, List<SaleQuotaEmpPageRespVo>> partTypeMap = empList.stream().collect(Collectors.partitioningBy(e -> e.getType().equals(SaleQuotaEmpType.Monthly.getType())));
        List<SaleQuotaEmpPageRespVo> monthEmp = partTypeMap.get(true);
        List<SaleQuotaEmpPageRespVo> yearEmp = partTypeMap.get(false);
        List<Long> userIds = monthEmp.stream().map(SaleQuotaEmpPageRespVo::getUserId).distinct().collect(Collectors.toList());
        List<Long> deptIds = monthEmp.stream().map(SaleQuotaEmpPageRespVo::getDeptId).distinct().collect(Collectors.toList());
        Set<String> userDeptSet = monthEmp.stream().map(e -> e.getUserId() + "_" + e.getDeptId()).collect(Collectors.toSet());
        // 查询员工月度目标
        Map<String, SaleQuotaEmpPageRespVo> empMonthQuotaMap = monthEmp.stream().collect(Collectors.toMap(s -> "" + s.getUserId() + s.getDeptId() + s.getMonth(),
                Function.identity(), (k1, k2) -> k1));
        // 查询员工销售金额
        Map<String, BigDecimal> saleDataMap = new HashMap<>();
        List<SaleQuotaInternalVo.UserMonthSaleAmount> saleData = saleOrderDataService.querySaleAmountGroupByUserMonth(orgId, year, userIds, deptIds, null, null);
        if (CollUtil.isNotEmpty(saleData)) {
            saleDataMap = saleData.stream().filter(s -> userDeptSet.contains(s.getUserId() + "_" + s.getDeptId()))
                    .collect(Collectors.groupingBy(s -> "" + s.getUserId() + s.getDeptId() + s.getMonth(),
                            Collectors.reducing(BigDecimal.ZERO, SaleQuotaInternalVo.UserMonthSaleAmount::getSaleAmount, BigDecimal::add)));
        }
        // 查询员工实收金额
        Map<String, BigDecimal> receivedDataMap = new HashMap<>();
        List<SaleQuotaInternalVo.DeptReceivedAmount> receivedData = receivedDataService.queryUserMonthReceivedAmount(year, userIds, deptIds, orgId, null, null);
        if (CollUtil.isNotEmpty(receivedData)) {
            receivedDataMap = receivedData.stream().filter(r -> userDeptSet.contains(r.getUserId() + "_" + r.getDeptId()))
                    .collect(Collectors.toMap(r -> "" + r.getUserId() + r.getDeptId() + r.getMonth(),
                            SaleQuotaInternalVo.DeptReceivedAmount::getReceivedAmount));
        }
        // 查询岗位
        List<SysUserPostVo> userPostByUserIds = sysUserPostService.getUserPostByUserIds(Sets.newHashSet(userIds));
        Map<Long, String> postMap = new HashMap<>();
        if (CollUtil.isNotEmpty(userPostByUserIds)) {
            postMap = userPostByUserIds.stream().filter(v -> CollUtil.isNotEmpty(v.getPost()))
                    .collect(Collectors.toMap(SysUserPostVo::getUserId,
                            v -> v.getPost().stream().map(SysPost::getPostName).collect(Collectors.joining(",")), (oldValue, newValue) -> oldValue));
        }
        int startMonth = NumberConstants.ONE;
        int endMonth = NumberConstants.TWELVE;
        if (reqVo.getQuarter() > NumberConstants.ZERO) {
            List<Integer> monthList = getQuarterMonth(reqVo.getQuarter());
            startMonth = monthList.get(0);
            endMonth = monthList.get(monthList.size() - 1);
        }
        Map<String, Integer> yearEmpMap = yearEmp.stream().collect(Collectors.toMap(e -> e.getUserId() + "_" + e.getDeptId(), SaleQuotaEmpPageRespVo::getStatus, (k, v) -> k));
        // 组装返回数据
        List<SaleQuotaEmpMonthStatisticsRespVo> empMonthStatisticsRespVos = new ArrayList<>();
        Map<String, List<SaleQuotaEmpPageRespVo>> empUserDeptMap = monthEmp.stream().collect(Collectors.groupingBy(e -> e.getUserId() + "_" + e.getDeptId()));
        for (Map.Entry<String, List<SaleQuotaEmpPageRespVo>> entry : empUserDeptMap.entrySet()) {
            List<SaleQuotaEmpPageRespVo> record = entry.getValue();
            SaleQuotaEmpMonthStatisticsRespVo empMonthStatisticsRespVo = buildDetailListData(record.get(0), startMonth, endMonth, empMonthQuotaMap, saleDataMap, receivedDataMap, postMap);
            if (yearEmpMap.containsKey(entry.getKey())) {
                empMonthStatisticsRespVo.setStatus(yearEmpMap.get(entry.getKey()));
            }
            empMonthStatisticsRespVos.add(empMonthStatisticsRespVo);
        }
        // 排序
        sortDetailListData(empMonthStatisticsRespVos, reqVo);
        // 分页
        result = PageUtil.getPage(empMonthStatisticsRespVos, reqVo.getPageNum(), reqVo.getPageSize());
        return result;
    }

    /**
     * 填充单个月份的统计数据（业绩目标、订单金额、实收金额）
     *
     * @param target           统计VO
     * @param month            月份（1-12）
     * @param performanceQuota 业绩目标
     * @param saleTotal        订单金额
     * @param receiveTotal     实收金额
     */
    private static void fillMonthData(SaleQuotaEmpMonthStatisticsRespVo target, int month, BigDecimal
            performanceQuota, BigDecimal saleTotal, BigDecimal receiveTotal) {
        // 根据月份填充对应字段
        switch (month) {
            case 1:
                target.setOnePerformanceQuota(performanceQuota);
                target.setOneSaleTotal(saleTotal);
                target.setOneReceiveTotal(receiveTotal);
                break;
            case 2:
                target.setTwoPerformanceQuota(performanceQuota);
                target.setTwoSaleTotal(saleTotal);
                target.setTwoReceiveTotal(receiveTotal);
                break;
            case 3:
                target.setThreePerformanceQuota(performanceQuota);
                target.setThreeSaleTotal(saleTotal);
                target.setThreeReceiveTotal(receiveTotal);
                break;
            case 4:
                target.setFourPerformanceQuota(performanceQuota);
                target.setFourSaleTotal(saleTotal);
                target.setFourReceiveTotal(receiveTotal);
                break;
            case 5:
                target.setFivePerformanceQuota(performanceQuota);
                target.setFiveSaleTotal(saleTotal);
                target.setFiveReceiveTotal(receiveTotal);
                break;
            case 6:
                target.setSixPerformanceQuota(performanceQuota);
                target.setSixSaleTotal(saleTotal);
                target.setSixReceiveTotal(receiveTotal);
                break;
            case 7:
                target.setSevenPerformanceQuota(performanceQuota);
                target.setSevenSaleTotal(saleTotal);
                target.setSevenReceiveTotal(receiveTotal);
                break;
            case 8:
                target.setEightPerformanceQuota(performanceQuota);
                target.setEightSaleTotal(saleTotal);
                target.setEightReceiveTotal(receiveTotal);
                break;
            case 9:
                target.setNinePerformanceQuota(performanceQuota);
                target.setNineSaleTotal(saleTotal);
                target.setNineReceiveTotal(receiveTotal);
                break;
            case 10:
                target.setTenPerformanceQuota(performanceQuota);
                target.setTenSaleTotal(saleTotal);
                target.setTenReceiveTotal(receiveTotal);
                break;
            case 11:
                target.setElevenPerformanceQuota(performanceQuota);
                target.setElevenSaleTotal(saleTotal);
                target.setElevenReceiveTotal(receiveTotal);
                break;
            case 12:
                target.setTwelvePerformanceQuota(performanceQuota);
                target.setTwelveSaleTotal(saleTotal);
                target.setTwelveReceiveTotal(receiveTotal);
                break;
            default:
                // 无效月份，忽略
                break;
        }
    }

    /**
     * 获取季度所有月份
     *
     * @param quarter 季度（1-4）
     * @return {@link List }<{@link Integer }>
     */
    public List<Integer> getQuarterMonth(Integer quarter) {
        List<Integer> monthList = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            monthList.add(quarter * 3 - 2 + i);
        }
        return monthList;
    }

    private void setEmpAvgCompleteRate(SaleQuotaStatisticsReqVo reqVo, SaleQuotaDetailTopRespVo result,
                                       List<SaleQuotaInternalVo.UserMonthQuota> empQuotas, SecurityUserInfo user) {
        List<Long> userIds = empQuotas.stream().map(SaleQuotaInternalVo.UserMonthQuota::getUserId).distinct().collect(Collectors.toList());
        List<Long> deptIds = empQuotas.stream().map(SaleQuotaInternalVo.UserMonthQuota::getDeptId).distinct().collect(Collectors.toList());
        Set<String> userDeptSet = empQuotas.stream().map(v -> v.getUserId() + "_" + v.getDeptId()).collect(Collectors.toSet());
        // 查询员工销售金额
        BigDecimal totalSaleAmount = BigDecimal.ZERO;
        List<SaleQuotaInternalVo.UserMonthSaleAmount> saleData = saleOrderDataService.querySaleAmountGroupByUserMonth(user.getOrgId(),
                null, userIds, deptIds, reqVo.getStartTime(), reqVo.getEndTime());
        if (CollUtil.isNotEmpty(saleData)) {
            totalSaleAmount = saleData.stream().filter(s -> userDeptSet.contains(s.getUserId() + "_" + s.getDeptId()))
                    .map(SaleQuotaInternalVo.UserMonthSaleAmount::getSaleAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        // 查询员工实收金额
        BigDecimal totalReceivedAmount = BigDecimal.ZERO;
        List<SaleQuotaInternalVo.DeptReceivedAmount> receivedData = receivedDataService.queryUserMonthReceivedAmount(null,
                userIds, deptIds, user.getOrgId(), reqVo.getStartTime(), reqVo.getEndTime());
        if (CollUtil.isNotEmpty(receivedData)) {
            totalReceivedAmount = receivedData.stream().filter(r -> userDeptSet.contains(r.getUserId() + "_" + r.getDeptId()))
                    .map(SaleQuotaInternalVo.DeptReceivedAmount::getReceivedAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        result.setOrderAmount(totalSaleAmount);
        result.setReceiveAmount(totalReceivedAmount);
        if (CollUtil.isNotEmpty(receivedData) && Objects.isNull(reqVo.getUserId())) {
            long totalNum = empQuotas.size();
            result.setTotalNum(totalNum);
            Map<String, BigDecimal> receivedAmountDeptsMap = receivedData.stream()
                    .collect(Collectors.groupingBy(v -> v.getDeptId() + "_" + v.getUserId(),
                            Collectors.reducing(BigDecimal.ZERO, SaleQuotaInternalVo.DeptReceivedAmount::getReceivedAmount, BigDecimal::add)));
            long count = empQuotas.stream().map(v -> AmountUtil.divideOutZero(NumberConstants.SEVEN, RoundingMode.HALF_UP,
                            receivedAmountDeptsMap.get(v.getDeptId() + "_" + v.getUserId()), v.getPerformanceQuota()))
                    .filter(obj -> Objects.nonNull(obj) && obj.compareTo(BigDecimal.ONE) >= 0).count();
            BigDecimal decimal = empQuotas.stream()
                    .map(v -> AmountUtil.divideOutZero(NumberConstants.FOUR, RoundingMode.HALF_UP,
                            AmountUtil.yuanToWanFormatThenBackToYuan(receivedAmountDeptsMap.get(v.getDeptId() + "_" + v.getUserId())),
                            AmountUtil.yuanToWanFormatThenBackToYuan(v.getPerformanceQuota())))
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal avgCompleteRate = AmountUtil.divideOutZero(NumberConstants.FOUR, RoundingMode.DOWN, decimal, BigDecimal.valueOf(totalNum));
            if (Objects.nonNull(avgCompleteRate)) {
                result.setAvgCompleteRate(AmountUtil.multiply(NumberConstants.TWO, new BigDecimal("100"), avgCompleteRate));
            }
            result.setAchievedNum(count);
        }
    }

    private List<SaleQuotaInternalVo.UserMonthQuota> statisticsYearEmpData(SaleQuotaStatisticsReqVo reqVo, SecurityUserInfo user) {
        Integer year = reqVo.getYear();
        Long deptId = reqVo.getDeptId();
        Long userId = reqVo.getUserId();
        Long orgId = user.getOrgId();
        List<SaleQuotaInternalVo.UserMonthQuota> userYearQuotas;
        if (deptId.equals(NumberConstants.LONG_ZERO)) {
            if (Objects.isNull(userId) || Objects.equals(userId, NumberConstants.LONG_ZERO)) {
                userYearQuotas = saleQuotaEmpService.queryDataScopeUserYearEmps(year, null, null, orgId);
            } else {
                userYearQuotas = saleQuotaEmpService.queryDataScopeUserYearEmps(year, null, userId, orgId);
            }
        } else {
            Long companyId = saleQuotaCompanyService.queryVersionId(year);
            List<Long> subIds = saleQuotaDeptService.querySubDeptIds(reqVo.getDeptId(), companyId);
            if (CollUtil.isEmpty(subIds)) {
                subIds.add(deptId);
            }
            if (Objects.isNull(userId) || Objects.equals(userId, NumberConstants.LONG_ZERO)) {
                userYearQuotas = saleQuotaEmpService.queryDataScopeUserYearEmps(year, subIds, null, orgId);
            } else {
                userYearQuotas = saleQuotaEmpService.queryDataScopeUserYearEmps(year, subIds, userId, orgId);
            }
        }
        return userYearQuotas;
    }

    private List<SaleQuotaInternalVo.UserMonthQuota> statisticsMonthEmpData(SaleQuotaStatisticsReqVo reqVo, SecurityUserInfo user) {
        Integer year = reqVo.getYear();
        Long deptId = reqVo.getDeptId();
        Long userId = reqVo.getUserId();
        Integer month = reqVo.getMonth();
        Long orgId = user.getOrgId();
        List<SaleQuotaInternalVo.UserMonthQuota> userMonthQuotas;
        if (Objects.equals(deptId, NumberConstants.LONG_ZERO)) {
            if (Objects.isNull(userId) || Objects.equals(userId, NumberConstants.LONG_ZERO)) {
                userMonthQuotas = saleQuotaEmpService.queryDataScopeUserMonthEmps(year, null, null, month, orgId);
            } else {
                userMonthQuotas = saleQuotaEmpService.queryDataScopeUserMonthEmps(year, null, userId, month, orgId);
            }
        } else {
            Long companyId = saleQuotaCompanyService.queryVersionId(year);
            List<Long> subIds = saleQuotaDeptService.querySubDeptIds(reqVo.getDeptId(), companyId);
            if (CollUtil.isEmpty(subIds)) {
                subIds.add(deptId);
            }
            if (Objects.isNull(userId) || Objects.equals(userId, NumberConstants.LONG_ZERO)) {
                userMonthQuotas = saleQuotaEmpService.queryDataScopeUserMonthEmps(year, subIds, null, month, orgId);
            } else {
                userMonthQuotas = saleQuotaEmpService.queryDataScopeUserMonthEmps(year, subIds, userId, month, orgId);
            }
        }
        return userMonthQuotas;
    }

    public SaleQuotaEmpMonthStatisticsRespVo buildDetailListData(SaleQuotaEmpPageRespVo record, int startMonth, int endMonth,
                                                                 Map<String, SaleQuotaEmpPageRespVo> empMonthQuotaMap, Map<String, BigDecimal> saleDataMap,
                                                                 Map<String, BigDecimal> receivedDataMap, Map<Long, String> postMap) {
        SaleQuotaEmpMonthStatisticsRespVo empMonthStatisticsRespVo = new SaleQuotaEmpMonthStatisticsRespVo();
        if (postMap.containsKey(record.getUserId())) {
            empMonthStatisticsRespVo.setPostName(postMap.get(record.getUserId()));
        }
        empMonthStatisticsRespVo.setId(record.getId());
        empMonthStatisticsRespVo.setUserId(record.getUserId());
        empMonthStatisticsRespVo.setUserName(record.getUserName());
        empMonthStatisticsRespVo.setDeptId(record.getDeptId());
        empMonthStatisticsRespVo.setDeptName(record.getDeptName());
        empMonthStatisticsRespVo.setDisableMonth(record.getDisableMonth());
        for (int i = startMonth; i <= endMonth; i++) {
            String key = "" + record.getUserId() + record.getDeptId() + i;
            BigDecimal performanceQuotaCal = BigDecimal.ZERO;
            if (empMonthQuotaMap.containsKey(key)) {
                performanceQuotaCal = empMonthQuotaMap.get(key).getPerformanceQuotaCal();
            }
            BigDecimal saleAmount = BigDecimal.ZERO;
            if (saleDataMap.containsKey(key)) {
                saleAmount = saleDataMap.get(key);
            }
            BigDecimal receivedAmount = BigDecimal.ZERO;
            if (receivedDataMap.containsKey(key)) {
                receivedAmount = receivedDataMap.get(key);
            }
            fillMonthData(empMonthStatisticsRespVo, i, performanceQuotaCal, saleAmount, receivedAmount);
        }
        return empMonthStatisticsRespVo;
    }

    public void sortDetailListData(List<SaleQuotaEmpMonthStatisticsRespVo> empMonthStatisticsRespVos, SaleQuotaStatisticsReqVo reqVo) {
        List<SortVO> sorts = reqVo.getSorts();
        if (CollUtil.isEmpty(sorts)) {
            return;
        }
        for (SortVO sort : sorts) {
            String sortKey = sort.getSortKey();
            Function<? super SaleQuotaEmpMonthStatisticsRespVo, ? extends BigDecimal> keyExtractor;
            // 根据月份填充对应字段
            switch (sortKey) {
                case "onePerformanceQuota" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getOnePerformanceQuota;
                case "oneSaleTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getOneSaleTotal;
                case "oneReceiveTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getOneReceiveTotal;
                case "twoPerformanceQuota" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getTwoPerformanceQuota;
                case "twoSaleTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getTwoSaleTotal;
                case "twoReceiveTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getTwoReceiveTotal;
                case "threePerformanceQuota" ->
                        keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getThreePerformanceQuota;
                case "threeSaleTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getThreeSaleTotal;
                case "threeReceiveTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getThreeReceiveTotal;
                case "fourPerformanceQuota" ->
                        keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getFourPerformanceQuota;
                case "fourSaleTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getFourSaleTotal;
                case "fourReceiveTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getFourReceiveTotal;
                case "fivePerformanceQuota" ->
                        keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getFivePerformanceQuota;
                case "fiveSaleTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getFiveSaleTotal;
                case "fiveReceiveTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getFiveReceiveTotal;
                case "sixPerformanceQuota" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getSixPerformanceQuota;
                case "sixSaleTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getSixSaleTotal;
                case "sixReceiveTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getSixReceiveTotal;
                case "sevenPerformanceQuota" ->
                        keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getSevenPerformanceQuota;
                case "sevenSaleTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getSevenSaleTotal;
                case "sevenReceiveTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getSevenReceiveTotal;
                case "eightPerformanceQuota" ->
                        keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getEightPerformanceQuota;
                case "eightSaleTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getEightSaleTotal;
                case "eightReceiveTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getEightReceiveTotal;
                case "ninePerformanceQuota" ->
                        keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getNinePerformanceQuota;
                case "nineSaleTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getNineSaleTotal;
                case "nineReceiveTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getNineReceiveTotal;
                case "tenPerformanceQuota" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getTenPerformanceQuota;
                case "tenSaleTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getTenSaleTotal;
                case "tenReceiveTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getTenReceiveTotal;
                case "elevenPerformanceQuota" ->
                        keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getElevenPerformanceQuota;
                case "elevenSaleTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getElevenSaleTotal;
                case "elevenReceiveTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getElevenReceiveTotal;
                case "twelvePerformanceQuota" ->
                        keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getTwelvePerformanceQuota;
                case "twelveSaleTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getTwelveSaleTotal;
                case "twelveReceiveTotal" -> keyExtractor = SaleQuotaEmpMonthStatisticsRespVo::getTwelveReceiveTotal;
                default -> keyExtractor = null;
            }
            String sortValue = sort.getSortValue();
            if (Objects.nonNull(keyExtractor)) {
                if (sortValue.equalsIgnoreCase("desc")) {
                    empMonthStatisticsRespVos.sort(Comparator.comparing(keyExtractor, Comparator.nullsLast(Comparator.reverseOrder())));
                } else {
                    empMonthStatisticsRespVos.sort(Comparator.comparing(keyExtractor, Comparator.nullsLast(Comparator.naturalOrder())));
                }
            }
        }
    }
}
