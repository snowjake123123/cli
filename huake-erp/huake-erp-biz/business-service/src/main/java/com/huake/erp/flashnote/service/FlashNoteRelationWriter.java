package com.huake.erp.flashnote.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.dao.FlashNoteRelationMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteRelation;
import com.huake.erp.flashnote.service.relation.FlashNoteRelationService;
import com.huake.erp.flashnote.service.relation.FlashNoteRelationType;
import com.huake.erp.flashnote.vo.resp.FlashNoteTargetResp;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import javax.annotation.Resource;

/**
 * 同一云记的关联和主对象在持有父记录锁的事务内同步更新。
 *
 * @author kian
 * @since 2026-11-23
 */
@Slf4j
@Service
public class FlashNoteRelationWriter {
    @Resource
    private FlashNoteRelationMapper relationMapper;
    @Resource
    private FlashNoteMapper noteMapper;
    @Resource
    private FlashNoteRelationService relationService;
    @Resource
    private FlashNotePermissionService permissionService;
    @Resource
    private FlashNoteAuditService auditService;

    /**
     * 把云记关联到一个业务对象（已关联过则不重复）。
     *
     * @param noteId     云记
     * @param objectType 业务
     * @param objectId   对象
     * @param auto       是否录音时自动带来的
     * @return 是否新建关联
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public boolean link(Long noteId, String objectType, Long objectId, boolean auto) {
        FlashNote note = permissionService.lockEditable(noteId);
        FlashNoteTargetResp target;
        try {
            target = relationService.resolveForLink(objectType, objectId);
        } catch (ServiceException e) {
            // 在事务内处理录音期间的目标失权，保留待归档云记与幂等回执。
            boolean keepPending = auto && (e.getResultCode() == FlashNoteErrorCode.RELATION_TARGET_NOT_ACCESSIBLE
                    || e.getResultCode() == FlashNoteErrorCode.NO_PERMISSION);
            if (keepPending) {
                log.warn("云记自动关联目标不可访问，保留待归档录音 noteId={} code={}", noteId, e.getResultCode().getCode());
                return false;
            }
            throw e;
        }
        Long exists = relationMapper.selectCount(FlashNotePermissionService.<FlashNoteRelation>scopedChildren()
                .eq(FlashNoteRelation::getNoteId, noteId).eq(FlashNoteRelation::getObjectType, target.getObjectType())
                .eq(FlashNoteRelation::getObjectId, objectId));
        if (exists == 0) {
            FlashNoteRelation relation = new FlashNoteRelation();
            relation.setNoteId(noteId);
            relation.setObjectType(target.getObjectType());
            relation.setObjectId(objectId);
            relation.setObjectName(target.getObjectName());
            relation.setRelationLevel("A");
            relation.setAutoFlag(auto);
            relationMapper.insert(relation);
        }
        if (StrUtil.isBlank(note.getContextType()) || note.getContextId() == null) {
            syncFirst(noteId);
        }
        return exists == 0;
    }

    /**
     * 取消关联。
     *
     * @param noteId     云记
     * @param relationId 关联记录
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void unrelate(Long noteId, Long relationId) {
        FlashNote note = permissionService.lockEditable(noteId);
        FlashNoteRelation relation = relationMapper.selectById(relationId);
        if (relation == null || !note.getNoteId().equals(relation.getNoteId())) {
            throw new ServiceException(FlashNoteErrorCode.RELATION_NOT_FOUND);
        }
        relationMapper.deleteById(relationId);
        if (Objects.equals(note.getContextType(), relation.getObjectType()) && Objects.equals(note.getContextId(), relation.getObjectId())) {
            syncFirst(noteId);
        }
        auditService.record(noteId, "UNRELATE", "取消关联（" + FlashNoteRelationType.labelOf(relation.getObjectType()) + "）");
    }

    /** 主表保留按创建时间、主键排序的首个关联，最后一项解绑时显式置空。 */
    private void syncFirst(Long noteId) {
        FlashNoteRelation first = relationMapper.selectOne(FlashNotePermissionService.<FlashNoteRelation>scopedChildren()
                .eq(FlashNoteRelation::getNoteId, noteId).orderByAsc(FlashNoteRelation::getCreateTime, FlashNoteRelation::getId).last("limit 1"));
        noteMapper.update(null, new LambdaUpdateWrapper<FlashNote>().eq(FlashNote::getNoteId, noteId)
                .set(FlashNote::getContextType, first == null ? null : first.getObjectType())
                .set(FlashNote::getContextId, first == null ? null : first.getObjectId())
                .set(FlashNote::getContextName, first == null ? null : first.getObjectName()));
    }
}
