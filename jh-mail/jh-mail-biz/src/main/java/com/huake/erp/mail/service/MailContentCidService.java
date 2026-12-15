package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.lang.Tuple;
import cn.hutool.core.text.CharSequenceUtil;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.vo.MailAllFieldVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 邮件收件记录服务实现类
 *
 * @author sunxk
 * @since 2023-02-13
 */
@Slf4j
@Service
public class MailContentCidService {

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    @Resource
    private IMailClientService mailClientService;

    @Resource
    private MailInfoService mailInfoService;

    @Resource
    private MailContentService mailContentService;


    @Resource(name = "threadPoolTaskExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;


    /**
     * 处理邮件cid内嵌图片正文信息
     *
     * @param accountId 邮箱账号id
     * @param folderId  邮件箱文件夹id
     * @param start     开始时间
     * @param end       结束时间
     */
    @Transactional(rollbackFor = Exception.class)
    public void coverMailContent(Long accountId, Long folderId, String start, String end) {
        log.info("dealMailUidContent start accountId ={} folderId = {} start ={} end ={}", accountId, folderId, start, end);
        // 总体思路
        // 1、确定邮件范围
        // 2、通过uid查询服务器邮件信息
        // 3、重新上传cid对应图片内容
        // 4、更新邮件内容
        MailAccountVo mailAccountVo = mailAccountInfoService.getAccountCacheById(accountId);
        if (Objects.isNull(mailAccountVo)) {
            return;
        }
        MailFolderInfo mailFolderInfo = mailAccountVo.findFolderThrow(folderId);
        String folderName = mailFolderInfo.getFolderName();
        threadPoolTaskExecutor.execute(() -> {
            log.info("dealMailUidContent-1 start accountId ={} folderId = {} folderName ={} start ={} end ={}", accountId, folderId, folderName, start, end);
            Date startDate;
            Date endDate;
            if (CharSequenceUtil.isBlank(start)) {
                startDate = DateUtil.beginOfMonth(new Date());
            } else {
                startDate = DateUtil.parse(start, DatePattern.NORM_DATETIME_PATTERN);
            }
            if (CharSequenceUtil.isBlank(end)) {
                endDate = DateUtil.endOfMonth(new Date());
            } else {
                endDate = DateUtil.parse(end, DatePattern.NORM_DATETIME_PATTERN);
            }
            log.info("dealMailUidContent-thread start accountId ={} folderName = {} startDate ={} endDate ={}", accountId, folderName, startDate, endDate);
            if (Objects.nonNull(accountId)) {
                reParseReceiveMails(accountId, mailFolderInfo, startDate, endDate);
            } else {
                for (MailAccountVo accountVo : mailAccountInfoService.getAllEnableAndSyncAccount()) {
                    reParseReceiveMails(accountVo.getAccountId(), mailFolderInfo, startDate, endDate);
                }
            }
        });
    }


    /**
     * 重新解析邮件收件箱
     *
     * @param accountId      邮箱账号id
     * @param mailFolderInfo 邮箱文件夹信息
     * @param startDate      开始时间
     * @param endDate        结束时间
     */
    public void reParseReceiveMails(Long accountId, MailFolderInfo mailFolderInfo, Date startDate, Date endDate) {
        RecordTimeUtil.task("[receive-box] dealMailUidContent");
        RecordTimeUtil.start("[receive-box] getAccountById");
        try {
            MailAccountVo mailAccountVo = mailAccountInfoService.getAccountCacheById(accountId);
            if (Objects.isNull(mailAccountVo)) {
                return;
            }

            // 2、邮箱账号分管人信息
            List<SecurityUserInfo> securityUserInfos = mailAccountInfoService.dealMailAccountUser(Lists.newArrayList(mailAccountVo));
            if (CollUtil.isEmpty(securityUserInfos)) {
                return;
            }
            // 3、查询邮件范围
            RecordTimeUtil.stop();
            RecordTimeUtil.start("[receive-box] selectReceiveMails");
            List<MailDetailVo> mailInfos = mailInfoService.selectReceiveMails(accountId, startDate, endDate);
            RecordTimeUtil.stop();
            if (CollUtil.isEmpty(mailInfos)) {
                return;
            }
            log.info("dealMailUidContent scan mail count {}", CollUtil.size(mailInfos));
            doUpdateMailReceiveContents(mailAccountVo, mailFolderInfo, mailInfos);
        } finally {
            RecordTimeUtil.printAndClear();
        }
    }


    /**
     * 发起接收请求
     */
    public void doUpdateMailReceiveContents(MailAccountVo accountVo, MailFolderInfo mailFolderInfo, List<MailDetailVo> mailInfos) {
        Set<Long> syncUidList = new HashSet<>();
        Map<String, Long> uidMailIdMap = new HashMap<>();
        RecordTimeUtil.start("convertAndCheckMail");
        Set<String> uid = new HashSet<>();
        for (MailInfo mailInfo : mailInfos) {
            uid.add(mailInfo.getUid());
            syncUidList.add(Long.parseLong(mailInfo.getUid()));
            uidMailIdMap.put(mailInfo.getUid(), mailInfo.getMailId());
        }
        // 校验邮箱账号有效性
        MailAuthInfo mailAuthInfo = mailClientService.convertAndCheckMail(accountVo);
        mailAuthInfo.setUidMailIdMap(uidMailIdMap);
        RecordTimeUtil.stop();
        // 查询邮箱账号的所有邮件uid信息 包含已删除的邮件
        RecordTimeUtil.start("receiveMailByUid");
        List<MailAllFieldVo> mailAllFieldVos = mailClientService.receiveMailByUidList(mailAuthInfo, mailFolderInfo, syncUidList);
        RecordTimeUtil.stop();
        if (CollUtil.isEmpty(mailAllFieldVos)) {
            log.error("reParseReceiveMails not found uid = {}", uid);
            return;
        }
        // 保存邮件附件 todo注意getUser
        RecordTimeUtil.start("saveMailAttachment");
        List<Tuple> attachmentList = Lists.newArrayList();
        mailAllFieldVos.stream().filter(s -> CollUtil.isNotEmpty(s.getTuples()))
                .forEach(v -> attachmentList.addAll(v.getTuples()));
        List<Long> deleteMailIds = mailInfos.stream().map(MailInfo::getMailId).toList();
        mailInfoService.saveMailAttachment(attachmentList, deleteMailIds, accountVo.getTenantId(), accountVo.getOrgId(), accountVo.getUserId());
        RecordTimeUtil.stop();
        // 更新填充邮件内容
        RecordTimeUtil.start("updateMailReceiveContents");
        mailContentService.updateMailContents(mailAllFieldVos);

        // 更新邮件附件标识、主题、抄送人、密送人等字段
        List<MailInfo> updateReceiveInfos = Lists.newArrayList();
        Map<Long, MailAllFieldVo> allFieldVoMap = mailAllFieldVos.stream().collect(Collectors.toMap(MailAllFieldVo::getMailId, Function.identity()));
        for (MailInfo receiveInfo : mailInfos) {
            if (!allFieldVoMap.containsKey(receiveInfo.getMailId())) {
                continue;
            }
            MailAllFieldVo allFieldVo = allFieldVoMap.get(receiveInfo.getMailId());
            receiveInfo.setHasAttachment(allFieldVo.getHasAttachment());
            receiveInfo.setSubject(allFieldVo.getSubject());
            receiveInfo.setCcAddress(allFieldVo.getCcAddress());
            receiveInfo.setReceiveAddress(allFieldVo.getReceiveAddress());
            receiveInfo.setBccAddress(allFieldVo.getBccAddress());
            receiveInfo.setFromPerson(allFieldVo.getFromPerson());
            receiveInfo.setFromAddress(allFieldVo.getFromAddress());
            updateReceiveInfos.add(receiveInfo);
        }
        // 覆盖更新邮件收件箱
        if (CollUtil.isNotEmpty(updateReceiveInfos)) {
            mailInfoService.coverUpdateReceiveMails(updateReceiveInfos);
        }
        RecordTimeUtil.stop();
    }


    /**
     * 给指定账号指定邮件内容覆盖
     *
     * @param accountId 邮箱账号id
     * @param folderId  文件夹id
     * @param mailId    邮件id
     */
    public Boolean coverMailContentSingle(Long accountId, Long folderId, Long mailId) {
        RecordTimeUtil.task("coverMailContentSingle");
        RecordTimeUtil.start("getAccountById");
        try {
            MailAccountVo mailAccountVo = mailAccountInfoService.getAccountCacheById(accountId);
            if (Objects.isNull(mailAccountVo)) {
                return false;
            }
            MailFolderInfo mailFolderInfo = mailAccountVo.findFolderThrow(folderId);

            // 2、邮箱账号分管人信息
            List<SecurityUserInfo> securityUserInfos = mailAccountInfoService.dealMailAccountUser(Lists.newArrayList(mailAccountVo));
            if (CollUtil.isEmpty(securityUserInfos)) {
                return false;
            }
            // 3、查询邮件范围
            RecordTimeUtil.stop();
            RecordTimeUtil.start("selectReceiveMails");
            MailDetailVo mailInfo = mailInfoService.getReceiveDetailByMailId(mailId);
            RecordTimeUtil.stop();
            if (Objects.isNull(mailInfo)) {
                return false;
            }
            doUpdateMailReceiveContents(mailAccountVo, mailFolderInfo, Lists.newArrayList(mailInfo));
            return true;
        } catch (Exception e) {
            log.error("dealMailUidContentSingle exception", e);
        } finally {
            RecordTimeUtil.printAndClear();
        }
        return false;
    }

}

