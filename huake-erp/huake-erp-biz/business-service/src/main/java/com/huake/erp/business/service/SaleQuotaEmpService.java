package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrFormatter;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.SaleQuotaEmpMapper;
import com.huake.erp.business.entity.SaleQuotaDept;
import com.huake.erp.business.entity.SaleQuotaEmp;
import com.huake.erp.business.entity.SaleQuotaParam;
import com.huake.erp.business.enums.SaleQuotaEmpType;
import com.huake.erp.business.enums.SeniorityMonthsCoefEnum;
import com.huake.erp.business.vo.req.SaleQuotaEmpPageReqVo;
import com.huake.erp.business.vo.resp.SaleQuotaEmpPageRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaEmpStatisticsRespVo;
import com.huake.erp.business.vo.resp.SaleQuotaInternalVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.report.vo.req.quota.SaleQuotaStatisticsReqVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.system.util.DecimalFormatUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SaleQuotaEmpService extends ServiceImpl<SaleQuotaEmpMapper, SaleQuotaEmp> {
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private SaleQuotaDeptService saleQuotaDeptService;
    @Resource
    private SaleQuotaParamService saleQuotaParamService;
    @Resource
    private SaleQuotaEditRecordService saleQuotaEditRecordService;

    private static final String GROWTH_TIP = "依据增量任务目标{}万*岗位业绩系数{}+分摊目标{}万";
    private static final String SALARY_TIP = "依据薪酬任务目标{}万*销售司龄系数{}*岗位业绩系数{}+分摊目标{}万";

    public List<SaleQuotaDept> queryQuotaGroupByDept(Long orgId, Integer year) {
        List<SaleQuotaDept> quotaDepts = new ArrayList<>();
        List<SaleQuotaEmp> quotaEmps = baseMapper.queryQuota(orgId, year);
        Map<Long, List<SaleQuotaEmp>> map = quotaEmps.stream().collect(Collectors.groupingBy(SaleQuotaEmp::getDeptId));
        for (Map.Entry<Long, List<SaleQuotaEmp>> entry : map.entrySet()) {
            SaleQuotaDept quotaDept = new SaleQuotaDept();
            quotaDept.setDeptId(entry.getKey());
            List<SaleQuotaEmp> value = entry.getValue();
            // 离职/调岗/禁用员工/禁用部门的员工被禁用后的剩余几个月的业绩目标和挑战目标还有未分配业绩与挑战应当在统计中排除掉，才能进入部门未分配
            BigDecimal remainingPerformanceQuota = BigDecimal.ZERO;
            BigDecimal remainingChallengeQuota = BigDecimal.ZERO;
            BigDecimal remainingPerformanceQuotaDefault = BigDecimal.ZERO;
            BigDecimal remainingChallengeQuotaDefault = BigDecimal.ZERO;
            SaleQuotaEmp emp = value.get(0);
            quotaDept.setDeptId(emp.getDeptId());
            quotaDept.setDeptName(emp.getDeptName());
            quotaDept.setParentId(emp.getParentId());
            quotaDept.setDeptLeader(emp.getDeptLeader());
            quotaDept.setDeptStatus(emp.getDeptStatus());
            quotaDept.setPerformanceQuota(value.stream().map(SaleQuotaEmp::getPerformanceQuotaCal)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add).subtract(remainingPerformanceQuota));
            quotaDept.setChallengeQuota(value.stream().map(SaleQuotaEmp::getChallengeQuotaCal)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add).subtract(remainingChallengeQuota));
            quotaDept.setPerformanceQuotaDefault(value.stream().map(SaleQuotaEmp::getPerformanceQuota)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add).subtract(remainingPerformanceQuotaDefault));
            quotaDept.setChallengeQuotaDefault(value.stream().map(SaleQuotaEmp::getChallengeQuota)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add).subtract(remainingChallengeQuotaDefault));
            quotaDepts.add(quotaDept);
        }
        return quotaDepts;
    }

    public List<SaleQuotaEmpPageRespVo> getEmpList(SaleQuotaEmpPageReqVo reqVo) {
        return baseMapper.getList(reqVo);
    }

    public Page<SaleQuotaEmpPageRespVo> pageEmp(SaleQuotaEmpPageReqVo reqVo) {
        Page<SaleQuotaEmpPageRespVo> pageVo = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return baseMapper.pageEmp(pageVo, reqVo);
    }

    /**
     * 根据员工ID、年份、月份查询目标数据
     *
     * @param userId 员工ID
     * @param year   年份
     * @param month  月份（可为null，查询全年）
     * @return 目标数据列表
     */
    public List<SaleQuotaEmpPageRespVo> getByUserIdAndYearMonth(Long userId, Long deptId, Integer year, Integer month) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        List<SaleQuotaEmpPageRespVo> empPageRespVos = baseMapper.selectByUserIdAndYearMonth(userId, deptId, year, month, orgId);
        if (CollUtil.isNotEmpty(empPageRespVos)) {
            // 查询目标参数中得岗位业绩系数
            List<Long> paramIds = empPageRespVos.stream().map(SaleQuotaEmpPageRespVo::getParamId).distinct().collect(Collectors.toList());
            List<SaleQuotaParam> saleQuotaParams = saleQuotaParamService.getParamByIds(year, paramIds, orgId);
            Map<Long, BigDecimal> saleQuotaParamMap = new HashMap<>();
            if (CollUtil.isNotEmpty(saleQuotaParams)) {
                saleQuotaParamMap = saleQuotaParams.stream().filter(s -> Objects.nonNull(s.getPostPerformanceCoef()))
                        .collect(Collectors.toMap(SaleQuotaParam::getId, SaleQuotaParam::getPostPerformanceCoef, (k1, k2) -> k1));
            }
            for (SaleQuotaEmpPageRespVo empPageRespVo : empPageRespVos) {
                if (empPageRespVo.getType().equals(SaleQuotaEmpType.Yearly.getType())) {
                    continue;
                }
                Integer seniorityMonths = empPageRespVo.getSeniorityMonths();
                if (Objects.isNull(seniorityMonths)) {
                    continue;
                }
                if (!saleQuotaParamMap.containsKey(empPageRespVo.getParamId())) {
                    continue;
                }
                BigDecimal postPerformanceCoef = saleQuotaParamMap.get(empPageRespVo.getParamId());
                setPerformanceQuotaTips(empPageRespVo, seniorityMonths, postPerformanceCoef);
            }
        }
        return empPageRespVos;
    }

    /**
     * 根据员工ID、年份、月份查询目标数据
     *
     * @param year    年份
     * @param empType 目标类型
     * @param userId  员工ID
     * @param deptId  部门ID
     * @return 目标数据列表
     */
    public List<SaleQuotaEmpPageRespVo> selectByUserIdAndYearType(Integer year, SaleQuotaEmpType empType, Long userId, Long deptId, Long orgId) {
        return baseMapper.selectByUserIdAndYearType(year, empType.getType(), userId, deptId, orgId);
    }

    /**
     * 根据ID查询单个对象（返回 PageRespVo）
     *
     * @param id 主键ID
     * @return SaleQuotaEmpPageRespVo
     */
    public SaleQuotaEmpPageRespVo getByIdResp(Long id) {
        return baseMapper.selectByIdResp(id);
    }

    /**
     * 检查员工目标是否已存在
     *
     * @param userId 员工ID
     * @param year   年份
     * @param month  月份
     * @param type   目标类型
     * @return 是否存在
     */
    public boolean checkExists(Long userId, Integer year, Integer month, Integer type) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        LambdaQueryWrapper<SaleQuotaEmp> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SaleQuotaEmp::getUserId, userId)
                .eq(SaleQuotaEmp::getYear, year)
                .eq(SaleQuotaEmp::getType, type)
                .eq(SaleQuotaEmp::getOrgId, orgId);
        if (month != null) {
            wrapper.eq(SaleQuotaEmp::getMonth, month);
        }
        wrapper.eq(SaleQuotaEmp::getDeleteFlag, 0);
        return baseMapper.selectCount(wrapper) > 0;
    }

    public void batchSave(List<SaleQuotaEmp> saleQuotaEmps) {
        baseMapper.batchSave(saleQuotaEmps);
    }

    public boolean updateEmpById(SaleQuotaEmp entity) {
        return super.updateById(entity);
    }

    @Override
    public boolean removeByIds(Collection<?> list) {
        return super.removeByIds(list);
    }

    @Transactional(rollbackFor = Exception.class)
    public void batchUpdateQuotaByUserId(List<SaleQuotaEmp> saleQuotaEmps) {
        saleQuotaEditRecordService.insertMonthRecords(saleQuotaEmps);
        Map<Boolean, List<SaleQuotaEmp>> yearMonthEmpMap = saleQuotaEmps.stream()
                .collect(Collectors.partitioningBy(saleQuotaEmp -> saleQuotaEmp.getType().equals(SaleQuotaEmpType.Yearly.getType())));
        List<SaleQuotaEmp> yearSaleQuotaEmps = yearMonthEmpMap.get(true);
        List<SaleQuotaEmp> monthSaleQuotaEmps = yearMonthEmpMap.get(false);
        // 员工月度绩效调整限制校验
        checkMonthSetEmpLimit(monthSaleQuotaEmps);
        // 员工年度未分配目标计算校验
        BigDecimal monthPerformanceQuota = monthSaleQuotaEmps.stream().map(SaleQuotaEmp::getPerformanceQuotaCal)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        SaleQuotaEmp yearSaleQuotaEmp = yearSaleQuotaEmps.get(0);
        BigDecimal unassignedQuota = AmountUtil.subtractContainNull(yearSaleQuotaEmp.getPerformanceQuotaCal(), monthPerformanceQuota);
        if (Objects.nonNull(unassignedQuota) && unassignedQuota.compareTo(BigDecimal.ZERO) > 0) {
            throw new ServiceException(BusinessCenterErrorCode.SALES_QUOTA_EMP_UNASSIGNED_QUOTA_GT_ZERO);
        }
        yearSaleQuotaEmp.setUnassignedQuota(unassignedQuota);
        baseMapper.batchUpdateQuotaByPrimaryKey(saleQuotaEmps);
    }

    public List<SaleQuotaInternalVo.YearMonthQuota> queryEmpQuotaYears(Long orgId, List<Integer> years) {
        if (CollUtil.isEmpty(years)) {
            return new ArrayList<>();
        }
        return baseMapper.queryEmpQuotaYears(orgId, years);
    }

    public List<SaleQuotaEmp> getSaleQuotaEmpByDeptId(Long orgId, Integer year, SaleQuotaEmpType quotaEmpType, Long deptId) {
        return list(new LambdaQueryWrapper<SaleQuotaEmp>()
                .eq(SaleQuotaEmp::getOrgId, orgId)
                .eq(SaleQuotaEmp::getYear, year)
                .eq(SaleQuotaEmp::getType, quotaEmpType.getType())
                .eq(SaleQuotaEmp::getDeptId, deptId));
    }

    public List<SaleQuotaInternalVo.YearMonthQuota> queryEmpQuotaDepts(List<Long> deptIds, Integer year) {
        return baseMapper.queryEmpQuotaDepts(deptIds, year);
    }

    public List<SaleQuotaInternalVo.YearMonthQuota> queryDataScopeEmpQuotaDepts(Integer year, List<Long> deptIds, Long orgId) {
        return baseMapper.queryDataScopeEmpQuotaDepts(year, deptIds, orgId, new PermissionParamVo());
    }

    public List<SaleQuotaInternalVo.UserMonthQuota> queryUserMonthEmps(Integer year, List<Long> deptIds, Long userId, Integer month, Long orgId) {
        return baseMapper.queryUserMonthEmps(year, deptIds, userId, month, orgId);
    }

    public List<SaleQuotaInternalVo.UserMonthQuota> queryDataScopeUserMonthEmps(Integer year, List<Long> deptIds, Long userId, Integer month, Long orgId) {
        return baseMapper.queryDataScopeUserMonthEmps(year, deptIds, userId, month, orgId, new PermissionParamVo());
    }

    public List<SaleQuotaInternalVo.UserMonthQuota> queryDataScopeUserYearEmps(Integer year, List<Long> deptIds, Long userId, Long orgId) {
        return baseMapper.queryDataScopeUserYearEmps(year, deptIds, userId, orgId, new PermissionParamVo());
    }

    public Page<SaleQuotaEmpStatisticsRespVo> queryEmpStatistics(SaleQuotaStatisticsReqVo pageVO) {
        return baseMapper.queryEmpStatistics(new Page<>(pageVO.getPageNum(), pageVO.getPageSize()), pageVO);
    }

    public void deleteByParamIds(List<Long> paramIds, Long orgId) {
        baseMapper.delete(new LambdaQueryWrapper<SaleQuotaEmp>()
                .in(SaleQuotaEmp::getParamId, paramIds)
                .eq(SaleQuotaEmp::getOrgId, orgId));
    }

    public List<UserIdName> getUserIdNameList(Integer year, Long deptId, Long orgId) {
        return baseMapper.getUserIdNameList(year, deptId, orgId);
    }

    public List<DeptIdName> getDeptIdNameList(Integer year, Long orgId) {
        return baseMapper.getDeptIdNameList(year, orgId);
    }

    /**
     * 获取指定年度的部门所有员工ID
     *
     * @param year 年度
     * @return {@link List }<{@link Long }>
     */
    public List<UserIdName> selectDataScopeUserByYear(Integer year, Set<Long> deptIds, Long orgId) {
        return baseMapper.selectDataScopeUserByYear(year, deptIds, orgId, new PermissionParamVo());
    }

    /**
     * 获取指定年度的的所有部门
     *
     * @param year 年度
     * @return {@link List }<{@link DeptIdName }>
     */
    public List<DeptIdName> selectDataScopeDeptByYear(Integer year, Long orgId) {
        List<DeptIdName> deptIdNames = baseMapper.selectDataScopeDeptByYear(year, orgId, new PermissionParamVo());
        List<Long> deptIds = new ArrayList<>(deptIdNames.stream().map(DeptIdName::getDeptId).toList());
        List<SaleQuotaDept> parentDepts = saleQuotaDeptService.getParentDepts(deptIds, year);
        for (SaleQuotaDept parentDept : parentDepts) {
            if (deptIds.contains(parentDept.getDeptId())) {
                continue;
            }
            Long parentId = parentDept.getParentId();
            DeptIdName deptIdName = new DeptIdName(parentDept.getDeptId(), parentDept.getDeptName(), parentId);
            if (Objects.nonNull(parentId) && parentId.equals(NumberConstants.LONG_ZERO)) {
                deptIdNames.add(NumberConstants.ZERO, deptIdName);
            } else {
                deptIdNames.add(deptIdName);
            }
            deptIds.add(parentDept.getDeptId());
        }
        return deptIdNames;
    }

    public List<SaleQuotaEmp> queryEmpListByDeptIdsAndYear(List<Long> deptIds, Integer year, Long orgId) {
        return baseMapper.queryEmpListByDeptIdsAndYear(deptIds, year, orgId, new PermissionParamVo());
    }

    public List<SysParamSetting> getLimitParam() {
        List<SysParamSetting> paramSettings = new ArrayList<>();
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        Long tenantId = user.getTenantId();
        SysParamSetting limitParamSetting = sysParamSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.SALES_QUOTA_EMP_LIMIT.getParamKey(), orgId, tenantId);
        if (Objects.isNull(limitParamSetting)) {
            throw new ServiceException(BusinessCenterErrorCode.SALES_QUOTA_EMP_LIMIT_NOT_SET);
        }
        String limitParamValue = limitParamSetting.getParamValue();
        if (limitParamValue.equals("3")) {
            SysParamSetting decrRatioParamSetting = sysParamSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.SALES_QUOTA_EMP_DECR_RATIO.getParamKey(), orgId, tenantId);
            paramSettings.add(decrRatioParamSetting);
            SysParamSetting decrMonthsParamSetting = sysParamSettingService.getParamValueByKeyAndOrg(SysParamKeyEnum.SALES_QUOTA_EMP_DECR_MONTHS.getParamKey(), orgId, tenantId);
            paramSettings.add(decrMonthsParamSetting);
        }
        paramSettings.add(limitParamSetting);
        return paramSettings;
    }

    public void setPerformanceQuotaTips(SaleQuotaEmpPageRespVo empPageRespVo, Integer seniorityMonths, BigDecimal postPerformanceCoef) {
        BigDecimal allocatedQuotW = Objects.isNull(empPageRespVo.getAllocatedQuota()) ? BigDecimal.ZERO :
                DecimalFormatUtil.settingAmountFormat(AmountUtil.divideOutZero(NumberConstants.SEVEN,
                        RoundingMode.DOWN, empPageRespVo.getAllocatedQuota(), BigDecimal.valueOf(NumberConstants.TEN_THOUSAND)));
        BigDecimal seniorityMonthsCoef = SeniorityMonthsCoefEnum.getCoefBySeniorityMonths(seniorityMonths);
        if (Objects.nonNull(empPageRespVo.getGrowthPerformanceQuota()) && Objects.nonNull(empPageRespVo.getSalaryPerformanceQuota())) {
            BigDecimal growthQuotaW = DecimalFormatUtil.settingAmountFormat(AmountUtil.divideOutZero(NumberConstants.SEVEN,
                    RoundingMode.DOWN, empPageRespVo.getGrowthPerformanceQuota(), BigDecimal.valueOf(NumberConstants.TEN_THOUSAND)));
            BigDecimal salaryQuotaW = DecimalFormatUtil.settingAmountFormat(AmountUtil.divideOutZero(NumberConstants.SEVEN,
                    RoundingMode.DOWN, empPageRespVo.getSalaryPerformanceQuota(), BigDecimal.valueOf(NumberConstants.TEN_THOUSAND)));
            if (empPageRespVo.getGrowthPerformanceQuota().compareTo(empPageRespVo.getSalaryPerformanceQuota().multiply(seniorityMonthsCoef)) > 0) {
                empPageRespVo.setPerformanceQuotaTips(StrFormatter.format(GROWTH_TIP, growthQuotaW, postPerformanceCoef, allocatedQuotW));
            } else {
                empPageRespVo.setPerformanceQuotaTips(StrFormatter.format(SALARY_TIP, salaryQuotaW, seniorityMonthsCoef, postPerformanceCoef, allocatedQuotW));
            }
        } else if (Objects.nonNull(empPageRespVo.getGrowthPerformanceQuota())) {
            BigDecimal growthQuotaW = DecimalFormatUtil.settingAmountFormat(AmountUtil.divideOutZero(NumberConstants.SEVEN,
                    RoundingMode.DOWN, empPageRespVo.getGrowthPerformanceQuota(), BigDecimal.valueOf(NumberConstants.TEN_THOUSAND)));
            empPageRespVo.setPerformanceQuotaTips(StrFormatter.format(GROWTH_TIP, growthQuotaW, postPerformanceCoef, allocatedQuotW));
        } else if (Objects.nonNull(empPageRespVo.getSalaryPerformanceQuota())) {
            BigDecimal salaryQuotaW = DecimalFormatUtil.settingAmountFormat(AmountUtil.divideOutZero(NumberConstants.SEVEN,
                    RoundingMode.DOWN, empPageRespVo.getSalaryPerformanceQuota(), BigDecimal.valueOf(NumberConstants.TEN_THOUSAND)));
            empPageRespVo.setPerformanceQuotaTips(StrFormatter.format(SALARY_TIP, salaryQuotaW, seniorityMonthsCoef, postPerformanceCoef, allocatedQuotW));
        }
    }

    /**
     * 判断员工月度业绩目标设定限制
     *
     * @param monthSaleQuotaEmps 员工月度目标
     */
    private void checkMonthSetEmpLimit(List<SaleQuotaEmp> monthSaleQuotaEmps) {
        if (CollUtil.isEmpty(monthSaleQuotaEmps)) {
            return;
        }
        List<SaleQuotaEmp> checkSaleQuotaEmps = monthSaleQuotaEmps.stream()
                .filter(s -> Objects.nonNull(s.getPerformanceQuotaConfirm()) && Objects.nonNull(s.getPerformanceQuota())).collect(Collectors.toList());
        if (CollUtil.isEmpty(checkSaleQuotaEmps)) {
            return;
        }
        List<SysParamSetting> paramSettings = getLimitParam();
        SysParamSetting limitParamSetting = paramSettings.stream()
                .filter(p -> p.getParamKey().equals(SysParamKeyEnum.SALES_QUOTA_EMP_LIMIT.getParamKey())).findFirst().orElse(null);
        String paramValue = limitParamSetting.getParamValue();
        switch (paramValue) {
            case "1" -> {
                boolean notEquals = checkSaleQuotaEmps.stream().anyMatch(s -> s.getPerformanceQuotaConfirm().compareTo(s.getPerformanceQuota()) != 0);
                if (notEquals) {
                    throw new ServiceException(BusinessCenterErrorCode.SALES_QUOTA_EMP_NOT_SETTING);
                }
            }
            case "2" -> {
                boolean ltQuota = checkSaleQuotaEmps.stream().anyMatch(s -> s.getPerformanceQuotaConfirm().compareTo(s.getPerformanceQuota()) < 0);
                if (ltQuota) {
                    throw new ServiceException(BusinessCenterErrorCode.SALES_QUOTA_EMP_ONLY_INCR);
                }
            }
            case "3" -> {
                // 最大可调减比例
                SysParamSetting decrRatioParamSetting = paramSettings.stream()
                        .filter(p -> p.getParamKey().equals(SysParamKeyEnum.SALES_QUOTA_EMP_DECR_RATIO.getParamKey())).findFirst().orElse(null);
                BigDecimal decrRatio = new BigDecimal(decrRatioParamSetting.getParamValue());
                boolean gtRatio = checkSaleQuotaEmps.stream()
                        .filter(s -> BigDecimal.ZERO.compareTo(s.getPerformanceQuota()) < 0)
                        .anyMatch(s -> {
                            // 计算调减比列
                            BigDecimal ratio = s.getPerformanceQuota().subtract(s.getPerformanceQuotaConfirm()).divide(s.getPerformanceQuota(), 7, RoundingMode.DOWN)
                                    .multiply(new BigDecimal("100")).setScale(3, RoundingMode.DOWN);
                            return ratio.compareTo(decrRatio) > 0;
                        });
                if (gtRatio) {
                    throw new ServiceException(BusinessCenterErrorCode.SALES_QUOTA_EMP_SURPASS_DECR_RATIO, decrRatio);
                }
                // 最多可调减月数
                SysParamSetting decrMonthsParamSetting = paramSettings.stream()
                        .filter(p -> p.getParamKey().equals(SysParamKeyEnum.SALES_QUOTA_EMP_DECR_MONTHS.getParamKey())).findFirst().orElse(null);
                Long decrMonths = Long.valueOf(decrMonthsParamSetting.getParamValue());
                long gtMonths = checkSaleQuotaEmps.stream().filter(s -> s.getPerformanceQuotaConfirm().compareTo(s.getPerformanceQuota()) < 0).count();
                if (gtMonths > decrMonths) {
                    throw new ServiceException(BusinessCenterErrorCode.SALES_QUOTA_EMP_SURPASS_DECR_MONTHS, decrMonths);
                }
            }
            default -> throw new ServiceException(CommonErrorCode.MISSING_SYS_CONFIG);
        }
    }
}
