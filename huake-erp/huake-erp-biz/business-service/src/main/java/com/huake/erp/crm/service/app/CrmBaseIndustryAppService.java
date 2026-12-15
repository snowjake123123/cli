package com.huake.erp.crm.service.app;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.dao.app.CrmBaseIndustryAppMapper;
import com.huake.erp.crm.entity.CrmBaseIndustry;
import com.huake.erp.model.base.constants.NumberConstants;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 主营行业
 *
 * @author heyangyang
 * @since 2024-01-29
 */
@Service
public class CrmBaseIndustryAppService extends ServiceImpl<CrmBaseIndustryAppMapper, CrmBaseIndustry> {

    /**
     * 根据客户id集合删除客户主营行业
     *
     * @param customerIds 客户id集合
     */
    public List<CrmBaseIndustry> getIndustryIdByCustomerIds(List<Long> customerIds) {
        LambdaQueryWrapper<CrmBaseIndustry> queryWrapper = new LambdaQueryWrapper<CrmBaseIndustry>()
                .in(CrmBaseIndustry::getCustomerId, customerIds);
        return list(queryWrapper);
    }

    /**
     * 更新客户主营信息
     *
     * @param customerId  客户id
     * @param industryIds 主营行业id集合
     */
    public void edit(Long customerId, List<Long> industryIds) {
        LambdaQueryWrapper<CrmBaseIndustry> queryWrapper = new LambdaQueryWrapper<CrmBaseIndustry>()
                .eq(CrmBaseIndustry::getCustomerId, customerId);
        remove(queryWrapper);

        insert(customerId, industryIds);
    }

    /**
     * 新增客户主营行业
     *
     * @param customerId  客户id
     * @param industryIds 主营行业id集合
     */
    public void insert(Long customerId, List<Long> industryIds) {
        if (CollUtil.isEmpty(industryIds)) {
            return;
        }

        List<CrmBaseIndustry> insertBatch = new ArrayList<>();
        for (Long industryId : industryIds) {
            CrmBaseIndustry crmBaseIndustry = new CrmBaseIndustry();
            crmBaseIndustry.setCustomerId(customerId);
            crmBaseIndustry.setIndustryId(industryId);
            if (null == industryId) {
                crmBaseIndustry.setIndustryId(NumberConstants.LONG_ZERO);
            }
            crmBaseIndustry.setCreateBy(SecurityUtil.getUser().getUserId());
            crmBaseIndustry.setCreateTime(new Date());
            crmBaseIndustry.setTenantId(SecurityUtil.getUser().getTenantId());
            insertBatch.add(crmBaseIndustry);
        }
        saveBatch(insertBatch);
    }
}
