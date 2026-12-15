package com.huake.erp.hr.service.attendance;

import cn.hutool.extra.spring.SpringUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.api.constants.BusinessConstants;
import com.huake.erp.common.mq.processor.MessagePublisher;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.hr.dao.attendance.HrAttApplyEventMapper;
import com.huake.erp.hr.dao.attendance.HrAttApplyMapper;
import com.huake.erp.hr.dao.attendance.HrAttTravelExpenseMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttApplyEvent;
import com.huake.erp.hr.entity.attendance.HrAttPatch;
import com.huake.erp.hr.entity.attendance.HrAttTravelExpense;
import com.huake.erp.hr.enums.attendance.HrAttApplyEventStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttApplyEventTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttApplyTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttBusinessStatusEnum;
import com.huake.erp.hr.service.attendance.port.HrAttApplyResultPort;
import com.huake.erp.hr.service.attendance.port.HrAttTravelExpenseUnbindPort;
import com.huake.erp.hr.vo.dto.attendance.HrAttApplyEventOrgDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttApplyEventPayloadDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttApplyEventTriggerDto;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 考勤申请可靠事件服务。
 *
 * <p>事件写入与审批动作同事务提交；提交后通过 RocketMQ 实时触发消费，
 * 进程内兜底扫描任务负责补偿发送失败、租约到期恢复和失败重试，
 * 事件表始终是可靠性事实源，消息丢失只会退化为分钟级延迟。</p>
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Slf4j
@Service
public class HrAttApplyEventService extends ServiceImpl<HrAttApplyEventMapper, HrAttApplyEvent> {

    @Resource
    private HrAttApplyMapper applyMapper;
    @Resource
    private HrAttApplyService applyService;
    @Resource
    private HrAttApplyResourceService resourceService;
    @Resource
    private HrAttTravelExpenseMapper travelExpenseMapper;
    @Resource
    private ObjectProvider<HrAttApplyResultPort> resultPortProvider;
    @Resource
    private HrAttTravelExpenseUnbindPort expenseUnbindPort;
    @Resource
    private MessagePublisher messagePublisher;
    @Resource(name = "threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor executor;

    /**
     * 实时触发开关；关闭后退化为纯兜底扫描消费，事件不丢失。
     */
    @Value("${hr.att.apply.event.mq-trigger.enabled:true}")
    private boolean mqTriggerEnabled;

    /**
     * 按稳定事件键写入待处理事件；重复流程回调只取得既有事件，不会重复兑现业务效果。
     *
     * @param apply    申请
     * @param type     事件类型
     * @param eventKey 幂等键
     */
    @Transactional(rollbackFor = Exception.class)
    public void createIfAbsent(HrAttApply apply, HrAttApplyEventTypeEnum type, String eventKey) {
        createIfAbsent(apply, type, eventKey, null);
    }

    /**
     * 按稳定事件键写入待处理事件，并固化额外重算日期。
     *
     * @param apply      申请
     * @param type       事件类型
     * @param eventKey   幂等键
     * @param extraDates 除申请当前覆盖范围外还需重算的业务日，可空
     */
    @Transactional(rollbackFor = Exception.class)
    public void createIfAbsent(HrAttApply apply, HrAttApplyEventTypeEnum type, String eventKey, List<Date> extraDates) {
        // 由 event_key 唯一键裁决并发重复，避免先查后插的竞态；
        // 可重新发起的流程事件键含轮次序号（见 ProcessService.eventRoundKey），跨轮次不冲突。
        Date now = new Date();
        HrAttApplyEvent event = new HrAttApplyEvent();
        event.setApplyId(apply.getId());
        event.setEventType(type.getCode());
        event.setEventKey(eventKey);
        event.setEventStatus(HrAttApplyEventStatusEnum.PENDING.getCode());
        event.setPayload(buildPayload(apply, extraDates));
        event.setRetryTimes(0);
        event.setMaxRetryTimes(20);
        event.setNextRetryTime(now);
        event.setCreateBy(apply.getUpdateBy());
        event.setCreateTime(now);
        event.setUpdateBy(apply.getUpdateBy());
        event.setUpdateTime(now);
        event.setOrgId(apply.getOrgId());
        event.setTenantId(apply.getTenantId());
        try {
            if (!save(event)) {
                log.warn("考勤申请事件保存返回未插入，applyId={}，type={}，eventKey={}",
                        apply.getId(), type, eventKey);
                return;
            }
        } catch (DuplicateKeyException ignored) {
            // 并发回调由唯一事件键裁决，重复插入视为已落库。
            log.info("考勤申请事件键冲突，跳过重复创建（同轮幂等），applyId={}，type={}，eventKey={}",
                    apply.getId(), type, eventKey);
            return;
        }
        log.info("考勤申请事件创建成功，eventId={}，applyId={}，type={}，eventKey={}，businessStatus={}",
                event.getId(), apply.getId(), type, eventKey, apply.getBusinessStatus());
        // 事件随审批事务提交后实时触发消费；发送失败由兜底扫描补偿。
        registerRealtimeTrigger(event);
    }

    /**
     * 统计申请同类型事件的已有条数（含全部状态），供驳回/拒绝类回调推导轮次序号。
     *
     * @param applyId 申请 ID
     * @param type    事件类型
     * @return 已有条数
     */
    public long countByApplyAndType(Long applyId, HrAttApplyEventTypeEnum type) {
        return count(new LambdaQueryWrapper<HrAttApplyEvent>()
                .eq(HrAttApplyEvent::getApplyId, applyId)
                .eq(HrAttApplyEvent::getEventType, type.getCode()));
    }

    /**
     * 注册事务提交后的实时触发：无事务上下文时直接发送，有事务时等提交后再发送，
     * 避免消费者读到未提交事件。
     *
     * @param event 已落库事件
     */
    private void registerRealtimeTrigger(HrAttApplyEvent event) {
        if (!mqTriggerEnabled) {
            return;
        }
        Runnable trigger = () -> publishTriggerMessage(event);
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            trigger.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                trigger.run();
            }
        });
    }

    /**
     * 异步发送实时触发消息；线程池与发送全链路吞异常只告警，
     * 任何失败都不影响已提交的审批事务，事件由兜底扫描保证最终处理。
     *
     * @param event 已落库事件
     */
    private void publishTriggerMessage(HrAttApplyEvent event) {
        try {
            executor.execute(() -> {
                try {
                    HrAttApplyEventTriggerDto trigger = new HrAttApplyEventTriggerDto();
                    trigger.setTenantId(event.getTenantId());
                    trigger.setOrgId(event.getOrgId());
                    trigger.setEventId(event.getId());
                    trigger.setEventKey(event.getEventKey());
                    boolean published = messagePublisher.publish(trigger, BusinessConstants.HR_ATT_APPLY_EVENT_TOPIC);
                    if (published) {
                        log.info("考勤申请事件实时触发消息发送成功，eventId={}，eventKey={}，orgId={}，tenantId={}",
                                event.getId(), event.getEventKey(), event.getOrgId(), event.getTenantId());
                    } else {
                        log.error("考勤申请事件实时触发消息发送返回失败，等待兜底扫描处理，eventId={}，eventKey={}，orgId={}，tenantId={}",
                                event.getId(), event.getEventKey(), event.getOrgId(), event.getTenantId());
                    }
                } catch (Exception ex) {
                    log.warn("考勤申请事件实时触发消息发送失败，等待兜底扫描处理，eventId={}", event.getId(), ex);
                }
            });
            log.info("考勤申请事件实时触发任务已提交线程池，eventId={}，eventKey={}，orgId={}，tenantId={}",
                    event.getId(), event.getEventKey(), event.getOrgId(), event.getTenantId());
        } catch (Exception ex) {
            log.warn("考勤申请事件实时触发任务提交失败，等待兜底扫描处理，eventId={}", event.getId(), ex);
        }
    }

    /**
     * 实时消费入口：待处理事件立即领取；领取失败后重读状态，仍待处理则交由MQ重投。
     *
     * <p>MQ 消费线程无用户上下文，必须先按消息携带的租户组织恢复系统身份再查事件，
     * 否则 getById 经租户拦截器取不到租户；业务异常由 {@link #processOne}
     * 内部转重试状态；待处理事件领取失败则抛出异常，由消息消费侧返回失败。</p>
     *
     * @param trigger 触发消息
     * @return 是否成功领取事件
     * @throws ServiceException 领取失败且重读仍为待处理，要求消息重投
     */
    public boolean processEventNow(HrAttApplyEventTriggerDto trigger) {
        // 1. 恢复消息租户身份，确保事件读取、领取及状态复核使用同一上下文。
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        SecurityUserInfo systemUser = new SecurityUserInfo();
        systemUser.setTenantId(trigger.getTenantId());
        systemUser.setOrgId(trigger.getOrgId());
        systemUser.setRealName("系统");
        HuakeSecurityContextHolder.setContext(systemUser);
        try {
            HrAttApplyEvent event = getById(trigger.getEventId());
            if (event == null) {
                log.warn("考勤申请事件实时消费未找到事件，eventId={}，orgId={}，tenantId={}，eventKey={}",
                        trigger.getEventId(), trigger.getOrgId(), trigger.getTenantId(), trigger.getEventKey());
                return false;
            }
            // 2. 原子领取；失败后重读并发状态，仍待处理时不能确认本条消息。
            Date claimTime = new Date();
            int claimed = baseMapper.claim(event.getId(), claimTime);
            if (claimed != 1) {
                // 领取语句已清理Mapper一级缓存，重读并发后的权威状态，不能按领取前快照确认消息。
                HrAttApplyEvent latest = getById(event.getId());
                if (latest != null && HrAttApplyEventStatusEnum.PENDING.getCode().equals(latest.getEventStatus())) {
                    log.warn("考勤申请事件领取失败后仍待处理，交由MQ重投，eventId={}，eventKey={}，orgId={}，tenantId={}",
                            latest.getId(), latest.getEventKey(), latest.getOrgId(), latest.getTenantId());
                    throw new ServiceException(HrErrorCode.HR_ATT_APPLY_EVENT_PROCESSING);
                }
                log.info("考勤申请事件未领取，重读已排除待处理状态，eventId={}，eventStatus={}，orgId={}，tenantId={}",
                        event.getId(), latest == null ? null : latest.getEventStatus(), event.getOrgId(), event.getTenantId());
                return false;
            }
             log.info("考勤申请事件实时消费领取成功，eventId={}，eventKey={}，applyId={}，orgId={}，tenantId={}",
                    event.getId(), event.getEventKey(), event.getApplyId(), event.getOrgId(), event.getTenantId());
            // 通过 Spring 代理进入声明式事务，避免同类调用绕过 @Transactional。
            SpringUtil.getBean(HrAttApplyEventService.class).processOne(event);
            return true;
        } finally {
            if (previous != null) {
                HuakeSecurityContextHolder.setContext(previous);
            } else {
                HuakeSecurityContextHolder.clearContext();
            }
        }
    }

    /**
     * 执行当前组织到期事件。每条事件先领取五分钟租约，再在独立事务中执行业务动作；
     * 失败按 2^n 分钟退避，超过最大重试次数转人工处理。
     *
     * <p>仅供已恢复租户组织上下文的调度/消费线程调用。</p>
     *
     * @param orgId 当前组织
     * @param limit 批量上限
     * @return 实际处理数量
     */
    public int processDueEvents(Long orgId, int limit) {
        int processed = 0;
        List<HrAttApplyEvent> events = baseMapper.selectDue(orgId, limit);
        for (HrAttApplyEvent event : events) {
            if (baseMapper.claim(event.getId(), new Date()) != 1) {
                continue;
            }
            // 通过 Spring 代理进入声明式事务，避免同类调用绕过 @Transactional。
            SpringUtil.getBean(HrAttApplyEventService.class).processOne(event);
            processed++;
        }
        return processed;
    }

    /**
     * 跨租户扫描仍有待处理事件的组织分布，供兜底调度逐组织恢复上下文使用；
     * 底层 SQL 忽略租户条件（调度线程无用户上下文），结果不含业务明细。
     *
     * @return 租户组织列表
     */
    public List<HrAttApplyEventOrgDto> listPendingEventOrgs() {
        return baseMapper.selectPendingEventOrgs();
    }

    /**
     * 执行单条已领取事件。业务动作本身必须幂等，事件状态只在动作完成后标记成功。
     *
     * @param event 已领取事件
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void processOne(HrAttApplyEvent event) {
        log.info("考勤申请事件开始处理，eventId={}，eventKey={}，applyId={}，type={}，retryTimes={}",
                event.getId(), event.getEventKey(), event.getApplyId(), event.getEventType(), event.getRetryTimes());
        HrAttApplyEventService proxy = SpringUtil.getBean(HrAttApplyEventService.class);
        try {
            proxy.processClaimedEvent(event);
        } catch (Exception ex) {
            // 独立业务事务退出并回滚后再记重试，不能吞异常提交部分余额变动。
            if (Objects.equals(event.getEventType(), HrAttApplyEventTypeEnum.PATCH_POST.getCode())
                    && ex instanceof ServiceException && permanentPatchFailure((ServiceException) ex)) {
                proxy.markPatchFailed(event, truncate(ex.getMessage()));
                return;
            }
            proxy.markRetryAfterRollback(event, truncate(ex.getMessage()));
            log.warn("考勤申请事件处理失败，eventId={}，eventKey={}，applyId={}",
                    event.getId(), event.getEventKey(), event.getApplyId(), ex);
        }
    }

    /** 单条业务动作和成功标记在同一事务，失败时全部回滚。 */
    @Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void processClaimedEvent(HrAttApplyEvent event) {
        // 同一申请的审批与取消事件串行，避免冻结转用和取消退回交错。
        HrAttApply apply = applyMapper.selectOne(new LambdaQueryWrapper<HrAttApply>()
                .eq(HrAttApply::getId, event.getApplyId())
                .eq(HrAttApply::getOrgId, event.getOrgId())
                .last("FOR UPDATE"));
        if (apply == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_NOT_FOUND);
        }
        // 租约过期可能产生第二个已领取线程；持有申请锁后复核，已终结旧事件不得操作新轮冻结。
        HrAttApplyEvent current = baseMapper.selectOne(new LambdaQueryWrapper<HrAttApplyEvent>()
                .eq(HrAttApplyEvent::getId, event.getId()).eq(HrAttApplyEvent::getOrgId, event.getOrgId())
                .last("FOR UPDATE"));
        if (current == null || !Objects.equals(current.getEventStatus(), HrAttApplyEventStatusEnum.PROCESSING.getCode())) {
            return;
        }
        HrAttApplyEventTypeEnum type = eventType(event.getEventType());
        switch (type) {
            case APPLY_EFFECT -> processApplyEffect(apply, event);
            case APPLY_REJECT_RELEASE -> resourceService.releaseRejectedOrWithdrawnApply(apply);
            case CANCEL_EFFECT -> processCancelEffect(apply, event);
            case CANCEL_REJECT_RELEASE -> resourceService.releaseCancellation(apply);
            case PATCH_POST -> processPatchPost(apply, event);
            case PATCH_REVOKE -> processPatchRevoke(apply, event);
            case TRAVEL_EXPENSE_UNBIND -> processTravelExpenseUnbind(apply, event);
            case MATERNITY_EDIT_EFFECT -> resultPort().recalculate(apply, false, event.getEventKey(),
                    extraDates(event));
            default -> throw new ServiceException(HrErrorCode.HR_ATT_APPLY_EVENT_PROCESSING);
        }
        baseMapper.markSuccess(event.getId(), new Date());
        log.info("考勤申请事件处理成功，eventId={}，eventKey={}，applyId={}，type={}",
                event.getId(), event.getEventKey(), event.getApplyId(), event.getEventType());
    }

    /** 业务回滚后独立保存退避重试状态。 */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void markRetryAfterRollback(HrAttApplyEvent event, String error) {
        int retryTimes = (event.getRetryTimes() == null ? 0 : event.getRetryTimes()) + 1;
        int maxRetryTimes = event.getMaxRetryTimes() == null ? 20 : event.getMaxRetryTimes();
        int status = retryTimes >= maxRetryTimes
                ? HrAttApplyEventStatusEnum.FAILED.getCode() : HrAttApplyEventStatusEnum.RETRY.getCode();
        long delayMinutes = Math.min(360L, 1L << Math.min(retryTimes, 8));
        Date next = new Date(System.currentTimeMillis() + TimeUnit.MINUTES.toMillis(delayMinutes));
        baseMapper.markRetry(event.getId(), retryTimes, next, error, status);
    }

    /**
     * 组装事件负载：无额外日期时保持纯申请 JSON，与既有事件格式一致。
     */
    private String buildPayload(HrAttApply apply, List<Date> extraDates) {
        if (extraDates == null || extraDates.isEmpty()) {
            return JSON.toJSONString(apply);
        }
        HrAttApplyEventPayloadDto payload = new HrAttApplyEventPayloadDto();
        payload.setApply(apply);
        payload.setExtraDates(extraDates.stream().distinct().sorted().toList());
        return JSON.toJSONString(payload);
    }

    /**
     * 读取事件固化的额外重算日期；旧格式纯申请 JSON 解析不到该字段时返回空，按申请当前范围重算。
     */
    private List<Date> extraDates(HrAttApplyEvent event) {
        if (event.getPayload() == null || !event.getPayload().contains(HrAttApplyEventPayloadDto.EXTRA_DATES_FIELD)) {
            return List.of();
        }
        HrAttApplyEventPayloadDto payload = JSON.parseObject(event.getPayload(), HrAttApplyEventPayloadDto.class);
        return payload == null || payload.getExtraDates() == null ? List.of() : payload.getExtraDates();
    }

    /** 取消释放仍在排队、失败或人工处理时阻止重开取消轮次。 */
    public void requireCancellationResourcesReady(HrAttApply apply) {
        Long pending = baseMapper.selectCount(new LambdaQueryWrapper<HrAttApplyEvent>()
                .eq(HrAttApplyEvent::getOrgId, apply.getOrgId())
                .eq(HrAttApplyEvent::getApplyId, apply.getId())
                .eq(HrAttApplyEvent::getEventType, HrAttApplyEventTypeEnum.CANCEL_REJECT_RELEASE.getCode())
                .ne(HrAttApplyEvent::getEventStatus, HrAttApplyEventStatusEnum.SUCCESS.getCode()));
        if (pending > 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_EVENT_PROCESSING);
        }
    }

    private boolean permanentPatchFailure(ServiceException exception) {
        return Objects.equals(exception.getResultCode(), HrErrorCode.HR_ATT_PUNCH_NODE_INVALID)
                || Objects.equals(exception.getResultCode(), HrErrorCode.HR_ATT_PATCH_RULE_INVALID)
                || Objects.equals(exception.getResultCode(), HrErrorCode.HR_ATT_PATCH_DATE_NO_NODE)
                || Objects.equals(exception.getResultCode(), HrErrorCode.HR_ATT_PATCH_NODE_OCCUPIED);
    }

    /**
     * 原补卡落账回滚后单独记录永久失败；基础设施异常仍沿原事件重试。
     *
     * @param event 原可靠事件
     * @param error 已截断的失败原因
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void markPatchFailed(HrAttApplyEvent event, String error) {
        int times = event.getRetryTimes() == null ? 1 : event.getRetryTimes() + 1;
        baseMapper.markRetry(event.getId(), times, null, error, HrAttApplyEventStatusEnum.FAILED.getCode());
        log.warn("补卡目标永久失效，转人工处置，eventId={}, applyId={}", event.getId(), event.getApplyId());
    }

    /**
     * 判断申请的整单取消审批是否已通过。
     *
     * <p>取消审批通过后业务状态仍为「已通过」，直到逆向事件全部完成才落「已取消」；
     * 因此这里以取消流程状态为准，两种阶段都视为取消已通过。</p>
     *
     * @param apply 申请
     * @return 取消审批已通过
     */
    private boolean isCancelAgreed(HrAttApply apply) {
        return Objects.equals(apply.getCancelFlowStatus(), PcsFlowStateEnum.AGREED.getCode());
    }

    /**
     * 执行普通申请审批通过后的本地资源兑现及结果组重算。
     */
    private void processApplyEffect(HrAttApply apply, HrAttApplyEvent event) {
        if (isCancelAgreed(apply)) {
            if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.LEAVE.getCode())
                    || Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.OVERTIME.getCode())) {
                // 兼顾旧取消事件已成功、审批事件滞后的单据，补释放遗留冻结且不再兑现。
                // 取消审批已通过但退账处理中同理：额度只能走取消返还，不能在审批事件里兑现。
                resourceService.effectCancellation(apply);
            }
            // 取消已通过的补卡、外出、出差不再产生正向事实；取消事件负责逆向处理与最终落「已取消」。
            return;
        }
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.PATCH.getCode())) {
            resourceService.effectApprovedApply(apply);
            createIfAbsent(apply, HrAttApplyEventTypeEnum.PATCH_POST, "patch-post:" + event.getEventKey());
            return;
        }
        resultPort().recalculate(apply, false, event.getEventKey());
        resourceService.effectApprovedApply(apply);
    }

    /**
     * 执行整单取消通过后的资源返还、重算及报销解绑事件编排。
     */
    private void processCancelEffect(HrAttApply apply, HrAttApplyEvent event) {
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.PATCH.getCode())) {
            // 补卡取消必须先撤销补卡事实，再释放节点占位并完成申请状态逆向。
            createIfAbsent(apply, HrAttApplyEventTypeEnum.PATCH_REVOKE, "patch-revoke:" + event.getEventKey());
            return;
        }
        resultPort().recalculate(apply, true, event.getEventKey());
        resourceService.effectCancellation(apply);
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.TRAVEL.getCode())) {
            createIfAbsent(apply, HrAttApplyEventTypeEnum.TRAVEL_EXPENSE_UNBIND,
                    "travel-expense-unbind:" + event.getEventKey());
            return;
        }
        markCancellationCompleted(apply);
    }

    /**
     * 执行补卡事实落账。
     */
    private void processPatchPost(HrAttApply apply, HrAttApplyEvent event) {
        HrAttPatch patch = applyService.requirePatch(apply);
        resultPort().postPatch(apply, patch, event.getEventKey());
    }

    /**
     * 执行补卡事实撤销。
     */
    private void processPatchRevoke(HrAttApply apply, HrAttApplyEvent event) {
        HrAttPatch patch = applyService.requirePatch(apply);
        resultPort().revokePatch(apply, patch, event.getEventKey());
        // 结果组确认补卡事实撤销后，才释放有效节点占位并结束取消状态。
        resourceService.releasePatchReservationAfterRevoke(apply);
        markCancellationCompleted(apply);
    }

    /**
     * 执行出差取消后的报销关联解绑，并保持可重试。
     */
    private void processTravelExpenseUnbind(HrAttApply apply, HrAttApplyEvent event) {
        List<HrAttTravelExpense> expenses = travelExpenseMapper.selectList(
                new LambdaQueryWrapper<HrAttTravelExpense>()
                        .eq(HrAttTravelExpense::getApplyId, apply.getId())
                        .eq(HrAttTravelExpense::getOrgId, apply.getOrgId()));
        if (expenses.isEmpty()) {
            markCancellationCompleted(apply);
            return;
        }
        expenseUnbindPort.unbind(apply, expenses, event.getEventKey());
        markCancellationCompleted(apply);
    }

    /**
     * 所有取消后的逆向动作成功后，原申请才从已通过转为已取消。
     *
     * <p>这是「已取消」的唯一落点：取消审批回调只把取消流程置为通过，业务状态保持「已通过」，
     * 在此之前时间段占用、额度扣减继续生效。条件更新未命中时说明状态已被其他轮次推进，不重复落。</p>
     *
     * @param apply 已持行锁、取消逆向动作已完成的申请
     */
    private void markCancellationCompleted(HrAttApply apply) {
        applyMapper.update(null, new LambdaUpdateWrapper<HrAttApply>()
                .set(HrAttApply::getBusinessStatus, HrAttBusinessStatusEnum.CANCELLED.getCode())
                .set(HrAttApply::getUpdateTime, new Date())
                .eq(HrAttApply::getId, apply.getId())
                .eq(HrAttApply::getBusinessStatus, HrAttBusinessStatusEnum.APPROVED.getCode())
                .eq(HrAttApply::getCancelFlowStatus, PcsFlowStateEnum.AGREED.getCode()));
    }

    /**
     * 获取结果组端口；未装配时显式失败，交由事件重试。
     */
    private HrAttApplyResultPort resultPort() {
        HrAttApplyResultPort port = resultPortProvider.getIfAvailable();
        if (port == null) {
            throw new IllegalStateException("考勤结果组重算端口未装配");
        }
        return port;
    }

    /**
     * 将持久化事件编码解析为枚举。
     */
    private HrAttApplyEventTypeEnum eventType(Integer code) {
        for (HrAttApplyEventTypeEnum type : HrAttApplyEventTypeEnum.values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        throw new ServiceException(HrErrorCode.HR_ATT_APPLY_EVENT_PROCESSING);
    }

    /**
     * 截断错误信息，避免异常文本撑大事件表。
     */
    private String truncate(String message) {
        if (message == null) {
            return "unknown error";
        }
        return message.length() <= 1000 ? message : message.substring(0, 1000);
    }
}
