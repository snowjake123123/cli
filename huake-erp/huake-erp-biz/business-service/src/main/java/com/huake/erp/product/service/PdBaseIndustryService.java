package com.huake.erp.product.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.product.dao.PdBaseIndustryMapper;
import com.huake.erp.product.entity.PdBaseIndustry;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 产品主营行业联系表 服务实现类
 *
 * @author heyangyang
 * @since 2023-02-16
 */
@Service
public class PdBaseIndustryService extends ServiceImpl<PdBaseIndustryMapper, PdBaseIndustry> {

    /**
     * 新增产品主营行业
     *
     * @param pdId        产品id
     * @param industryIds 主营行业id集合
     */
    public void insert(Long pdId, List<Long> industryIds) {
        if (CollUtil.isEmpty(industryIds)) {
            return;
        }

        List<PdBaseIndustry> insertBatch = Lists.newArrayList();
        for (Long industryId : industryIds) {
            PdBaseIndustry pdBaseIndustry = new PdBaseIndustry();
            pdBaseIndustry.setIndustryId(industryId);
            if (Objects.isNull(industryId)) {
                pdBaseIndustry.setIndustryId(NumberConstants.LONG_ZERO);
            }
            pdBaseIndustry.setTenantId(SecurityUtil.getUser().getTenantId());
            pdBaseIndustry.setCreateBy(SecurityUtil.getUser().getUserId());
            pdBaseIndustry.setCreateTime(new Date());
            pdBaseIndustry.setPdId(pdId);
            insertBatch.add(pdBaseIndustry);
        }
        saveBatch(insertBatch);
    }

    /**
     * 修改产品主营行业
     *
     * @param pdId        产品id
     * @param industryIds 主营行业id集合
     */
    public void edit(Long pdId, List<Long> industryIds) {
        // 删除原有主营信息
        LambdaQueryWrapper<PdBaseIndustry> queryWrapper = new LambdaQueryWrapper<PdBaseIndustry>()
                .eq(PdBaseIndustry::getPdId, pdId);
        baseMapper.delete(queryWrapper);
        // 批量新增数据
        insert(pdId, industryIds);
    }

    /**
     * 根据产品id获取主营行业id
     *
     * @param pdId 产品id
     * @return 主营行业id
     */
    public List<PdBaseIndustry> getIndustryIdByPdId(Long pdId) {
        LambdaQueryWrapper<PdBaseIndustry> queryWrapper = new LambdaQueryWrapper<PdBaseIndustry>()
                .eq(PdBaseIndustry::getPdId, pdId);
        return list(queryWrapper);
    }

    public long countByPdId(Long pdId) {
        return baseMapper.countByPdId(pdId);
    }
}
