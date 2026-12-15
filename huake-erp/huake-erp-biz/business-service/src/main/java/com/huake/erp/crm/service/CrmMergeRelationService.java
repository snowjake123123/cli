package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.crm.dao.CrmMergeRelationMapper;
import com.huake.erp.crm.entity.CrmMergeRelation;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
public class CrmMergeRelationService extends ServiceImpl<CrmMergeRelationMapper, CrmMergeRelation> {
    public void batchSave(List<CrmMergeRelation> crmMergeRelations) {
        if (CollUtil.isEmpty(crmMergeRelations)) {
            return;
        }
        baseMapper.batchInsert(crmMergeRelations);
    }

    public List<CrmMergeRelation> getByCustomerIds(List<Long> customerIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return Collections.emptyList();
        }
        return baseMapper.selectByCustomerIds(customerIds);
    }
}
