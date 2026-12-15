package com.huake.erp.mail.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.constants.MassSingleShowConstants;
import com.huake.erp.mail.dao.MailSingleShowDetailMapper;
import com.huake.erp.mail.dao.MailSingleShowDispatchLaneMapper;
import com.huake.erp.mail.entity.MailSingleShowDetail;
import com.huake.erp.mail.entity.MailSingleShowDispatchLane;
import com.huake.erp.mail.entity.MailSingleShowTask;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.vo.send.MailSendResult;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 群发单显发送状态。涉及通道和明细的事务统一先锁通道。
 * https://docs.oracle.com/cd/E17952_01/mysql-8.0-en/innodb-deadlocks-handling.html
 *
 * @author sunxk
 * @since 2026-12-01
 */
@Service
public class MailSingleShowDispatchStateService {
    @Resource
    private MailSingleShowDetailMapper detailMapper;
    @Resource
    private MailSingleShowDispatchLaneMapper laneMapper;
    @Resource
    private MailSingleShowTaskService taskService;

    /**
     * 原子抢占发送通道和到期的收件明细。
     */
    @Transactional(rollbackFor = Exception.class)
    public DispatchClaim tryClaim(Long detailId, String owner, String token, int leaseSeconds) {
        MailSingleShowDetail detail = detailMapper.selectByIdIgnoreTenant(detailId);
        if (detail == null) {
            return null;
        }
        MailSingleShowTask task = taskService.getById(detail.getTaskId());
        if (task == null || (!MassSingleShowConstants.TASK_READY.equals(task.getTaskState())
                && !MassSingleShowConstants.TASK_SENDING.equals(task.getTaskState()))
                || !task.getCurrentRevision().equals(detail.getRevisionNo())) {
            return null;
        }
        laneMapper.ensureLaneForClaim(task.getSenderFingerprint());
        if (laneMapper.tryAcquire(task.getSenderFingerprint(), owner, token, detailId, leaseSeconds) != 1) {
            return null;
        }
        MailSingleShowDispatchLane lane = laneMapper.selectLane(task.getSenderFingerprint());
        if (lane == null || !token.equals(lane.getLeaseToken()) || lane.getCurrentDetailId() == null
                || !lane.getCurrentDetailId().equals(detailId)) {
            return null;
        }
        if (detailMapper.claim(detailId, token, owner, leaseSeconds) != 1) {
            laneMapper.releaseNow(task.getSenderFingerprint(), token, lane.getFenceVersion());
            return null;
        }
        MailSingleShowDetail claimed = detailMapper.selectClaimed(detailId, token);
        if (claimed == null) {
            laneMapper.releaseNow(task.getSenderFingerprint(), token, lane.getFenceVersion());
            return null;
        }
        return new DispatchClaim(task, claimed, token, lane.getFenceVersion());
    }

    @Transactional(rollbackFor = Exception.class)
    public void markSending(DispatchClaim claim) {
        if (detailMapper.markSending(claim.getDetail().getId(), claim.getToken(),
                claim.getDetail().getFenceVersion()) != 1) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_VERSION_CONFLICT);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void renewLease(DispatchClaim claim, int leaseSeconds) {
        if (laneMapper.renew(claim.getTask().getSenderFingerprint(), claim.getToken(),
                claim.getLaneFenceVersion(), leaseSeconds) != 1
                || detailMapper.renewLease(claim.getDetail().getId(), claim.getToken(),
                claim.getDetail().getFenceVersion(), leaseSeconds) != 1) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_VERSION_CONFLICT);
        }
    }

    /**
     * 在同一事务内释放通道、记录发送结果并推进后续收件人。
     */
    @Transactional(rollbackFor = Exception.class)
    public void complete(DispatchClaim claim, MailSendResult result, String detailState, int delaySeconds) {
        if (laneMapper.releaseWithDelay(claim.getTask().getSenderFingerprint(), claim.getToken(),
                claim.getLaneFenceVersion(), delaySeconds) != 1) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_VERSION_CONFLICT);
        }
        if (detailMapper.complete(claim.getDetail().getId(), claim.getToken(),
                claim.getDetail().getFenceVersion(), detailState, result.getSendStatus(),
                result.getMessageId(), result.getErrorMsg(),
                claim.getDetail().getRetryCount() == null ? 0 : claim.getDetail().getRetryCount()) != 1) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_VERSION_CONFLICT);
        }
        detailMapper.makeNextDue(claim.getTask().getTaskId(), claim.getTask().getCurrentRevision(),
                claim.getDetail().getSequenceNo(), delaySeconds);
        taskService.refreshAggregate(claim.getTask().getTaskId(), result.getErrorMsg());
    }

    /**
     * 在释放通道的同一事务内延后明细。
     */
    @Transactional(rollbackFor = Exception.class)
    public void defer(DispatchClaim claim, int delaySeconds, String reason) {
        if (laneMapper.releaseWithDelay(claim.getTask().getSenderFingerprint(), claim.getToken(),
                claim.getLaneFenceVersion(), delaySeconds) != 1) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_VERSION_CONFLICT);
        }
        if (detailMapper.deferForLoad(claim.getDetail().getId(), claim.getToken(), delaySeconds, reason) != 1) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_VERSION_CONFLICT);
        }
    }

    /**
     * 释放当前抢占，将待发送明细交回调度。
     */
    @Transactional(rollbackFor = Exception.class)
    public void releaseWithoutDelay(DispatchClaim claim) {
        laneMapper.releaseNow(claim.getTask().getSenderFingerprint(), claim.getToken(),
                claim.getLaneFenceVersion());
        detailMapper.releaseClaim(claim.getDetail().getId(), claim.getToken());
    }

    /**
     * 隔离结果未知的过期发送，并有条件释放对应通道。
     */
    @Transactional(rollbackFor = Exception.class)
    public void recoverUnknown(MailSingleShowTask task, MailSingleShowDetail detail, int delaySeconds) {
        laneMapper.lockLane(task.getSenderFingerprint());
        if (detailMapper.markStaleSendingUnknownOne(detail.getId(), detail.getFenceVersion()) != 1) {
            return;
        }
        detailMapper.makeNextDue(task.getTaskId(), task.getCurrentRevision(), detail.getSequenceNo(), delaySeconds);
        laneMapper.releaseExpiredWithDelay(task.getSenderFingerprint(), detail.getId(), delaySeconds);
        taskService.refreshAggregate(task.getTaskId(), "SMTP结果未知，系统未自动重发");
    }

    @Getter
    @AllArgsConstructor
    public static class DispatchClaim {
        private final MailSingleShowTask task;
        private final MailSingleShowDetail detail;
        private final String token;
        private final Long laneFenceVersion;
    }
}
