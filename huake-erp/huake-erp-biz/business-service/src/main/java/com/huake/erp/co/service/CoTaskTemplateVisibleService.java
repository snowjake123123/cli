package com.huake.erp.co.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoTaskTemplateVisibleMapper;
import com.huake.erp.co.entity.CoTaskParticipant;
import com.huake.erp.co.entity.CoTaskTemplateVisible;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 任务参与人关联表 服务实现类
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Service
public class CoTaskTemplateVisibleService extends ServiceImpl<CoTaskTemplateVisibleMapper, CoTaskTemplateVisible> {
    /**
     * 查询模板可见人列表
     *
     * @param templateIds 模板id列表
     * @return {@link List }<{@link CoTaskParticipant }>
     */
    public List<CoTaskTemplateVisible> selectListByTaskIds(List<Long> templateIds, Long orgId) {
        return baseMapper.selectListByTemplateIds(templateIds, orgId);
    }

    /**
     * 保存模板可见人员信息
     *
     * @param visibles   模板可见范围对象
     * @param templateId 模板id
     * @param user       用户信息
     */
    public void saveVisibles(List<CoTaskTemplateVisible> visibles, Long templateId, SecurityUserInfo user) {
        if (CollUtil.isEmpty(visibles)) {
            return;
        }
        // 保存关联参与人信息
        for (CoTaskTemplateVisible visible : visibles) {
            visible.setId(IdWorker.getId());
            visible.setTemplateId(templateId);
            visible.setOrgId(user.getOrgId());
            visible.setTenantId(user.getTenantId());
        }
        baseMapper.saveBatchSql(visibles);
    }

    public void deleteByTemplateIds(List<Long> templateIds, Long orgId) {
        baseMapper.deleteByTemplateIds(templateIds, orgId);
    }
}
