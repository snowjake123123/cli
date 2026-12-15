package com.huake.erp.mail.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.file.api.feign.RemoteSysFileService;
import com.huake.erp.mail.dao.MailSendLogMapper;
import com.huake.erp.mail.entity.MailContent;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailSendErrorLog;
import com.huake.erp.mail.enums.MailSendStatusEnum;
import com.huake.erp.mail.service.impl.MailSendServiceImpl;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.send.MailSendContentVo;
import com.huake.erp.mail.vo.send.MailSendResult;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.system.vo.resp.SysObjFileVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 邮件发送异常日志
 *
 * @author xiaokang
 * @since 2024-05-09
 */
@Slf4j
@Service
public class MailSendLogService extends ServiceImpl<MailSendLogMapper, MailSendErrorLog> {

    @Resource
    private MailSendInfoService mailSendInfoService;

    @Resource
    private MailInfoService mailInfoService;

    @Resource
    private MailContentService mailContentService;

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    @Resource
    private RemoteSysFileService remoteSysFileService;

    @Resource
    private MailSendServiceImpl mailSendServiceImpl;

    /**
     * 记录邮件发送失败日志
     *
     * @param mailIds 发送失败邮件id
     */
    public void saveMailSendLog(Set<Long> mailIds, MailInfo mailSendInfo) {
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }
        Collection<Long> saveMailIds;
        List<MailSendErrorLog> sendErrorLogs = getByMailIds(mailIds);
        List<Long> existMailIds = sendErrorLogs.stream().map(MailSendErrorLog::getMailId).collect(Collectors.toList());
        if (CollUtil.isEmpty(existMailIds)) {
            saveMailIds = new ArrayList<>(mailIds);
        } else {
            saveMailIds = CollUtil.subtract(mailIds, existMailIds);
            // 已保存的邮件id，更新重试次数和重试时间
            incrementMailSendLog(Sets.newHashSet(existMailIds));
        }
        List<MailSendErrorLog> mailSendErrorLogs = saveMailIds.stream().map(mailId -> {
            MailSendErrorLog mailSendErrorLog = new MailSendErrorLog();
            mailSendErrorLog.setMailId(mailId);
            mailSendErrorLog.setRetrySendCount(0);
            mailSendErrorLog.setRetrySendTime(null);
            mailSendErrorLog.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            mailSendErrorLog.setOrgId(ObjectUtils.isEmpty(mailSendInfo.getOrgId()) ? 0L : mailSendInfo.getOrgId());
            mailSendErrorLog.setTenantId(ObjectUtils.isEmpty(mailSendInfo.getTenantId()) ? 0L : mailSendInfo.getTenantId());
            mailSendErrorLog.setFinalSendResult(MailSendStatusEnum.FAILED.getKey());
            return mailSendErrorLog;
        }).toList();
        if (CollUtil.isNotEmpty(mailSendErrorLogs)) {
            baseMapper.insertBatch(mailSendErrorLogs);
        }
    }

    /**
     * 记录邮件发送失败日志
     *
     * @param mailIds 发送失败邮件id
     */
    public void incrementMailSendLog(Set<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }

        List<MailSendErrorLog> sendErrorLogs = getByMailIds(mailIds);
        Date date = new Date();
        for (MailSendErrorLog sendErrorLog : sendErrorLogs) {
            sendErrorLog.setRetrySendCount(sendErrorLog.getRetrySendCount() + 1);
            sendErrorLog.setRetrySendTime(date);
            sendErrorLog.setFinalSendResult(MailSendStatusEnum.FAILED.getKey());
        }
        baseMapper.updateFinalResult(sendErrorLogs);
    }

    /**
     * 更新邮件发送失败日志
     *
     * @param mailIds 发送失败邮件id
     */
    public void updateFinalResultOk(Set<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }

        List<MailSendErrorLog> sendErrorLogs = getByMailIds(mailIds);
        Date date = new Date();
        for (MailSendErrorLog sendErrorLog : sendErrorLogs) {
            sendErrorLog.setRetrySendCount(sendErrorLog.getRetrySendCount() + 1);
            sendErrorLog.setRetrySendTime(date);
            sendErrorLog.setFinalSendResult(MailSendStatusEnum.SUCCESS.getKey());
        }
        baseMapper.updateFinalResult(sendErrorLogs);
    }


    private List<MailSendErrorLog> getByMailIds(Set<Long> mailIds) {
        return baseMapper.getByMailIds(mailIds);
    }

    /**
     * 查询所有发送失败的邮件记录
     *
     * @return #{@link MailSendErrorLog}
     */
    public Set<MailSendErrorLog> scanAllSendFailMail() {
        return baseMapper.scanAllSendFailMail();
    }

    public void sendFailedInspection() {
        log.info("邮件发送失败巡检任务开始");
        try {
            // 1、查询所有发送失败的邮件记录
            Set<MailSendErrorLog> sendErrorLogs = scanAllSendFailMail();
            if (CollUtil.isEmpty(sendErrorLogs)) {
                return;
            }
            // 2、查询发送失败的邮件信息
            Set<Long> mailIds = sendErrorLogs.stream().map(MailSendErrorLog::getMailId).collect(Collectors.toSet());
            List<MailInfo> mailSendInfos = mailInfoService.getMailsByIds(mailIds);
            if (CollUtil.isEmpty(mailSendInfos)) {
                return;
            }

            // 过滤发送成功的邮件ids
            Set<Long> successMailIds = mailSendInfos.stream().filter(mailSendInfo -> MailSendStatusEnum.SUCCESS.getKey().equals(mailSendInfo.getSendStatus()))
                    .map(MailInfo::getMailId).collect(Collectors.toSet());
            // 过滤发送失败邮件ids
            Set<MailInfo> failedMails = mailSendInfos.stream().filter(mailSendInfo -> MailSendStatusEnum.FAILED.getKey().equals(mailSendInfo.getSendStatus())).collect(Collectors.toSet());
            Set<Long> failedMailIds = new HashSet<>();
            if (CollUtil.isNotEmpty(failedMails)) {
                // 补偿重新发送
                List<Long> accountIds = failedMails.stream().map(MailInfo::getAccountId).toList();
                List<MailAccountVo> mailAccountVos = mailAccountInfoService.getAllEnableAccountByAccountIds(accountIds);
                if (mailAccountVos.isEmpty()) {
                    return;
                }
                // 获取过滤后的账户ID集合
                Set<Long> regionAccountIds = mailAccountVos.stream().map(MailAccountVo::getAccountId).collect(Collectors.toSet());
                // 过滤failedMails，只保留匹配region的账户对应的邮件
                failedMails = failedMails.stream().filter(mailSendInfo -> regionAccountIds.contains(mailSendInfo.getAccountId())).collect(Collectors.toSet());

                // 重新生成failedMailIds
                failedMailIds = failedMails.stream().map(MailInfo::getMailId).collect(Collectors.toSet());

                Map<Long, SysObjFileVo> mailFileMap = remoteSysFileService.getFileByObjIdsIgnoreTenant(Lists.newArrayList(failedMailIds), FileObjTypeEnum.MAIL_ATTACHMENT.getObjType()).getData();

                // 查询邮件正文
                List<MailContent> mailSendContents = mailContentService.selectByMailIds(Lists.newArrayList(failedMailIds));
                Map<Long, MailContent> sendContentMap = mailSendContents.stream().collect(Collectors.toMap(MailContent::getMailId, Function.identity()));

                // 处理邮箱账号分管人信息
                List<SecurityUserInfo> securityUserInfos = mailAccountInfoService.dealMailAccountUser(mailAccountVos);
                if (CollUtil.isEmpty(securityUserInfos)) {
                    return;
                }
                Map<String, List<MailInfo>> accountOrgMailMap = failedMails.stream().collect(Collectors.groupingBy(v -> "" + v.getAccountId() + v.getOrgId()));
                // 按用户分组 方便构建用户上下文
                Map<Long, List<MailAccountVo>> userAccountMap = mailAccountVos.stream()
                        .filter(mailAccountVo -> mailAccountVo.getUserId() != null)
                        .collect(Collectors.groupingBy(MailAccountVo::getUserId));
                String threadName = Thread.currentThread().getName();
                threadName = threadName.replace(CommonConstants.VIR_POOL_MAIL, "");
                Thread.currentThread().setName(CommonConstants.VIR_POOL_MAIL + threadName);
                for (SecurityUserInfo securityUserInfo : securityUserInfos) {
                    List<MailAccountVo> userMailAccounts = userAccountMap.get(securityUserInfo.getUserId());
                    if (CollUtil.isEmpty(userMailAccounts)) {
                        continue;
                    }
                    // 某用户按不同的组织分组
                    Map<Long, List<MailAccountVo>> userOrgAccountMap = userMailAccounts.stream().collect(Collectors.groupingBy(MailAccountVo::getOrgId));
                    Set<Long> finalFailedMailIds = failedMailIds;
                    userOrgAccountMap.forEach((orgId, orgAccounts) -> {
                        try {
                            SecurityUserInfo userInfo = BeanUtil.copyProperties(securityUserInfo, SecurityUserInfo.class);
                            userInfo.setOrgId(orgId);
                            HuakeSecurityContextHolder.setContext(userInfo);
                            // 开始执行重试发送
                            for (MailAccountVo orgAccount : orgAccounts) {
                                List<MailInfo> orgMails = accountOrgMailMap.get("" + orgAccount.getAccountId() + orgId);
                                for (MailInfo mailSendInfo : orgMails) {
                                    if (sendContentMap.containsKey(mailSendInfo.getMailId())) {
                                        mailSendInfo.setContent(sendContentMap.get(mailSendInfo.getMailId()).getContent());
                                    }
                                    retrySend(securityUserInfo, orgAccount, mailSendInfo, finalFailedMailIds, successMailIds, mailFileMap);
                                }
                            }
                        } catch (Exception e) {
                            log.error("mailSendLogHandler error ", e);
                        } finally {
                            HuakeSecurityContextHolder.clearContext();
                        }
                    });
                }
            }
            // 更新成功
            if (CollUtil.isNotEmpty(successMailIds)) {
                mailSendInfoService.onlyUpdateMailSendStatus(successMailIds, MailSendStatusEnum.SUCCESS.getKey());
                updateFinalResultOk(successMailIds);
            }
            // 更新失败记录
            if (CollUtil.isNotEmpty(failedMailIds)) {
                incrementMailSendLog(failedMailIds);
            }
        } finally {
            log.info("邮件发送失败巡检任务结束");
        }
    }


    private void retrySend(SecurityUserInfo securityUserInfo, MailAccountVo orgAccount, MailInfo mailInfo,
                           Set<Long> failedMails, Set<Long> successMailIds, Map<Long, SysObjFileVo> mailFileMap) {
        try {
            MailSendContentVo mailContent = MailSendContentVo.convertSendContent(mailInfo);
            SysObjFileVo objFileVo = mailFileMap.get(mailInfo.getMailId());
            if (Objects.nonNull(objFileVo)) {
                // 处理邮件附件
                mailContent.setSysFiles(objFileVo.getFiles());
            }
            MailSendResult mailSendResult = mailSendServiceImpl.inspectionRetrySend(mailInfo, mailContent, orgAccount, securityUserInfo);
            if (mailSendResult.getSendStatus().equals(MailSendStatusEnum.SUCCESS.getKey())) {
                failedMails.remove(mailInfo.getMailId());
                successMailIds.add(mailInfo.getMailId());
            }
        } catch (Exception e) {
            log.error("job retrySend exception ", e);
        }
    }

    /**
     * 根据邮件ID列表物理删除发送异常日志
     * @param mailIds 邮件ID列表
     */
    public void deleteByMailIds(List<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }
        remove(new LambdaQueryWrapper<MailSendErrorLog>()
                .in(MailSendErrorLog::getMailId, mailIds));
    }

}
