package com.huake.erp.system.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmContactRecord;
import com.huake.erp.crm.entity.CrmFollowupAction;
import com.huake.erp.crm.entity.CrmFollowupItem;
import com.huake.erp.crm.enums.CrmFollowupReasonTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.system.dao.CrmFollowupLedgerMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import com.huake.erp.crm.vo.CrmFollowupRecalculatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 按原成功事实计算当前分管周期的提醒，保留逆向操作所需依据。
 *
 * @author 杨海生
 * @since 2026-10-29
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class CrmFollowupLedgerService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private final CrmFollowupLedgerMapper mapper;
    private final ApplicationEventPublisher followupEventPublisher;
    private final CrmFollowupSettingsService settingsService;

    /**
     * 在订单或提前天数变更写入前，锁定组织的预警更新顺序。
     *
     * @param orgId 组织
     * @param tenantId 租户
     */
    public void lockWarningOrganization(Long orgId, Long tenantId) {
        if (mapper.lockWarningOrganization(orgId, tenantId) == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }

    /**
     * 保存订单切换前已选中的期限，保留原起点、截止及实际预警。
     *
     * @param order 本次真实订单提交
     * @param contact 是否捕获成交状态切换的未跟进周期
     */
    public void captureOrderWarnings(CrmFollowupAction order, boolean contact) {
        Integer advanceDays = settingsService.lockDeadlineDays(order.getOrgId(), order.getTenantId())
                .get(SysParamKeyEnum.CRM_DAYS_IN_ADVANCE.getParamKey());
        mapper.captureOrderWarnings(order, advanceDays, contact, new Date());
    }

    /**
     * 用生效配置更新当前周期，保留原业务起点并同步分管投影。
     *
     * @param orgId 组织
     * @param tenantId 租户
     * @param customerId 订单失效时的客户，组织改参时为空
     * @param chargeUserId 仅重算原提交人未下单时的分管关系
     * @param paramKey 变更的配置参数，订单失效时为空
     */
    public void recalculateActiveDeadlines(Long orgId, Long tenantId, Long customerId, Long chargeUserId, String paramKey) {
        log.debug("开始按生效配置重算客户期限，orgId={}, customerId={}, chargeUserId={}, paramKey={}",
                orgId, customerId, chargeUserId, paramKey);
        Map<String, Integer> days = settingsService.lockDeadlineDays(orgId, tenantId);
        boolean advanceOnly = SysParamKeyEnum.CRM_DAYS_IN_ADVANCE.getParamKey().equals(paramKey);
        List<CrmFollowupItem> periods = mapper.lockActiveDeadlineItems(orgId, tenantId, customerId, chargeUserId,
                advanceOnly ? null : paramKey);
        if (periods.isEmpty()) {
            return;
        }
        // 已恢复的周期沿用原起点，批量写入本次配置计算出的截止与预警。
        mapper.updateActiveDeadlines(periods.stream().map(CrmFollowupItem::getId).toList(), days,
                days.get(SysParamKeyEnum.CRM_DAYS_IN_ADVANCE.getParamKey()), new Date(), advanceOnly);
        mapper.updateProjection(periods.stream().map(CrmFollowupItem::getChargeUserId).distinct().toList());
        publishIndexChange(orgId, tenantId, periods.stream().map(CrmFollowupItem::getCustomerId).distinct().toList());
        log.info("已按生效配置重算客户期限，orgId={}, customerId={}, periodCount={}", orgId, customerId, periods.size());
    }

    /**
     * 失效实际登记的本次订单版本。
     *
     * @param order 锁定后读取的原订单动作
     * @return 本次是否成功失效
     */
    public boolean invalidateOrderAction(CrmFollowupAction order) {
        return mapper.invalidateOrderAction(order) == 1;
    }

    /**
     * 登记真实成功动作；批次归属同一租户和组织，动作类型一致。
     *
     * @param facts 原成功动作及业务归属
     * @return 本批实际新写入的动作
     */
    @Transactional(rollbackFor = Exception.class)
    public List<CrmFollowupAction> record(List<CrmFollowupAction> facts) {
        if (facts.isEmpty()) {
            return List.of();
        }
        CrmFollowupAction first = facts.get(0);
        log.debug("开始登记客户跟进成功事实，orgId={}, actionType={}, factCount={}", first.getOrgId(), first.getActionType(), facts.size());
        if (first.getOrgId() == null || first.getTenantId() == null
                || facts.stream().anyMatch(f -> f.getSourceId() == null || f.getEffectiveAt() == null
                || f.getActionType() == null || f.getSourceType() == null
                || f.getUserId() == null || f.getCustomerId() == null
                || !Objects.equals(first.getOrgId(), f.getOrgId())
                || !Objects.equals(first.getTenantId(), f.getTenantId()))) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        // 1. 先锁关系，再确认动作属于当前代次；强开后没有当前关系则不恢复归属。
        List<CrmChargeUser> assignments = mapper.lockAssignments(
                facts.stream().map(CrmFollowupAction::getCustomerId).distinct().toList(),
                facts.stream().map(CrmFollowupAction::getUserId).distinct().toList(), first.getOrgId(), first.getTenantId(),
                facts.stream().map(fact -> fact.getCustomerId() + ":" + fact.getUserId()).collect(Collectors.toSet()));
        Map<String, CrmChargeUser> byOwner = assignments.stream().collect(Collectors.toMap(
                r -> r.getCustomerId() + ":" + r.getUserId(), Function.identity()));
        List<CrmFollowupAction> accepted = new ArrayList<>();
        for (CrmFollowupAction fact : facts) {
            CrmChargeUser assignment = byOwner.get(fact.getCustomerId() + ":" + fact.getUserId());
            if (assignment == null || (assignment.getAssignedAt() != null
                    && fact.getEffectiveAt().before(assignment.getAssignedAt()))) {
                continue;
            }
            fact.setChargeUserId(assignment.getId());
            fact.setAssignmentVersion(Objects.requireNonNullElse(assignment.getAssignmentVersion(), 1L));
            fact.setSourceVersion(Objects.requireNonNullElse(fact.getSourceVersion(), 1L));
            fact.setCode(fact.getActionType() + ":" + fact.getSourceType() + ":"
                    + Objects.requireNonNullElse(fact.getEventId(), fact.getSourceId().toString())
                    + ":" + fact.getSourceVersion() + ":" + assignment.getId() + ":" + fact.getAssignmentVersion());
            // XML 批量插入需要预先建立每条动作的技术主键，不以事件 ID 代替主键。
            fact.setId(IdWorker.getId());
            accepted.add(fact);
        }
        // 2. 已写入的动作才需要刷新；重放时沿用首次处理结果。
        if (accepted.isEmpty()) {
            return List.of();
        }
        List<Long> ownerIds = accepted.stream().map(CrmFollowupAction::getChargeUserId).distinct().toList();
        Set<Long> acceptedOwnerIds = Set.copyOf(ownerIds);
        boolean contactAction = List.of(1, 2, 3).contains(first.getActionType());
        if (contactAction) {
            captureContactBaselines(assignments.stream().filter(assignment -> acceptedOwnerIds.contains(assignment.getId())).toList());
        }
        int insertedCount = mapper.insertActions(accepted);
        if (insertedCount == 0) {
            return List.of();
        }
        if (insertedCount < accepted.size()) {
            Set<Long> inserted = mapper.selectInsertedActionIds(accepted.stream().map(CrmFollowupAction::getId).toList());
            accepted.removeIf(action -> !inserted.contains(action.getId()));
            ownerIds = accepted.stream().map(CrmFollowupAction::getChargeUserId).distinct().toList();
        }
        if (contactAction || first.getActionType() == 5) {
            CrmFollowupReasonTypeEnum reason = contactAction ? CrmFollowupReasonTypeEnum.NO_FOLLOWUP : CrmFollowupReasonTypeEnum.NO_ORDER;
            mapper.restoreClocks(ownerIds, reason.getValue(), first.getOrgId(), first.getTenantId());
        }
        if (first.getActionType() != 5) {
            mapper.recomputeRecordItems(ownerIds, first.getActionType() == 4);
        }
        mapper.updateProjection(ownerIds);
        publishIndexChange(first.getOrgId(), first.getTenantId(), accepted.stream().map(CrmFollowupAction::getCustomerId).toList());
        log.info("客户跟进成功事实已登记，orgId={}, factCount={}, acceptedCount={}",
                first.getOrgId(), facts.size(), accepted.size());
        return accepted;
    }

    /**
     * 删除线索联系前锁定原动作的当前分管关系，旧代次不重算新归属。
     *
     * @param sourceIds 原线索联系记录主键
     * @param orgId 组织
     * @param tenantId 租户
     * @return 仍属于当前分管代次的原动作
     */
    @Transactional(rollbackFor = Exception.class)
    public List<CrmFollowupAction> prepareClueContactDeletion(List<Long> sourceIds, Long orgId, Long tenantId) {
        log.debug("线索联系删除准备开始，orgId={}, sourceCount={}", orgId, sourceIds.size());
        List<CrmFollowupAction> facts = mapper.selectClueContactActions(sourceIds, orgId);
        if (facts.isEmpty()) {
            return List.of();
        }
        // 1. 按原快照加锁，不能用线索当前关联或删除人推断归属。
        Set<String> ownerKeys = facts.stream().map(fact -> fact.getCustomerId() + ":" + fact.getUserId())
                .collect(Collectors.toSet());
        List<CrmChargeUser> assignments = mapper.lockAssignments(
                facts.stream().map(CrmFollowupAction::getCustomerId).distinct().toList(),
                facts.stream().map(CrmFollowupAction::getUserId).distinct().toList(), orgId, tenantId, ownerKeys);
        Set<String> generations = facts.stream().map(fact -> fact.getChargeUserId() + ":" + fact.getAssignmentVersion())
                .collect(Collectors.toSet());
        assignments = assignments.stream().filter(assignment -> generations.contains(
                        assignment.getId() + ":" + Objects.requireNonNullElse(assignment.getAssignmentVersion(), 1L)))
                .toList();
        // 2. 沿用客户联系删除的可证明事实补齐，不回放历史线索记录。
        if (!assignments.isEmpty()) {
            captureContactBaselines(assignments);
            mapper.importContactFacts(assignments.stream().map(CrmChargeUser::getId).toList());
        }
        Set<String> currentGenerations = assignments.stream().map(assignment ->
                assignment.getId() + ":" + Objects.requireNonNullElse(assignment.getAssignmentVersion(), 1L))
                .collect(Collectors.toSet());
        return facts.stream().filter(fact -> currentGenerations.contains(
                fact.getChargeUserId() + ":" + fact.getAssignmentVersion())).toList();
    }

    /**
     * 锁定并刷新有效跟进时钟，供原参数规则计算使用。
     *
     * @param customerIds 客户
     * @param userIds 人员；空表示全部当前人员
     * @param orgId 组织
     * @param tenantId 租户
     * @return 当前关系
     */
    @Transactional(rollbackFor = Exception.class)
    public List<CrmChargeUser> prepare(List<Long> customerIds, List<Long> userIds, Long orgId, Long tenantId) {
        return prepare(customerIds, userIds, orgId, tenantId, Set.of());
    }

    /**
     * 按精确归属组合锁定并重算，避免批量操作产生客户与人员的交叉影响。
     *
     * @param customerIds 客户范围
     * @param userIds 人员范围；空表示全部当前人员
     * @param orgId 组织
     * @param tenantId 租户
     * @param ownerKeys 精确客户与人员组合；空集合表示不额外限制
     * @return 实际重算的当前关系
     */
    @Transactional(rollbackFor = Exception.class)
    public List<CrmChargeUser> prepare(List<Long> customerIds, List<Long> userIds, Long orgId, Long tenantId,
                                       Set<String> ownerKeys) {
        return prepare(customerIds, userIds, orgId, tenantId, ownerKeys, null);
    }

    /**
     * 锁定分管关系，按期限类别恢复相应时钟及投影。
     *
     * @param customerIds 客户范围
     * @param userIds 人员范围，空表示全部当前人员
     * @param orgId 组织
     * @param tenantId 租户
     * @param ownerKeys 精确客户与人员组合
     * @param reasonType 期限类别，空表示全部
     * @return 当前分管关系
     */
    @Transactional(rollbackFor = Exception.class)
    public List<CrmChargeUser> prepare(List<Long> customerIds, List<Long> userIds, Long orgId, Long tenantId,
                                       Set<String> ownerKeys, Integer reasonType) {
        if (customerIds.isEmpty()) {
            return List.of();
        }
        List<CrmChargeUser> assignments = mapper.lockAssignments(customerIds, userIds, orgId, tenantId, ownerKeys);
        recompute(assignments, reasonType, orgId, tenantId);
        publishIndexChange(orgId, tenantId, customerIds);
        return assignments;
    }

    /**
     * 按有效动作回算来信状态，并刷新已确认分管关系的待跟进标记。
     *
     * @param assignments 当前事务中完成条件更新的分管关系
     * @param orgId 组织 ID
     * @param tenantId 租户 ID
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void recomputeIncomingMail(List<CrmChargeUser> assignments, Long orgId, Long tenantId) {
        if (assignments.isEmpty()) {
            return;
        }
        List<Long> ids = assignments.stream().map(CrmChargeUser::getId).toList();
        // 来信只新增提醒，联系和成交时钟、释放日期由对应业务动作维护。
        mapper.recomputeRecordItems(ids, true);
        mapper.updateIncomingMailProjection(ids);
        publishIndexChange(orgId, tenantId, assignments.stream().map(CrmChargeUser::getCustomerId).distinct().toList());
    }

    /**
     * 锁定订单事实对应的当前分管关系，确保之前的分管代次不会随新归属重算。
     *
     * @param order 新提交的订单或已登记的原订单事实
     * @return 匹配的当前关系，缺失或已换代时为空
     */
    @Transactional(rollbackFor = Exception.class)
    public CrmChargeUser lockOrderOwner(CrmFollowupAction order) {
        List<CrmChargeUser> assignments = mapper.lockAssignments(List.of(order.getCustomerId()), List.of(order.getUserId()),
                order.getOrgId(), order.getTenantId(), Set.of());
        if (assignments.isEmpty()) {
            return null;
        }
        CrmChargeUser assignment = assignments.get(0);
        if (order.getChargeUserId() != null) {
            return Objects.equals(order.getChargeUserId(), assignment.getId())
                    && Objects.equals(order.getAssignmentVersion(), Objects.requireNonNullElse(assignment.getAssignmentVersion(), 1L))
                    ? assignment : null;
        }
        return assignment.getAssignedAt() == null || !order.getEffectiveAt().before(assignment.getAssignedAt()) ? assignment : null;
    }

    /**
     * 用当前日程窗口刷新投影，仅清理已失去来源的旧日程标记。
     *
     * @param customerIds 受影响客户
     * @param orgId 组织
     * @param tenantId 租户
     * @param startAt 日程窗口起点
     * @param endAt 日程窗口结束边界
     */
    @Transactional(rollbackFor = Exception.class)
    public void refreshScheduleProjection(List<Long> customerIds, Long orgId, Long tenantId, Date startAt, Date endAt) {
        if (customerIds.isEmpty()) {
            return;
        }
        List<Long> ids = mapper.lockAssignments(customerIds, List.of(), orgId, tenantId, Set.of())
                .stream().map(CrmChargeUser::getId).toList();
        if (!ids.isEmpty()) {
            mapper.clearLegacyScheduleFlags(ids, startAt, endAt);
            mapper.updateProjection(ids);
        }
        publishIndexChange(orgId, tenantId, customerIds);
    }

    /**
     * 删除前只补齐该范围内可证明的联系事实，保留原记录人员归属。
     *
     * @param records 待删除的原联系记录
     * @param orgId 组织
     * @param tenantId 租户
     */
    @Transactional(rollbackFor = Exception.class)
    public void prepareContactDeletion(List<CrmContactRecord> records, Long orgId, Long tenantId) {
        if (records.isEmpty()) {
            return;
        }
        List<CrmChargeUser> assignments = mapper.lockAssignments(
                records.stream().map(CrmContactRecord::getCustomerId).distinct().toList(),
                records.stream().map(CrmContactRecord::getCreateBy).distinct().toList(), orgId, tenantId,
                records.stream().map(record -> record.getCustomerId() + ":" + record.getCreateBy()).collect(Collectors.toSet()));
        if (!assignments.isEmpty()) {
            captureContactBaselines(assignments);
            mapper.importContactFacts(assignments.stream().map(CrmChargeUser::getId).toList());
        }
    }

    /**
     * 删除联系记录时，全局显示时点和个人原始基线使用同一批来源回算。
     *
     * @param sourceIds 已删除的原联系记录主键
     * @param customerIds 原记录对应的客户
     * @param orgId 组织
     * @param tenantId 租户
     */
    @Transactional(rollbackFor = Exception.class)
    public void restoreDeletedContacts(List<Long> sourceIds, List<Long> customerIds, Long orgId, Long tenantId) {
        List<Long> baselineIds = mapper.selectContactBaselineIds(sourceIds, orgId);
        if (!baselineIds.isEmpty()) {
            mapper.invalidateContactBaselines(baselineIds);
        }
        mapper.restoreCustomerContact(sourceIds, customerIds, orgId, tenantId);
    }

    /**
     * 只保存已有的个人实际联系时点；不把计时保护起点伪造成联系成功。
     */
    private void captureContactBaselines(List<CrmChargeUser> assignments) {
        List<CrmFollowupAction> baselines = assignments.stream().filter(assignment -> assignment.getContactTime() != null
                        && (assignment.getAssignedAt() == null || !assignment.getContactTime().before(assignment.getAssignedAt())))
                .map(assignment -> {
                    CrmFollowupAction fact = new CrmFollowupAction();
                    fact.setId(IdWorker.getId());
                    fact.setCustomerId(assignment.getCustomerId());
                    fact.setUserId(assignment.getUserId());
                    fact.setChargeUserId(assignment.getId());
                    fact.setAssignmentVersion(Objects.requireNonNullElse(assignment.getAssignmentVersion(), 1L));
                    fact.setCode("CONTACT_BASELINE:" + assignment.getId() + ":" + fact.getAssignmentVersion());
                    fact.setEffectiveAt(assignment.getContactTime());
                    fact.setOrgId(assignment.getOrgId());
                    fact.setTenantId(assignment.getTenantId());
                    return fact;
                }).toList();
        if (!baselines.isEmpty()) {
            mapper.captureContactBaselines(baselines);
        }
    }

    /**
     * 使原成功动作失效；调用方在同一业务事务内重算当前客户规则。
     *
     * @param actionType 动作类型
     * @param sourceType 来源类型
     * @param sourceIds 原来源主键
     * @param orgId 组织
     * @param tenantId 租户
     */
    @Transactional(rollbackFor = Exception.class)
    public void invalidate(Integer actionType, Integer sourceType, List<Long> sourceIds, Long orgId, Long tenantId) {
        if (!sourceIds.isEmpty()) {
            mapper.invalidateActions(actionType, sourceType, sourceIds, orgId, tenantId);
        }
    }

    /**
     * 读取需要保留的原期限。完整重算前先承接仅由旧标记保存的已预警期限。
     */
    @Transactional(rollbackFor = Exception.class)
    public List<CrmFollowupItem> findRetainedDeadlines(List<CrmChargeUser> assignments, Integer reasonType, Date currentTime) {
        List<Long> ids = assignments.stream().map(CrmChargeUser::getId).toList();
        if (reasonType == null) {
            Map<Long, CrmChargeUser> byId = assignments.stream().collect(Collectors.toMap(CrmChargeUser::getId, Function.identity()));
            preserveLegacyDeadlines(ids, byId, currentTime, null);
        }
        return mapper.selectRetainedDeadlines(ids, reasonType, currentTime);
    }

    /**
     * 保存本次重算范围内选中的期限周期，并归档同范围内未选中的旧事项。
     *
     * @param rules 按原最早释放逻辑在每个分管关系、原因类别内选中的规则
     * @param assignments 当前已锁定关系
     * @param advanceDays 提前天数；缺失时不产生期限预警，但保留强开截止时间
     * @param reasonType 指定期限类别，空表示全部
     * @param retained 原期限快照
     * @param currentTime 本批次 ERP 当前时间
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveDeadlines(List<CrmChargeUser> rules, List<CrmChargeUser> assignments, Integer advanceDays,
                              Integer reasonType, List<CrmFollowupItem> retained, Date currentTime) {
        if (assignments.isEmpty()) {
            return;
        }
        // 1. 同批期限统一使用 ERP 当前时间，避免冻结周期按数据库时钟判断预警。
        log.debug("客户期限重算开始，assignmentCount={}, reasonType={}", assignments.size(), reasonType);
        Map<Long, CrmChargeUser> byId = assignments.stream().collect(Collectors.toMap(CrmChargeUser::getId, Function.identity()));
        List<CrmFollowupItem> items = new ArrayList<>();
        for (CrmChargeUser rule : rules) {
            CrmChargeUser assignment = byId.get(rule.getId());
            if (assignment != null && rule.getReleaseDate() != null) {
                CrmFollowupItem item = deadlineItem(rule, assignment, advanceDays, currentTime, false);
                if (item != null) {
                    items.add(item);
                }
            }
        }
        List<Long> ids = assignments.stream().map(CrmChargeUser::getId).toList();
        // 2. 按本次范围更新周期，再用所有有效事项汇总待跟进及强开日期。
        if (reasonType != null) {
            preserveLegacyDeadlines(ids, byId, currentTime, reasonType);
        }
        mapper.archiveDeadlineItems(ids, reasonType);
        if (!items.isEmpty()) {
            // 在同一关系锁内批量确认冻结周期，避免重复键更新子查询引用目标行。
            Set<String> frozenCodes = retained.stream().map(CrmFollowupItem::getCode)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            if (!CrmFollowupReasonTypeEnum.NO_FOLLOWUP.getValue().equals(reasonType)) {
                frozenCodes.addAll(mapper.selectFrozenOrderCycleCodes(ids));
            }
            mapper.upsertDeadlineItems(items, List.copyOf(frozenCodes), currentTime);
        }
        mapper.suppressExceptionDeadlines(ids, reasonType);
        mapper.updateProjection(ids);
        log.info("客户独立期限已重算，assignmentCount={}, ruleCount={}", ids.size(), items.size());
    }

    /**
     * 首次提交前转入仍由旧标记承载的未下单期限，保留失效回溯所需的原截止时间。
     *
     * @param assignment 已锁定的原提交人分管关系
     * @return 是否转入旧期限
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean preserveLegacyOrderDeadline(CrmChargeUser assignment) {
        return preserveLegacyDeadlines(List.of(assignment.getId()), Map.of(assignment.getId(), assignment),
                new Date(), CrmFollowupReasonTypeEnum.NO_FOLLOWUP.getValue());
    }

    /**
     * 转入仍由旧标记承载的期限，保留原截止时间和预警状态。
     */
    private boolean preserveLegacyDeadlines(List<Long> ids, Map<Long, CrmChargeUser> assignments,
                                         Date currentTime, Integer reasonType) {
        List<CrmFollowupItem> legacyItems = new ArrayList<>();
        for (CrmChargeUser rule : mapper.selectLegacyDeadlines(ids, reasonType)) {
            legacyItems.add(deadlineItem(rule, assignments.get(rule.getId()), null, currentTime, true));
        }
        if (legacyItems.isEmpty()) {
            return false;
        }
        mapper.upsertDeadlineItems(legacyItems, List.of(), currentTime);
        return true;
    }

    /**
     * 将原自然日期限转换为独立周期快照。
     */
    private CrmFollowupItem deadlineItem(CrmChargeUser rule, CrmChargeUser assignment, Integer advanceDays,
                                         Date currentTime, boolean legacy) {
        int ruleType = rule.getFollowedUpType();
        boolean order = ruleType == 2 || ruleType == 4;
        Date start = order ? rule.getCalculatedDealTime() : rule.getCalculatedContactTime();
        if (start == null && !legacy) {
            log.warn("客户期限缺少可证明的计时起点，chargeUserId={}, ruleType={}", assignment.getId(), ruleType);
            return null;
        }
        LocalDate deadlineDay = rule.getReleaseDate().toInstant().atZone(ZONE).toLocalDate();
        Date deadline = legacy ? rule.getReleaseDate() : Date.from(deadlineDay.atStartOfDay(ZONE).toInstant());
        Date warning = advanceDays == null ? null
                : Date.from(deadlineDay.minusDays(advanceDays + 1L).atStartOfDay(ZONE).toInstant());
        if (legacy) {
            // 旧标记只证明当前已预警，保留可证明的最晚预警时点，提前天数仍为空。
            warning = currentTime.before(deadline) ? currentTime : deadline;
        }
        CrmFollowupItem item = new CrmFollowupItem();
        // 批量期限行在 XML 中按周期编码关联，预生成技术主键。
        item.setId(IdWorker.getId());
        item.setChargeUserId(assignment.getId());
        item.setAssignmentVersion(Objects.requireNonNullElse(assignment.getAssignmentVersion(), 1L));
        String cycleKey = start == null ? "LEGACY" : Long.toString(start.getTime());
        item.setCode("TERM:" + assignment.getId() + ":" + item.getAssignmentVersion() + ":" + ruleType + ":" + cycleKey);
        item.setCustomerId(assignment.getCustomerId());
        item.setUserId(assignment.getUserId());
        item.setReasonType(order ? 2 : 1);
        item.setRuleType(ruleType);
        item.setCycleNo(start == null ? null : start.getTime());
        item.setCycleStartAt(start);
        item.setDeadlineAt(deadline);
        item.setWarningAt(warning);
        item.setTriggeredAt(warning == null ? deadline : warning);
        if (start != null) {
            LocalDate startDay = start.toInstant().atZone(ZONE).toLocalDate();
            item.setThresholdDays((int) ChronoUnit.DAYS.between(startDay, deadlineDay) - 1);
        }
        item.setAdvanceDays(advanceDays);
        String paramKey = switch (ruleType) {
            case 0 -> SysParamKeyEnum.CRM_FILING_OF_NEW_CUSTOMERS.getParamKey();
            case 1 -> SysParamKeyEnum.CRM_NOT_CONCLUDED_AND_NOT_FOLLOWED_UP.getParamKey();
            case 2 -> SysParamKeyEnum.CRM_NO_TRANSACTION_AND_NO_ORDER.getParamKey();
            case 3 -> SysParamKeyEnum.CRM_TRANSACTION_NOT_FOLLOWED_UP.getParamKey();
            case 4 -> SysParamKeyEnum.CRM_NO_NEW_ORDERS.getParamKey();
            default -> throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        };
        item.setParamKey(paramKey);
        item.setItemStatus(warning != null && !currentTime.before(warning) ? 1 : 0);
        item.setOrgId(assignment.getOrgId());
        item.setTenantId(assignment.getTenantId());
        return item;
    }

    /**
     * 使用同一关系锁内的完整有效事实集合重算。
     */
    private void recompute(List<CrmChargeUser> assignments, Integer reasonType, Long orgId, Long tenantId) {
        if (assignments.isEmpty()) {
            return;
        }
        List<Long> ids = assignments.stream().map(CrmChargeUser::getId).toList();
        mapper.restoreClocks(ids, reasonType, orgId, tenantId);
        if (!CrmFollowupReasonTypeEnum.NO_ORDER.getValue().equals(reasonType)) {
            mapper.recomputeRecordItems(ids, false);
        }
        mapper.updateProjection(ids);
    }
    /**
     * 发送索引范围，现有强开监听忽略仅用于同步索引的事件。
     */
    private void publishIndexChange(Long orgId, Long tenantId, List<Long> customerIds) {
        followupEventPublisher.publishEvent(new CrmFollowupRecalculatedEvent(
                customerIds, List.of(), orgId, tenantId, Set.of(), false, null));
    }
}
