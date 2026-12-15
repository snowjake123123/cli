package com.huake.erp.system.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.crm.entity.CrmBaseIndustry;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.entity.CrmCustomerTag;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.system.enums.CrmCompletionRateEnum;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.system.dao.CrmCommonMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 档案完善率
 *
 * @author heyangyang
 * @since 2023-08-31
 */
@Service
@Slf4j
public class CrmStatArchiveCompletionRateService {

    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    @Resource
    private CrmCommonMapper commonMapper;

    @Resource
    private SysContactService sysContactService;

    /**
     * 客户总的统计数为
     */
    public static final BigDecimal CRM_STAT_NUM = new BigDecimal(57);

    /**
     * 完善率统计
     *
     * @param customerIds           客户id集合
     * @param crmCompletionRateEnum 触发类型
     */
    public void customerArchiveCompletionRate(List<Long> customerIds, CrmCompletionRateEnum crmCompletionRateEnum) {
        boolean synchronizationActive = TransactionSynchronizationManager.isSynchronizationActive();
        if (synchronizationActive) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            nonTransactionalExecute(customerIds, crmCompletionRateEnum);
                        }
                    }
            );
        } else {
            nonTransactionalExecute(customerIds, crmCompletionRateEnum);
        }
    }

    /**
     * 非事务执行 统计完善率
     *
     * @param customerIds           客户id集合
     * @param crmCompletionRateEnum 触发类型
     */
    private void nonTransactionalExecute(List<Long> customerIds, CrmCompletionRateEnum crmCompletionRateEnum) {
        threadPoolTaskExecutor.execute(() -> {
            if (CollUtil.isEmpty(customerIds)) {
                return;
            }

//            log.info("客户完善度数据,{}触发操作", crmCompletionRateEnum.getDesc());

            // 查看客户基础信息
            List<CrmCustomerBase> customerBaseList = commonMapper.listByIds(customerIds);
            if (CollUtil.isEmpty(customerBaseList)) {
                return;
            }

            // 查询客户详细信息
            List<CrmCustomerDetail> detailList = commonMapper.getCustomerDetailByCustomerIds(customerIds);

            // 查询客户联系人信息
            List<SysContactVo> contactList = sysContactService.getContactAndFieldValueByModuleIds(customerIds);

            // 查询客户分管人信息
            List<CrmChargeUserVo> chargeUserList = commonMapper.getCrmChargeUserByCustomIds(customerIds);

            // 查询主营行业信息
            List<CrmBaseIndustry> industryList = commonMapper.getIndustryIdByCustomerIds(customerIds);

            // 查询客户标签
            List<CrmCustomerTag> customerTagList = commonMapper.getCustomerTagByCustomerIds(customerIds);

            // 计算基础信息已填写字段数
            Map<Long, Integer> customerMap = getBaseNumber(customerBaseList);
            // 计算客户详细信息已填写字段数
            getDetailNumber(detailList, customerMap);
            // 计算客户分管人信息
            getChargeUserNumber(chargeUserList, customerMap);
            // 主营行业信息
            getIndustryNumber(industryList, customerMap);
            // 客户联系人统计
            getContact(contactList, customerMap);
            // 客户标签统计
            getCustomerTagNumber(customerTagList, customerMap);

            log.info("客户完善度数据：{}", JSON.toJSONString(customerMap));

            // 需要更新的客户完善度数据为：
            List<CrmCustomerBase> crmCustomerBase = Lists.newArrayList();
            for (Map.Entry<Long, Integer> entry : customerMap.entrySet()) {
                CrmCustomerBase update = new CrmCustomerBase();
                update.setCustomerId(entry.getKey());
                update.setCustomerCompletionRate(BigDecimal.ZERO);
                if (!Objects.equals(entry.getValue(), NumberConstants.ZERO)) {
                    update.setCustomerCompletionRate(new BigDecimal(entry.getValue())
                            .multiply(NumberConstants.DECIMAL_ONE_HUNDRED)
                            .divide(CRM_STAT_NUM, NumberConstants.TWO, RoundingMode.HALF_UP));
                }
                crmCustomerBase.add(update);
            }

            // 更新数据
            for (CrmCustomerBase customerBase : crmCustomerBase) {
                commonMapper.updateByCustomerId(customerBase);
            }
        });
    }

    /**
     * 获取客户基础信息已填写字段数
     *
     * @param customerBaseList 客户基础信息
     * @return 客户已填写字段数统计
     */
    private Map<Long, Integer> getBaseNumber(List<CrmCustomerBase> customerBaseList) {
        Map<Long, Integer> result = Maps.newHashMap();
        customerBaseList.forEach(base -> {
            int count = notBlankCount(base.getCustomerName(), base.getCustomerShortName(),
                    base.getTraceStatusName(), base.getCustomerType(), base.getCustomerTypeName(), base.getBusinessTypeName(),
                    base.getStarLevelName());
            count += notNullCount(base.getCustomerLevel());
            result.put(base.getCustomerId(), count);
        });
        return result;
    }

    /**
     * 获取客户详细信息已填写字段数
     *
     * @param detailList 客户基础信息
     */
    private void getDetailNumber(List<CrmCustomerDetail> detailList, Map<Long, Integer> customerMap) {
        if (CollUtil.isEmpty(detailList)) {
            return;
        }
        for (CrmCustomerDetail detail : detailList) {
            int count = notBlankCount(detail.getBusinessAddress(), detail.getPostCode(), detail.getWebsite(),
                    detail.getTelephone(), detail.getCertificatesNo(), detail.getTaxType(), detail.getLegalPerson(),
                    detail.getCollectionTerms(), detail.getCompanyProfile(), detail.getBusinessScope(),
                    detail.getRemarks());
            count += notNullCount(detail.getCountryId(), detail.getProvinceId(), detail.getCityId(),
                    detail.getCertificatesType(), detail.getEstablishDate(), detail.getHarbours(),
                    detail.getCreditLine());

            // 产品单独处理
            if (StrUtil.isNotBlank(detail.getFocusProduct())) {
                String[] focusProduct = detail.getFocusProduct().split(",");
                if (!CharSequenceUtil.isAllBlank(focusProduct)) {
                    count++;
                }
            }

            Integer integer = customerMap.get(detail.getCustomerId());
            if (Objects.isNull(integer)) {
                integer = 0;
            }
            customerMap.put(detail.getCustomerId(), integer + count);
        }
    }

    /**
     * 分管人信息统计
     *
     * @param chargeUserList 分管人
     * @param customerMap    客户已填写字段数统计
     */
    private void getChargeUserNumber(List<CrmChargeUserVo> chargeUserList, Map<Long, Integer> customerMap) {
        if (CollUtil.isEmpty(chargeUserList)) {
            return;
        }

        Map<Long, List<CrmChargeUser>> userMap =
                chargeUserList.stream().collect(Collectors.groupingBy(CrmChargeUser::getCustomerId));
        for (Map.Entry<Long, List<CrmChargeUser>> entry : userMap.entrySet()) {
            Integer integer = customerMap.get(entry.getKey());
            if (Objects.isNull(integer)) {
                integer = 0;
            }
            customerMap.put(entry.getKey(), integer + 1);
        }
    }

    /**
     * 主营行业统计
     *
     * @param industryList 主营行业
     * @param customerMap  客户已填写字段数统计
     */
    private void getIndustryNumber(List<CrmBaseIndustry> industryList, Map<Long, Integer> customerMap) {
        if (CollUtil.isEmpty(industryList)) {
            return;
        }
        Map<Long, List<CrmBaseIndustry>> incustryMap =
                industryList.stream()
                        .filter(industry -> !Objects.equals(industry.getIndustryId(), NumberConstants.LONG_ZERO))
                        .collect(Collectors.groupingBy(CrmBaseIndustry::getCustomerId));
        for (Map.Entry<Long, List<CrmBaseIndustry>> entry : incustryMap.entrySet()) {
            Integer integer = customerMap.get(entry.getKey());
            if (Objects.isNull(integer)) {
                integer = 0;
            }
            customerMap.put(entry.getKey(), integer + 1);
        }
    }

    /**
     * 联系人统计
     *
     * @param contactList 联系人
     * @param customerMap 客户已填写字段数统计
     */
    private void getContact(List<SysContactVo> contactList, Map<Long, Integer> customerMap) {
        if (CollUtil.isEmpty(contactList)) {
            return;
        }
        List<SysContactVo> contacts = contactList.stream()
                .filter(contact -> Objects.equals(contact.getIsDefault(), DefaultStatusEnum.THE_DEFAULT.getKey()))
                .toList();
        for (SysContactVo contact : contacts) {
            int count = notBlankCount(contact.getContactName(), contact.getDuty(),
                    contact.getCommonMail(), contact.getAlternativeMail(),
                    contact.getRemarks(), contact.getCustomerSourceName(), contact.getStarLevelName());
            count += notNullCount(contact.getBirthDate(), contact.getSex());
            count += (int) contact.getContactTypeList().stream().filter(con -> StringUtils.isNotBlank(con.getValue())).count();

            Integer integer = customerMap.get(contact.getModuleId());
            if (Objects.isNull(integer)) {
                integer = 0;
            }
            customerMap.put(contact.getModuleId(), integer + count);
        }
    }

    /**
     * 客户标签统计
     *
     * @param customerTagList 客户标签
     * @param customerMap     客户已填写字段数统计
     */
    private void getCustomerTagNumber(List<CrmCustomerTag> customerTagList, Map<Long, Integer> customerMap) {
        if (CollUtil.isEmpty(customerTagList)) {
            return;
        }
        Map<Long, List<CrmCustomerTag>> customerTagMap = customerTagList.stream().collect(Collectors.groupingBy(CrmCustomerTag::getCustomerId));
        for (Long customerId : customerTagMap.keySet()) {
            if (customerMap.containsKey(customerId)) {
                Integer integer = customerMap.get(customerId);
                if (Objects.isNull(integer)) {
                    integer = 0;
                }
                customerMap.put(customerId, integer + 1);
            }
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
