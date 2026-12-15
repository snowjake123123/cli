package com.huake.erp.co.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.CoTaskTagReferenceMapper;
import com.huake.erp.co.entity.CoTaskTagReference;
import com.huake.erp.co.vo.req.task.CoTaskTagReferenceVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 任务标签信息
 *
 * @author lw
 * @since 2024-07-04
 */
@Service
public class CoTaskTagReferenceService extends ServiceImpl<CoTaskTagReferenceMapper, CoTaskTagReference> {

    /**
     * 根据标签id删除标签
     *
     * @param tagIds
     * @param orgId
     */
    public void deleteTagByTagIds(List<Long> tagIds, Long orgId) {
        if (CollUtil.isEmpty(tagIds)) {
            return;
        }
        baseMapper.deleteTagByTagIds(tagIds, orgId);
    }

    /**
     * 根据标签id删除标签
     *
     * @param taskIds
     * @param orgId
     */
    public void deleteTagByTaskIds(List<Long> taskIds, Long orgId) {
        if (CollUtil.isEmpty(taskIds)) {
            return;
        }
        baseMapper.deleteTagByTaskIds(taskIds, orgId);
    }

    public void saveAll(List<CoTaskTagReference> coTaskTagReferences) {
        if (CollUtil.isEmpty(coTaskTagReferences)) {
            return;
        }
        baseMapper.saveAll(coTaskTagReferences);
    }

    /**
     * 组装并保存任务标签关联信息
     *
     * @param taskTags 任务标签
     * @param taskId   任务id
     * @param user     用户信息
     */
    public void buildAndSaveAll(List<CoTaskTagReferenceVo> taskTags, Long taskId, SecurityUserInfo user) {
        if (CollUtil.isNotEmpty(taskTags)) {
            List<CoTaskTagReference> coTaskTagReferences = new ArrayList<>();
            for (CoTaskTagReferenceVo taskTag : taskTags) {
                CoTaskTagReference coTaskTagReference = new CoTaskTagReference();
                coTaskTagReference.setId(IdWorker.getId());
                coTaskTagReference.setTaskId(taskId);
                coTaskTagReference.setTagId(taskTag.getTagId());
                coTaskTagReference.setOrgId(user.getOrgId());
                coTaskTagReference.setTenantId(user.getTenantId());
                coTaskTagReferences.add(coTaskTagReference);
            }
            saveAll(coTaskTagReferences);
        }
    }
}
