package com.huake.erp.co.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoPlanParticipantsMapper;
import com.huake.erp.co.entity.CoPlanParticipants;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * 计划参与人关联表 服务实现类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Service
public class CoPlanParticipantsService extends ServiceImpl<CoPlanParticipantsMapper, CoPlanParticipants> {


    public List<CoPlanParticipants> selectListByPlanIds(List<Long> planIds, Integer type, Long orgId) {
        return baseMapper.selectListByPlanIds(planIds, type, orgId);
    }

    public void saveParticipant(List<CoPlanParticipants> coPlanParticipants, Long planId, SecurityUserInfo user) {
        if (CollUtil.isEmpty(coPlanParticipants)) {
            return;
        }
        // 保存关联参与人信息
        for (CoPlanParticipants participant : coPlanParticipants) {
            participant.setId(IdWorker.getId());
            participant.setPlanId(planId);
            participant.setOrgId(user.getOrgId());
            participant.setTenantId(user.getTenantId());
        }
        baseMapper.saveBatchSql(coPlanParticipants);
    }

    public void deleteByPlanIds(List<Long> planIds, Long orgId) {
        baseMapper.deleteByPlanIds(planIds, orgId);
    }
}
