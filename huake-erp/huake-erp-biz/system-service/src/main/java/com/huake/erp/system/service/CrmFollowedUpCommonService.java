package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.IService;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.common.tools.annotation.CrmWriteEs;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmChargeUser;
import com.huake.erp.crm.entity.CrmContactRecord;
import com.huake.erp.bo.entity.BoClueContactRecords;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmFollowupAction;
import com.huake.erp.crm.entity.CrmFollowupItem;
import com.huake.erp.crm.entity.CrmMailRelation;
import com.huake.erp.crm.entity.CrmUserCustomerExceptionSetting;
import com.huake.erp.crm.enums.CrmFollowupReasonTypeEnum;
import com.huake.erp.crm.enums.CustomerDealStatusEnum;
import com.huake.erp.crm.enums.FollowedUpCustomerEnum;
import com.huake.erp.crm.vo.CrmFollowupRecalculatedEvent;
import com.huake.erp.crm.vo.req.CrmGuidingSuggestionReqVo;
import com.huake.erp.i18n.constant.crm.I18nCrmConstant;
import com.huake.erp.i18n.constant.crm.I18nCrmParamsConstant;
import com.huake.erp.i18n.util.business.CrmI18nParamUtil;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.CrmOperateEsTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.vo.mail.MailFollowedVo;
import com.huake.erp.model.system.vo.resp.CrmFollowupScheduleSourceVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.api.vo.MailFollowupActionReqVo;
import com.huake.erp.system.dao.CrmFollowedUpCommonMapper;
import com.huake.erp.system.dao.CrmFollowupItemMapper;
import com.huake.erp.system.dao.CrmFollowupLedgerMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.DateUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 客户待跟进公共服务类
 *
 * @author heyangyang
 * @since 2023-08-05
 */
@Service
@Slf4j
public class CrmFollowedUpCommonService {

    private static final ZoneId FOLLOWUP_ZONE = ZoneId.of("Asia/Shanghai");

    @Resource
    private ApplicationEventPublisher eventPublisher;
    @Resource
    private CrmFollowupLedgerMapper crmFollowupLedgerMapper;

    /**
     * 在消费事务内登记邮件原成功事实，提交成功后消费者才能确认消息。
     *
     * @param request 邮件服务持久化的原业务事实
     */
    @Transactional(rollbackFor = Exception.class)
    public void handlerMailFollowupAction(MailFollowupActionReqVo request) {
        if (request == null || request.getOrgId() == null || request.getTenantId() == null
                || request.getUserId() == null || request.getEffectiveAt() == null
                || request.getActionType() == null || !List.of(0, 3, 4).contains(request.getActionType())
                || CollUtil.isEmpty(request.getMailFollowedVos())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        HuakeSecurityContextHolder.setContext(SecurityUserInfo.build(request.getTenantId(), request.getOrgId(), request.getUserId()));
        try {
            List<MailFollowedVo> sources = request.getMailFollowedVos();
            if (sources.stream().anyMatch(source -> source == null || source.getMailId() == null)) {
                throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            if (request.getActionType() == 0) {
                List<Long> customers = crmFollowupLedgerMapper.selectMailSourceCustomers(sources, request.getOrgId());
                crmFollowupLedgerMapper.invalidateMailSources(sources, request.getOrgId(), request.getTenantId());
                crmFollowupLedgerMapper.invalidateMailItems(sources, request.getOrgId(), request.getTenantId());
                crmFollowupLedgerService.prepare(customers, List.of(), request.getOrgId(), request.getTenantId());
                return;
            }
            // 1. 按原业务事实识别客户和来源。
            log.debug("开始登记邮件跟进，orgId={}, actionType={}, sourceCount={}",
                    request.getOrgId(), request.getActionType(), sources.size());
            Set<String> addresses = sources.stream().map(MailFollowedVo::getMail).filter(StringUtils::isNotBlank)
                    .map(address -> address.toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
            Map<String, Set<Long>> customersByEmail = new HashMap<>();
            if (!addresses.isEmpty()) {
                sysContactService.findByEmail(ModuleConstants.CUSTOMER, request.getOrgId(), addresses)
                        .forEach((address, ids) -> customersByEmail.computeIfAbsent(address.toLowerCase(Locale.ROOT),
                                key -> new LinkedHashSet<>()).addAll(ids));
            }
            List<Long> originalCustomers = request.getOriginMailId() == null ? List.of()
                    : crmFollowupLedgerMapper.selectMailCustomers(request.getOriginMailId(),
                    Objects.requireNonNullElse(request.getOriginDispenseType(), 0), request.getOrgId());
            Map<String, List<CrmFollowupItem>> sourceCustomers = request.getActionType() == 4
                    ? crmFollowupLedgerMapper.selectMailSourceRelations(sources, request.getOrgId()).stream()
                    .collect(Collectors.groupingBy(item -> item.getSourceId() + ":" + item.getSourceSubId())) : Map.of();
            if (!originalCustomers.isEmpty()) {
                addresses.forEach(address -> customersByEmail.put(address, new LinkedHashSet<>(originalCustomers)));
            }
            List<CrmFollowupAction> actions = new ArrayList<>();
            for (MailFollowedVo source : sources) {
                Set<Long> customerIds = !originalCustomers.isEmpty() ? new LinkedHashSet<>(originalCustomers)
                        : customersByEmail.getOrDefault(StringUtils.lowerCase(source.getMail(), Locale.ROOT), Set.of());
                List<CrmFollowupItem> knownSources = sourceCustomers.getOrDefault(source.getMailId() + ":"
                        + Objects.requireNonNullElse(source.getDispenseType(), 0), List.of());
                if (!knownSources.isEmpty()) {
                    customerIds = knownSources.stream().map(CrmFollowupItem::getCustomerId).collect(Collectors.toSet());
                }
                for (Long customerId : customerIds) {
                    CrmFollowupAction action = new CrmFollowupAction();
                    action.setCustomerId(customerId);
                    action.setUserId(request.getUserId());
                    action.setOperatorId(request.getUserId());
                    action.setActionType(request.getActionType());
                    action.setSourceType(3);
                    action.setSourceId(source.getMailId());
                    action.setSourceVersion(Objects.requireNonNullElse(request.getSourceVersion(), 1L));
                    action.setEffectiveAt(request.getEffectiveAt());
                    action.setOrgId(request.getOrgId());
                    action.setTenantId(request.getTenantId());
                    actions.add(action);
                }
            }
            // 2. 登记本轮邮件动作。标已处理由台账解除来信，发信成功再重算未跟进期限。
            List<CrmFollowupAction> accepted = crmFollowupLedgerService.record(actions);
            List<Long> customers = actions.stream().map(CrmFollowupAction::getCustomerId).distinct().toList();
            if (request.getActionType() == 3 && !customers.isEmpty()) {
                updateCustomerContactTime(customers, request.getEffectiveAt());
                buildAndSaveCrmMailRelation(sources, customersByEmail, request.getOrgId(), request.getTenantId());
                if (request.getAggregateMailId() != null) {
                    List<MailFollowedVo> aggregateSources = sources.stream().map(source -> {
                        MailFollowedVo aggregate = BeanUtil.copyProperties(source, MailFollowedVo.class);
                        aggregate.setMailId(request.getAggregateMailId());
                        return aggregate;
                    }).toList();
                    buildAndSaveCrmMailRelation(aggregateSources, customersByEmail, request.getOrgId(), request.getTenantId());
                }
                // 未下单继续沿用当前周期，由订单和日常期限重算处理。
                recalculateContactDeadlines(accepted);
            }
            log.debug("邮件跟进处理完成，orgId={}, actionType={}, customerCount={}",
                    request.getOrgId(), request.getActionType(), customers.size());
        } finally {
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
        }
    }

    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private SysContactService sysContactService;
    @Resource
    private CrmFollowedUpCommonMapper crmFollowedUpCommonMapper;
    @Resource
    private CrmFollowupItemMapper crmFollowupItemMapper;
    @Resource
    private CrmFollowupLedgerService crmFollowupLedgerService;
    @Resource
    @Lazy
    private SysParamSettingService sysParamSettingService;
    @Value("${huake.elasticsearch.enabled:false}")
    private boolean esEnabled;
    IService crmCustomerEsService = SpringUtil.getBean("crmCustomerEsService");
    @Resource
    private IService crmMailRelationService = SpringUtil.getBean("crmMailRelationService");

    /**
     * 发送邮件客户联系时间处理
     *
     * @param orgId                  组织id
     * @param tenantId               租户id
     * @param userId                 发送用户id
     * @param receiveMailFollowedVos 收件邮箱
     * @param ccMailFollowedVos      抄送人邮箱
     * @param sendDate               发送邮件时间
     */
    @Transactional(rollbackFor = Exception.class)
    public void handlerSendEmailCrmContactTime(Long orgId, Long tenantId, Long userId,
                                               List<MailFollowedVo> receiveMailFollowedVos,
                                               List<MailFollowedVo> ccMailFollowedVos, Date sendDate) {
        List<MailFollowedVo> sources = new ArrayList<>();
        if (receiveMailFollowedVos != null) {
            sources.addAll(receiveMailFollowedVos);
        }
        if (ccMailFollowedVos != null) {
            sources.addAll(ccMailFollowedVos);
        }
        if (sources.isEmpty()) {
            return;
        }
        MailFollowupActionReqVo request = new MailFollowupActionReqVo();
        request.setOrgId(orgId);
        request.setTenantId(tenantId);
        request.setUserId(userId);
        request.setActionType(3);
        request.setEffectiveAt(sendDate);
        request.setSourceVersion(1L);
        request.setMailFollowedVos(sources);
        handlerMailFollowupAction(request);
    }

    /**
     * 邮件已处理 会将客户从待跟进里面移出去
     *
     * @param user               用户信息
     * @param recipientEmailList 发件邮箱集合
     */
    public void handlerProcessedMail(SecurityUserInfo user, Set<String> recipientEmailList) {
        // 旧消息没有来源身份和原成功时间，不能用消费时间清除新一轮提醒；新入口已改为可靠事实消息。
        log.warn("忽略无法证明轮次的旧标处理消息，orgId={}, userId={}, addressCount={}",
                user.getOrgId(), user.getUserId(), recipientEmailList == null ? 0 : recipientEmailList.size());
    }

    /**
     * 处理接收邮件 将客户对应的当前账号进入到待跟进处理
     *
     * @param orgId           组织id
     * @param tenantId        租户 ID
     * @param userIds         接收账号用户 ID
     * @param mailFollowedVos 发件邮箱
     * @param isRelationCrm 是否需要新增邮件与客户的关联关系
     */
    @Transactional(rollbackFor = Exception.class)
    public void handlerReceiveMailCrmContactTime(Long orgId, Long tenantId, List<Long> userIds, List<MailFollowedVo> mailFollowedVos, boolean isRelationCrm) {
        if (CollUtil.isEmpty(mailFollowedVos)) {
            return;
        }
        List<MailFollowedVo> mailEvents = mailFollowedVos.stream()
                .filter(Objects::nonNull)
                .filter(mail -> StringUtils.isNotBlank(mail.getMail()))
                .toList();
        List<Long> ownerIds = CollUtil.emptyIfNull(userIds).stream()
                .filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(mailEvents) || (CollUtil.isEmpty(ownerIds) && !isRelationCrm)) {
            return;
        }
        Set<String> recipientEmailList = mailEvents.stream()
                .map(mail -> mail.getMail().toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        log.info("客户待跟进收到来信事件，orgId={}, tenantId={}, ownerCount={}, mailCount={}",
                orgId, tenantId, ownerIds.size(), mailEvents.size());

        // 同步处理并在当前本地事务内提交事项，消息消费者只在事务完成后确认成功。
        SecurityUserInfo previousUser = HuakeSecurityContextHolder.getContext();
        HuakeSecurityContextHolder.setContext(SecurityUserInfo.build(tenantId, orgId));
        try {
            // 1. 按发件邮箱匹配客户。
            Map<String, Set<Long>> mailToCustomerIdMap = sysContactService.findByEmail(
                    ModuleConstants.CUSTOMER, orgId, recipientEmailList);
            if (CollUtil.isEmpty(mailToCustomerIdMap)) {
                return;
            }
            Map<String, Set<Long>> customerIdsByEmail = new HashMap<>();
            mailToCustomerIdMap.forEach((email, customerIds) -> {
                if (email != null && CollUtil.isNotEmpty(customerIds)) {
                    customerIdsByEmail.put(email.toLowerCase(Locale.ROOT), customerIds);
                }
            });
            // 2. 先确认分管并写台账，再保存邮件关联，与回复邮件的写入顺序一致。
            int inserted = recordIncomingMailFollowup(orgId, tenantId, ownerIds, mailEvents, customerIdsByEmail, isRelationCrm);
            if (isRelationCrm) {
                buildAndSaveCrmMailRelation(mailEvents, customerIdsByEmail, orgId, tenantId);
            }
            log.info("客户待跟进来信原因登记完成，orgId={}, tenantId={}, itemCount={}", orgId, tenantId, inserted);
        } finally {
            if (previousUser == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previousUser);
            }
        }
    }

    /**
     * 仅对当前事务确认的有效分管关系登记来信并回算待跟进状态。
     */
    private int recordIncomingMailFollowup(Long orgId, Long tenantId, List<Long> ownerIds, List<MailFollowedVo> mailEvents,
                                            Map<String, Set<Long>> customerIdsByEmail, boolean isRelationCrm) {
        if (ownerIds.isEmpty()) {
            return 0;
        }
        List<Long> customerIds = customerIdsByEmail.values().stream()
                .flatMap(Set::stream).filter(Objects::nonNull).distinct().toList();
        if (customerIds.isEmpty()) {
            return 0;
        }
        List<CrmChargeUser> candidates = crmFollowupItemMapper.selectCurrentMailAssignments(tenantId, orgId, customerIds, ownerIds);
        if (candidates.isEmpty()) {
            return 0;
        }
        // 强开或换代已提交的关系更新为 0 行，同批其他关系仍可正常登记。
        List<CrmChargeUser> confirmed = crmFollowupItemMapper.confirmMailAssignments(candidates.stream()
                .sorted(Comparator.comparing(CrmChargeUser::getId)).toList());
        if (confirmed.size() != candidates.size()) {
            log.debug("跳过已失效的来信分管关系，orgId={}, tenantId={}, count={}",
                    orgId, tenantId, candidates.size() - confirmed.size());
        }
        if (confirmed.isEmpty()) {
            return 0;
        }
        Map<Long, List<CrmChargeUser>> assignmentsByCustomer = confirmed.stream()
                .collect(Collectors.groupingBy(CrmChargeUser::getCustomerId));
        List<CrmFollowupItem> items = buildIncomingMailItems(
                mailEvents, customerIdsByEmail, assignmentsByCustomer, ownerIds, isRelationCrm);
        int inserted = items.isEmpty() ? 0 : crmFollowupItemMapper.insertBatchIgnore(items);
        crmFollowupLedgerService.recomputeIncomingMail(confirmed, orgId, tenantId);
        return inserted;
    }

    private List<CrmFollowupItem> buildIncomingMailItems(
            List<MailFollowedVo> mailEvents,
            Map<String, Set<Long>> customerIdsByEmail,
            Map<Long, List<CrmChargeUser>> assignmentsByCustomer,
            List<Long> requestOwnerIds,
            boolean isRelationCrm) {
        List<CrmFollowupItem> items = new ArrayList<>();
        int missingReceivedAt = 0;
        for (MailFollowedVo mail : mailEvents) {
            if (mail.getMailId() == null || mail.getReceivedDate() == null) {
                missingReceivedAt++;
                continue;
            }
            Set<Long> customerIds = customerIdsByEmail.get(mail.getMail().toLowerCase(Locale.ROOT));
            if (CollUtil.isEmpty(customerIds)) {
                continue;
            }
            Long dispenseType = mail.getDispenseType() == null
                    ? (isRelationCrm ? 0L : 3L) : mail.getDispenseType().longValue();
            if (dispenseType < 0 || dispenseType > 3) {
                log.warn("跳过不支持详情类型的来信提醒，mailId={}, dispenseType={}",
                        mail.getMailId(), dispenseType);
                continue;
            }
            List<Long> eventOwnerIds = mail.getOwnerUserId() == null
                    ? (isRelationCrm ? requestOwnerIds : Collections.emptyList())
                    : (requestOwnerIds.contains(mail.getOwnerUserId())
                    ? Collections.singletonList(mail.getOwnerUserId()) : Collections.emptyList());
            if (CollUtil.isEmpty(eventOwnerIds)) {
                log.warn("跳过缺少可信收件归属的来信提醒，mailId={}", mail.getMailId());
                continue;
            }
            for (Long customerId : customerIds) {
                for (CrmChargeUser assignment : assignmentsByCustomer.getOrDefault(customerId, Collections.emptyList())) {
                    if (eventOwnerIds.contains(assignment.getUserId())
                            && (assignment.getAssignedAt() == null
                            || !mail.getReceivedDate().before(assignment.getAssignedAt()))) {
                        items.add(buildIncomingMailItem(mail, assignment, dispenseType));
                    }
                }
            }
        }
        if (missingReceivedAt > 0) {
            log.warn("跳过缺少可信接收时点或邮件ID的来信提醒，count={}", missingReceivedAt);
        }
        return items;
    }

    private CrmFollowupItem buildIncomingMailItem(
            MailFollowedVo mail, CrmChargeUser assignment, Long dispenseType) {
        long assignmentVersion = Objects.requireNonNullElse(assignment.getAssignmentVersion(), 1L);
        CrmFollowupItem item = new CrmFollowupItem();
        item.setId(IdWorker.getId());
        item.setCode("MAIL:" + assignment.getId() + ":" + assignmentVersion + ":"
                + dispenseType + ":" + mail.getMailId());
        item.setCustomerId(assignment.getCustomerId());
        item.setUserId(assignment.getUserId());
        item.setChargeUserId(assignment.getId());
        item.setAssignmentVersion(assignmentVersion);
        item.setReasonType(CrmFollowupReasonTypeEnum.PENDING_MAIL.getValue());
        item.setRuleType(6);
        item.setSourceType(2);
        item.setSourceId(mail.getMailId());
        item.setSourceSubId(dispenseType);
        item.setTriggeredAt(mail.getReceivedDate());
        item.setSourceSummary(StringUtils.left(mail.getSubject(), 255));
        item.setSourceFrom(StringUtils.left(mail.getMailFrom(), 1000));
        item.setSourceTo(StringUtils.left(mail.getMailTo(), 1000));
        item.setItemStatus(1);
        item.setStateVersion(0L);
        item.setCreateBy(assignment.getUserId());
        item.setUpdateBy(assignment.getUserId());
        item.setOrgId(assignment.getOrgId());
        item.setTenantId(assignment.getTenantId());
        return item;
    }

    /**
     * 登记一条新指导建议对当前分管关系产生的待跟进原因。
     *
     * @param suggestion 已保存且包含主键的指导建议
     */
    @Transactional(rollbackFor = Exception.class)
    public void recordGuideSuggestion(CrmGuidingSuggestionReqVo suggestion) {
        if (suggestion == null || suggestion.getSuggestionId() == null
                || suggestion.getCustomerId() == null) {
            return;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        List<Long> userIds = CollUtil.emptyIfNull(suggestion.getUserIdList()).stream()
                .filter(Objects::nonNull).distinct().toList();
        crmFollowupItemMapper.invalidateGuideSuggestionRecipients(suggestion.getSuggestionId(), userIds,
                user.getTenantId(), user.getOrgId());
        if (CollUtil.isEmpty(userIds)) {
            publishGuideIndexChange(suggestion.getCustomerId(), user);
            return;
        }
        List<CrmChargeUser> assignments = crmFollowupItemMapper.selectCurrentAssignments(
                user.getTenantId(), user.getOrgId(), suggestion.getCustomerId(), userIds);
        if (CollUtil.isEmpty(assignments)) {
            publishGuideIndexChange(suggestion.getCustomerId(), user);
            return;
        }
        Date triggeredAt = Objects.requireNonNullElse(suggestion.getCreateTime(), new Date());
        crmFollowupItemMapper.updateGuideSuggestionSummary(suggestion.getSuggestionId(), userIds,
                StringUtils.left(suggestion.getTheme(), 255), user.getTenantId(), user.getOrgId());
        List<CrmFollowupItem> items = new ArrayList<>(assignments.size());
        for (CrmChargeUser assignment : assignments) {
            long assignmentVersion = Objects.requireNonNullElse(assignment.getAssignmentVersion(), 1L);
            CrmFollowupItem item = new CrmFollowupItem();
            item.setId(IdWorker.getId());
            item.setCode("GUIDANCE:" + assignment.getId() + ":" + assignmentVersion + ":"
                    + suggestion.getSuggestionId());
            item.setCustomerId(suggestion.getCustomerId());
            item.setUserId(assignment.getUserId());
            item.setChargeUserId(assignment.getId());
            item.setAssignmentVersion(assignmentVersion);
            item.setReasonType(CrmFollowupReasonTypeEnum.GUIDANCE.getValue());
            item.setRuleType(5);
            item.setSourceType(3);
            item.setSourceId(suggestion.getSuggestionId());
            item.setTriggeredAt(triggeredAt);
            item.setSourceSummary(StringUtils.left(suggestion.getTheme(), 255));
            item.setItemStatus(1);
            item.setStateVersion(0L);
            item.setCreateBy(user.getUserId());
            item.setUpdateBy(user.getUserId());
            item.setOrgId(user.getOrgId());
            item.setTenantId(user.getTenantId());
            items.add(item);
        }
        crmFollowupItemMapper.insertBatchIgnore(items);
        crmFollowupLedgerService.prepare(List.of(suggestion.getCustomerId()), userIds, user.getOrgId(), user.getTenantId());
    }

    private void publishGuideIndexChange(Long customerId, SimpleUserInfo user) {
        eventPublisher.publishEvent(new CrmFollowupRecalculatedEvent(
                List.of(customerId), List.of(), user.getOrgId(), user.getTenantId(), Set.of(), false, null));
    }

    /**
     * 使已删除指导建议对应的待跟进事项失效。
     *
     * @param suggestionIds 已删除指导建议 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void invalidateGuideSuggestions(List<Long> suggestionIds) {
        if (CollUtil.isEmpty(suggestionIds)) {
            return;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        crmFollowupItemMapper.invalidateBySource(3, suggestionIds, null,
                user.getTenantId(), user.getOrgId());
        crmFollowupLedgerService.prepare(crmFollowupItemMapper.selectSourceCustomers(3, suggestionIds,
                user.getTenantId(), user.getOrgId()), List.of(), user.getOrgId(), user.getTenantId());
    }

    /**
     * 客户日程处理
     *
     * @param userIds    用户id集合
     * @param customerId 客户id
     */
    @Transactional(rollbackFor = Exception.class)
    public void handlerSchedule(List<Long> userIds, Long customerId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (user == null || customerId == null || CollUtil.isEmpty(userIds)) {
            return;
        }
        eventPublisher.publishEvent(new CrmFollowupRecalculatedEvent(
                List.of(customerId), userIds, user.getOrgId(), user.getTenantId(), Set.of(), false, null));
    }

    /**
     * 按复用的商机提前天数参数，重算客户日程提醒窗口中的执行来源。
     *
     * @param orgId 组织 ID
     * @param tenantId 租户 ID
     * @param scheduleIds 指定重算的日程 ID；空集合表示扫描本组织全部客户日程
     */
    @Transactional(rollbackFor = Exception.class)
    public void refreshScheduleFollowupItems(Long orgId, Long tenantId, List<Long> scheduleIds) {
        refreshScheduleFollowupItems(orgId, tenantId, scheduleIds, List.of());
    }

    /**
     * 刷新日程及新旧客户的待跟进投影，兼容还没有台账的旧日程提醒。
     *
     * @param orgId 组织 ID
     * @param tenantId 租户 ID
     * @param scheduleIds 日程 ID，空表示全组织
     * @param customerIds 本次涉及的已知客户，含编辑前或删除前客户
     */
    @Transactional(rollbackFor = Exception.class)
    public void refreshScheduleFollowupItems(Long orgId, Long tenantId, List<Long> scheduleIds, List<Long> customerIds) {
        // 1. 合并变更前客户和原台账客户，覆盖改关联及删除。
        Set<Long> affectedCustomers = new LinkedHashSet<>(
                crmFollowupItemMapper.selectSourceCustomers(4, scheduleIds, tenantId, orgId));
        affectedCustomers.addAll(customerIds);
        Integer advanceDays = getValue(SysParamKeyEnum.CRM_DAYS_IN_ADVANCE, orgId, tenantId);
        Date today = shanghaiDayStart(new Date(), 0);
        if (advanceDays == null) {
            // 没有提前天数配置时不沿用可能过期的旧提醒，也不替业务补默认天数。
            crmFollowupItemMapper.expireScheduleItems(tenantId, orgId, today, today,
                    BizSourceBillTypeEnum.CUSTOMER.getValue(), scheduleIds);
            crmFollowupLedgerService.refreshScheduleProjection(new ArrayList<>(affectedCustomers), orgId, tenantId, today, today);
            log.warn("客户日程待跟进未生成：缺少提前天数参数，orgId={}, tenantId={}", orgId, tenantId);
            return;
        }
        Date endExclusive = shanghaiDayStart(new Date(), advanceDays + 1);
        List<CrmFollowupScheduleSourceVo> sources = crmFollowupItemMapper.selectScheduleSources(
                tenantId, orgId, today, endExclusive, BizSourceBillTypeEnum.CUSTOMER.getValue(), scheduleIds);
        List<CrmFollowupItem> items = new ArrayList<>(sources.size());
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        for (CrmFollowupScheduleSourceVo source : sources) {
            CrmFollowupItem item = new CrmFollowupItem();
            item.setId(IdWorker.getId());
            item.setCode("SCHEDULE:" + source.getChargeUserId() + ":" + source.getAssignmentVersion()
                    + ":" + source.getScheduleId() + ":" + source.getExecuteId());
            item.setCustomerId(source.getCustomerId());
            item.setUserId(source.getUserId());
            item.setChargeUserId(source.getChargeUserId());
            item.setAssignmentVersion(source.getAssignmentVersion());
            item.setReasonType(CrmFollowupReasonTypeEnum.SCHEDULE.getValue());
            item.setRuleType(7);
            item.setSourceType(4);
            item.setSourceId(source.getScheduleId());
            item.setSourceSubId(source.getExecuteId());
            item.setSourceVersion(source.getSourceVersion());
            Date warningAt = shanghaiDayStart(source.getExecuteTime(), -advanceDays);
            Date sourceCreatedAt = source.getSourceCreatedAt();
            // 执行实例保存时若已进入提醒窗口，以保存时点作为本条记录的进入时间。
            item.setTriggeredAt(sourceCreatedAt != null && sourceCreatedAt.after(warningAt) ? sourceCreatedAt : warningAt);
            item.setSourceSummary(StringUtils.left(source.getSummary(), 255));
            item.setDeadlineAt(source.getExecuteTime());
            item.setWarningAt(warningAt);
            item.setItemStatus(1);
            item.setAdvanceDays(advanceDays);
            item.setParamKey(SysParamKeyEnum.CRM_DAYS_IN_ADVANCE.getParamKey());
            item.setStateVersion(0L);
            item.setCreateBy(simpleUser == null ? -1L : simpleUser.getUserId());
            item.setUpdateBy(simpleUser == null ? -1L : simpleUser.getUserId());
            item.setOrgId(orgId);
            item.setTenantId(tenantId);
            items.add(item);
        }
        // 2. 按同一窗口刷新当前日程，再汇总分管关系上的有效原因。
        crmFollowupItemMapper.expireScheduleItems(tenantId, orgId, today, endExclusive,
                BizSourceBillTypeEnum.CUSTOMER.getValue(), scheduleIds);
        if (!items.isEmpty()) {
            crmFollowupItemMapper.upsertScheduleItems(items);
        }
        sources.stream().map(CrmFollowupScheduleSourceVo::getCustomerId).forEach(affectedCustomers::add);
        crmFollowupLedgerService.refreshScheduleProjection(new ArrayList<>(affectedCustomers), orgId, tenantId, today, endExclusive);
        log.info("客户日程待跟进窗口已重算，orgId={}, tenantId={}, scheduleCount={}, activeSourceCount={}",
                orgId, tenantId, CollUtil.isEmpty(scheduleIds) ? 0 : scheduleIds.size(), items.size());
    }

    private Date shanghaiDayStart(Date date, int offsetDays) {
        ZoneId zoneId = FOLLOWUP_ZONE;
        LocalDate localDate = date.toInstant().atZone(zoneId).toLocalDate().plusDays(offsetDays);
        return Date.from(localDate.atStartOfDay(zoneId).toInstant());
    }

    /**
     * 刷新单个客户ES文档（新建客户日程后同步客户ES，保证高级搜索按日程创建时间筛选的数据准确）
     *
     * @param customerIdList 客户集合
     */
    public void refreshCustomerEsByCustomerIds(List<Long> customerIdList) {
        if (!esEnabled || CollUtil.isEmpty(customerIdList)) {
            return;
        }
        ReflectUtil.invoke(crmCustomerEsService, "updateCustomerToEs", customerIdList);
    }

    /**
     * 更新需要计算时间
     *
     * @param customerIds 客户id集合
     * @param userIds     用户id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateCalculatedTime(List<Long> customerIds, List<Long> userIds) {
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }
        //过滤掉加入例外权限的用户id
        List<Long> executedUserIds;
        if (CollUtil.isNotEmpty(userIds)) {
            IService<CrmUserCustomerExceptionSetting> crmUserCustomerExceptionSettingService = SpringUtil.getBean("crmUserCustomerExceptionSettingService");
            List<CrmUserCustomerExceptionSetting> list = crmUserCustomerExceptionSettingService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<CrmUserCustomerExceptionSetting>()
                            .in(CrmUserCustomerExceptionSetting::getUserId, userIds));

            List<Long> exceptionSettingUserIds = list.stream()
                    .filter(Objects::nonNull)
                    .map(CrmUserCustomerExceptionSetting::getUserId).distinct().collect(Collectors.toList());
            if (CollUtil.isNotEmpty(exceptionSettingUserIds)) {
                executedUserIds = CollUtil.subtract(userIds, exceptionSettingUserIds).stream().toList();
                //设置名单中的用户的释放时间为null
            } else {
                executedUserIds = userIds;
            }
        } else {
            executedUserIds = userIds;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        handlerCalculatedTime(customerIds, executedUserIds, user.getOrgId(), user.getTenantId());
    }

    /**
     * 处理所有客户
     */
    public void handlerAllCustomers(SecurityUserInfo user) {
        threadPoolTaskExecutor.execute(() -> {
            SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
            HuakeSecurityContextHolder.setContext(user);
            try {
                CrmFollowedUpCommonService service = SpringUtil.getBean(CrmFollowedUpCommonService.class);
                service.handlerAllCustomers(user.getOrgId(), user.getTenantId());
                service.refreshScheduleFollowupItems(user.getOrgId(), user.getTenantId(), List.of());
            } finally {
                if (previous == null) {
                    HuakeSecurityContextHolder.clearContext();
                } else {
                    HuakeSecurityContextHolder.setContext(previous);
                }
            }
        });
    }

    /**
     * 更新所有分管人释放时间(定时任务使用)
     *
     * @param orgId    组织id
     * @param tenantId 租户id
     */
    @Transactional(rollbackFor = Exception.class)
    public void handlerAllCustomers(Long orgId, Long tenantId) {
        // 获取所有私海客户
        List<Long> customerIds = crmFollowedUpCommonMapper.findPrivateCustomerIds(orgId, tenantId);
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }

        handlerPartCustomers(orgId, tenantId, customerIds);
    }

    /**
     * 根据客户id集合更新客户分管人信息
     *
     * @param orgId       组织di
     * @param tenantId    租户id
     * @param customerIds 客户id集合
     */
    public void handlerPartCustomers(Long orgId, Long tenantId, List<Long> customerIds) {
        List<List<Long>> partition = Lists.partition(customerIds, NumberConstants.TEN_THOUSAND);
        for (List<Long> customerIdList : partition) {
            // 获取私海客户分管人信息
            List<Long> userIds = crmFollowedUpCommonMapper.findPrivateCustomerUserIds(customerIdList);
            if (CollUtil.isEmpty(userIds)) {
                return;
            }
            // 重新计算客户的跟进时间
            handlerCalculatedTime(customerIdList, userIds, orgId, tenantId);
        }
    }

    /**
     * 重新计算客户释放时间
     *
     * @param customerIds 客户id
     * @param userIds     用户id
     * @param orgId       组织id
     * @param tenantId    租户id
     */
    @Transactional(rollbackFor = Exception.class)
    public void handlerCalculatedTime(List<Long> customerIds, List<Long> userIds,
                                      Long orgId, Long tenantId) {
        // 重新计算释放日期
        handlerCustomers(customerIds, userIds, orgId, tenantId);
    }

    /**
     * 处理历史客户的下单时间以及联系时间
     *
     * @param user 用户信息
     */
    public void handlerAllCustomersDate(SecurityUserInfo user) {
        // 开启强开按原时间重算，不能给老客户重新赠予保护期。
        handlerAllCustomers(user);
    }

    /**
     * 遍历获取分管人信息
     *
     * @param mapList  需要对比处理的数据
     * @param dateTime 释放时间
     * @return 处理后的分管人数据
     */
    private static Map<String, CrmChargeUser> handlerChargeUserData(List<Map<String, CrmChargeUser>> mapList,
                                                                    Date dateTime) {
        Map<String, CrmChargeUser> updateMapBatch = Maps.newHashMap();
        for (Map<String, CrmChargeUser> customerBaseMap : mapList) {
            for (Map.Entry<String, CrmChargeUser> entry : customerBaseMap.entrySet()) {
                CrmChargeUser chargeUserTmp = BeanUtil.copyProperties(entry.getValue(), CrmChargeUser.class);
                // 排除邮件跟进
                chargeUserTmp.setFollowedUp(Boolean.FALSE);
                // 释放时间是否早于待跟进时间 或者 指导建议进入的待跟进  属于待跟进
                if (chargeUserTmp.getReleaseDate().before(dateTime)) {
                    log.info(">>> CrmFollowedUpCommonService" +
                             ".handlerChargeUserData.followedUp状态改为 true,releaseDate -> {}, dateTime -> {}",
                            chargeUserTmp.getReleaseDate(), dateTime);
                    chargeUserTmp.setFollowedUp(Boolean.TRUE);
                }

                CrmChargeUser chargeUser = updateMapBatch.get(entry.getKey());
                if (Objects.isNull(chargeUser)) {
                    updateMapBatch.put(entry.getKey(), chargeUserTmp);
                    continue;
                }

                // 与台账和查询一致，释放日期按自然日比较，同日优先采用规则编号较小的一项。
                LocalDate currentDeadline = chargeUser.getReleaseDate().toInstant().atZone(FOLLOWUP_ZONE).toLocalDate();
                LocalDate candidateDeadline = chargeUserTmp.getReleaseDate().toInstant().atZone(FOLLOWUP_ZONE).toLocalDate();
                if (candidateDeadline.isBefore(currentDeadline) || (candidateDeadline.equals(currentDeadline)
                        && chargeUserTmp.getFollowedUpType() < chargeUser.getFollowedUpType())) {
                    updateMapBatch.put(entry.getKey(), chargeUserTmp);
                }
            }
        }
        return updateMapBatch;
    }

    /**
     * 处理释放数据
     *
     * @param orgId    组织id
     * @param tenantId 租户id
     * @param maps     释放数据处理
     */
    @SafeVarargs
    private void handleReleaseData(Long orgId, Long tenantId, Map<String, CrmChargeUser>... maps) {
        List<Map<String, CrmChargeUser>> mapList = Arrays.asList(maps);
        if (CollUtil.isEmpty(mapList)) {
            return;
        }
        // 获取提前释放到公海的日期
        Integer value = getValue(SysParamKeyEnum.CRM_DAYS_IN_ADVANCE, orgId, tenantId);
        if (Objects.isNull(value)) {
            return;
        }
        Date dateTime = DateUtils.addDays(new Date(), (value + NumberConstants.ONE));

        // 便利所有释放的可能性
        Map<String, CrmChargeUser> updateMapBatch = handlerChargeUserData(mapList, dateTime);
        List<Long> suggestionsChargeUserIds = updateMapBatch.values()
                .stream().filter(followedUp -> !followedUp.getFollowedUp())
                .map(CrmChargeUser::getId).toList();
        Map<Long, CrmChargeUser> chargeUserMap = Maps.newHashMap();
        if (CollUtil.isNotEmpty(suggestionsChargeUserIds)) {
            List<CrmChargeUser> chargeUsers = crmFollowedUpCommonMapper.selectSpecialChargeUserByIds(suggestionsChargeUserIds);
            chargeUserMap = chargeUsers.stream().collect(Collectors.toMap(CrmChargeUser::getId, c -> c));
        }

        for (Map.Entry<String, CrmChargeUser> entry : updateMapBatch.entrySet()) {
            CrmChargeUser updateChargeUser = entry.getValue();
            updateChargeUser.setUpdateTime(new Date());
            updateChargeUser.setUpdateBy(updateChargeUser.getUserId());
            updateChargeUser.setFollowedUpReasonI18n(updateChargeUser.getFollowedUpReasonI18n());
            // 指导建议特殊处理
            CrmChargeUser chargeUser = chargeUserMap.get(updateChargeUser.getId());
            if (Objects.nonNull(chargeUser)) {
                updateChargeUser.setFollowedUpType(chargeUser.getFollowedUpType());
                updateChargeUser.setFollowedUpReason(chargeUser.getFollowedUpReason());
                updateChargeUser.setFollowedUpReasonI18n(chargeUser.getFollowedUpReasonI18n());
                updateChargeUser.setFollowedUp(Boolean.TRUE);
                log.info(">>> CrmFollowedUpCommonService.handleReleaseData.followedUp状态改为 true,updateChargeUser:{}", updateChargeUser);
            }
            log.info("更新客户分管人的信息为：{}", JSON.toJSONString(updateChargeUser));
            crmFollowedUpCommonMapper.updateChargeUserInfo(updateChargeUser);
        }
    }


    /**
     * 获取新客户数据
     *
     * @param customerIds 客户id集合
     * @param userIds     用户id
     * @param tenantId    租户id
     * @param orgId       组织id
     * @return 符合条件的客户分管人信息
     */
    private Map<String, CrmChargeUser> getNewCustomer(List<Long> customerIds, List<Long> userIds,
                                                      Long tenantId, Long orgId) {
        Integer value = getValue(SysParamKeyEnum.CRM_FILING_OF_NEW_CUSTOMERS, orgId, tenantId);
        if (Objects.isNull(value)) {
            return Maps.newHashMap();
        }
        List<CrmChargeUser> cmrChargeUserList = crmFollowedUpCommonMapper.listNewCustomer(customerIds, userIds);
        if (CollUtil.isEmpty(cmrChargeUserList)) {
            return Maps.newHashMap();
        }

        for (CrmChargeUser chargeUser : cmrChargeUserList) {
            // 有可能是释放到公海后被领取的客户
            chargeUser.setFollowedUpReason(
                    String.format(FollowedUpCustomerEnum.FILING_OF_NEW_CUSTOMERS.getReason(), value));
            chargeUser.setFollowedUpReasonI18n(CrmI18nParamUtil.getFollowedUp(I18nCrmConstant.CRM_RECORD_NEW_CUSTOMER_NO_FOLLOWUP_IN_DAYS, I18nCrmParamsConstant.CRM_DAY, value));
            chargeUser.setFollowedUpType(FollowedUpCustomerEnum.FILING_OF_NEW_CUSTOMERS.getReasonType());
            chargeUser.setReleaseDate(chargeUser.getCalculatedContactTime() == null ? null
                    : DateUtils.addDays(chargeUser.getCalculatedContactTime(), (value + NumberConstants.ONE)));
        }
        return handlerBaseResult(cmrChargeUserList);
    }

    /**
     * 获取未成交未联系客户信息
     *
     * @param crmChargeUserList 客户分管人信息
     * @param orgId             组织id
     * @param tenantId          租户id
     * @return 客户信息
     */
    private Map<String, CrmChargeUser> getNoDealNoContact(List<CrmChargeUser> crmChargeUserList,
                                                          Long orgId, Long tenantId) {
        if (CollUtil.isEmpty(crmChargeUserList)) {
            return Maps.newHashMap();
        }

        // 数据转换
        crmChargeUserList = BeanUtil.copyToList(crmChargeUserList, CrmChargeUser.class);

        Integer value = getValue(SysParamKeyEnum.CRM_NOT_CONCLUDED_AND_NOT_FOLLOWED_UP, orgId, tenantId);
        if (Objects.isNull(value)) {
            return Maps.newHashMap();
        }
        for (CrmChargeUser chargeUser : crmChargeUserList) {
            // 有可能是释放到公海后被领取的客户
            setDeadlineReason(chargeUser, FollowedUpCustomerEnum.NOT_CONCLUDED_AND_NOT_FOLLOWED_UP,
                    I18nCrmConstant.CRM_FOLLOWUP_UNCONVERTED_NO_ACTION_IN_DAYS, value);
            chargeUser.setReleaseDate(chargeUser.getCalculatedContactTime() == null ? null
                    : DateUtils.addDays(chargeUser.getCalculatedContactTime(), (value + 1)));
        }
        return handlerBaseResult(crmChargeUserList);
    }

    /**
     * 获取 未成交 未下单
     *
     * @param crmChargeUserList 客户分管人集合
     * @param orgId             组织id
     * @param tenantId          租户id
     * @return 符合条件的客户
     */
    private Map<String, CrmChargeUser> getNoDealNoOrder(List<CrmChargeUser> crmChargeUserList,
                                                        Long orgId, Long tenantId) {
        if (CollUtil.isEmpty(crmChargeUserList)) {
            return Maps.newHashMap();
        }

        // 数据转换
        crmChargeUserList = BeanUtil.copyToList(crmChargeUserList, CrmChargeUser.class);

        Integer value = getValue(SysParamKeyEnum.CRM_NO_TRANSACTION_AND_NO_ORDER, orgId, tenantId);
        if (Objects.isNull(value)) {
            return Maps.newHashMap();
        }
        for (CrmChargeUser chargeUser : crmChargeUserList) {
            // 有可能是释放到公海后被领取的客户
            setDeadlineReason(chargeUser, FollowedUpCustomerEnum.NO_TRANSACTION_AND_NO_ORDER,
                    I18nCrmConstant.CRM_ORDER_UNCONVERTED_NO_ORDER_IN_DAYS, value);
            chargeUser.setReleaseDate(chargeUser.getCalculatedDealTime() == null ? null : DateUtils.addDays(chargeUser.getCalculatedDealTime(), (value + 1)));
        }
        return handlerBaseResult(crmChargeUserList);
    }

    /**
     * 获取成交 未联系客户信息
     *
     * @param crmChargeUserList 客户分管人集合
     * @param orgId             组织id
     * @param tenantId          租户id
     * @return 客户信息
     */
    private Map<String, CrmChargeUser> getDealNoContact(List<CrmChargeUser> crmChargeUserList,
                                                        Long orgId, Long tenantId) {
        if (CollUtil.isEmpty(crmChargeUserList)) {
            return Maps.newHashMap();
        }

        // 数据转换
        crmChargeUserList = BeanUtil.copyToList(crmChargeUserList, CrmChargeUser.class);

        Integer value = getValue(SysParamKeyEnum.CRM_TRANSACTION_NOT_FOLLOWED_UP, orgId, tenantId);
        if (Objects.isNull(value)) {
            return Maps.newHashMap();
        }
        for (CrmChargeUser chargeUser : crmChargeUserList) {
            // 有可能是释放到公海后被领取的客户
            setDeadlineReason(chargeUser, FollowedUpCustomerEnum.TRANSACTION_NOT_FOLLOWED_UP,
                    I18nCrmConstant.CRM_FOLLOWUP_CONVERTED_NO_ACTION_IN_DAYS, value);
            chargeUser.setReleaseDate(chargeUser.getCalculatedContactTime() == null ? null
                    : DateUtils.addDays(chargeUser.getCalculatedContactTime(), (value + 1)));
        }
        return handlerBaseResult(crmChargeUserList);
    }

    /**
     * 获取成交 未下单客户信息
     *
     * @param crmChargeUserList 客户分管人集合
     * @param orgId             组织id
     * @param tenantId          租户id
     * @return 客户信息
     */
    private Map<String, CrmChargeUser> getDealNoOrder(List<CrmChargeUser> crmChargeUserList,
                                                      Long orgId, Long tenantId) {
        if (CollUtil.isEmpty(crmChargeUserList)) {
            return Maps.newHashMap();
        }

        // 数据转换
        crmChargeUserList = BeanUtil.copyToList(crmChargeUserList, CrmChargeUser.class);

        Integer value = getValue(SysParamKeyEnum.CRM_NO_NEW_ORDERS, orgId, tenantId);
        if (Objects.isNull(value)) {
            return Maps.newHashMap();
        }
        for (CrmChargeUser chargeUser : crmChargeUserList) {
            // 有可能是释放到公海后被领取的客户
            setDeadlineReason(chargeUser, FollowedUpCustomerEnum.NO_NEW_ORDERS,
                    I18nCrmConstant.CRM_ORDER_CONVERTED_NO_ORDER_IN_DAYS, value);
            chargeUser.setReleaseDate(chargeUser.getCalculatedDealTime() == null ? null : DateUtils.addDays(chargeUser.getCalculatedDealTime(), (value + 1)));
        }

        return handlerBaseResult(crmChargeUserList);
    }

    /**
     * 按选中期限的原规则和天数生成兼容提醒文案。
     */
    private void setDeadlineReason(CrmChargeUser chargeUser, FollowedUpCustomerEnum rule, String i18nKey, Integer days) {
        chargeUser.setFollowedUpReason(String.format(rule.getReason(), days));
        chargeUser.setFollowedUpReasonI18n(CrmI18nParamUtil.getFollowedUp(i18nKey, I18nCrmParamsConstant.CRM_DAY, days));
        chargeUser.setFollowedUpType(rule.getReasonType());
    }

    /**
     * 用同一分管人的原期限替换成交状态切换后计算出的同类候选。
     */
    private Map<String, CrmChargeUser> retainDeadlineRules(List<CrmFollowupItem> retained, int reasonType,
                                                           Map<String, CrmChargeUser> unconverted,
                                                           Map<String, CrmChargeUser> converted) {
        List<CrmChargeUser> rules = new ArrayList<>();
        for (CrmFollowupItem item : retained) {
            if (item.getReasonType() != reasonType) {
                continue;
            }
            CrmChargeUser rule = new CrmChargeUser();
            rule.setId(item.getChargeUserId());
            rule.setCustomerId(item.getCustomerId());
            rule.setUserId(item.getUserId());
            rule.setReleaseDate(item.getDeadlineAt());
            rule.setCalculatedContactTime(item.getCycleStartAt());
            rule.setCalculatedDealTime(item.getCycleStartAt());
            Integer days = item.getThresholdDays();
            switch (item.getRuleType()) {
                case 1 -> setDeadlineReason(rule, FollowedUpCustomerEnum.NOT_CONCLUDED_AND_NOT_FOLLOWED_UP,
                        I18nCrmConstant.CRM_FOLLOWUP_UNCONVERTED_NO_ACTION_IN_DAYS, days);
                case 2 -> setDeadlineReason(rule, FollowedUpCustomerEnum.NO_TRANSACTION_AND_NO_ORDER,
                        I18nCrmConstant.CRM_ORDER_UNCONVERTED_NO_ORDER_IN_DAYS, days);
                case 3 -> setDeadlineReason(rule, FollowedUpCustomerEnum.TRANSACTION_NOT_FOLLOWED_UP,
                        I18nCrmConstant.CRM_FOLLOWUP_CONVERTED_NO_ACTION_IN_DAYS, days);
                case 4 -> setDeadlineReason(rule, FollowedUpCustomerEnum.NO_NEW_ORDERS,
                        I18nCrmConstant.CRM_ORDER_CONVERTED_NO_ORDER_IN_DAYS, days);
                default -> throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
            }
            rules.add(rule);
        }
        Map<String, CrmChargeUser> retainedRules = handlerBaseResult(rules);
        retainedRules.keySet().forEach(unconverted::remove);
        retainedRules.keySet().forEach(converted::remove);
        return retainedRules;
    }

    /**
     * 返回数据处理
     *
     * @param cmrChargeUserList 客户分管人集合
     * @return 客户信息
     */
    private Map<String, CrmChargeUser> handlerBaseResult(List<CrmChargeUser> cmrChargeUserList) {
        return cmrChargeUserList.stream().filter(item -> item.getReleaseDate() != null).collect(Collectors.toMap(
                item -> item.getCustomerId() + ":" + item.getUserId(),
                Function.identity()
        ));
    }

    /**
     * 获取释放天数信息
     *
     * @param sysParamKeyEnum 获取的参数信息
     * @param orgId           组织id
     * @param tenantId        租户id
     * @return 获取对应的天数信息
     */
    private Integer getValue(SysParamKeyEnum sysParamKeyEnum, Long orgId, Long tenantId) {
        SysParamSetting paramSetting =
                sysParamSettingService.getParamValueByKeyAndOrg(sysParamKeyEnum.getParamKey(), orgId, tenantId);
        if (Objects.isNull(paramSetting) || StringUtils.isBlank(paramSetting.getParamValue())) {
            return null;
        }
        int result = Integer.parseInt(paramSetting.getParamValue());
        // 最小值 0
        return Math.max(result, 0);
    }

    private void handlerCustomers(List<Long> customerIds, List<Long> userIds, Long orgId, Long tenantId) {
        handlerCustomers(customerIds, userIds, orgId, tenantId, Set.of(), null);
    }

    /**
     * 只写入已锁定的原归属关系，批量删除不能将客户、人员交叉组合后扩大重算范围。
     *
     * @param customerIds 客户范围
     * @param userIds 人员范围
     * @param orgId 组织
     * @param tenantId 租户
     * @param ownerKeys 精确客户与人员组合；空集合表示不额外限制
     * @param reason 指定期限原因，空表示重算两类期限
     */
    private void handlerCustomers(List<Long> customerIds, List<Long> userIds, Long orgId, Long tenantId,
                                  Set<String> ownerKeys, CrmFollowupReasonTypeEnum reason) {
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }
        boolean recalculateContact = reason != CrmFollowupReasonTypeEnum.NO_ORDER;
        boolean recalculateOrder = reason != CrmFollowupReasonTypeEnum.NO_FOLLOWUP;
        Integer reasonType = reason == null ? null : reason.getValue();
        List<CrmChargeUser> assignments = crmFollowupLedgerService.prepare(customerIds, userIds, orgId, tenantId, ownerKeys, reasonType);
        if (assignments.isEmpty()) {
            return;
        }
        Set<Long> assignmentIds = assignments.stream().map(CrmChargeUser::getId).collect(Collectors.toSet());
        List<CrmCustomerBase> customerBaseList =
                crmFollowedUpCommonMapper.getCustomerBaseByCustomerIds(customerIds);

        // 新客户获取
        Map<String, CrmChargeUser> newCustomerMap = recalculateContact
                ? getNewCustomer(customerIds, userIds, tenantId, orgId) : new HashMap<>();
        newCustomerMap.values().removeIf(assignment -> !assignmentIds.contains(assignment.getId()));

        // 未成交客户
        List<Long> noDealCustomerIds = customerBaseList.stream()
                .filter(customerBase -> Objects.equals(customerBase.getDealStatus(),
                        CustomerDealStatusEnum.UNSETTLED.getDealStatus()))
                .map(CrmCustomerBase::getCustomerId)
                .toList();
        Map<String, CrmChargeUser> noDealNoContactMap = Maps.newHashMap();
        Map<String, CrmChargeUser> noDealNoOrderMap = Maps.newHashMap();
        if (CollUtil.isNotEmpty(noDealCustomerIds)) {
            List<CrmChargeUser> cmrChargeUserList = crmFollowedUpCommonMapper
                    .selectChargeUserByCustomerIdAndUserId(noDealCustomerIds, userIds).stream()
                    .filter(assignment -> assignmentIds.contains(assignment.getId())).toList();
            if (recalculateContact) {
                noDealNoContactMap = getNoDealNoContact(cmrChargeUserList, orgId, tenantId);
            }
            if (recalculateOrder) {
                noDealNoOrderMap = getNoDealNoOrder(cmrChargeUserList, orgId, tenantId);
            }
        }

        // 成交客户
        List<Long> dealCustomerIds = customerBaseList.stream()
                .filter(customerBase -> Objects.equals(customerBase.getDealStatus(),
                        CustomerDealStatusEnum.CLOSED.getDealStatus()))
                .map(CrmCustomerBase::getCustomerId)
                .toList();
        Map<String, CrmChargeUser> dealNoContactMap = Maps.newHashMap();
        Map<String, CrmChargeUser> dealNoOrderMap = Maps.newHashMap();
        if (CollUtil.isNotEmpty(dealCustomerIds)) {
            List<CrmChargeUser> cmrChargeUserList = crmFollowedUpCommonMapper
                    .selectChargeUserByCustomerIdAndUserId(dealCustomerIds, userIds).stream()
                    .filter(assignment -> assignmentIds.contains(assignment.getId())).toList();
            // 已成交数据获取
            if (recalculateContact) {
                dealNoContactMap = getDealNoContact(cmrChargeUserList, orgId, tenantId);
            }
            if (recalculateOrder) {
                dealNoOrderMap = getDealNoOrder(cmrChargeUserList, orgId, tenantId);
            }
        }

        // 先保留仍未完成的原提醒，再按最早截止选择同类期限。
        Date selectionTime = new Date();
        List<CrmFollowupItem> retained = crmFollowupLedgerService.findRetainedDeadlines(assignments, reasonType, selectionTime);
        Map<String, CrmChargeUser> retainedContact = retainDeadlineRules(retained,
                CrmFollowupReasonTypeEnum.NO_FOLLOWUP.getValue(), noDealNoContactMap, dealNoContactMap);
        Map<String, CrmChargeUser> retainedOrder = retainDeadlineRules(retained,
                CrmFollowupReasonTypeEnum.NO_ORDER.getValue(), noDealNoOrderMap, dealNoOrderMap);
        List<CrmChargeUser> rules = new ArrayList<>(handlerChargeUserData(
                List.of(newCustomerMap, noDealNoContactMap, dealNoContactMap, retainedContact), selectionTime).values());
        if (reason == null) {
            handleReleaseData(orgId, tenantId, newCustomerMap, noDealNoContactMap, noDealNoOrderMap,
                    dealNoContactMap, dealNoOrderMap, retainedContact, retainedOrder);
        }
        if (recalculateOrder) {
            rules.addAll(handlerChargeUserData(List.of(noDealNoOrderMap, dealNoOrderMap, retainedOrder), selectionTime).values());
        }
        crmFollowupLedgerService.saveDeadlines(rules, assignments,
                getValue(SysParamKeyEnum.CRM_DAYS_IN_ADVANCE, orgId, tenantId), reasonType, retained, selectionTime);
    }

    /**
     * 只对本次新登记的联系事实按客户和人员重算未跟进期限。
     *
     * @param actions 同一组织内已登记的新增联系动作
     */
    public void recalculateContactDeadlines(List<CrmFollowupAction> actions) {
        if (actions.isEmpty()) {
            return;
        }
        CrmFollowupAction first = actions.get(0);
        List<Long> customerIds = actions.stream().map(CrmFollowupAction::getCustomerId).distinct().toList();
        List<Long> userIds = actions.stream().map(CrmFollowupAction::getUserId).distinct().toList();
        Set<String> ownerKeys = actions.stream().map(action -> action.getCustomerId() + ":" + action.getUserId())
                .collect(Collectors.toSet());
        handlerCustomers(customerIds, userIds, first.getOrgId(), first.getTenantId(), ownerKeys, CrmFollowupReasonTypeEnum.NO_FOLLOWUP);
    }

    /**
     * 成交状态切换前确定各当前分管人的未跟进周期，供订单失效后恢复。
     *
     * @param order 即将改变客户成交状态的有效订单
     */
    public void recalculateContactDeadlinesBeforeOrder(CrmFollowupAction order) {
        handlerCustomers(List.of(order.getCustomerId()), List.of(), order.getOrgId(), order.getTenantId(),
                Set.of(), CrmFollowupReasonTypeEnum.NO_FOLLOWUP);
    }

    /**
     * 按原订单提交人重算未下单期限。
     *
     * @param order 已确认客户、人员和组织的原订单事实
     */
    public void recalculateOrderDeadline(CrmFollowupAction order) {
        handlerCustomers(List.of(order.getCustomerId()), List.of(order.getUserId()), order.getOrgId(), order.getTenantId(),
                Set.of(), CrmFollowupReasonTypeEnum.NO_ORDER);
    }

    /**
     * 联系保存成功后登记来源身份，再重算该记录所属人员的联系类原因。
     *
     * @param record 已保存的联系记录
     * @param orgId 组织
     * @param tenantId 租户
     */
    @Transactional(rollbackFor = Exception.class)
    public void recordContactSuccess(CrmContactRecord record, Long orgId, Long tenantId) {
        log.debug("客户联系跟进登记开始，recordId={}, customerId={}", record.getRecordId(), record.getCustomerId());
        CrmFollowupAction action = new CrmFollowupAction();
        action.setCustomerId(record.getCustomerId());
        action.setUserId(record.getCreateBy());
        action.setOperatorId(record.getCreateBy());
        action.setActionType(1);
        action.setSourceType(1);
        action.setSourceId(record.getRecordId());
        action.setEffectiveAt(Objects.requireNonNullElseGet(record.getCreateTime(), Date::new));
        action.setOrgId(orgId);
        action.setTenantId(tenantId);
        List<CrmFollowupAction> accepted = crmFollowupLedgerService.record(List.of(action));
        updateCustomerContactTime(List.of(record.getCustomerId()), action.getEffectiveAt());
        recalculateContactDeadlines(accepted);
        // 无有效分管周期时也要刷新本次更新的客户联系时间。
        eventPublisher.publishEvent(new CrmFollowupRecalculatedEvent(
                List.of(record.getCustomerId()), List.of(), orgId, tenantId, Set.of(), false, null));
        log.debug("客户联系跟进处理完成，recordId={}, customerId={}", record.getRecordId(), record.getCustomerId());
    }

    /**
     * 已关联客户的线索联系保存成功后，仅给当前有效分管人登记一次跟进。
     *
     * @param record 服务端保存的真实线索记录
     * @param customerId 保存时从线索读取的客户
     */
    @Transactional(rollbackFor = Exception.class)
    public void recordClueContactSuccess(BoClueContactRecords record, Long customerId) {
        log.debug("线索联系跟进登记开始，recordId={}, customerId={}", record.getId(), customerId);
        if (!JHLongUtil.isNotNullOrZero(customerId)) {
            return;
        }
        recordClueContactActions(List.of(record), customerId, record.getCreateTime(), record.getCreateBy());
    }

    /**
     * 首次关联客户成功后，将线索已有联系记录按关联时间登记为当前创建人的跟进。
     *
     * @param records 线索下已有的有效联系记录
     * @param customerId 本次关联的客户
     * @param effectiveAt 本次关联的服务端生效时间
     * @param operatorId 执行客户关联的人员
     */
    @Transactional(rollbackFor = Exception.class)
    public void recordClueContactsOnAssociation(List<BoClueContactRecords> records, Long customerId,
                                                Date effectiveAt, Long operatorId) {
        log.debug("线索关联客户后登记已有联系跟进开始，customerId={}, recordCount={}", customerId, records.size());
        recordClueContactActions(records, customerId, effectiveAt, operatorId);
    }

    private void recordClueContactActions(List<BoClueContactRecords> records, Long customerId,
                                          Date effectiveAt, Long operatorId) {
        if (CollUtil.isEmpty(records) || !JHLongUtil.isNotNullOrZero(customerId)) {
            return;
        }
        BoClueContactRecords firstRecord = records.get(0);
        List<CrmFollowupAction> actions = records.stream().map(record -> {
            CrmFollowupAction action = new CrmFollowupAction();
            action.setCustomerId(customerId);
            action.setUserId(record.getCreateBy());
            action.setOperatorId(operatorId);
            action.setActionType(1);
            action.setSourceType(4);
            action.setSourceId(record.getId());
            action.setEffectiveAt(effectiveAt);
            action.setOrgId(record.getOrgId());
            action.setTenantId(record.getTenantId());
            return action;
        }).toList();
        List<CrmFollowupAction> accepted = crmFollowupLedgerService.record(actions);
        if (accepted.isEmpty()) {
            return;
        }
        // 只有当前有效分管人接纳的来源才能更新客户联系时间及提醒。
        updateCustomerContactTime(List.of(customerId), effectiveAt);
        recalculateContactDeadlines(accepted);
        List<Long> userIds = accepted.stream().map(CrmFollowupAction::getUserId).distinct().toList();
        Set<String> ownerKeys = accepted.stream()
                .map(action -> action.getCustomerId() + ":" + action.getUserId())
                .collect(Collectors.toSet());
        eventPublisher.publishEvent(new CrmFollowupRecalculatedEvent(List.of(customerId), userIds,
                firstRecord.getOrgId(), firstRecord.getTenantId(), ownerKeys, false, null));
    }

    /**
     * 线索记录删除后撤销原来源，并只重算仍有效的原分管代次。
     *
     * @param sourceIds 已删除的真实线索记录主键
     * @param currentFacts 删除前锁定的当前代次原动作
     * @param orgId 组织
     * @param tenantId 租户
     */
    @Transactional(rollbackFor = Exception.class)
    public void clueContactsDeleted(List<Long> sourceIds, List<CrmFollowupAction> currentFacts, Long orgId, Long tenantId) {
        log.debug("线索联系删除回算开始，orgId={}, sourceCount={}, currentCount={}", orgId, sourceIds.size(), currentFacts.size());
        // 1. 无当前分管时仍撤销旧依据、回退显示时间，不恢复已释放归属。
        List<Long> displayCustomerIds = crmFollowupLedgerMapper.selectClueContactActions(sourceIds, orgId).stream()
                .map(CrmFollowupAction::getCustomerId).distinct().toList();
        crmFollowupLedgerService.invalidate(1, 4, sourceIds, orgId, tenantId);
        if (!displayCustomerIds.isEmpty()) {
            crmFollowupLedgerMapper.restoreClueCustomerContact(sourceIds, displayCustomerIds, orgId, tenantId);
        }
        // 2. 精确到原客户和人员，不使批量操作产生客户、人员交叉组合。
        List<Long> customerIds = currentFacts.stream().map(CrmFollowupAction::getCustomerId).distinct().toList();
        List<Long> userIds = currentFacts.stream().map(CrmFollowupAction::getUserId).distinct().toList();
        Set<String> ownerKeys = currentFacts.stream().map(fact -> fact.getCustomerId() + ":" + fact.getUserId())
                .collect(Collectors.toSet());
        if (!currentFacts.isEmpty()) {
            handlerCustomers(customerIds, userIds, orgId, tenantId, ownerKeys, CrmFollowupReasonTypeEnum.NO_FOLLOWUP);
        }
        if (!displayCustomerIds.isEmpty()) {
            eventPublisher.publishEvent(new CrmFollowupRecalculatedEvent(
                    displayCustomerIds, userIds, orgId, tenantId, ownerKeys, !currentFacts.isEmpty(),
                    CrmFollowupReasonTypeEnum.NO_FOLLOWUP.getValue()));
        }
    }

    /**
     * 删除成功后使原联系动作失效，并按被删记录的归属重新计算。
     *
     * @param records 已成功删除的原记录
     * @param orgId 组织
     * @param tenantId 租户
     */
    @Transactional(rollbackFor = Exception.class)
    public void contactDeleted(List<CrmContactRecord> records, Long orgId, Long tenantId) {
        if (records.isEmpty()) {
            return;
        }
        List<Long> customerIds = records.stream().map(CrmContactRecord::getCustomerId).distinct().toList();
        List<Long> userIds = records.stream().map(CrmContactRecord::getCreateBy).distinct().toList();
        Set<String> ownerKeys = records.stream().map(record -> record.getCustomerId() + ":" + record.getCreateBy())
                .collect(Collectors.toSet());
        log.debug("联系记录删除重算开始，orgId={}, recordCount={}, ownerCount={}", orgId, records.size(), ownerKeys.size());
        // 1. 只撤销被删记录的依据，保留原创建人的归属。
        List<Long> sourceIds = records.stream().map(CrmContactRecord::getRecordId).toList();
        crmFollowupLedgerService.invalidate(1, 1, sourceIds, orgId, tenantId);
        crmFollowupLedgerService.restoreDeletedContacts(sourceIds, customerIds, orgId, tenantId);
        // 2. 原因重算与即时强开使用同一批精确归属。
        handlerCustomers(customerIds, userIds, orgId, tenantId, ownerKeys, CrmFollowupReasonTypeEnum.NO_FOLLOWUP);
        eventPublisher.publishEvent(new CrmFollowupRecalculatedEvent(
                customerIds, userIds, orgId, tenantId, ownerKeys, true, CrmFollowupReasonTypeEnum.NO_FOLLOWUP.getValue()));
        log.info("联系记录删除重算完成，orgId={}, recordCount={}, ownerCount={}", orgId, records.size(), ownerKeys.size());
    }

    /**
     * 更新客户联系时间
     *
     * @param customerIdList 客户id
     * @param contactTime    联系时间
     */
    @CrmWriteEs(operateType = CrmOperateEsTypeEnum.EDIT, fieldName = "customerIdList", fieldType = List.class)
    private void updateCustomerContactTime(List<Long> customerIdList, Date contactTime) {
        if (CollUtil.isEmpty(customerIdList)) {
            return;
        }

        // 更新客户联系时间 + 客户计算联系时间
        CrmCustomerBase customerBase = new CrmCustomerBase();
        customerBase.setContactTime(contactTime);
        crmFollowedUpCommonMapper.updateContactTime(customerBase, customerIdList, contactTime);
    }

    /**
     * 构建邮件客户关系
     *
     * @param mailFollowedVos      邮件信息
     * @param mailToCustomerIdsMap 邮箱映射客户id
     * @param orgId                组织id
     * @param tenantId             租户id
     */
    public void buildAndSaveCrmMailRelation(List<MailFollowedVo> mailFollowedVos, Map<String, Set<Long>> mailToCustomerIdsMap, Long orgId, Long tenantId) {
        if (CollUtil.isEmpty(mailFollowedVos)) {
            return;
        }
        log.info("发送/接收到邮件后，保存邮件客户关联关系，邮件数据：{}，邮件对应客户的数据：{}", mailFollowedVos, mailToCustomerIdsMap);
        List<CrmMailRelation> crmMailRelations = new ArrayList<>();
        for (MailFollowedVo mailFollowedVo : mailFollowedVos) {
            String mail = mailFollowedVo.getMail().toLowerCase();
            if (!mailToCustomerIdsMap.containsKey(mail)) {
                continue;
            }
            Set<Long> customerIds = mailToCustomerIdsMap.get(mail);
            for (Long customerId : customerIds) {
                CrmMailRelation crmMailRelation = new CrmMailRelation();
                crmMailRelation.setId(IdWorker.getId());
                crmMailRelation.setMailId(mailFollowedVo.getMailId());
                crmMailRelation.setMail(mailFollowedVo.getMail());
                crmMailRelation.setType(mailFollowedVo.getType());
                crmMailRelation.setCustomerId(customerId);
                crmMailRelation.setOrgId(orgId);
                crmMailRelation.setTenantId(tenantId);
                crmMailRelations.add(crmMailRelation);
                log.info("构建并保存邮件客户关联关系，地址为：{}，邮件id:{}, 客户{}", crmMailRelation.getMail(), crmMailRelation.getMailId(), crmMailRelation.getCustomerId());
            }
        }
        if (CollUtil.isNotEmpty(crmMailRelations)) {
            ReflectUtil.invoke(crmMailRelationService, "batchSaveCrmMailRelation", crmMailRelations);
        }
    }

}
