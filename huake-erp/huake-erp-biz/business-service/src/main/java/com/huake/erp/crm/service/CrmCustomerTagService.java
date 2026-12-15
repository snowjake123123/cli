package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.crm.dao.CrmCustomerTagMapper;
import com.huake.erp.crm.entity.CrmCustomerTag;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

/**
 * 客户标签信息
 *
 * @author lw
 * @since 2024-07-04
 */
@Service
public class CrmCustomerTagService extends ServiceImpl<CrmCustomerTagMapper, CrmCustomerTag> {
    /**
     * 根据客户id删除标签
     *
     * @param customerIds 客户id
     * @param orgId       组织id
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteTagByCustomerIds(List<Long> customerIds, Long orgId) {
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }
        baseMapper.deleteTagByCustomerIds(customerIds, orgId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveAll(List<CrmCustomerTag> crmCustomerTags) {
        if (CollUtil.isEmpty(crmCustomerTags)) {
            return;
        }
        baseMapper.saveAll(crmCustomerTags);
    }

    /**
     * 组装并保存客户标签关联信息
     *
     * @param customerId      客户id
     * @param crmCustomerTags 客户标签
     * @param user            用户信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void buildAndSaveAll(Long customerId, List<CrmCustomerTag> crmCustomerTags, SecurityUserInfo user) {
        if (CollUtil.isNotEmpty(crmCustomerTags)) {
            for (CrmCustomerTag crmCustomerTag : crmCustomerTags) {
                crmCustomerTag.setId(IdWorker.getId());
                crmCustomerTag.setCustomerId(customerId);
                crmCustomerTag.setOrgId(user.getOrgId());
                crmCustomerTag.setTenantId(user.getTenantId());
            }
            saveAll(crmCustomerTags);
        }
    }

    /**
     * 修改客户标签关联信息
     *
     * @param customerId      客户id
     * @param crmCustomerTags 客户标签
     * @param user            用户信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateByCustomerId(Long customerId, List<CrmCustomerTag> crmCustomerTags, SecurityUserInfo user) {
        // 先删除，后保存
        deleteTagByCustomerIds(Lists.newArrayList(customerId), user.getOrgId());
        // 保存
        buildAndSaveAll(customerId, crmCustomerTags, user);
    }

    public List<CrmCustomerTag> getCustomerTagsByCustomerIds(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<CrmCustomerTag> lambdaQueryWrapper = new LambdaQueryWrapper<CrmCustomerTag>()
                .in(CrmCustomerTag::getCustomerId, customerIds)
                .orderByAsc(CrmCustomerTag::getId);
        return baseMapper.selectList(lambdaQueryWrapper);
    }
}
