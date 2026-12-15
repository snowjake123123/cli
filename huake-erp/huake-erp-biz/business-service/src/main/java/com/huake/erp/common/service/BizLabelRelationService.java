package com.huake.erp.common.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.dao.BizLabelRelationMapper;
import com.huake.erp.common.entity.BizLabelRelation;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 标签关联服务层
 *
 * @author kimi
 * @since 2025-10-28
 **/
@Service
@Slf4j
public class BizLabelRelationService extends ServiceImpl<BizLabelRelationMapper, BizLabelRelation> {

    /**
     * 根据标签id删除标签
     *
     * @param labelIds
     * @param orgId
     */
    public void deleteByLabelIds(List<Long> labelIds, Long orgId) {
        if (CollUtil.isEmpty(labelIds)) {
            return;
        }
        remove(new LambdaQueryWrapper<BizLabelRelation>()
                .eq(BizLabelRelation::getOrgId, orgId)
                .in(BizLabelRelation::getLabelId, labelIds));
    }

    /**
     * 根据objid删除标签关联
     *
     * @param objIds
     */
    public void deleteByObjIds(List<Long> objIds) {
        if (CollUtil.isEmpty(objIds)) {
            return;
        }
        remove(new LambdaQueryWrapper<BizLabelRelation>()
                .in(BizLabelRelation::getObjId, objIds));
    }

    public void buildAndSaveAll(List<BizLabelRelation> relations, SecurityUserInfo user) {
        if (CollUtil.isNotEmpty(relations)) {
            for (BizLabelRelation relation : relations) {
                relation.setId(IdWorker.getId());
                relation.setOrgId(user.getOrgId());
                relation.setTenantId(user.getTenantId());
            }
            saveBatch(relations);
        }
    }

    public void deleteByLabelIdAndObjType(Long id, int objType, Long orgId) {
        remove(new LambdaQueryWrapper<BizLabelRelation>()
                .eq(BizLabelRelation::getLabelId, id)
                .eq(BizLabelRelation::getObjType, objType)
                .eq(BizLabelRelation::getOrgId, orgId));
    }

    public Map<Long, List<BizLabelRelation>> selectLabelByObjIds(List<Long> objIds, Integer objType) {
        List<BizLabelRelation> relations = baseMapper.selectLabelByObjIds(objIds, objType);
        return relations.stream().collect(Collectors.groupingBy(BizLabelRelation::getObjId));
    }

    public List<BizLabelRelation> selectLabelByObjId(Long objId, Integer objType) {
        return baseMapper.selectLabelByObjIds(CollUtil.toList(objId), objType);
    }
}
