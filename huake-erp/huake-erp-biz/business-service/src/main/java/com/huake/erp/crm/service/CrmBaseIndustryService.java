package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.crm.dao.CrmBaseIndustryMapper;
import com.huake.erp.crm.entity.CrmBaseIndustry;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 客户主营行业关联表 服务实现类
 *
 * @author heyangyang
 * @since 2023-02-16
 */
@Service
public class CrmBaseIndustryService extends ServiceImpl<CrmBaseIndustryMapper, CrmBaseIndustry> {

    /**
     * 新增客户主营行业
     *
     * @param customerId  客户id
     * @param industryIds 主营行业id集合
     */
    public void insert(Long customerId, List<Long> industryIds, SecurityUserInfo user) {
        if (CollUtil.isEmpty(industryIds)) {
            return;
        }
        List<CrmBaseIndustry> insertBatch = new ArrayList<>();
        for (Long industryId : industryIds) {
            CrmBaseIndustry crmBaseIndustry = new CrmBaseIndustry();
            crmBaseIndustry.setId(IdWorker.getId());
            crmBaseIndustry.setCustomerId(customerId);
            crmBaseIndustry.setIndustryId(industryId);
            if (null == industryId) {
                crmBaseIndustry.setIndustryId(NumberConstants.LONG_ZERO);
            }
            crmBaseIndustry.setCreateBy(user.getUserId());
            crmBaseIndustry.setCreateTime(new Date());
            crmBaseIndustry.setTenantId(user.getTenantId());
            insertBatch.add(crmBaseIndustry);
        }
        baseMapper.insertBatch(insertBatch);
    }

    /**
     * 更新客户主营信息
     *
     * @param customerId  客户id
     * @param industryIds 主营行业id集合
     */
    public void edit(Long customerId, List<Long> industryIds, SecurityUserInfo user) {
        LambdaQueryWrapper<CrmBaseIndustry> queryWrapper = new LambdaQueryWrapper<CrmBaseIndustry>()
                .eq(CrmBaseIndustry::getCustomerId, customerId);
        remove(queryWrapper);
        insert(customerId, industryIds, user);
    }

    /**
     * 根据客户id获取客户对应的主营行业信息
     *
     * @param customerId 客户id
     * @return 客户对应的主营行业信息
     */
    public List<Long> getIndustryId(Long customerId) {
        LambdaQueryWrapper<CrmBaseIndustry> queryWrapper = new LambdaQueryWrapper<CrmBaseIndustry>()
                .eq(CrmBaseIndustry::getCustomerId, customerId);
        List<CrmBaseIndustry> crmBaseIndustries = list(queryWrapper);
        crmBaseIndustries.forEach(r -> {
            if (Objects.equals(r.getIndustryId(), NumberConstants.LONG_ZERO)) {
                r.setIndustryId(null);
            }
        });
        return crmBaseIndustries.stream().map(CrmBaseIndustry::getIndustryId).toList();
    }

    /**
     * 根据客户id集合删除客户主营行业
     *
     * @param customerIds 客户id集合
     */
    public void removeBatchByCustomerIds(List<Long> customerIds) {
        LambdaQueryWrapper<CrmBaseIndustry> queryWrapper = new LambdaQueryWrapper<CrmBaseIndustry>()
                .in(CrmBaseIndustry::getCustomerId, customerIds);
        remove(queryWrapper);
    }

    /**
     * 根据客户id查询客户对应的主营行业信息
     *
     * @param customerIds 客户id集合
     * @return 主营行业集合
     */
    public List<CrmBaseIndustry> getIndustryIdByCustomerIds(List<Long> customerIds) {
        LambdaQueryWrapper<CrmBaseIndustry> queryWrapper = new LambdaQueryWrapper<CrmBaseIndustry>()
                .in(CrmBaseIndustry::getCustomerId, customerIds);
        return list(queryWrapper);
    }
}
