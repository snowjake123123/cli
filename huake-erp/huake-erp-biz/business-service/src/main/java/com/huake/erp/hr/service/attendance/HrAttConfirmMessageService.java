package com.huake.erp.hr.service.attendance;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SimpleUserContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttConfirmMapper;
import com.huake.erp.hr.entity.attendance.HrAttConfirm;
import com.huake.erp.hr.entity.attendance.HrAttConfirmEmployee;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmMessageEvent;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmMessageTaskDto;
import com.huake.erp.message.service.MessageInfoService;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.PopupMessage;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * 考勤确认通知待发、提交后唤醒和分渠道可靠投递。
 *
 * @author sunxk
 * @since 2026-11-26
 */
@Service
@Slf4j
public class HrAttConfirmMessageService {
    @Resource
    private HrAttConfirmMapper mapper;
    @Resource
    private MessageInfoService messageInfoService;
    @Resource
    private ApplicationEventPublisher publisher;
    @Resource
    private ObjectProvider<HrAttConfirmMessageService> self;
    @Resource(name = "threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor executor;

    /**
     * 调用方持有人员行锁，只写待发任务；提醒生成独立批次，旧消费者不能回写新批次。
     */
    @Transactional(rollbackFor = Exception.class)
    public void enqueue(HrAttConfirmEmployee employee) {
        long batchId = IdWorker.getId();
        mapper.cancelEmployeeMessages(employee.getId(), employee.getOrgId());
        if (mapper.updateMessageBatch(employee.getId(), employee.getCurrentSnapshotId(),
                employee.getOrgId(), batchId) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_VERSION_CHANGED);
        }
        mapper.insertMessageTasks(employee, batchId, IdWorker.getId(), IdWorker.getId());
        publisher.publishEvent(new HrAttConfirmMessageEvent(batchId, employee.getOrgId(), employee.getTenantId()));
    }

    /**
     * 兼容升级前已经待发/失败的消息，持有人员行锁后只补建一次任务。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void enqueueLegacy(Long employeeId, Long orgId) {
        HrAttConfirmEmployee employee = mapper.selectAutoEmployeeForUpdate(employeeId, orgId);
        if (employee != null && Objects.equals(employee.getSendStatus(), 2)
                && employee.getMessageBatchId() == null
                && (Objects.equals(employee.getMessageSyncStatus(), 2) || Objects.equals(employee.getMessageSyncStatus(), 4))) {
            enqueue(employee);
        }
    }

    /**
     * 提交后仅提交线程池任务；线程池拒绝或进程重启由任务表兜底，不影响原发送事务。
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterCommit(HrAttConfirmMessageEvent event) {
        try {
            executor.execute(() -> dispatchWithContext(event));
        } catch (RuntimeException exception) {
            log.warn("考勤通知异步唤醒失败，保留待发任务，batchId={}", event.getBatchId(), exception);
        }
    }

    /**
     * 异步线程恢复租户身份，退出时还原两个安全上下文，避免线程复用串组织。
     */
    private void dispatchWithContext(HrAttConfirmMessageEvent event) {
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        SimpleUserInfo previousSimple = SimpleUserContextHolder.getContext();
        try {
            SecurityUserInfo system = SecurityUserInfo.build(event.getTenantId(), event.getOrgId(), -1L);
            system.setRealName("系统");
            HuakeSecurityContextHolder.setContext(system);
            SimpleUserContextHolder.setContext(SimpleUserInfo.from(system));
            for (HrAttConfirmMessageTaskDto task : mapper.selectMessageTasks(event.getOrgId(), false, event.getBatchId(), 2)) {
                processOne(task);
            }
        } catch (RuntimeException exception) {
            log.warn("考勤通知异步投递失败，保留补偿任务，batchId={}", event.getBatchId(), exception);
        } finally {
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
            if (previousSimple == null) {
                SimpleUserContextHolder.clearContext();
            } else {
                SimpleUserContextHolder.setContext(previousSimple);
            }
        }
    }

    /**
     * 首投和到期重试使用独立配额，旧失败不占新通知名额。
     */
    public void processPending(Long orgId) {
        List<HrAttConfirmMessageTaskDto> tasks = new ArrayList<>(mapper.selectMessageTasks(orgId, false, null, 300));
        tasks.addAll(mapper.selectMessageTasks(orgId, true, null, 100));
        for (HrAttConfirmMessageTaskDto task : tasks) {
            processOne(task);
        }
    }

    /**
     * 先用短事务领取租约及准备载荷，释放数据库锁后投递，最后按领取标识写真实结果。
     */
    private void processOne(HrAttConfirmMessageTaskDto task) {
        task.setClaimToken(UUID.randomUUID().toString());
        try {
            if (!self.getObject().claim(task)) {
                return;
            }
            PopupMessage message = self.getObject().prepare(task);
            if (message == null) {
                return;
            }
            if (Objects.equals(task.getChannel(), 1)) {
                messageInfoService.pushPreparedPopup(message, task.getTenantId());
            } else if (!messageInfoService.pushPreparedApp(MessageKeyEnum.HR_ATT_CONFIRM_SEND_MSG, message, task.getTenantId())) {
                throw new IllegalStateException("APP push gateway rejected attendance confirmation");
            }
            self.getObject().finish(task, true);
        } catch (RuntimeException exception) {
            try {
                self.getObject().finish(task, false);
            } catch (RuntimeException recordFailure) {
                log.error("考勤通知失败状态保存失败，租约到期后补偿，taskId={}", task.getId(), recordFailure);
            }
            if (task.getRetryCount() != null && task.getRetryCount() + 1 >= 20) {
                log.error("考勤通知渠道重试耗尽，转人工处置，taskId={}，channel={}", task.getId(), task.getChannel(), exception);
            } else {
                log.warn("考勤通知渠道投递失败，taskId={}，channel={}", task.getId(), task.getChannel(), exception);
            }
        }
    }

    /**
     * 独立提交领取租约，兼容线程池回退到提交回调线程执行的场景。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public boolean claim(HrAttConfirmMessageTaskDto task) {
        return mapper.claimMessageTask(task.getId(), task.getOrgId(), task.getClaimToken()) == 1;
    }

    /**
     * 与人员更新使用相同锁顺序；两渠道共用首次渲染的站内消息，准备失败整体回滚。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public PopupMessage prepare(HrAttConfirmMessageTaskDto task) {
        HrAttConfirmEmployee employee = mapper.selectAutoEmployeeForUpdate(task.getConfirmEmployeeId(), task.getOrgId());
        HrAttConfirmMessageTaskDto current = mapper.selectMessageTaskForUpdate(task.getId(), task.getOrgId());
        if (current == null || !Objects.equals(current.getStatus(), 2)
                || !Objects.equals(current.getClaimToken(), task.getClaimToken())) {
            return null;
        }
        if (employee == null || !Objects.equals(employee.getSendStatus(), 2)
                || !Objects.equals(employee.getCurrentSnapshotId(), task.getSnapshotId())
                || !Objects.equals(employee.getMessageBatchId(), task.getBatchId())) {
            mapper.cancelMessageTask(task);
            return null;
        }
        if (!Objects.equals(employee.getAutoWithdrawStatus(), 1)) {
            throw new IllegalStateException("Attendance confirmation is being revalidated");
        }
        if (current.getPayload() != null) {
            return JSON.parseObject(current.getPayload(), PopupMessage.class);
        }
        HrAttConfirm confirm = mapper.selectConfirm(employee.getConfirmId(), employee.getOrgId());
        if (confirm == null) {
            throw new IllegalStateException("Attendance confirmation does not exist");
        }
        MessageBodyParam body = new MessageBodyParam();
        body.setContentParams(new Object[]{confirm.getConfirmName()});
        MessagePushParam push = new MessagePushParam(List.of(employee.getUserId()), employee.getTenantId(), employee.getOrgId());
        push.setBodyParam(body);
        PopupMessage message = messageInfoService.prepareReliableMessage(MessageKeyEnum.HR_ATT_CONFIRM_SEND_MSG, push);
        mapper.prepareMessageTasks(task.getBatchId(), task.getOrgId(), JSON.toJSONString(message));
        return message;
    }

    /**
     * 成功、失败及人员摘要在同一短事务更新，旧批次和租约失效的消费者不能覆盖新状态。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void finish(HrAttConfirmMessageTaskDto task, boolean success) {
        mapper.selectAutoEmployeeForUpdate(task.getConfirmEmployeeId(), task.getOrgId());
        if (mapper.finishMessageTask(task, success, String.valueOf(HrErrorCode.HR_ATT_CONFIRM_MESSAGE_FAILED.getCode())) == 1) {
            mapper.refreshMessageBatchStatus(task.getConfirmEmployeeId(), task.getBatchId(), task.getOrgId());
        }
    }
}
