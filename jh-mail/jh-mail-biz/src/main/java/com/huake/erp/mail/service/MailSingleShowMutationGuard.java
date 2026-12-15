package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.constants.MassSingleShowConstants;
import com.huake.erp.mail.dao.MailAccountInfoMapper;
import com.huake.erp.mail.dao.MailInfoMapper;
import com.huake.erp.mail.dao.MailSingleShowTaskMapper;
import com.huake.erp.mail.entity.MailAccountInfo;
import com.huake.erp.mail.entity.MailSingleShowTask;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
public class MailSingleShowMutationGuard {
    @Resource
    private MailInfoMapper mailInfoMapper;
    @Resource
    private MailSingleShowTaskMapper taskMapper;
    @Resource
    private MailAccountInfoMapper accountInfoMapper;

    @Transactional(rollbackFor = Exception.class)
    public void assertDestructiveMutationAllowed(Collection<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }
        // 与任务受理按相同顺序先锁主邮件，避免已有草稿在任务插入前被并发删除或改写。
        mailInfoMapper.selectMailsByIdsForUpdate(mailIds);
        assertTasksAllowDestructiveMutation(taskMapper.selectByMailIdsForUpdate(mailIds));
    }

    /**
     * 清空单个邮箱账号的“已删除”邮件时按数据库条件锁定目标行，避免把大量邮件 ID
     * 展开成 IN 条件，同时保持与群发任务受理一致的 mail -> task 锁顺序。
     *
     * @return 是否存在需要清空的邮件
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean lockDeprecatedAccountAndAssertAllowed(Long accountId) {
        List<Long> lockedMailIds = mailInfoMapper.selectDeprecatedMailIdsForUpdate(accountId);
        if (CollUtil.isEmpty(lockedMailIds)) {
            return false;
        }
        assertTasksAllowDestructiveMutation(taskMapper.selectByDeprecatedAccountForUpdate(accountId));
        return true;
    }

    @Transactional(rollbackFor = Exception.class)
    public void assertNoDurableTaskForOrdinaryMutation(Long mailId) {
        if (mailId == null) {
            return;
        }
        mailInfoMapper.selectMailByIdForUpdate(mailId);
        MailSingleShowTask task = taskMapper.selectByMailIdForUpdate(mailId);
        if (task != null && !MassSingleShowConstants.TASK_CANCELLED.equals(task.getTaskState())) {
            throwBlocked(task);
        }
    }

    /**
     * 历史账号清理只允许处理已经逻辑删除且没有未终态群发单显任务的账号。
     * 账号行锁和任务检查必须处于同一个事务，避免多 Pod 清理与任务生命周期并发穿透。
     */
    @Transactional(rollbackFor = Exception.class)
    public List<Long> lockDeletedAccountsForCleanup(Collection<Long> accountIds) {
        if (CollUtil.isEmpty(accountIds)) {
            return new ArrayList<>();
        }
        List<Long> cleanupIds = new ArrayList<>();
        accountIds.stream().filter(Objects::nonNull).distinct().sorted(Comparator.naturalOrder())
                .forEach(accountId -> {
                    MailAccountInfo account = accountInfoMapper.selectByIdForUpdateIgnoreTenant(accountId);
                    if (account == null || !NormalDeleteEnum.DELETED.getKey().equals(account.getDeleteFlag())) {
                        return;
                    }
                    if (CollUtil.isNotEmpty(taskMapper.selectNonTerminalTaskIdsByAccountIdForUpdate(
                            account.getTenantId(), account.getOrgId(), accountId))) {
                        throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_ACCOUNT_BUSY);
                    }
                    cleanupIds.add(accountId);
                });
        return cleanupIds;
    }

    private boolean isTerminal(MailSingleShowTask task) {
        return MassSingleShowConstants.TASK_COMPLETED.equals(task.getTaskState())
                || MassSingleShowConstants.TASK_PARTIAL_FAILED.equals(task.getTaskState())
                || MassSingleShowConstants.TASK_FAILED.equals(task.getTaskState())
                || MassSingleShowConstants.TASK_UNKNOWN.equals(task.getTaskState());
    }

    private void assertTasksAllowDestructiveMutation(List<MailSingleShowTask> tasks) {
        for (MailSingleShowTask task : tasks) {
            if (MassSingleShowConstants.TASK_CANCELLED.equals(task.getTaskState())) {
                continue;
            }
            if (isTerminal(task) && Boolean.FALSE.equals(task.getProjectionPending())) {
                continue;
            }
            throwBlocked(task);
        }
    }

    private void throwBlocked(MailSingleShowTask task) {
        if (task.getActualActivatedAt() != null
                || MassSingleShowConstants.TASK_READY.equals(task.getTaskState())
                || MassSingleShowConstants.TASK_SENDING.equals(task.getTaskState())) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_STARTED);
        }
        throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_TASK_NOT_EDITABLE);
    }
}
