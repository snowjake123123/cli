package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.SaleQuotaCompanyMapper;
import com.huake.erp.business.entity.SaleQuotaCompany;
import com.huake.erp.business.entity.SaleQuotaDept;
import com.huake.erp.business.vo.req.SaleQuotaCompanyUpsertVo;
import com.huake.erp.business.vo.resp.SaleQuotaVersionVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.util.AmountUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class SaleQuotaCompanyService extends ServiceImpl<SaleQuotaCompanyMapper, SaleQuotaCompany> {
    @Resource
    private SaleQuotaDeptService saleQuotaDeptService;
    @Resource
    private SaleQuotaDeptQueryService saleQuotaDeptQueryService;
    @Resource
    private ReceivedDataService receivedDataService;
    private static final int START_YEAR = 2020; // 固定起始年


    public Long queryVersionId(Integer year) {
        List<SaleQuotaCompany> companies = list(new LambdaQueryWrapper<SaleQuotaCompany>()
                .eq(SaleQuotaCompany::getOrgId, SecurityUtil.getUser().getOrgId())
                .eq(SaleQuotaCompany::getYear, year)
                .orderByDesc(SaleQuotaCompany::getVersion)
                .orderByDesc(SaleQuotaCompany::getUpdateTime));
        if (CollUtil.isEmpty(companies)) {
            return null;
        }
        return companies.get(0).getId();
    }

    public BaseResult<Page<SaleQuotaVersionVo>> queryVersion(Integer year, PageVO pageVO) {
        SecurityUserInfo user = SecurityUtil.getUser();
        Page<SaleQuotaVersionVo> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        return BaseResult.ofSuccess(baseMapper.queryVersion(year, user.getOrgId(), page));
    }

    public BaseResult<List<Integer>> year() {
        Date date = new Date();
        List<Integer> years = new ArrayList<>();
        int currentYear = DateUtil.year(date); // 获取当前年份（如2026、2024等）
        // 1.  2025年 ~ 当前年的后一年（包含两端，若当前年 < 2025，则仅添加2025）
        int start = Math.min(START_YEAR, currentYear); // 起始年取较小值（确保不反向）
        int end = Math.max(START_YEAR, currentYear) + 1;   // 结束年取较大值
        // 倒序填充
        for (int i = end; i >= start; i--) {
            years.add(i);
        }
        return BaseResult.ofSuccess(years);
    }

    public BaseResult<SaleQuotaCompany> queryCompany(Integer year, Long companyId, Boolean isEdit) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        if (Objects.isNull(companyId)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.COMPANY_ID_ERROR);
        }
        List<SaleQuotaCompany> companies = list(new LambdaQueryWrapper<SaleQuotaCompany>()
                .eq(SaleQuotaCompany::getOrgId, orgId)
                .eq(SaleQuotaCompany::getYear, year)
                .orderByDesc(SaleQuotaCompany::getVersion)
                .orderByDesc(SaleQuotaCompany::getUpdateTime));
        if (CollUtil.isEmpty(companies)) {
            throw new ServiceException(BusinessCenterErrorCode.COMPANY_TARGET_NOT_FOUND);
        }
        // 获取版本拿到的公司目标（先判空再取值：companyId 不属于该年度时走 39602，而非越界抛 500）
        List<SaleQuotaCompany> vsCompanies = companies.stream().filter(saleQuotaCompany ->
                Objects.equals(saleQuotaCompany.getId(), companyId)).toList();
        if (CollUtil.isEmpty(vsCompanies)) {
            throw new ServiceException(BusinessCenterErrorCode.COMPANY_TARGET_VERSION_NOT_FOUND);
        }
        SaleQuotaCompany companyFromTable = vsCompanies.get(0);
        if (!Objects.equals(companies.get(0).getId(), companyId) || !isEdit) {
            companyFromTable.setTotalPerformanceQuotaYoY(AmountUtil
                    .compareCalculation(companyFromTable.getTotalPerformanceQuotaCal(), companyFromTable.getLastYearReceiveTotal()));
            return BaseResult.ofSuccess(companyFromTable);
        }
        List<SaleQuotaDept> quotaDepts = saleQuotaDeptQueryService.queryFirstDeptQuota(companyId);
        BigDecimal allocatedQuota = BigDecimal.ZERO;
        BigDecimal allocatedChallengeQuota = BigDecimal.ZERO;
        if (CollUtil.isNotEmpty(quotaDepts)) {
            allocatedQuota = quotaDepts.stream()
                    .map(SaleQuotaDept::getPerformanceQuotaCal).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            allocatedChallengeQuota = quotaDepts.stream()
                    .map(SaleQuotaDept::getChallengeQuotaCal).filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
        }
        companyFromTable.setUnassignedTaskQuota(companyFromTable.getTotalPerformanceQuotaCal().subtract(allocatedQuota));
        companyFromTable.setUnassignedChallengeQuota(companyFromTable.getTotalChallengeQuotaCal().subtract(allocatedChallengeQuota));
        // 获取去年实收总额
        Map<Long, BigDecimal> map = receivedDataService.queryReceivedAmountGroupByDept(orgId, year - 1);
        if (CollUtil.isNotEmpty(map)) {
            companyFromTable.setLastYearReceiveTotal(AmountUtil.yuanToWanFormatThenBackToYuan(map.values().stream().filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add)));
            companyFromTable.setTotalPerformanceQuotaYoY(AmountUtil
                    .compareCalculation(
                            companyFromTable.getTotalPerformanceQuotaCal(), companyFromTable.getLastYearReceiveTotal()));
        }
        companyFromTable.setYear(year);
        return BaseResult.ofSuccess(companyFromTable);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> save(SaleQuotaCompanyUpsertVo upsertVo) {
        List<SaleQuotaDept> quotaDeptList = upsertVo.getQuotaDeptList();
        SecurityUserInfo user = SecurityUtil.getUser();
        boolean isNewVs = true;
        Date date = new Date();
        String version = DateUtil.format(date, DatePattern.NORM_DATETIME_PATTERN);
        SaleQuotaCompany old = baseMapper.selectOne(new LambdaQueryWrapper<SaleQuotaCompany>()
                .eq(SaleQuotaCompany::getOrgId, user.getOrgId())
                .eq(SaleQuotaCompany::getYear, upsertVo.getYear())
                .orderByDesc(SaleQuotaCompany::getVersion)
                .orderByDesc(SaleQuotaCompany::getUpdateTime)
                .last("limit 1"));
        if (Objects.nonNull(old)) {
            isNewVs = !Objects.equals(old.getVersion(), version);
        }
        SaleQuotaCompany company = BeanUtil.copyProperties(upsertVo, SaleQuotaCompany.class);
        company.setTenantId(user.getTenantId());
        company.setOrgId(user.getOrgId());
        company.setUpdateBy(user.getUserId());
        company.setUpdateTime(date);
        company.setVersion(version);
        if (Objects.isNull(company.getId()) || isNewVs) {
            company.setId(IdWorker.getId());
            company.setCreateBy(user.getUserId());
            company.setCreateTime(date);
            save(company);
        } else {
            updateById(company);
        }
        if (CollUtil.isNotEmpty(quotaDeptList)) {
            saleQuotaDeptService.saveOrUpdateTree(quotaDeptList, company, user);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 查询公司级目标列表,每个年度都取最新的版本
     */
    public List<SaleQuotaCompany> queryLatestPerYearCompanyQuotaList(List<Integer> years, Long orgId) {
        List<SaleQuotaCompany> saleQuotaCompanies = baseMapper.queryLatestPerYearCompanyQuotaList(years, orgId);
        saleQuotaCompanies.forEach(a -> {
            a.setTotalPerformanceQuota(a.getTotalPerformanceQuotaCal());
            a.setTotalChallengeQuota(a.getTotalChallengeQuotaCal());
        });
        return saleQuotaCompanies;
    }

    public Page<Integer> queryYears(PageVO pageVO) {
        return baseMapper.queryYears(new Page<>(pageVO.getPageNum(), pageVO.getPageSize()), pageVO.getOrgId());
    }

}
