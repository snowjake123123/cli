package com.huake.erp.co.listener;

import com.huake.erp.co.dao.CoConferenceMgtMapper;
import com.huake.erp.co.dao.CoPlanManageMapper;
import com.huake.erp.co.dao.CoTaskManageMapper;
import com.huake.erp.co.entity.CoConferenceBaseInfo;
import com.huake.erp.co.entity.CoPlanManage;
import com.huake.erp.co.entity.CoPlanParticipants;
import com.huake.erp.co.entity.CoTaskManage;
import com.huake.erp.co.entity.CoTaskParticipant;
import com.huake.erp.co.enums.CoRelationTypeEnum;
import com.huake.erp.co.event.CoCollaborativeUnbindEvent;
import com.huake.erp.co.service.CoPlanParticipantsService;
import com.huake.erp.co.service.CoTaskParticipantService;
import com.huake.erp.i18n.util.CommonI18nParamUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.ParticipantTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import javax.annotation.Resource;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 协同关联解除后通知被解除对象的负责人。
 *
 * @author Codex
 * @since 2026-07-23
 */
@Slf4j
@Component
public class CoCollaborativeUnbindMessageListener {

    @Resource
    private CoPlanManageMapper planManageMapper;
    @Resource
    private CoTaskManageMapper taskManageMapper;
    @Resource
    private CoConferenceMgtMapper conferenceMgtMapper;
    @Resource
    private CoPlanParticipantsService planParticipantsService;
    @Resource
    private CoTaskParticipantService taskParticipantService;

    /**
     * 关系删除提交成功后再发送消息，避免删除事务回滚时产生误通知。
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleCoCollaborativeUnbind(CoCollaborativeUnbindEvent event) {
        if (event == null) {
            return;
        }
        try {
            sendUnbindMessage(event);
        } catch (Exception e) {
            log.error("协同关联解除消息发送失败: objectId={}, objectType={}, relationId={}, relationType={}",
                    event.getObjectId(), event.getObjectType(), event.getRelationId(), event.getRelationType(), e);
        }
    }

    private void sendUnbindMessage(CoCollaborativeUnbindEvent event) {
        CollaborativeObject source = getCollaborativeObject(event.getObjectId(), event.getObjectType());
        CollaborativeObject target = getCollaborativeObject(event.getRelationId(), event.getRelationType());
        if (source == null || target == null) {
            return;
        }
        if (target.getTenantId() == null || target.getOrgId() == null) {
            return;
        }

        // 计划、任务的负责人由 MAIN 参与人定义，会议负责人由主持人定义。
        Set<Long> recipientIds = getResponsibleUserIds(target);
        // 操作人可能同时是负责人，解绑操作不再给本人发送重复通知。
        recipientIds.remove(event.getOperatorId());
        if (recipientIds.isEmpty()) {
            return;
        }

        MessagePushParam pushParam = new MessagePushParam(recipientIds, target.getTenantId(), target.getOrgId());
        pushParam.setBodyParam(new MessageBodyParam(new Object[]{
                Objects.toString(event.getOperatorName(), ""),
                source.getTypeNameI18nParam(), source.getCode(),
                target.getTypeNameI18nParam(), target.getCode()
        }));
        pushParam.setMessageJumpParamVos(List.of(new MessageJumpParamVo(target.getId(), target.getBillType().getValue(),
                target.getCode(), target.getCreateBy())));
        MessagePushUtil.asyncPushMessage(target.getMessageKey(), pushParam);
    }

    private Set<Long> getResponsibleUserIds(CollaborativeObject target) {
        if (CoRelationTypeEnum.PLAN.getVal().equals(target.getType())) {
            return planParticipantsService.selectListByPlanIds(List.of(target.getId()), ParticipantTypeEnum.MAIN.getValue(),
                            target.getOrgId()).stream()
                    .map(CoPlanParticipants::getUserId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        }
        if (CoRelationTypeEnum.TASK.getVal().equals(target.getType())) {
            return taskParticipantService.selectListByTaskIds(List.of(target.getId()), ParticipantTypeEnum.MAIN.getValue(),
                            target.getOrgId()).stream()
                    .map(CoTaskParticipant::getUserId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        }
        if (CoRelationTypeEnum.MEETING.getVal().equals(target.getType())) {
            Set<Long> moderatorIds = new LinkedHashSet<>();
            if (target.getModeratorId() != null) {
                moderatorIds.add(target.getModeratorId());
            }
            return moderatorIds;
        }
        // 其他协同对象只删除关系，不发送解绑通知。
        return new LinkedHashSet<>();
    }

    private CollaborativeObject getCollaborativeObject(Long id, Integer type) {
        if (id == null || type == null) {
            return null;
        }
        if (CoRelationTypeEnum.PLAN.getVal().equals(type)) {
            CoPlanManage plan = planManageMapper.selectById(id);
            if (plan == null) {
                return null;
            }
            return new CollaborativeObject(type, plan.getPlanId(), plan.getPlanCode(), plan.getTitle(), plan.getTenantId(),
                    plan.getOrgId(), plan.getCreateBy(), null, getRelationTypeI18nParam(CoRelationTypeEnum.PLAN),
                    BizSourceBillTypeEnum.PLAN_MANAGE, MessageKeyEnum.CO_PLAN_UNBIND_MSG);
        }
        if (CoRelationTypeEnum.TASK.getVal().equals(type)) {
            CoTaskManage task = taskManageMapper.getTaskById(id);
            if (task == null) {
                return null;
            }
            return new CollaborativeObject(type, task.getTaskId(), task.getTaskCode(), task.getTitle(), task.getTenantId(),
                    task.getOrgId(), task.getCreateBy(), null, getRelationTypeI18nParam(CoRelationTypeEnum.TASK),
                    BizSourceBillTypeEnum.TASK, MessageKeyEnum.CO_TASK_UNBIND_MSG);
        }
        if (CoRelationTypeEnum.MEETING.getVal().equals(type)) {
            CoConferenceBaseInfo conference = conferenceMgtMapper.selectById(id);
            if (conference == null) {
                return null;
            }
            return new CollaborativeObject(type, conference.getId(), conference.getCode(), conference.getConferenceTheme(),
                    conference.getTenantId(), conference.getOrgId(), conference.getCreateBy(), conference.getModeratorId(),
                    getRelationTypeI18nParam(CoRelationTypeEnum.MEETING), BizSourceBillTypeEnum.CONFERENCE,
                    MessageKeyEnum.CO_CONFERENCE_UNBIND_MSG);
        }
        return null;
    }

    /**
     * 保留国际化占位符，由消息服务生成各语言版本，接收人读取时按其账号语言选择内容。
     */
    private String getRelationTypeI18nParam(CoRelationTypeEnum relationType) {
        return CommonI18nParamUtil.getCurlyBracesParam(relationType.getI18nKey());
    }

    @Getter
    @AllArgsConstructor
    private static class CollaborativeObject {

        private final Integer type;
        private final Long id;
        private final String code;
        private final String name;
        private final Long tenantId;
        private final Long orgId;
        private final Long createBy;
        private final Long moderatorId;
        private final String typeNameI18nParam;
        private final BizSourceBillTypeEnum billType;
        private final MessageKeyEnum messageKey;
    }
}
