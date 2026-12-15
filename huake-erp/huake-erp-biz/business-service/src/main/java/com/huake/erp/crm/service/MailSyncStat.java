package com.huake.erp.crm.service;

import lombok.Getter;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * 同步邮件任务的处理统计与幂等数据集
 *
 * <p>在复用 {@code processCustomerMailBinding -> processEmailBinding -> buildAndSaveCrmMailRelation}
 * 链路时向下传递，用于：</p>
 * <ul>
 *     <li>按「客户已存在的邮件关联」做应用层差集，保证已有关系不重复插入；</li>
 *     <li>统计新增、跳过、失败条数，供前端展示同步结果。</li>
 * </ul>
 *
 * <p>去重键是「邮件id + 收件邮箱」的组合，而不是单独的邮件id：同一封邮件同时发给客户的
 * A、B 两个联系邮箱时，会产生两条 customerId、mailId 相同而 mail 不同的记录，
 * 这是业务上的正常数据，必须都保留。</p>
 *
 * @author mcf
 * @date 2026/12/04
 */
@Getter
public class MailSyncStat {

    /**
     * 客户已存在的「邮件id|邮箱」组合，处理过程中不断累积新增成功的组合
     */
    private final Set<String> existMailKeys;

    /**
     * 新增关联数
     */
    private int inserted;

    /**
     * 已存在、跳过数
     */
    private int skipped;

    /**
     * 处理失败数
     */
    private int failed;

    public MailSyncStat(Set<String> existMailKeys) {
        this.existMailKeys = existMailKeys == null ? new HashSet<>() : new HashSet<>(existMailKeys);
    }

    /**
     * 构造去重键：邮件id与收件邮箱组合唯一
     *
     * @param mailId 邮件id
     * @param mail   收件邮箱
     * @return 去重键
     */
    public static String mailKey(Long mailId, String mail) {
        return mailId + "|" + mail;
    }

    public void addInserted(int count) {
        this.inserted += count;
    }

    public void addSkipped(int count) {
        this.skipped += count;
    }

    public void addFailed(int count) {
        this.failed += count;
    }

    public void addExistMailKeys(Collection<String> mailKeys) {
        if (mailKeys == null || mailKeys.isEmpty()) {
            return;
        }
        this.existMailKeys.addAll(mailKeys);
    }
}
