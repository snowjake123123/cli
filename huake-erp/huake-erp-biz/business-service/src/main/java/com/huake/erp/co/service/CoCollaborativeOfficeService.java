package com.huake.erp.co.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.co.dao.CoCollaborativeOfficeMapper;
import com.huake.erp.co.entity.CoCollaborativeOffice;
import com.huake.erp.co.event.CoCollaborativeUnbindEvent;
import com.huake.erp.co.vo.req.CoRelationReqVo;
import com.huake.erp.co.vo.req.plan.CoCollaborativeVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CoErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-03-30
 */
@Service
public class CoCollaborativeOfficeService extends ServiceImpl<CoCollaborativeOfficeMapper, CoCollaborativeOffice> {

    @Resource
    private ApplicationEventPublisher applicationEventPublisher;

    @Transactional(rollbackFor = Exception.class)
    public int insert(CoCollaborativeVo coCollaborativeVo) {
        List<CoCollaborativeOffice> coCollaborativeOffices = getByObjectIdAndRelationId(coCollaborativeVo.getObjectId(),
                coCollaborativeVo.getRelationId());
        if (CollUtil.isNotEmpty(coCollaborativeOffices)) {
            throw new ServiceException(CoErrorCode.E71700);
        }
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        CoCollaborativeOffice coCollaborativeOffice = buildCoCollaborativeOffice(coCollaborativeVo, userInfo);
        return baseMapper.insert(coCollaborativeOffice);
    }

    /**
     * 协同关系新增
     *
     * @param coCollaborativeVo 协同关系参数
     * @param userInfo          用户信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertBatch(List<CoCollaborativeVo> coCollaborativeVo, SecurityUserInfo userInfo) {
        if (CollUtil.isNotEmpty(coCollaborativeVo)) {
            List<CoCollaborativeOffice> coCollaborative = new ArrayList<>();
            for (CoCollaborativeVo rative : coCollaborativeVo) {
                coCollaborative.add(buildCoCollaborativeOffice(rative, userInfo));
            }
            baseMapper.insertBatch(coCollaborative);
        }
    }

    /**
     * 协同关联关系删除
     *
     * @param coCollaborativeVo 删除参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(CoCollaborativeVo coCollaborativeVo) {
        // 删除 SQL 支持正向和反向请求，事件必须使用数据库中实际保存的方向，
        // 否则反向请求会把“发起对象”和“被解除对象”交换。
        CoCollaborativeOffice relation = baseMapper.getByObjectIdAndRelationId(coCollaborativeVo.getObjectId(),
                        coCollaborativeVo.getRelationId()).stream()
                .filter(item -> isSameRelation(item, coCollaborativeVo))
                .findFirst()
                .orElse(null);
        int deletedCount = baseMapper.deleteByObjectIdAndRelationId(coCollaborativeVo);
        if (deletedCount <= 0) {
            return;
        }
        if (relation == null) {
            return;
        }
        publishUnbindEvent(relation.getObjectId(), relation.getObjectType(), relation.getRelationId(),
                relation.getRelationType());
    }

    /**
     * 发布解绑消息事件，由监听器在事务提交后通知被解除对象的负责人。
     *
     * @param objectId     发起解绑的对象 ID
     * @param objectType   发起解绑的对象类型
     * @param relationId   被解除关联的对象 ID
     * @param relationType 被解除关联的对象类型
     */
    public void publishUnbindEvent(Long objectId, Integer objectType, Long relationId, Integer relationType) {
        SimpleUserInfo user = SecurityUtil.getOriginSimpleUser();
        applicationEventPublisher.publishEvent(new CoCollaborativeUnbindEvent(objectId, objectType, relationId, relationType,
                user.getUserId(), user.getRealName(), user.getTenantId(), user.getOrgId()));
    }

    private boolean isSameRelation(CoCollaborativeOffice relation, CoCollaborativeVo request) {
        return (Objects.equals(relation.getObjectId(), request.getObjectId())
                && Objects.equals(relation.getObjectType(), request.getObjectType())
                && Objects.equals(relation.getRelationId(), request.getRelationId())
                && Objects.equals(relation.getRelationType(), request.getRelationType()))
                || (Objects.equals(relation.getObjectId(), request.getRelationId())
                && Objects.equals(relation.getObjectType(), request.getRelationType())
                && Objects.equals(relation.getRelationId(), request.getObjectId())
                && Objects.equals(relation.getRelationType(), request.getObjectType()));
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteByObjectIdAndType(Long objectId, Integer objectType) {
        baseMapper.deleteByObjectIdAndType(Lists.newArrayList(objectId), objectType);
    }

    public List<CoCollaborativeOffice> getByObjectIdAndRelationId(Long objectId, Long relationId) {
        return baseMapper.getByObjectIdAndRelationId(objectId, relationId);
    }

    public CoCollaborativeOffice buildCoCollaborativeOffice(CoCollaborativeVo coCollaborativeVo, SecurityUserInfo userInfo) {
        CoCollaborativeOffice coCollaborativeOffice = new CoCollaborativeOffice();
        coCollaborativeOffice.setId(IdWorker.getId(coCollaborativeVo));
        BeanUtil.copyProperties(coCollaborativeVo, coCollaborativeOffice);
        coCollaborativeOffice.setCreateBy(userInfo.getUserId());
        coCollaborativeOffice.setCreateTime(new Date());
        coCollaborativeOffice.setTenantId(userInfo.getTenantId());
        return coCollaborativeOffice;
    }

    public void deleteBatchByObjectIdAndType(List<Long> objectIds, Integer objectType) {
        baseMapper.deleteByObjectIdAndType(objectIds, objectType);
    }

    public List<CoCollaborativeOffice> getByObjectIdAndType(List<Long> objectIds, Integer objectType) {
        return baseMapper.getByObjectIdAndType(objectIds, objectType);
    }

    public List<CoCollaborativeOffice> getByRelationReqVo(CoRelationReqVo reqVo) {
        return baseMapper.getByRelationReqVo(reqVo);
    }

    public Set<Long> getRelationIdsByReqVo(CoRelationReqVo reqVo) {
        List<CoCollaborativeOffice> collaborativeOffices = getByRelationReqVo(reqVo);
        if (CollUtil.isEmpty(collaborativeOffices)) {
            return Collections.emptySet();
        }
        Set<Long> relationIds = new HashSet<>();
        for (CoCollaborativeOffice collaborativeOffice : collaborativeOffices) {
            if (collaborativeOffice.getObjectId().equals(reqVo.getObjectId()) &&
                    collaborativeOffice.getObjectType().equals(reqVo.getObjectType()) &&
                    collaborativeOffice.getRelationType().equals(reqVo.getRelationType())) {
                relationIds.add(collaborativeOffice.getRelationId());
            }
            if (collaborativeOffice.getRelationId().equals(reqVo.getObjectId()) &&
                    collaborativeOffice.getRelationType().equals(reqVo.getObjectType()) &&
                    collaborativeOffice.getObjectType().equals(reqVo.getRelationType())) {
                relationIds.add(collaborativeOffice.getObjectId());
            }
        }
        return relationIds;
    }

    public Long getCountByRelationReqVo(CoRelationReqVo reqVo) {
        return baseMapper.getCountByRelationReqVo(reqVo);
    }
}
