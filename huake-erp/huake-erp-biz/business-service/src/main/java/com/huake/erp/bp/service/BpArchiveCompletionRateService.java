package com.huake.erp.bp.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.bp.dao.BpSupplierArchivesDetailsMapper;
import com.huake.erp.bp.dao.BpSupplierIndustryMapper;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.entity.BpSupplierArchivesDetails;
import com.huake.erp.bp.entity.BpSupplierIndustry;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.system.entity.SysBankAccount;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.system.service.SysBankAccountService;
import com.huake.erp.system.service.SysContactService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 供货商档案完善率
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-06-25
 */
@Service
@Slf4j
public class BpArchiveCompletionRateService {

    @Resource
    private SysContactService sysContactService;
    @Resource
    private BpSupplierArchivesService supplierArchivesService;
    @Resource
    private BpSupplierArchivesDetailsMapper detailsMapper;
    @Resource
    private BpSupplierIndustryMapper industryMapper;
    @Resource
    private SysBankAccountService bankAccountService;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    /**
     * 供货商总的统计数为
     */
    public static final BigDecimal BP_STAT_NUM = new BigDecimal(23);

    /**
     * 完善率统计
     */
    public void supplierArchiveCompletionRate() {
        List<BpSupplierArchivesBase> baseList = supplierArchivesService.getBaseMapper().queryAll();

        Lists.partition(baseList, NumberConstants.ONE_THOUSAND).forEach(this::nonTransactionalExecute);
    }

    /**
     * 非事务执行 统计完善率
     *
     * @param baseList 供货商基础信息集合
     */
    private void nonTransactionalExecute(List<BpSupplierArchivesBase> baseList) {
        Set<Long> supplierIds =
                baseList.stream().map(BpSupplierArchivesBase::getSupplierId).collect(Collectors.toSet());
        // 查询供货商详细信息
        List<BpSupplierArchivesDetails> detailsList =
                detailsMapper.selectList(new LambdaQueryWrapper<BpSupplierArchivesDetails>()
                        .in(BpSupplierArchivesDetails::getSupplierId, supplierIds));
        // 查询供货商联系人信息
        List<SysContact> contactList = sysContactService
                .list(new LambdaQueryWrapper<SysContact>().in(SysContact::getModuleId, supplierIds));
        // 查询主营行业信息
        List<BpSupplierIndustry> industryList =
                industryMapper.selectList(new LambdaQueryWrapper<BpSupplierIndustry>()
                .in(BpSupplierIndustry::getSupplierId, supplierIds));
        // 查询银行账户
        List<SysBankAccount> bankAccountList = bankAccountService.list(new LambdaQueryWrapper<SysBankAccount>()
                .in(SysBankAccount::getModuleId, supplierIds));

        // 计算基础信息已填写字段数
        Map<Long, Integer> supplierMap = getBaseNumber(baseList);
        // 计算客户详细信息已填写字段数
        getDetailNumber(detailsList, supplierMap);
        // 主营行业统计
        getIndustryNumber(industryList, supplierMap);
        // 联系人统计
        getContactNumber(contactList, supplierMap);
        // 银行账户统计
        getBankAccountNumber(bankAccountList, supplierMap);

        threadPoolTaskExecutor.execute(() -> baseList.forEach(i -> {
            Integer fieldNum = supplierMap.get(i.getSupplierId());
            if (Objects.nonNull(fieldNum)) {
                BigDecimal temp = new BigDecimal(fieldNum).multiply(NumberConstants.DECIMAL_ONE_HUNDRED)
                        .divide(BP_STAT_NUM, NumberConstants.TWO, RoundingMode.HALF_UP);
                i.setPerfectionRate(temp.toString());
                supplierArchivesService.getBaseMapper().updatePerfectionRateById(i.getSupplierId(), temp.toString(), i.getOrgId());
            } else {
                i.setPerfectionRate("0");
            }
        }));

//        supplierArchivesService.updateBatchById(baseList);
    }

    public String getCompletionRate(Integer fieldCount) {
        return new BigDecimal(fieldCount)
                .multiply(NumberConstants.DECIMAL_ONE_HUNDRED)
                .divide(BP_STAT_NUM, NumberConstants.TWO, RoundingMode.HALF_UP).toString();
    }

    private void getBankAccountNumber(List<SysBankAccount> bankAccountList, Map<Long, Integer> supplierMap) {
        if (CollUtil.isEmpty(bankAccountList)) {
            return;
        }
        Map<Long, List<SysBankAccount>> contactMap = bankAccountList.stream()
                .collect(Collectors.groupingBy(SysBankAccount::getModuleId));
        for (Map.Entry<Long, List<SysBankAccount>> entry : contactMap.entrySet()) {
            Integer integer = supplierMap.get(entry.getKey());
            if (Objects.isNull(integer)) {
                integer = 0;
            }
            supplierMap.put(entry.getKey(), integer + 1);
        }
    }

    /**
     * 获取客户基础信息已填写字段数
     *
     * @param supplierBaseList 供货商基础信息
     * @return 客户已填写字段数统计
     */
    private Map<Long, Integer> getBaseNumber(List<BpSupplierArchivesBase> supplierBaseList) {
        Map<Long, Integer> result = Maps.newHashMap();
        supplierBaseList.forEach(base -> {
            int count = notBlankCount(base.getSupplierWebsite(), base.getMainProduct());
            count += notNullCount(base.getStaffSize(), base.getCompanyType(), base.getOperateType(),
                    base.getTaxpayerCertification());
            result.put(base.getSupplierId(), count);
        });
        return result;
    }

    public Integer getBaseNumber(BpSupplierArchivesBase base) {
        int count = notBlankCount(base.getSupplierWebsite(), base.getMainProduct());
        count += notNullCount(base.getStaffSize(), base.getCompanyType(), base.getOperateType(),
                base.getTaxpayerCertification());
        return count;
    }

    /**
     * 获取客户详细信息已填写字段数
     *
     * @param detailList 客户基础信息
     */
    private void getDetailNumber(List<BpSupplierArchivesDetails> detailList, Map<Long, Integer> supplierMap) {
        if (CollUtil.isEmpty(detailList)) {
            return;
        }
        for (BpSupplierArchivesDetails detail : detailList) {
            int count = notBlankCount(detail.getBusinessAddress(), detail.getProductionAddress(),
                    detail.getPostCode(), detail.getTelephone(), detail.getSubBrand(), detail.getCertificatesNo(),
                    detail.getLegalPerson(), detail.getRegisteredCapital(), detail.getBusinessScope(),
                    detail.getCompanyProfile());
            count += notNullCount(detail.getCountryId(), detail.getProvinceId(), detail.getCityId(),
                    detail.getEstablishDate());

            Integer integer = supplierMap.get(detail.getSupplierId());
            if (Objects.isNull(integer)) {
                integer = 0;
            }
            supplierMap.put(detail.getSupplierId(), integer + count);
        }
    }

    public Integer getDetailNumber(BpSupplierArchivesDetails details) {
        if (Objects.isNull(details)) {
            return 0;
        }

        int detailsCount = notBlankCount(details.getBusinessAddress(), details.getProductionAddress(),
                details.getPostCode(), details.getTelephone(), details.getSubBrand(), details.getCertificatesNo(),
                details.getLegalPerson(), details.getRegisteredCapital(), details.getBusinessScope(),
                details.getCompanyProfile());
        detailsCount += notNullCount(details.getCountryId(), details.getProvinceId(), details.getCityId(),
                details.getEstablishDate());
        return detailsCount;
    }

    /**
     * 主营行业统计
     *
     * @param industryList 主营行业
     * @param supplierMap  客户已填写字段数统计
     */
    private void getIndustryNumber(List<BpSupplierIndustry> industryList, Map<Long, Integer> supplierMap) {
        if (CollUtil.isEmpty(industryList)) {
            return;
        }
        Map<Long, List<BpSupplierIndustry>> incustryMap = industryList.stream()
                        .filter(industry -> !Objects.equals(industry.getIndustryId(), NumberConstants.LONG_ZERO))
                        .collect(Collectors.groupingBy(BpSupplierIndustry::getSupplierId));
        for (Map.Entry<Long, List<BpSupplierIndustry>> entry : incustryMap.entrySet()) {
            Integer integer = supplierMap.get(entry.getKey());
            if (Objects.isNull(integer)) {
                integer = 0;
            }
            supplierMap.put(entry.getKey(), integer + 1);
        }
    }

    /**
     * 联系人统计
     *
     * @param contactList 联系人
     * @param supplierMap 客户已填写字段数统计
     */
    private void getContactNumber(List<SysContact> contactList, Map<Long, Integer> supplierMap) {
        if (CollUtil.isEmpty(contactList)) {
            return;
        }
        Map<Long, List<SysContact>> contactMap = contactList.stream()
                .filter(contact -> Objects.equals(contact.getIsDefault(), DefaultStatusEnum.THE_DEFAULT.getKey()))
                .collect(Collectors.groupingBy(SysContact::getModuleId));
        for (Map.Entry<Long, List<SysContact>> entry : contactMap.entrySet()) {
            Integer integer = supplierMap.get(entry.getKey());
            if (Objects.isNull(integer)) {
                integer = 0;
            }
            supplierMap.put(entry.getKey(), integer + 1);
        }
    }

    /**
     * 统计字段数据不为空的数据
     *
     * @param values 字段信息
     * @return 统计字段数据
     */
    private int notBlankCount(String... values) {
        int result = 0;
        for (String value : values) {
            if (StringUtils.isNotBlank(value)) {
                result++;
            }
        }
        return result;
    }

    /**
     * 统计字段数据不为空的数据
     *
     * @param objs 字段信息
     * @return 统计字段数据
     */
    private int notNullCount(Object... objs) {
        int result = 0;
        for (Object obj : objs) {
            if (Objects.nonNull(obj)) {
                result++;
            }
        }
        return result;
    }


}
