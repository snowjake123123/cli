package com.huake.erp.crm.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.crm.dao.CrmOpenPoolDeptRelationMapper;
import com.huake.erp.crm.entity.CrmOpenPoolDeptRelation;
import com.huake.erp.crm.vo.resp.CrmOpenPoolDeptRelationVo;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 公海客户部门关联服务
 *
 * @author heyangyang
 * @since 2025-03-26
 */
@Service
public class CrmOpenPoolDeptRelationService extends ServiceImpl<CrmOpenPoolDeptRelationMapper, CrmOpenPoolDeptRelation> {
    /**
     * 物理刪除客户部门信息
     *
     * @param removeCustomerIds 需要删除的客户id集合
     */
    public void physicsDeleteByCustomerIds(List<Long> removeCustomerIds) {
        if (CollUtil.isEmpty(removeCustomerIds)) {
            return;
        }
        baseMapper.physicsDeleteByCustomerIds(removeCustomerIds);
    }

    public List<CrmOpenPoolDeptRelationVo> getOpenPoolDeptsByCustomerIds(List<Long> customerIds) {
        return baseMapper.getOpenPoolDeptsByCustomerIds(customerIds);
    }
}
