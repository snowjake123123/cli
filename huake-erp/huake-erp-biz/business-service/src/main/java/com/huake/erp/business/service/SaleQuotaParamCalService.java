package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.dao.SaleQuotaParamMapper;
import com.huake.erp.business.entity.SaleQuotaEmp;
import com.huake.erp.business.entity.SaleQuotaParam;
import com.huake.erp.business.enums.SaleQuotaEmpType;
import com.huake.erp.business.enums.SeniorityMonthsCoefEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.user.vo.resp.SysDeptListVo;
import com.huake.erp.user.vo.resp.SysUserDeptRespVo;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 销售目标参数计算服务类
 *
 * @author lwk
 * @date 2025/11/24
 */
@Service
public class SaleQuotaParamCalService {
    @Resource
    private SysDeptService sysDeptService;
    @Resource
    private SaleQuotaEmpService saleQuotaEmpService;
    @Resource
    private SaleQuotaDeptService saleQuotaDeptService;
    @Resource
    private SaleQuotaEditRecordService saleQuotaEditRecordService;
    @Resource
    private SaleQuotaParamMapper saleQuotaParamMapper;
    @Resource
    private SysUserQueryService sysUserQueryService;

    /**
     * 保存目标参数并计算 员工、部门目标、公司目标默认目标
     *
     * @param params      目标参数列表
     * @param operateType 操作类型
     * @param user        当前用户
     */
    public void calAndSaveQuota(List<SaleQuotaParam> params, OperateTypeEnum operateType, Map<Long, SysUser> userMap, SecurityUserInfo user) {
        if (CollUtil.isEmpty(params)) {
            return;
        }
        Integer year = params.get(0).getYear();
        if (OperateTypeEnum.ADD.equals(operateType)) {
            // 计算员工目标
            List<SaleQuotaEmp> saleQuotaEmps = this.calAndSaveQuotaEmp(params, userMap, user);
            if (CollUtil.isNotEmpty(saleQuotaEmps)) {
                saleQuotaEmpService.batchSave(saleQuotaEmps);
            }
        } else if (OperateTypeEnum.EDIT.equals(operateType)) {
            List<SaleQuotaEmp> saleQuotaEmps = this.calAndSaveQuotaEmp(params, userMap, user);
            if (CollUtil.isNotEmpty(saleQuotaEmps)) {
                saleQuotaEditRecordService.insertYearRecord(saleQuotaEmps, year, null);
                // 修改员工目标
                saleQuotaEmpService.getBaseMapper().batchUpdateEmpByParam(saleQuotaEmps);
            }
        } else if (OperateTypeEnum.DEL.equals(operateType)) {
            List<Long> paramIds = params.stream().map(SaleQuotaParam::getId).distinct().collect(Collectors.toList());
            saleQuotaEmpService.deleteByParamIds(paramIds, user.getOrgId());
        }
        // 计算部门及公司的目标
        List<SaleQuotaEmp> defaultEmps = calculateAllQuotaForSummary(year, user);
        saleQuotaDeptService.empToDeptSave(year, user, defaultEmps);
    }

    /**
     * 按全部有效参数计算部门、公司的默认目标，仅用于汇算，不写入员工目标表。
     */
    private List<SaleQuotaEmp> calculateAllQuotaForSummary(Integer year, SecurityUserInfo user) {
        List<SaleQuotaParam> params = saleQuotaParamMapper.selectList(new LambdaQueryWrapper<SaleQuotaParam>()
                .eq(SaleQuotaParam::getOrgId, user.getOrgId())
                .eq(SaleQuotaParam::getYear, year));
        if (CollUtil.isEmpty(params)) {
            return Collections.emptyList();
        }
        List<Long> userIds = params.stream().map(SaleQuotaParam::getUserId).distinct().collect(Collectors.toList());
        List<Long> deptIds = params.stream().map(SaleQuotaParam::getDeptId).distinct().collect(Collectors.toList());
        Map<Long, SysUser> userMap = sysUserQueryService.getUserMapByUserIds(userIds);
        Map<Long, SysDeptListVo> userDeptMap = sysDeptService.getDeptListByIds(deptIds).stream()
                .collect(Collectors.toMap(SysDeptListVo::getDeptId, Function.identity(), (v1, v2) -> v1));
        List<SaleQuotaEmp> result = new ArrayList<>();
        for (SaleQuotaParam param : params) {
            if (!userDeptMap.containsKey(param.getDeptId())) {
                continue;
            }
            List<SaleQuotaEmp> quotas = processEmployeeQuota(year, param, userMap, userDeptMap, user);
            if (CollUtil.isNotEmpty(quotas)) {
                quotas.stream()
                        .filter(quota -> Objects.equals(quota.getType(), SaleQuotaEmpType.Yearly.getType()))
                        .forEach(result::add);
            }
        }
        return result;
    }


    /**
     * 批量保存或更新目标参数
     *
     * @param params 目标参数列表
     */
    public List<SaleQuotaEmp> calAndSaveQuotaEmp(List<SaleQuotaParam> params, Map<Long, SysUser> userMap, SecurityUserInfo user) {
        // 查询上一年销售司龄
        Integer thisYear = params.get(0).getYear();
        List<Long> deptIds = params.stream().map(SaleQuotaParam::getDeptId).distinct().collect(Collectors.toList());
        // 查询员工部门信息
        List<SysDeptListVo> userDeptList = sysDeptService.getDeptListByIds(deptIds);
        Map<Long, SysDeptListVo> userDeptMap = userDeptList.stream().collect(Collectors.toMap(SysDeptListVo::getDeptId, Function.identity(), (v1, v2) -> v1));
        // 计算员工目标
        return calculateQuotaEmp(thisYear, userMap, params, userDeptMap, user);
    }

    /**
     * 计算用户累计在职月份（支持 Date 类型入职日期）
     *
     * @param hireDate   入职日期（Date类型，时分秒部分忽略）
     * @param targetYear 目标年份（外部传入）
     * @return 累计在职月份（不足1个月按1个月计算，未入职则为0）
     * @throws IllegalArgumentException 当目标年份无效时抛出
     */
    public Integer calculateSeniorityMonths(Date hireDate, int targetYear) {
        // 1. 参数校验
        if (hireDate == null) {
            return null;
        }
        // 获取当前年份，用于校验目标年份合理性
        int currentYear = DateUtil.thisYear();
        if (targetYear < 1900 || targetYear > currentYear + 100) {
            throw new IllegalArgumentException("目标年份无效（范围：1900-" + (currentYear + 100) + "）");
        }

        // 2. 从 入职时间 中获取入职年份和月份
        int hireYear = DateUtil.year(hireDate);
        int hireMonth = DateUtil.month(hireDate) + 1;
        // 3. 目标年份小于入职年份：司龄为0
        if (targetYear <= hireYear) {
            return null;
        }
        // 5. 目标年份大于入职年份：分三部分计算
        int months = 0;
        // 5.1 入职年份的剩余月份（入职月到12月）
        months += 12 - hireMonth + 1;
        // 5.2 中间完整年份的月份（入职年份+1 到 目标年份-1）
        int fullYears = targetYear - hireYear - 1;
        months += fullYears * 12;
        return months;
    }

    /**
     * 计算目标参数
     *
     * @param thisYear    目标年份
     * @param userMap     员工信息
     * @param params      目标参数列表
     * @param userDeptMap 员工部门信息
     * @param user        当前用户
     * @return {@link List<SaleQuotaEmp>} 员工目标列表
     */
    public List<SaleQuotaEmp> calculateQuotaEmp(Integer thisYear, Map<Long, SysUser> userMap,
                                                List<SaleQuotaParam> params, Map<Long, SysDeptListVo> userDeptMap, SecurityUserInfo user) {
        if (CollUtil.isEmpty(params)) {
            return Collections.emptyList();
        }
        List<Long> paramUserIds = params.stream().map(SaleQuotaParam::getUserId).distinct().collect(Collectors.toList());
        // 先批量确认员工当前启用状态和部门归属，避免离职或调岗后的旧参数重新生成目标
        Map<Long, Set<Long>> currentUserDeptMap = sysDeptService
                .getUserDeptByUserIds(user.getOrgId(), new HashSet<>(paramUserIds))
                .stream()
                .collect(Collectors.toMap(SysUserDeptRespVo::getUserId,
                        item -> item.getDepts().stream().map(SysDept::getDeptId).collect(Collectors.toSet()),
                        (left, right) -> {
                            left.addAll(right);
                            return left;
                        }));
        List<SaleQuotaEmp> invalidStatusEmps = saleQuotaEmpService.list(new LambdaQueryWrapper<SaleQuotaEmp>()
                .in(SaleQuotaEmp::getUserId, paramUserIds)
                .eq(SaleQuotaEmp::getOrgId, user.getOrgId())
                .eq(SaleQuotaEmp::getYear, thisYear)
                .eq(SaleQuotaEmp::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .ne(SaleQuotaEmp::getStatus, 0));
        // 按员工+部门维度收集已离职/已调岗的目标行，避免调岗后新部门参数被旧部门状态误伤
        Map<Long, Set<Long>> invalidUserDeptMap = invalidStatusEmps.stream()
                .collect(Collectors.groupingBy(SaleQuotaEmp::getUserId,
                        Collectors.mapping(SaleQuotaEmp::getDeptId, Collectors.toSet())));
        List<SaleQuotaEmp> saleQuotaEmps = new ArrayList<>();
        for (SaleQuotaParam param : params) {
            SysUser sysUser = userMap.get(param.getUserId());
            Set<Long> currentDeptIds = currentUserDeptMap.get(param.getUserId());
            if (sysUser == null || !Objects.equals(sysUser.getUserStatus(), 0)
                    || CollUtil.isEmpty(currentDeptIds) || !currentDeptIds.contains(param.getDeptId())) {
                continue;
            }
            Set<Long> invalidDeptIds = invalidUserDeptMap.get(param.getUserId());
            if (invalidDeptIds != null && invalidDeptIds.contains(param.getDeptId())) {
                continue;
            }
            List<SaleQuotaEmp> empQuotas = processEmployeeQuota(thisYear, param, userMap, userDeptMap, user);
            if (CollUtil.isNotEmpty(empQuotas)) {
                saleQuotaEmps.addAll(empQuotas);
            }
        }
        return saleQuotaEmps;
    }

    /**
     * 处理单个员工的目标计算
     */
    private List<SaleQuotaEmp> processEmployeeQuota(Integer thisYear, SaleQuotaParam param, Map<Long, SysUser> userMap,
                                                    Map<Long, SysDeptListVo> userDeptMap, SecurityUserInfo user) {
        Long userId = param.getUserId();
        Long deptId = param.getDeptId();
        // 获取员工部门信息
        SysDeptListVo deptInfo = userDeptMap.get(deptId);
        // 获取员工入职时间
        SysUser sysUser = userMap.get(userId);
        // 准备计算数据
        QuotaCalculationData calcData = prepareCalculationData(param, sysUser);
        // 如果员工无司龄信息，则创建全年的员工目标
        if (Objects.isNull(sysUser) || Objects.isNull(sysUser.getHireDate())) {
            return processPriorYearHire(thisYear, param, calcData, user, deptInfo);
        }
        // 获取入职信息
        Date hireDate = sysUser.getHireDate();
        Integer hireYear = DateUtil.year(hireDate);
        // 2. 如果员工入职年份晚于目标年份，不进行任何操作
        if (thisYear < hireYear) {
            return null;
        }
        // 根据入职年份处理不同的计算逻辑
        if (thisYear.equals(hireYear)) {
            return processSameYearHire(thisYear, param, calcData, user, deptInfo);
        } else {
            return processPriorYearHire(thisYear, param, calcData, user, deptInfo);
        }
    }

    /**
     * 准备计算数据
     */
    private QuotaCalculationData prepareCalculationData(SaleQuotaParam param, SysUser sysUser) {
        QuotaCalculationData data = new QuotaCalculationData();
        // 基础计算
        data.baseQuota = calBaseQuota(param);
        data.costQuota = calCostQuota(param);
        data.salaryPerformanceQuota = calSalaryPerformance(data.costQuota, param.getTargetNetRate());
        data.growthPerformanceQuota = calGrowthPerformance(param.getGrowthCoef(), param.getLastYearReceiveTotalConfirm(), param.getLastJobMonthsConfirm());
        data.seniorityMonths = param.getSeniorityMonthsConfirm();
        // 增量计算
        if (Objects.nonNull(sysUser) && Objects.nonNull(sysUser.getHireDate())) {
            data.hireMonth = DateUtil.month(sysUser.getHireDate()) + 1;
        }
        data.userStatus = Objects.isNull(sysUser) ? null : sysUser.getUserStatus();
        data.monthlyChallengeCoef = param.getMonthlyChallengeCoef();
        data.postPerformanceCoef = param.getPostPerformanceCoef();
        return data;
    }

    /**
     * 处理入职年份 = 目标年份的情况
     */
    private List<SaleQuotaEmp> processSameYearHire(Integer targetYear, SaleQuotaParam param, QuotaCalculationData calcData,
                                                   SecurityUserInfo user, SysDeptListVo deptInfo) {
        List<SaleQuotaEmp> result = new ArrayList<>();
        int cumulativeMonths = 0;
        BigDecimal annualPerformance = null;
        BigDecimal annualChallenge = null;

        Integer hireMonth = calcData.hireMonth;
        // 创建空月份目标
        if (hireMonth > 1) {
            List<SaleQuotaEmp> emptyMonthlyQuota = createEmptyMonthlyQuota(targetYear, param, deptInfo, calcData.userStatus,
                    hireMonth - 1, user);
            result.addAll(emptyMonthlyQuota);
        }
        // 创建入职之后的月份目标
        for (int month = hireMonth; month <= 12; month++) {
            cumulativeMonths++;
            MonthlyQuota monthlyQuota = calculateMonthlyQuota(calcData, cumulativeMonths);
            QuotaParams monthlyParams;
            if (monthlyQuota != null && monthlyQuota.isValid()) {
                monthlyParams = new QuotaParams(
                        targetYear, month, SaleQuotaEmpType.Monthly, param.getUserId(),
                        deptInfo.getDeptId(), deptInfo.getDeptName(), deptInfo.getParentId(),
                        deptInfo.getDeptLeader(), deptInfo.getDeptStatus(), calcData.userStatus, cumulativeMonths, null, calcData.baseQuota, calcData.costQuota,
                        calcData.salaryPerformanceQuota, calcData.growthPerformanceQuota, monthlyQuota.performance, monthlyQuota.challenge, user, param.getId()
                );
                // 累加年度目标
                if (Objects.isNull(annualPerformance)) {
                    annualPerformance = BigDecimal.ZERO;
                }
                annualPerformance = AmountUtil.addContainNull(annualPerformance, AmountUtil.yuanToWanFormatThenBackToYuan(monthlyQuota.performance));
                if (Objects.isNull(annualChallenge)) {
                    annualChallenge = BigDecimal.ZERO;
                }
                annualChallenge = AmountUtil.addContainNull(annualChallenge, AmountUtil.yuanToWanFormatThenBackToYuan(monthlyQuota.challenge));
            } else {
                monthlyParams = new QuotaParams(
                        targetYear, month, SaleQuotaEmpType.Monthly, param.getUserId(), deptInfo.getDeptId(), deptInfo.getDeptName(), deptInfo.getParentId(),
                        deptInfo.getDeptLeader(), deptInfo.getDeptStatus(), calcData.userStatus, cumulativeMonths, null, calcData.baseQuota, calcData.costQuota,
                        calcData.salaryPerformanceQuota, calcData.growthPerformanceQuota, null, null, user, param.getId()
                );
            }
            SaleQuotaEmp monthlyEmp = buildQuotaEmp(monthlyParams);
            result.add(monthlyEmp);
        }
        // 创建年度目标
        // 包含部门名称和父部门ID
        QuotaParams yearlyParams = new QuotaParams(
                targetYear, null, SaleQuotaEmpType.Yearly, param.getUserId(), param.getDeptId(), param.getDeptName(),
                deptInfo.getParentId(), deptInfo.getDeptLeader(), deptInfo.getDeptStatus(), calcData.userStatus, calcData.seniorityMonths, cumulativeMonths,
                calcData.baseQuota, calcData.costQuota, calcData.salaryPerformanceQuota, calcData.growthPerformanceQuota,
                annualPerformance, annualChallenge, user, param.getId()
        );
        SaleQuotaEmp yearlyEmp = buildQuotaEmp(yearlyParams);
        result.add(yearlyEmp);
        return result;
    }

    /**
     * 处理入职年份 < 目标年份的情况
     */
    private List<SaleQuotaEmp> processPriorYearHire(Integer targetYear, SaleQuotaParam param, QuotaCalculationData calcData,
                                                    SecurityUserInfo user, SysDeptListVo deptInfo) {
        List<SaleQuotaEmp> result = new ArrayList<>();
        BigDecimal annualPerformance = null;
        BigDecimal annualChallenge = null;
        int cumulativeMonths = Objects.isNull(calcData.seniorityMonths) ? 0 : calcData.seniorityMonths;
        for (int month = 1; month <= 12; month++) {
            cumulativeMonths++;
            MonthlyQuota monthlyQuota = calculateMonthlyQuota(calcData, cumulativeMonths);
            QuotaParams monthlyParams;
            if (monthlyQuota != null && monthlyQuota.isValid()) {
                monthlyParams = new QuotaParams(
                        targetYear, month, SaleQuotaEmpType.Monthly, param.getUserId(), param.getDeptId(), param.getDeptName(),
                        deptInfo.getParentId(), deptInfo.getDeptLeader(), deptInfo.getDeptStatus(), calcData.userStatus, cumulativeMonths, null,
                        calcData.baseQuota, calcData.costQuota, calcData.salaryPerformanceQuota, calcData.growthPerformanceQuota,
                        monthlyQuota.performance, monthlyQuota.challenge, user, param.getId()
                );
                // 累加年度目标
                if (Objects.isNull(annualPerformance)) {
                    annualPerformance = BigDecimal.ZERO;
                }
                annualPerformance = AmountUtil.addContainNull(annualPerformance, AmountUtil.yuanToWanFormatThenBackToYuan(monthlyQuota.performance));
                if (Objects.isNull(annualChallenge)) {
                    annualChallenge = BigDecimal.ZERO;
                }
                annualChallenge = AmountUtil.addContainNull(annualChallenge, AmountUtil.yuanToWanFormatThenBackToYuan(monthlyQuota.challenge));
            } else {
                monthlyParams = new QuotaParams(
                        targetYear, month, SaleQuotaEmpType.Monthly, param.getUserId(), param.getDeptId(), param.getDeptName(),
                        deptInfo.getParentId(), deptInfo.getDeptLeader(), deptInfo.getDeptStatus(), calcData.userStatus, cumulativeMonths, null,
                        calcData.baseQuota, calcData.costQuota, calcData.salaryPerformanceQuota, calcData.growthPerformanceQuota,
                        null, null, user, param.getId()
                );
            }
            SaleQuotaEmp monthlyEmp = buildQuotaEmp(monthlyParams);
            result.add(monthlyEmp);
        }

        // 创建年度目标
        QuotaParams yearlyParams = new QuotaParams(
                targetYear, null, SaleQuotaEmpType.Yearly, param.getUserId(), param.getDeptId(), param.getDeptName(),
                deptInfo.getParentId(), deptInfo.getDeptLeader(), deptInfo.getDeptStatus(), calcData.userStatus, calcData.seniorityMonths, 12,
                calcData.baseQuota, calcData.costQuota, calcData.salaryPerformanceQuota, calcData.growthPerformanceQuota,
                annualPerformance, annualChallenge, user, param.getId()
        );
        SaleQuotaEmp yearlyEmp = buildQuotaEmp(yearlyParams);
        result.add(yearlyEmp);

        return result;
    }

    /**
     * 计算月度业绩目标和挑战目标
     */
    private MonthlyQuota calculateMonthlyQuota(QuotaCalculationData calcData, int cumulativeMonths) {
        BigDecimal performance = calPerformanceQuota(calcData.salaryPerformanceQuota, calcData.growthPerformanceQuota, calcData.postPerformanceCoef, cumulativeMonths);
        if (performance == null) {
            return null;
        }
        BigDecimal challenge = calChallengePerformance(performance, calcData.monthlyChallengeCoef);
        return new MonthlyQuota(performance, challenge);
    }

    /**
     * 创建空的年度目标
     */
    private List<SaleQuotaEmp> createEmptyMonthlyQuota(Integer year, SaleQuotaParam param, SysDeptListVo deptInfo, Integer userStatus,
                                                       Integer emptyMonth, SecurityUserInfo user) {
        if (emptyMonth <= 0) {
            return Collections.emptyList();
        }
        List<SaleQuotaEmp> result = new ArrayList<>();
        for (int i = 1; i <= emptyMonth; i++) {
            QuotaParams monthlyParams = new QuotaParams(
                    year, i, SaleQuotaEmpType.Monthly, param.getUserId(), param.getDeptId(), param.getDeptName(),
                    deptInfo.getParentId(), deptInfo.getDeptLeader(), deptInfo.getDeptStatus(), userStatus,
                    null, null, null, null, null,
                    null, null, null, user, param.getId());
            result.add(buildQuotaEmp(monthlyParams));
        }
        return result;
    }

    /**
     * 累加值（处理null值）
     */
    private BigDecimal accumulateValue(BigDecimal current, BigDecimal toAdd) {
        if (toAdd == null) {
            return current;
        }
        if (current == null) {
            return toAdd;
        }
        return current.add(toAdd);
    }

    /**
     * 创建员工目标对象
     */
    private SaleQuotaEmp buildQuotaEmp(QuotaParams params) {
        SaleQuotaEmp emp = new SaleQuotaEmp();
        emp.setId(IdWorker.getId());
        emp.setSeniorityMonths(params.seniorityMonths);
        emp.setYear(params.year);
        if (params.empType.equals(SaleQuotaEmpType.Monthly)) {
            emp.setMonth(params.month);
            emp.setType(SaleQuotaEmpType.Monthly.getType());
            emp.setBaseQuota(AmountUtil.yuanToWanFormatThenBackToYuan(params.baseQuota));
            emp.setCostQuota(AmountUtil.yuanToWanFormatThenBackToYuan(params.costQuota));
            emp.setSalaryPerformanceQuota(AmountUtil.yuanToWanFormatThenBackToYuan(params.salaryPerformanceQuota));
            emp.setGrowthPerformanceQuota(AmountUtil.yuanToWanFormatThenBackToYuan(params.growthPerformanceQuota));
        } else {
            emp.setType(SaleQuotaEmpType.Yearly.getType());
            emp.setBaseQuota(params.baseQuota != null ?
                    AmountUtil.yuanToWanFormatThenBackToYuan(params.baseQuota).multiply(new BigDecimal(params.cumulativeMonths)) : null);
            emp.setCostQuota(params.costQuota != null ?
                    AmountUtil.yuanToWanFormatThenBackToYuan(params.costQuota).multiply(new BigDecimal(params.cumulativeMonths)) : null);
            emp.setSalaryPerformanceQuota(params.salaryPerformanceQuota != null ?
                    AmountUtil.yuanToWanFormatThenBackToYuan(params.salaryPerformanceQuota).multiply(new BigDecimal(params.cumulativeMonths)) : null);
            emp.setGrowthPerformanceQuota(params.growthPerformanceQuota != null ?
                    AmountUtil.yuanToWanFormatThenBackToYuan(params.growthPerformanceQuota).multiply(new BigDecimal(params.cumulativeMonths)) : null);
            emp.setUnassignedQuota(params.performanceQuota != null ? BigDecimal.ZERO : null);
        }
        emp.setUserId(params.userId);
        emp.setUserStatus(params.userStatus);
        emp.setStatus(params.userStatus);
        emp.setDeptId(params.deptId);
        emp.setDeptName(params.deptName);
        emp.setParentId(params.parentId);
        emp.setDeptLeader(params.deptLeader);
        emp.setDeptStatus(params.deptStatus);
        emp.setParamId(params.paramId);

        // 处理可能为null的值
        emp.setPerformanceQuota(AmountUtil.yuanToWanFormatThenBackToYuan(params.performanceQuota));
        emp.setChallengeQuota(AmountUtil.yuanToWanFormatThenBackToYuan(params.challengeQuota));
        emp.setOrgId(params.user.getOrgId());
        emp.setCreateBy(params.user.getUserId());
        Date now = new Date();
        emp.setCreateTime(now);
        emp.setUpdateBy(params.user.getUserId());
        emp.setUpdateTime(now);
        emp.setTenantId(params.user.getTenantId());
        emp.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        return emp;
    }

    /**
     * 计算月度基础目标
     * 基础目标 = 销售员工月度人工成本T / 平均毛利润率M
     * 销售员工月度人工成本T = 销售月度薪酬S × (1 + 员工福利系数B） / (1 - 销售提成系数C）
     *
     * @param param 目标参数
     * @return {@link BigDecimal }
     */
    public BigDecimal calBaseQuota(SaleQuotaParam param) {
        BigDecimal baseQuota = null;
        if (param.checkBaseQuota()) {
            BigDecimal monthCost = AmountUtil.divideOutZero(7, RoundingMode.DOWN, param.getMonthlySalary().multiply(BigDecimal.ONE.add(param.getWelfareCoef())),
                    BigDecimal.ONE.subtract(param.getCommissionCoef()));
            if (Objects.nonNull(monthCost)) {
                baseQuota = monthCost.divide(param.getAvgGrossRate(), 6, RoundingMode.HALF_UP);
            }
        }
        return baseQuota;
    }

    /**
     * 计算月度成本目标
     * 销售月度分摊人工成本（F） = 销售员工月度人工成本T × (1 + 成本分摊系数OC）
     * 成本目标 = (销售员工月度分摊人工成本F/人工成本系数H) / 平均毛利润率M
     *
     * @param param 目标参数
     * @return {@link BigDecimal }
     */
    public BigDecimal calCostQuota(SaleQuotaParam param) {
        BigDecimal costQuota = null;
        if (param.checkCostQuota()) {
            BigDecimal monthCost = AmountUtil.divideOutZero(7, RoundingMode.DOWN, param.getMonthlySalary().multiply(BigDecimal.ONE.add(param.getWelfareCoef())),
                    BigDecimal.ONE.subtract(param.getCommissionCoef()));
            if (Objects.nonNull(monthCost)) {
                costQuota = monthCost.multiply(BigDecimal.ONE.add(param.getCostAllocCoef()))
                        .divide(param.getLaborCostCoef(), 7, RoundingMode.HALF_UP)
                        .divide(param.getAvgGrossRate(), 6, RoundingMode.HALF_UP);
            }
        }
        return costQuota;
    }

    /**
     * 计算薪酬任务目标
     * 薪酬任务目标 = 成本目标 / (1 - 目标净利润率 P）
     *
     * @param costQuota     成本目标
     * @param targetNetRate 目标净利润率
     * @return {@link BigDecimal }
     */
    public BigDecimal calSalaryPerformance(BigDecimal costQuota, BigDecimal targetNetRate) {
        BigDecimal salaryPerformanceQuota = null;
        if (Objects.nonNull(costQuota) && Objects.nonNull(targetNetRate)) {
            salaryPerformanceQuota = AmountUtil.divideOutZero(6, RoundingMode.DOWN, costQuota, BigDecimal.ONE.subtract(targetNetRate));
        }
        return salaryPerformanceQuota;
    }

    /**
     * 计算增量任务目标
     * 增量任务目标 = 销售上一年业绩总额 / 上一年销售司龄 × 员工增长系数 K
     *
     * @param growthCoef          员工增长系数
     * @param lastYearPerformance 上一年业绩总额
     * @param lastJobMonths       上一年在职月份
     * @return {@link BigDecimal }
     */
    public BigDecimal calGrowthPerformance(BigDecimal growthCoef, BigDecimal lastYearPerformance, Integer lastJobMonths) {
        BigDecimal growthPerformanceQuota = null;
        if (Objects.nonNull(growthCoef) && Objects.nonNull(lastYearPerformance) && Objects.nonNull(lastJobMonths)) {
            growthPerformanceQuota = AmountUtil.divideOutZero(7, RoundingMode.DOWN, lastYearPerformance, BigDecimal.valueOf(lastJobMonths))
                    .multiply(growthCoef).setScale(6, RoundingMode.HALF_UP);
        }
        return growthPerformanceQuota;
    }

    /**
     * 计算业绩目标
     * 业绩目标 = MAX{(薪酬任务目标 * 销售司龄系数 + 分摊任务目标),(增量任务目标 + 分摊任务目标)}
     *
     * @param salaryPerformanceQuota 薪酬任务目标
     * @param growthPerformanceQuota 增量任务目标
     * @param seniority              销售司龄
     * @return {@link BigDecimal }
     */
    public BigDecimal calPerformanceQuota(BigDecimal salaryPerformanceQuota, BigDecimal growthPerformanceQuota, BigDecimal postPerformanceCoef, Integer seniority) {
        BigDecimal performanceQuota = null;
        if (Objects.nonNull(salaryPerformanceQuota) && Objects.nonNull(growthPerformanceQuota)) {
            BigDecimal seniorityCoef = SeniorityMonthsCoefEnum.getCoefBySeniorityMonths(seniority);
            performanceQuota = salaryPerformanceQuota.multiply(seniorityCoef).setScale(6, RoundingMode.DOWN).max(growthPerformanceQuota);
        } else if (Objects.nonNull(salaryPerformanceQuota)) {
            BigDecimal seniorityCoef = SeniorityMonthsCoefEnum.getCoefBySeniorityMonths(seniority);
            performanceQuota = salaryPerformanceQuota.multiply(seniorityCoef).setScale(6, RoundingMode.DOWN);
        } else if (Objects.nonNull(growthPerformanceQuota)) {
            performanceQuota = growthPerformanceQuota;
        }
        if (Objects.nonNull(performanceQuota) && Objects.nonNull(postPerformanceCoef)) {
            performanceQuota = performanceQuota.multiply(postPerformanceCoef).setScale(6, RoundingMode.DOWN);
        }
        return performanceQuota;
    }

    /**
     * 计算挑战任务目标
     * 挑战目标 = 业绩目标 / (1 + 月度挑战系数 M）)
     *
     * @param performanceQuota     业绩目标
     * @param monthlyChallengeCoef 月度挑战系数
     * @return {@link BigDecimal }
     */
    public BigDecimal calChallengePerformance(BigDecimal performanceQuota, BigDecimal monthlyChallengeCoef) {
        BigDecimal challengePerformanceQuota = null;
        if (Objects.nonNull(performanceQuota) && Objects.nonNull(monthlyChallengeCoef)) {
            challengePerformanceQuota = AmountUtil.multiply(6, performanceQuota, monthlyChallengeCoef);
        }
        return challengePerformanceQuota;
    }


    /**
     * 月度目标计算数据类
     *
     * @author lwk
     * @date 2025/11/25
     */
    @AllArgsConstructor
    @Getter
    @Setter
    // 参数类定义
    private static class QuotaParams {
        final Integer year;
        final Integer month;
        final SaleQuotaEmpType empType;
        final Long userId;
        final Long deptId;
        final String deptName;
        final Long parentId;
        final Long deptLeader;
        final Integer deptStatus;
        final Integer userStatus;
        final Integer seniorityMonths;
        final Integer cumulativeMonths;
        final BigDecimal baseQuota;
        final BigDecimal costQuota;
        final BigDecimal salaryPerformanceQuota;
        final BigDecimal growthPerformanceQuota;
        final BigDecimal performanceQuota;
        final BigDecimal challengeQuota;
        final SecurityUserInfo user;
        final Long paramId;
    }

    // 辅助内部类
    private static class QuotaCalculationData {
        BigDecimal baseQuota;
        BigDecimal costQuota;
        BigDecimal salaryPerformanceQuota;
        BigDecimal growthPerformanceQuota;
        Integer seniorityMonths;
        Integer hireMonth;
        Integer userStatus;
        BigDecimal monthlyChallengeCoef;
        BigDecimal postPerformanceCoef;
    }

    private static class MonthlyQuota {
        final BigDecimal performance;
        final BigDecimal challenge;

        MonthlyQuota(BigDecimal performance, BigDecimal challenge) {
            this.performance = performance;
            this.challenge = challenge;
        }

        boolean isValid() {
            return performance != null;
        }
    }
}
