package com.huake.erp.co.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoTaskTemplateParticipantMapper;
import com.huake.erp.co.entity.CoTaskParticipant;
import com.huake.erp.co.entity.CoTaskTemplateParticipant;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * 模板与参与人关联表 服务实现类
 *
 * @author lw
 * @date 2024/10/29
 */
@Service
public class CoTaskTemplateParticipantService extends ServiceImpl<CoTaskTemplateParticipantMapper, CoTaskTemplateParticipant> {

    public void saveParticipant(List<CoTaskTemplateParticipant> templateParticipants, Long templateId, SecurityUserInfo user) {
        if (CollUtil.isEmpty(templateParticipants)) {
            return;
        }
        for (CoTaskTemplateParticipant templateParticipant : templateParticipants) {
            templateParticipant.setId(IdWorker.getId());
            templateParticipant.setTemplateId(templateId);
            templateParticipant.setOrgId(user.getOrgId());
            templateParticipant.setTenantId(user.getTenantId());
        }
        baseMapper.saveBatchSql(templateParticipants);
    }

    public void deleteByTemplateIds(List<Long> templateIds, Long orgId) {
        baseMapper.deleteByTemplateIds(templateIds, orgId);
    }

    /**
     * 查询任务模板参与人列表
     *
     * @param templateIds 任务模板id列表
     * @return {@link List }<{@link CoTaskParticipant }>
     */
    public List<CoTaskTemplateParticipant> selectListByTemplateIds(List<Long> templateIds, Integer type, Long orgId) {
        return baseMapper.selectListByTemplateIds(templateIds, type, orgId);
    }
}
