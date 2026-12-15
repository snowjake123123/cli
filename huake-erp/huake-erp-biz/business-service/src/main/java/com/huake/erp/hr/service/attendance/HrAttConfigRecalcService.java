package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.api.message.BusinessMessage;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.transaction.entity.OutboxMessage;
import com.huake.erp.common.transaction.message.OutboxMessageResult;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.common.transaction.util.OutboxMessageUtil;
import com.huake.erp.hr.dao.attendance.HrAttDayResultMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupVersionMapper;
import com.huake.erp.hr.entity.HrEmployeeJobHistory;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfigRecalcMessage;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 仅为配置生效登记人员日目标和Outbox，不接管申请、补卡或打卡事件。
 *
 * @author lwk
 * @since 2026-10-15
 */
@Slf4j
@Service
public class HrAttConfigRecalcService {

    @Resource
    private HrAttDayConfigService dayConfigService;
    @Resource
    private HrAttDayResultMapper resultMapper;
    @Resource
    private HrAttGroupVersionMapper versionMapper;
    @Resource
    private HrAttGroupScopeService scopeService;
    @Resource
    private HrAttScopeFallbackService fallbackService;
    @Resource
    private OutboxService outboxService;
    @Resource
    private HrAttDayCalcService dayCalcService;
    @Resource
    private HrAttGroupVersionStore versionStore;
    @Resource
    private HrAttDayConfigPreviewService previewService;

    /**
     * 新快照与目标/任务登记必须处于同一配置事务。
     *
     * @param operator 操作人
     * @param day      生效业务日
     * @param changed  本次实际变化的快照
     * @param reason   日志来源
     */
    @Transactional(rollbackFor = Exception.class)
    public void publish(SimpleUserInfo operator, LocalDate day, List<HrAttGroupVersion> changed, String reason) {
        publishTargets(operator, day, changed, reason);
    }

    /**
     * 共享计算规则变化只刷新该日实际成员，不用快照旧范围重新抢人。
     *
     * @param operator 操作人
     * @param day      生效日
     * @param changed  实际变化的快照
     * @param reason   日志来源
     */
    @Transactional(rollbackFor = Exception.class)
    public void publishRules(SimpleUserInfo operator, LocalDate day, List<HrAttGroupVersion> changed, String reason) {
        publishTargets(operator, day, changed, reason);
    }

    private void publishTargets(SimpleUserInfo operator, LocalDate day, List<HrAttGroupVersion> changed,
                                String reason) {
        if (changed.isEmpty()) {
            return;
        }
        List<Long> groups = changed.stream().map(HrAttGroupVersion::getGroupId).distinct().toList();
        List<HrAttDayResult> before = resultMapper.selectTargetMembers(operator.getOrgId(), day, groups);
        Map<Long, Long> targets = new LinkedHashMap<>();
        versionStore.load(operator.getOrgId(), changed.stream().map(HrAttGroupVersion::getId).toList()).values()
                .forEach(snapshot -> snapshot.getScopeItems().forEach(item -> targets.put(item.getUserId(), null)));
        register(operator, day, targets, before, groups, reason);
    }

    /**
     * 删除组的人员回落也登记明确目标，无组为NULL。
     *
     * @param operator 操作人
     * @param day      业务日期
     * @param groupIds 已删除的稳定组ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void removeGroups(SimpleUserInfo operator, LocalDate day, Collection<Long> groupIds) {
        List<HrAttDayResult> before = resultMapper.selectTargetMembers(operator.getOrgId(), day, groupIds);
        register(operator, day, new LinkedHashMap<>(), before, groupIds, "考勤组删除回落");
        LocalDate tomorrow = HrAttBusinessDate.of(new Date()).plusDays(1);
        if (day.isBefore(tomorrow)) {
            List<HrAttDayResult> future = resultMapper.selectTargetMembers(operator.getOrgId(), tomorrow, groupIds);
            register(operator, tomorrow, new LinkedHashMap<>(), future, groupIds, "考勤组删除次日回落");
        }
    }

    private void register(SimpleUserInfo simpleUserInfo, LocalDate day, Map<Long, Long> targets,
                          List<HrAttDayResult> before, Collection<Long> changedGroups, String reason) {
        before.forEach(row -> targets.putIfAbsent(row.getUserId(), null));
        if (targets.isEmpty()) {
            return;
        }
        Map<Long, HrAttPunchDayContext> contexts = previewService.resolve(simpleUserInfo.getOrgId(), targets.keySet(), day);
        dayCalcService.preloadPersonnelDates(simpleUserInfo.getTenantId(), simpleUserInfo.getOrgId(), HrAttBusinessDate.startOfDay(day), contexts.values());
        contexts.forEach((id, context) -> {
            targets.put(id, context.getGroupVersionId());
        });
        Map<Long, HrAttGroupVersion> versions = versionMapper.selectApplicableForOrg(simpleUserInfo.getOrgId(), day).stream()
                .collect(Collectors.toMap(HrAttGroupVersion::getGroupId, Function.identity()));
        List<Long> users = dayConfigService.register(simpleUserInfo, day, targets, contexts);
        Map<Long, List<Long>> byTarget = new LinkedHashMap<>();
        users.forEach(id -> byTarget.computeIfAbsent(targets.get(id), key -> new ArrayList<>()).add(id));
        Map<Long, HrAttGroupVersion> byId = versions.values().stream()
                .collect(Collectors.toMap(HrAttGroupVersion::getId, Function.identity()));
        List<OutboxMessage> messages = new ArrayList<>();
        byTarget.forEach((id, targetMembers) -> {
            HrAttGroupVersion version = id == null ? null : byId.get(id);
            // 人员摘要随消息冻结后按200人分批，避免大组使单条MQ消息无限膨胀。
            for (List<Long> members : CollUtil.split(targetMembers, 200)) {
                HrAttConfigRecalcMessage payload = message(simpleUserInfo, day, version, members, reason);
                Map<Long, HrAttScopeOwnerVo> registeredOwners = new HashMap<>();
                Map<Long, HrEmployeeJobHistory> registeredDates = new HashMap<>();
                Map<Long, Boolean> registeredEligibility = new HashMap<>();
                for (Long member : members) {
                    HrAttPunchDayContext context = contexts.get(member);
                    if (context != null) {
                        registeredOwners.put(member, context.getOwner());
                        registeredEligibility.put(member, context.getPersonnelEligible());
                        if (context.isPersonnelDatesLoaded()) {
                            HrEmployeeJobHistory dates = new HrEmployeeJobHistory();
                            dates.setEntryDate(context.getPersonnelEntryDate());
                            dates.setLeaveDate(context.getPersonnelLeaveDate());
                            registeredDates.put(member, dates);
                        }
                    }
                }
                payload.setOwners(registeredOwners);
                payload.setPersonnelDates(registeredDates);
                payload.setPersonnelEligibility(registeredEligibility);
                OutboxMessage outbox = OutboxMessageUtil.create(payload, BusinessMessage.attendanceConfigRecalc());
                outbox.setBusinessKey(payload.getEventKey());
                outbox.setUserInfo(JSON.toJSONString(simpleUserInfo));
                messages.add(outbox);
            }
        });
        if (!messages.isEmpty()) {
            List<OutboxMessageResult> sent = outboxService.sendMessages(messages);
            List<OutboxMessageResult> failed = sent.stream().filter(value -> !value.isSuccess()).toList();
            if (sent.size() != messages.size() || !failed.isEmpty()) {
                log.error("考勤配置重算登记失败，orgId={}，day={}，应登记={}，已登记={}，失败明细={}",
                        simpleUserInfo.getOrgId(), day, messages.size(), sent.size(),
                        failed.stream().map(OutboxMessageResult::getErrorMessage).toList());
                throw new ServiceException(HrErrorCode.HR_ATT_GROUP_SAVE_FAILED);
            }
        }
        log.info("登记配置重算，orgId={}, day={}, users={}, messages={}", simpleUserInfo.getOrgId(), day, users.size(), messages.size());
    }

    private HrAttConfigRecalcMessage message(SimpleUserInfo operator, LocalDate day, HrAttGroupVersion version,
                                             List<Long> users, String reason) {
        HrAttConfigRecalcMessage message = new HrAttConfigRecalcMessage();
        message.setTenantId(operator.getTenantId());
        message.setOrgId(operator.getOrgId());
        message.setBusinessDate(HrAttBusinessDate.text(day));
        message.setUserIds(users);
        message.setReason(reason);
        if (version != null) {
            message.setGroupId(version.getGroupId());
            message.setGroupVersionId(version.getId());
            message.setGroupVersionNo(version.getGroupVersionNo());
            message.setChangeId(version.getGroupId());
        }
        // 日历变化不改变组版本；每次业务动作使用独立事件键，MQ重试仍复用已登记的同一消息。
        message.setEventKey("att-config:" + IdWorker.getId() + ":" + operator.getOrgId() + ":" + day + ":"
                + message.getGroupVersionId() + ":" + message.getGroupVersionNo());
        return message;
    }

    /**
     * 普通MQ按员工业务日分别处理；首次部分失败只登记失败人员专用消息，不整批重投。
     *
     * @param message 已验证安全上下文的配置消息
     */
    public void consume(HrAttConfigRecalcMessage message) {
        if (message == null || message.getTenantId() == null || message.getOrgId() == null
                || message.getUserIds() == null || message.getUserIds().isEmpty()
                || message.getUserIds().stream().anyMatch(Objects::isNull)
                || HrAttBusinessDate.parse(message.getBusinessDate()) == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        List<Long> failedUsers = new ArrayList<>();
        for (Long userId : message.getUserIds().stream().distinct().sorted().toList()) {
            SimpleUserInfo user = HrAttDayCalcService.buildUser(message.getTenantId(), message.getOrgId(), userId);
            try {
                dayCalcService.recalculateConfig(user, message);
            } catch (RuntimeException exception) {
                failedUsers.add(userId);
                log.warn("配置计算单人失败，继续同批其他人员，orgId={}, day={}, userId={}",
                        message.getOrgId(), message.getBusinessDate(), userId, exception);
            }
        }
        if (failedUsers.isEmpty()) {
            return;
        }
        if (Boolean.TRUE.equals(message.getFailedUserRetry())) {
            // 失败专用消息由原MQ退避重试，不再派生下一跳消息
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONCURRENT);
        }
        SpringUtil.getBean(HrAttConfigRecalcService.class).enqueueFailedRetry(message, failedUsers);
    }

    /**
     * 在独立事务中登记失败人员专用重试；登记失败时原消息继续失败重试，避免丢失补偿。
     *
     * @param source      原配置重算消息
     * @param failedUsers 原消息中实际失败的人员
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void enqueueFailedRetry(HrAttConfigRecalcMessage source, List<Long> failedUsers) {
        HrAttConfigRecalcMessage retry = BeanUtil.copyProperties(source, HrAttConfigRecalcMessage.class);
        retry.setUserIds(List.copyOf(failedUsers));
        retry.setOwners(failedValues(source.getOwners(), failedUsers));
        retry.setPersonnelDates(failedValues(source.getPersonnelDates(), failedUsers));
        retry.setPersonnelEligibility(failedValues(source.getPersonnelEligibility(), failedUsers));
        retry.setFailedUserRetry(true);
        // 新消息使用独立事件键并保留原事件链路；同一失败专用消息的MQ重试不再生成新事件
        retry.setEventKey(source.getEventKey() + ":failed:" + IdWorker.getId());
        OutboxMessage outbox = OutboxMessageUtil.create(retry, BusinessMessage.attendanceConfigRecalc());
        outbox.setBusinessKey(retry.getEventKey());
        outbox.setUserInfo(JSON.toJSONString(SecurityUtil.getSimpleUser()));
        List<OutboxMessageResult> sent = outboxService.sendMessages(List.of(outbox));
        if (sent == null || sent.size() != 1 || sent.get(0) == null || !sent.get(0).isSuccess()) {
            log.error("配置重算失败人员重试登记失败，orgId={}, day={}, users={}",
                    source.getOrgId(), source.getBusinessDate(), failedUsers.size());
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONCURRENT);
        }
        log.warn("配置重算部分失败，已只登记失败人员重试，orgId={}, day={}, originalUsers={}, retryUsers={}",
                source.getOrgId(), source.getBusinessDate(), source.getUserIds().size(), failedUsers.size());
    }

    /**
     * 从原消息冻结资料中保留失败人员项；containsKey用于保留已登记但值为空的可信空状态。
     *
     * @param source      原消息冻结资料
     * @param failedUsers 失败人员
     * @return 失败人员对应的冻结资料，原资料为空时返回null
     */
    private <T> Map<Long, T> failedValues(Map<Long, T> source, List<Long> failedUsers) {
        if (source == null) {
            return null;
        }
        Map<Long, T> result = new HashMap<>();
        for (Long userId : failedUsers) {
            if (source.containsKey(userId)) {
                result.put(userId, source.get(userId));
            }
        }
        return result;
    }
}
