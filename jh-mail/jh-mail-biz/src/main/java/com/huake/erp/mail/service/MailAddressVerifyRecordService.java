package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.mail.dao.MailAddressVerifyRecordMapper;
import com.huake.erp.mail.entity.MailAddressVerifyRecord;
import com.huake.erp.mail.util.MxSmtpEmailVerifier;
import com.huake.erp.system.api.feign.RemoteSysContactService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 邮件地址有效性校验记录
 *
 * @author xiaokang
 * @since 2025-05-26
 */
@Slf4j
@Service
public class MailAddressVerifyRecordService extends ServiceImpl<MailAddressVerifyRecordMapper, MailAddressVerifyRecord> {

    @Resource
    private RemoteSysContactService remoteSysContactService;

    @Resource
    private MailAddressVerifyRecordWriter recordWriter;

    /**
     * 检测邮箱地址是否可用
     *
     * @param mails 邮箱账号信息
     * @return 邮箱账号可用信息
     */
    public List<MailAddressVerifyRecord> verify(Set<String> mails) {
        if (CollUtil.isEmpty(mails)) {
            return List.of();
        }
        List<MailAddressVerifyRecord> verifyRecordList = baseMapper.selectByIds(mails);
        // 校验过的记录
        List<String> verifyMails = verifyRecordList.stream().map(MailAddressVerifyRecord::getMailAddress).collect(Collectors.toList());
        // 未校验过的记录
        Collection<String> unVerifyRecords = CollUtil.subtract(mails, verifyMails);
        // 所有需要校验的记录
        if (CollUtil.isEmpty(unVerifyRecords)) {
            return verifyRecordList;
        }
        List<MailAddressVerifyRecord> verifyVos = new ArrayList<>();
        unVerifyRecords.forEach(mail -> verifyVos.add(new MailAddressVerifyRecord(mail)));
        try {
            MxSmtpEmailVerifier.doVerify(verifyVos);
        } catch (Exception e) {
            log.error("verify failed ", e);
        }
        // 未完成的探测不能覆盖其他请求已写入的结果。排序可减少并发批次反向加锁。
        List<MailAddressVerifyRecord> completedRecords = verifyVos.stream()
                .filter(record -> record.getIsValid() != null && record.getVerifyDate() != null && record.getVerifyResult() != null)
                .sorted(Comparator.comparing(MailAddressVerifyRecord::getMailAddress,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
        if (CollUtil.isNotEmpty(completedRecords)) {
            recordWriter.saveResults(completedRecords);
        }
        verifyVos.addAll(verifyRecordList);
        return verifyVos;
    }


    /**
     * 删除30天以上的邮件地址校验记录
     */
    public void deleteOver30dayAddress() {
        log.info("删除30天以上的邮件地址校验记录");
        LambdaUpdateWrapper<MailAddressVerifyRecord> luw = new LambdaUpdateWrapper<>();
        luw.lt(MailAddressVerifyRecord::getVerifyDate, DateUtil.offsetDay(new Date(), -30));
        baseMapper.delete(luw);
        log.info("删除30天以上的邮件地址校验记录完成");
    }

    /**
     * 通过测试入口校验联系人邮箱。
     */
    public List<MailAddressVerifyRecord> verifyTest() {
        Set<String> mails = remoteSysContactService.getAllTenContactMails().getData();
        return verify(mails);
    }
}
