package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.dao.MailTimedRecordMapper;
import com.huake.erp.mail.entity.MailTimedRecord;
import com.huake.erp.mail.enums.MailSendStatusEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.vo.send.MailSendContentVo;
import com.huake.erp.mail.vo.send.MailTimedVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 邮件定时发送任务表(MailTimedRecord)表服务实现类
 *
 * @author sunxk
 * @since 2023-10-08
 */
@Service
public class MailTimedRecordService extends ServiceImpl<MailTimedRecordMapper, MailTimedRecord> {

    @Resource
    private MailTimedRecordMapper mailTimedRecordMapper;

    @Resource
    private MailSingleShowMutationGuard singleShowMutationGuard;


    /**
     * 初始化定时邮件任务
     *
     * @param accountId   邮箱账号id
     * @param mailContent 邮件发送时间参数
     * @return boo
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean initTimedRecord(Long accountId, MailSendContentVo mailContent) {
        SecurityUserInfo user = SecurityUtil.getUser();
        MailTimedRecord timedRecord = new MailTimedRecord(mailContent.getMailId(), mailContent.getSendTime());
        timedRecord.setExecuteStatus(NumberConstants.MINUS_ONE);
        timedRecord.setAccountId(accountId);
        timedRecord.setZoneSendTime(mailContent.getZoneSendTime());
        timedRecord.setUtcZoneCode(mailContent.getUtcZoneCode());
        timedRecord.setCreateTime(new Date());
        timedRecord.setCreateBy(user.getCreateBy());
        timedRecord.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        timedRecord.setTenantId(user.getTenantId());
        return super.save(timedRecord);
    }

    /**
     * 在主邮件行锁保护下，将旧草稿/普通定时投影替换为群发单显唯一投影。
     */
    public boolean replaceMassSingleShowProjection(Long accountId, MailSendContentVo mailContent) {
        baseMapper.deleteProjectionByMailId(mailContent.getMailId());
        return initTimedRecord(accountId, mailContent);
    }

    /**
     * 群发单显改为立即发送时清除可能残留的普通定时投影。
     */
    public void removeMassSingleShowProjection(Long mailId) {
        baseMapper.deleteProjectionByMailId(mailId);
    }

    /**
     * 扫描未完成所有定时邮件任务
     *
     * @return #{@link MailTimedRecord}
     */
    public List<MailTimedRecord> scanAllUnTimed() {
        return mailTimedRecordMapper.scanAllUnTimed();
    }

    /**
     * 更新邮件定时发送任务状态
     *
     * @param timedRecords 任务ids
     */
    public void updateTimedStatus(List<MailTimedRecord> timedRecords) {
        if (CollUtil.isEmpty(timedRecords)) {
            return;
        }
        mailTimedRecordMapper.updateTimedStatus(timedRecords);
    }


    /**
     * 修改定时邮件发送时间
     *
     * @param timedVo 执行时间
     * @return 新增结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> updateExpectSendTime(MailTimedVo timedVo) {
        singleShowMutationGuard.assertNoDurableTaskForOrdinaryMutation(timedVo.getMailId());
        MailTimedRecord timedRecord = getByMailId(timedVo.getMailId());
        if (Objects.isNull(timedRecord)) {
            return BaseResult.ofFail(MailErrorCode.MAIL_INFO_NO_EXIST);
        }
        if (Objects.equals(MailSendStatusEnum.SUCCESS.getKey(), timedRecord.getExecuteStatus())) {
            return BaseResult.ofFail(MailErrorCode.MAIL_TIMED_SEND_ALREADY);
        }
        timedRecord.setZoneSendTime(timedVo.getZoneSendTime());
        timedRecord.setUtcZoneCode(timedVo.getUtcZoneCode());
        timedRecord.setExpectSendTime(timedVo.getExpectSendTime());
        return BaseResult.ofSuccess(baseMapper.updateById(timedRecord));
    }


    /**
     * 根据邮件ID获取邮件定时记录。
     *
     * @param mailId 邮件的唯一标识符。
     * @return 返回匹配的邮件定时记录，如果没有找到，则返回null。
     */
    public MailTimedRecord getByMailId(Long mailId) {
        LambdaQueryWrapper<MailTimedRecord> lq = new LambdaQueryWrapper<>();
        lq.eq(MailTimedRecord::getMailId, mailId);
        return baseMapper.selectOne(lq);
    }


    /**
     * 删除定时邮件
     *
     * @param accountId 邮箱账号id
     * @param mailId    邮件id
     */
    @Transactional(rollbackFor = Exception.class)
    public int deleteTimedRecord(Long accountId, Long mailId) {
        singleShowMutationGuard.assertNoDurableTaskForOrdinaryMutation(mailId);
        return baseMapper.deleteTimedRecord(accountId, mailId);
    }


    /**
     * 删除定时邮件
     *
     * @param mailIds 邮件ids
     */
    public void deleteTimedRecordByMailIds(List<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }
        baseMapper.deleteTimedRecordByMailIds(mailIds);
    }

    /**
     * 根据账号ID物理删除定时记录
     * @param accountId 账号ID
     */
    public void deleteByAccountId(Long accountId) {
        if (accountId == null) {
            return;
        }
        baseMapper.deleteOrdinaryByAccountId(accountId);
    }

    public void updateMassSingleShowProjection(Long mailId, Date expectSendTime,
                                               String utcZoneCode, Date zoneSendTime) {
        baseMapper.updateMassSingleShowProjection(mailId, expectSendTime, utcZoneCode, zoneSendTime);
    }

    public void cancelMassSingleShowProjection(Long mailId) {
        baseMapper.cancelMassSingleShowProjection(mailId);
    }

    public void completeMassSingleShowProjection(Long mailId, Integer executeStatus) {
        baseMapper.completeMassSingleShowProjection(mailId, executeStatus);
    }

}
