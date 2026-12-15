package com.huake.erp.mail.service;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.mail.dao.MailReceiveSeenRecordMapper;
import com.huake.erp.mail.entity.MailReceiveSeenRecord;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 收件箱邮件已读记录表(MailReceiveSeenRecord)表服务实现类
 *
 * @author xiaokang
 * @since 2024-04-01
 */
@Slf4j
@Service
public class MailReceiveSeenRecordService extends ServiceImpl<MailReceiveSeenRecordMapper, MailReceiveSeenRecord> {


    /**
     * 获取指定邮件ID集合和用户ID的阅读记录列表。
     *
     * @param mailIds 邮件ID集合，为需要查询阅读记录的邮件的ID。
     * @param userId  用户ID，指定查询哪个用户的阅读记录。
     * @return 返回一个邮件阅读记录列表，列表中每个元素代表一条邮件的阅读记录。
     */
    public List<MailReceiveSeenRecord> getReceiveSeenRecord(Set<Long> mailIds, Long userId) {
        return baseMapper.getMailSeenRecord(mailIds, userId);
    }

    /**
     * 保存邮件接收记录列表
     *
     * @param mailIds  收件箱邮件ids
     * @param userInfo 当前操作人员
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveSeenRecord(Set<Long> mailIds, SecurityUserInfo userInfo) {
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }
        Date seenTime = new Date();
        // 查询邮件和当前操作人已存在的已读记录
        List<MailReceiveSeenRecord> receiveSeenRecords = getReceiveSeenRecord(mailIds, userInfo.getUserId());
        Collection<Long> saveMailIds = mailIds;
        if (CollUtil.isNotEmpty(receiveSeenRecords)) {
            // 已存在的记录不更新
            Set<Long> existsMailIds = receiveSeenRecords.stream().map(MailReceiveSeenRecord::getMailId).collect(Collectors.toSet());
            saveMailIds = CollUtil.subtract(mailIds, existsMailIds);
        }
        List<MailReceiveSeenRecord> saveList = new ArrayList<>();
        for (Long mailId : saveMailIds) {
            MailReceiveSeenRecord receiveSeenRecord = new MailReceiveSeenRecord();
            receiveSeenRecord.setRecordId(IdWorker.getId());
            receiveSeenRecord.setMailId(mailId);
            receiveSeenRecord.setUserId(userInfo.getUserId());
            receiveSeenRecord.setIsSeen(true);
            receiveSeenRecord.setSeenTime(seenTime);
            receiveSeenRecord.setOrgId(userInfo.getOrgId());
            receiveSeenRecord.setTenantId(userInfo.getTenantId());
            saveList.add(receiveSeenRecord);
        }
        if (CollUtil.isNotEmpty(saveList)) {
            baseMapper.saveMailReceiveSeenRecord(saveList);
        }
    }


    /**
     * 删除收件箱邮件已读记录
     *
     * @param mailIds 收件箱邮件ids
     * @param userId  当前操作人员id
     */
    public void delSeenRecord(Set<Long> mailIds, Long userId) {
        if (CollUtil.isEmpty(mailIds) || Objects.isNull(userId)) {
            return;
        }
        baseMapper.deleteSeenRecord(mailIds, userId);
    }


    /**
     * 删除收件箱邮件已读记录
     *
     * @param mailIds 收件箱邮件ids
     */
    public void delSeenRecord(Set<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }
        baseMapper.deleteSeenRecord(mailIds, null);
    }

    /**
     * 根据邮件ID列表物理删除已读记录
     * @param mailIds 邮件ID列表
     */
    public void deleteByMailIds(List<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }
        remove(new LambdaQueryWrapper<MailReceiveSeenRecord>()
                .in(MailReceiveSeenRecord::getMailId, mailIds));
    }

}

