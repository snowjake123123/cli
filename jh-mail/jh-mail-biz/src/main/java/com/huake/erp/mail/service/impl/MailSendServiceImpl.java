package com.huake.erp.mail.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.mail.MailAccount;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.StringPool;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.file.api.feign.RemoteFileRelatedSearchService;
import com.huake.erp.file.api.feign.RemoteSysFileRelatedService;
import com.huake.erp.file.api.feign.RemoteSysFileService;
import com.huake.erp.file.api.message.FileMessage;
import com.huake.erp.file.api.vo.OssMailFileVo;
import com.huake.erp.mail.api.checker.MailIdUtil;
import com.huake.erp.mail.api.dto.MailSendDto;
import com.huake.erp.mail.api.dto.MassSingleShowSendDto;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.api.vo.MailVo;
import com.huake.erp.mail.constants.MailCommonConstant;
import com.huake.erp.mail.constants.MassSingleShowConstants;
import com.huake.erp.mail.dao.MailSingleShowDetailMapper;
import com.huake.erp.mail.entity.MailContent;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailReadStatus;
import com.huake.erp.mail.entity.MailSingleShowDetail;
import com.huake.erp.mail.entity.MailSingleShowTask;
import com.huake.erp.mail.entity.MailTimedRecord;
import com.huake.erp.mail.enums.MailSendStatusEnum;
import com.huake.erp.mail.enums.MailSendTrafficClass;
import com.huake.erp.mail.enums.MimeTypeEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.util.MailAttachmentFileNameValidator;
import com.huake.erp.mail.exception.MailSendDeferredException;
import com.huake.erp.mail.exception.MailSendOutcomeUnknownException;
import com.huake.erp.mail.exception.MailSendRetryableException;
import com.huake.erp.mail.pool.MailConnectionPoolManager;
import com.huake.erp.mail.service.IMailClientService;
import com.huake.erp.mail.service.IMailSendService;
import com.huake.erp.mail.service.MailAccountInfoService;
import com.huake.erp.mail.service.MailCommonService;
import com.huake.erp.mail.service.MailContactsService;
import com.huake.erp.mail.service.MailContentService;
import com.huake.erp.mail.service.MailInfoService;
import com.huake.erp.mail.service.MailPushMsgService;
import com.huake.erp.mail.service.MailReadStatusService;
import com.huake.erp.mail.service.MailSendAdmissionGovernor;
import com.huake.erp.mail.service.MailSendInfoService;
import com.huake.erp.mail.service.MailSendLogService;
import com.huake.erp.mail.service.MailSendTraceService;
import com.huake.erp.mail.service.MailSingleShowDetailService;
import com.huake.erp.mail.service.MailSingleShowMutationGuard;
import com.huake.erp.mail.service.MailSingleShowTaskService;
import com.huake.erp.mail.service.MailTimedRecordService;
import com.huake.erp.mail.util.MailCacheUtil;
import com.huake.erp.mail.util.MailSendUtil;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.mail.vo.send.ImageMailVo;
import com.huake.erp.mail.vo.send.MailSendContentVo;
import com.huake.erp.mail.vo.send.MailSendResult;
import com.huake.erp.mail.vo.send.MailTimedVo;
import com.huake.erp.mail.vo.send.MassSingleShowAcceptanceVo;
import com.huake.erp.mail.vo.send.MassSingleShowStatusVo;
import com.huake.erp.mail.vo.send.MassSingleShowTaskVo;
import com.huake.erp.message.enums.MessagePushEnum;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.vo.mail.MailFollowedVo;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.vo.resp.SysObjFileRelVo;
import com.huake.erp.model.system.vo.resp.SysObjFileVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.mail.service.MailFollowupEventService;
import com.huake.erp.system.api.vo.MailFollowupActionReqVo;
import com.huake.erp.system.api.feign.RemoteSysParamSettingService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Transport;
import javax.mail.internet.MimeMessage;
import javax.mail.search.MessageIDTerm;
import javax.servlet.http.HttpServletRequest;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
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
 * 邮件发送服务
 *
 * @author xiaokang
 * @since 2023-02-03
 */
@Slf4j
@Service
public class MailSendServiceImpl implements IMailSendService {

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    @Resource
    private MailSendServiceImpl selfService;

    @Resource
    private IMailClientService mailClientService;

    @Resource
    private MailSendLogService mailSendLogService;

    @Resource
    private MailContentService mailContentService;

    @Resource
    private MailContactsService mailContactsService;

    @Resource
    private MailSendInfoService mailSendInfoService;

    @Resource
    private MailInfoService mailInfoService;

    @Resource
    private MailCommonService mailCommonService;

    @Resource
    private RemoteSysFileService remoteSysFileService;

    @Resource
    private RemoteSysFileRelatedService remoteFileRelatedService;

    @Resource
    private RemoteFileRelatedSearchService remoteFileRelatedSearchService;

    @Resource
    private MailTimedRecordService mailTimedRecordService;

    @Resource
    private MailFollowupEventService mailFollowupEventService;

    @Resource
    private MailSendTraceService mailSendTraceService;

    @Resource
    private HttpServletRequest servletRequest;

    @Resource
    private MailPushMsgService mailPushMsgService;

    @Resource
    private MailReadStatusService mailReadStatusService;

    @Resource
    @Lazy
    private RemoteSysParamSettingService remoteSysParamSettingService;

    @Resource
    private MailConnectionPoolManager mailConnectionPoolManager;

    @Resource
    private OutboxService outboxService;

    @Resource
    private MailSingleShowDetailService mailSingleShowDetailService;

    @Resource
    private MailSingleShowDetailMapper mailSingleShowDetailMapper;

    @Resource
    private MailSendAdmissionGovernor mailSendAdmissionGovernor;

    @Resource
    @Lazy
    private MailSingleShowTaskService mailSingleShowTaskService;

    @Resource
    private MailSingleShowMutationGuard singleShowMutationGuard;


    /**
     * 准备邮件发送
     *
     * @param accountId   邮箱账号id
     * @param mailId      邮件id
     * @param mailContent 邮件内容信息
     * @return obj
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<MailSendResult> prepareSend(Long accountId, Long mailId, MailSendContentVo mailContent) {
        log.info("prepareSend accountId = {}, mailId = {}", accountId, mailId);
        // 校验邮件参数
        if (Boolean.TRUE.equals(mailContent.getIsReplay()) && Objects.isNull(mailContent.getReplayMailId())) {
            return BaseResult.ofFail(MailErrorCode.MAIL_REPLAY_MAIL_ID_CANNOT_BE_EMPTY);
        }
        MailInfo mailInfo = null;
        MailAccountVo accountVo = mailAccountInfoService.getAccountCacheById(accountId);
        boolean acceptedMassSingleShow = isAcceptedMassSingleShow(mailContent);
        boolean isNewMail = false;
        if (mailId == null || Objects.equals(mailId, NumberConstants.LONG_ZERO)) {
            mailId = IdWorker.getId();
            isNewMail = true;
        }
        // 上锁 这里上锁无实际含义 为了避免收信和发信时重复收到发件
        MailCacheUtil.trySendTaskLock(accountVo.getTenantId(), accountVo.getOrgId(), accountId);
        boolean trySendLock = MailCacheUtil.trySendLock(mailId);
        if (!trySendLock) {
            return BaseResult.ofFail(MailErrorCode.MAIL_SEND_LOCKED);
        }
        MailSendResult mailSendResult;
        try {
            if (!isNewMail) {
                if (!acceptedMassSingleShow) {
                    singleShowMutationGuard.assertNoDurableTaskForOrdinaryMutation(mailId);
                    mailInfo = mailSendInfoService.getById(mailId);
                    // 普通邮件保留原有前置校验；群发单显由 accept 持锁后先处理幂等回放再校验状态。
                    if (Objects.nonNull(mailInfo)) {
                        if (NormalDeleteEnum.DELETED.getKey().equals(mailInfo.getDeleteFlag())) {
                            log.warn("draft mail has been deleted accountId = {} mailId = {}", accountId, mailId);
                            return BaseResult.ofFail(MailErrorCode.CAN_NOT_SAVE_DEL_DRAFT_MAIL);
                        }
                        if (MailSendStatusEnum.SUCCESS.getKey().equals(mailInfo.getSendStatus())) {
                            log.warn("draft mail has been sent accountId = {} mailId = {}", accountId, mailId);
                            return BaseResult.ofFail(MailErrorCode.MAIL_DRAFT_HAS_SEND);
                        }
                    }
                }
            }
            mailContent.setMailId(mailId);
            MassSingleShowAcceptanceVo acceptance = null;
            if (acceptedMassSingleShow) {
                acceptance = mailSingleShowTaskService.accept(mailId, mailContent, accountVo,
                        SecurityUtil.getUser(), !isNewMail);
                if (acceptance.isReplayed()) {
                    return BaseResult.ofSuccess(toAcceptedResult(acceptance));
                }
                if (!isNewMail) {
                    // accept 已持有主邮件行锁，重新读取以免覆盖锁前并发提交的新状态。
                    mailInfo = mailSendInfoService.getById(mailId);
                }
            }
            prepareFollowupContext(mailInfo, mailContent);
            dealMailFile(mailId, mailContent);
            // 保存邮件发送记录并异步发送
            mailSendResult = recordAndAsyncSend(mailInfo, accountId, mailContent, accountVo, acceptance);
            if (Objects.nonNull(mailSendResult) && MailSendStatusEnum.FAILED.getKey().equals(mailSendResult.getSendStatus())) {
                log.error("prepareSend failed accountId = {} , mailId = {} , errorMsg = {}", accountId, mailId, mailSendResult.getErrorMsg());
                // 事务强制回滚
                if (StringUtils.isBlank(mailSendResult.getErrorMsg())) {
                    mailSendResult.setErrorMsg(MailErrorCode.MAIL_SEND_ERROR.getMessage());
                }
                throw new ServiceException(MailErrorCode.MAIL_SEND_ERROR);
            }
            return BaseResult.ofSuccess(mailSendResult);
        } finally {
            // 释放发送锁
            MailCacheUtil.releaseSendLock(mailId);
        }
    }

    /**
     * 保存邮件发送记录并异步发送
     *
     * @param mailSendInfo 原邮件信息
     * @param accountId    邮箱账号id
     * @param content      邮件内容信息
     * @param account      邮箱账号信息
     * @return #{@link MailSendResult}
     */
    public MailSendResult recordAndAsyncSend(MailInfo mailSendInfo, Long accountId, MailSendContentVo content, MailAccountVo account) {
        return recordAndAsyncSend(mailSendInfo, accountId, content, account, null);
    }

    private MailSendResult recordAndAsyncSend(MailInfo mailSendInfo, Long accountId, MailSendContentVo content,
                                              MailAccountVo account,
                                              MassSingleShowAcceptanceVo acceptance) {
        MailSendResult mailSendResult = new MailSendResult();
        boolean isSingleShow = Boolean.TRUE.equals(content.getMassSendSingleShow());
        boolean needSend = !Boolean.TRUE.equals(content.getIsTimed()) && !Boolean.TRUE.equals(content.getIsDraft());

        if (Boolean.TRUE.equals(content.getIsTimed()) || Boolean.TRUE.equals(content.getIsDraft())) {
            mailSendResult.setSendStatus(MailSendStatusEnum.UN_SEND.getKey());
        } else if (isSingleShow) {
            mailSendResult.setSendStatus(MailSendStatusEnum.SENDING.getKey());
        }

        // 记录邮件发送记录
        MailInfo sendInfo = saveSendRecord(mailSendInfo, accountId, content, account, mailSendResult);
        mailSendResult.setSendInfo(sendInfo);
        applyAcceptance(mailSendResult, acceptance);
        if (acceptance != null) {
            if (Boolean.TRUE.equals(content.getIsTimed())) {
                if (!mailTimedRecordService.replaceMassSingleShowProjection(accountId, content)) {
                    throw new ServiceException(MailErrorCode.MAIL_SEND_ERROR);
                }
            } else {
                mailTimedRecordService.removeMassSingleShowProjection(content.getMailId());
            }
        }
        if (needSend) {
            if (isSingleShow) {
                // 专用调度器每秒扫描数据库；禁止再发送旧协议 MQ，避免滚动发布期间被旧 Pod 整批执行。
                log.info("mass single show durable task ready accountId={} mailId={}",
                        accountId, sendInfo.getMailId());
            } else {
                // 普通邮件：保持现有同步发送逻辑不变
                SecurityUserInfo userInfo = SecurityUtil.getUser();
                mailSendResult = asyncDoSend(sendInfo, content, account, userInfo, true);
            }
        }
        // 推送刷新邮件列表消息
        reloadMsg(account);
        return mailSendResult;
    }

    private boolean isAcceptedMassSingleShow(MailSendContentVo content) {
        return Boolean.TRUE.equals(content.getMassSendSingleShow())
                && !Boolean.FALSE.equals(content.getMassSingleShowAcceptance())
                && (Boolean.TRUE.equals(content.getIsTimed()) || !Boolean.TRUE.equals(content.getIsDraft()));
    }

    private MailSendResult toAcceptedResult(MassSingleShowAcceptanceVo acceptance) {
        MailSendResult result = new MailSendResult();
        result.setSendStatus(MassSingleShowConstants.TASK_WAITING_START.equals(acceptance.getTaskState())
                ? MailSendStatusEnum.UN_SEND.getKey() : MailSendStatusEnum.SENDING.getKey());
        result.setSendInfo(mailSendInfoService.getById(acceptance.getMailId()));
        applyAcceptance(result, acceptance);
        return result;
    }

    private void applyAcceptance(MailSendResult result, MassSingleShowAcceptanceVo acceptance) {
        if (acceptance == null) {
            return;
        }
        result.setTaskId(acceptance.getTaskId());
        result.setQuotaDate(acceptance.getQuotaDate());
        result.setAcceptedCount(acceptance.getAcceptedCount());
        result.setRemainingCount(acceptance.getRemainingCount());
        result.setTaskState(acceptance.getTaskState());
        result.setTaskVersion(acceptance.getTaskVersion());
    }


    /**
     * 1、获得附件地址，解析content中的image或者多媒体地址标签。
     * 2、将获得的地址转为内网地址。
     * 3、根据获得的附件和正文附件的内网地址获得对应的文件流。
     * 4、copy原正文内容，保存为主体，将正文内嵌图片或者多媒体流地址换为流形式。
     * 5、替换附件为为流形式。
     * 6、保存原上传正文和附件内容到对应的表中。
     * 7、将替换后的主体和附件写到新发送mailclass中。
     * 8、发送转换后的邮件主体。
     *
     * @param content 文件信息集合
     * @return 转换后的文件信息集合
     */
    private MailSendContentVo convert2RealMailSendInfo(MailSendContentVo content) {
        log.debug("original mail content {}", content);
        MailSendContentVo realSendContent = new MailSendContentVo();
        BeanUtils.copyProperties(content, realSendContent);
        //邮件正文中的地址集合
        analysisImageUrl(content.getContent(), realSendContent);
        log.debug("convert after mail content {}", realSendContent);
        return realSendContent;
    }

    /**
     * 解析正文中的image标签的src地址
     *
     * @param content 邮件正文
     */
    private void analysisImageUrl(String content, MailSendContentVo vo) {
        Map<String, ImageMailVo> inputSteamMap = new HashMap<>();
        if (CharSequenceUtil.isBlank(content)) {
            return;
        }
        Document document = Jsoup.parse(content);
        Elements imgElements = document.select("img");
        if (CollUtil.isEmpty(imgElements)) {
            return;
        }

        Set<String> imgUrlSet = new HashSet<>();
        for (Element imgElement : imgElements) {
            String outUrl = imgElement.attr("src");
            if (CharSequenceUtil.isNotBlank(outUrl)) {
                imgUrlSet.add(outUrl);
            }
        }
        // 匹配到src地址查询文件实际地址
        Map<String, OssMailFileVo> ossMailFileVoMap = loadOssMailFileVoMapByFilePath(imgUrlSet);
        if (CollUtil.isEmpty(ossMailFileVoMap)) {
            return;
        }
        Map<String, String> imgCidKeyMap = new HashMap<>();
        // 遍历所有img元素，打印出src属性值
        for (Element imgElement : imgElements) {
            String outUrl = imgElement.attr("src");
            log.debug("analysisImageUrl url = {}", outUrl);
            OssMailFileVo ossMailFileVo = ossMailFileVoMap.get(outUrl);
            if (Objects.isNull(ossMailFileVo)) {
                log.debug("analysisImageUrl url = {} file is null ", outUrl);
                continue;
            }

            String contentType = MimeTypeEnum.loadMimeTypeByExt(ossMailFileVo.getFileExt());
            if (StringUtils.isEmpty(contentType)) {
                continue;
            }

            String cidKey = imgCidKeyMap.get(outUrl);

            String voContent = vo.getContent();

            if (StrUtil.isEmpty(cidKey)) {
                // 生成cidKey
                cidKey = IdUtil.fastUUID() + "." + ossMailFileVo.getFileExt();
                imgCidKeyMap.put(outUrl, cidKey);

                // 文件流封装
                ImageMailVo imageMailVo = new ImageMailVo();
                imageMailVo.setImageCid(cidKey);
                imageMailVo.setMimeType(contentType);
                imageMailVo.setImageData(ossMailFileVo.getFileInputStream());
                inputSteamMap.put(cidKey, imageMailVo);
            }

            // 将正文中的image src替换成cid占位符
            vo.setContent(voContent.replaceFirst(outUrl, "cid:" + cidKey));
        }
        vo.setInputStreamMap(inputSteamMap);
    }

    /**
     * 根据图片地址获得文件数据，并转换为内地址转成InputStream 封装到vo中返回
     *
     * @param outUrls 文件外网地址
     * @return 邮件文件需要用的转换vo
     */
    private Map<String, OssMailFileVo> loadOssMailFileVoMapByFilePath(Set<String> outUrls) {
        BaseResult<Set<SysFile>> sysFilesResult = remoteSysFileService.getSysFileByFileStoragePaths(outUrls);
        if (!sysFilesResult.isSuccess() || CollUtil.isEmpty(sysFilesResult.getData())) {
            log.warn("无法通过URL获取到文件信息: {}", outUrls);
            return new HashMap<>();
        }
        Set<SysFile> sysFiles = sysFilesResult.getData();
        Map<String, SysFile> storagePathFileMap = sysFiles.stream()
                .collect(Collectors.toMap(SysFile::getFileStoragePath, Function.identity(), (v1, v2) -> v1));

        Map<String, OssMailFileVo> urlVoMap = new HashMap<>();

        for (String outUrl : outUrls) {
            // 从URL中解析出 storagePath
            String storagePath = outUrl.substring(outUrl.indexOf("/", outUrl.indexOf("//") + 2) + 1);
            if (!storagePathFileMap.containsKey(storagePath)) {
                continue;
            }
            SysFile sysFile = storagePathFileMap.get(storagePath);
            try {
                BaseResult<byte[]> fileBytesResult = remoteSysFileService.getFileInputStream(sysFile.getFileStoragePath());
                if (fileBytesResult.isSuccess() && fileBytesResult.getData() != null) {
                    byte[] fileBytes = fileBytesResult.getData();
                    InputStream inputStream = new java.io.ByteArrayInputStream(fileBytes);

                    OssMailFileVo vo = new OssMailFileVo();
                    vo.setFileInputStream(inputStream);
                    vo.setOutPath(sysFile.getFilePath());
                    vo.setFileName(sysFile.getFileRealName());
                    vo.setFileExt(sysFile.getFileExt());
                    vo.setFileUrl(outUrl);
                    urlVoMap.put(outUrl, vo);
                } else {
                    log.warn("获取文件流失败: {}", sysFile.getFileStoragePath());
                }
            } catch (Exception e) {
                log.error("loadOssMailFileVoMapByFilePath处理文件流时出错, storagePath: {}", sysFile.getFileStoragePath(), e);
            }
        }
        return urlVoMap;
    }


    /**
     * 异步发送并更新发送状态
     *
     * @param mailSendInfo 邮箱账号id
     * @param mailContent  邮件内容信息
     * @param account      邮箱账号信息
     * @param userInfo     用户信息
     * @param recordLog    是否记录日志
     */
    @Override
    public MailSendResult asyncDoSend(MailInfo mailSendInfo, MailSendContentVo mailContent, MailAccountVo account, SecurityUserInfo userInfo, Boolean recordLog) {
        if (!account.getServerSyncSwitch()) {
            throw new IllegalArgumentException("邮箱账号未开启服务器同步功能, 无法发送邮件");
        }
        //邮件发送
        MailSendContentVo mailSendContentVo;
        try {
            mailSendContentVo = convert2RealMailSendInfo(mailContent);
        } catch (Exception e) {
            log.error("asyncDoSend convert2RealMailSendInfo error accountId = {} mailId = {}", account.getAccountId(), mailSendInfo.getMailId(), e);
            MailSendResult mailSendResult = new MailSendResult(null, MailSendStatusEnum.FAILED.getKey(), "转换邮件发送内容失败");
            mailSendInfo.setSendStatus(mailSendResult.getSendStatus());
            //更新邮件发送状态和messageId
            mailSendInfoService.updateMailSendMessage(mailSendInfo);
            return mailSendResult;
        }
        MailSendResult mailSendResult;
        try {
            // 执行发送
            mailSendResult = executeSend(mailSendContentVo, account);
            // 邮件发送后 覆盖更新邮件uid等字段 或 处理发送失败逻辑
            Integer sendStatus = mailSendResult.getSendStatus();
            mailSendInfo.setMessageId(mailSendResult.getMessageId());
            mailSendInfo.setSendStatus(mailSendResult.getSendStatus());
            mailSendInfo.setSendDate(new Date());
            mailSendInfo.setIsDraft(!MailSendStatusEnum.SUCCESS.getKey().equals(sendStatus) && mailSendInfo.getIsDraft());
            // 群发单显：发送完成后回填 related_message_ids（本批全部 messageId），供发件箱同步关联去重
            mailSendInfo.setMassSendSingleShow(Boolean.TRUE.equals(mailSendContentVo.getMassSendSingleShow()));
            if (Boolean.TRUE.equals(mailSendContentVo.getMassSendSingleShow())
                    && mailSendResult != null && CollUtil.isNotEmpty(mailSendResult.getAllMessageIds())) {
                mailSendInfo.setRelatedMessageIds(CharSequenceUtil.join(StringPool.COMMA, mailSendResult.getAllMessageIds()));
            } else {
                mailSendInfo.setRelatedMessageIds(null);
            }
            //更新邮件发送状态和messageId
            mailSendInfoService.updateMailSendMessage(mailSendInfo);
            if (MailSendStatusEnum.SUCCESS.getKey().equals(sendStatus)) {
                // 发送成功后逻辑处理
                log.info("asyncDoSend send success accountId = {} mailId = {}", account.getAccountId(), mailSendInfo.getMailId());
                // 成功状态与 CRM Outbox 已同事务保存，提交后由现有消息机制投递。
            } else if (MailSendStatusEnum.FAILED.getKey().equals(sendStatus)) {
                // 覆盖邮件uid失败 记录发送失败日志
                log.error("asyncDoSend send failed accountId = {} mailId = {}", account.getAccountId(), mailSendInfo.getMailId());
                afterSendFailed(mailSendInfo, userInfo, recordLog);
            }
            // 更新回复邮件的消息ID
            updateMailReplyMessageID(mailSendInfo, mailContent, mailSendContentVo, sendStatus);
        } finally {
            // 推送刷新邮件列表消息
            reloadMsg(account);
        }
        return mailSendResult;
    }

    private void updateMailReplyMessageID(MailInfo mailSendInfo, MailSendContentVo mailContent, MailSendContentVo mailSendContentVo, Integer sendStatus) {
        // 判断回复邮件是否为收件箱
        Long replayMailId = mailContent.getReplayMailId();
        if (Objects.nonNull(replayMailId)) {
            MailInfo mail = mailInfoService.getMailInfoByMailId(replayMailId);
            if (Objects.nonNull(mail)) {
                if (MailFolderBoxEnum.SEND.getKey().equals(mail.getFolderType())) {
                    mailContent.setReplayMailBoxType(MailFolderBoxEnum.SEND.getKey());
                } else {
                    mailContent.setReplayMailBoxType(MailFolderBoxEnum.INBOX.getKey());
                }
            }

            // 检查当前回复列表是否为空
            if (Objects.nonNull(mail)) {
                // 如果不为空，则使用第一个回复的消息ID作为邮件的消息ID
                mailSendContentVo.setMessageId(mail.getMessageId());
            }
        }
        // 如果是回复邮件
        if (Boolean.TRUE.equals(mailContent.getIsReplay()) && Objects.nonNull(replayMailId)
                && Objects.equals(MailFolderBoxEnum.INBOX.getKey(), mailContent.getReplayMailBoxType())) {
            // 如果是回复邮件 更新收件箱邮件是否已回复字段为 true
            if (Boolean.TRUE.equals(mailContent.getChangeReply())) {
                // 是否需要改变被回复状态
                log.info("updateMailIsReplay mailId = {} replyMailId = {}", mailSendInfo.getMailId(), replayMailId);
                mailInfoService.updateMailIsReplay(replayMailId, MailSendStatusEnum.SUCCESS.getKey().equals(sendStatus));
            }
            if (MailSendStatusEnum.SUCCESS.getKey().equals(sendStatus)) {
                mailFollowupEventService.markReplied(replayMailId, mailSendInfo.getOrgId(), mailSendInfo.getTenantId());
            }
        }
    }


    /**
     * 发送刷新邮件列表接口通知
     *
     * @param account 当前账号信息
     */
    private void reloadMsg(MailAccountVo account) {
        // 发送消息
        List<Long> userIds = Lists.newArrayList(account.getUserId());
        Object[] contentParams = {};
        MessagePushParam pushParam = new MessagePushParam(userIds, account.getTenantId(), account.getOrgId());
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        pushParam.setIsPersistence(Boolean.FALSE);
        pushParam.setPushType(MessagePushEnum.RELOAD_PUSH.getKey());
        mailPushMsgService.asyncPushNoTemplateMessage(MessageKeyEnum.MAIL_RELOAD_MSG, pushParam);
    }


    private void afterSendFailed(MailInfo mailInfo, SecurityUserInfo userInfo, Boolean recordLog) {
        log.error("--3--> mail send failed! userId = {} userName = {}, subject = {}", userInfo.getUserId(), userInfo.getRealName(), mailInfo.getSubject());
        // 正常发送、定时发送会记录日志 也会发送失败消息 异常邮件巡检不发送消息也不记录日志
        if (Boolean.TRUE.equals(recordLog)) {
            mailSendLogService.saveMailSendLog(Sets.newHashSet(mailInfo.getMailId()), mailInfo);
            mailPushMsgService.sendFailedMsg(mailInfo);
        }
    }


    /**
     * 执行发送邮件 && 更新客户联系时间、记录
     *
     * @param content 邮件内容
     * @param account 邮箱账号信息
     * @return #{@link MailSendResult}
     */
    public MailSendResult executeSend(MailSendContentVo content, MailAccountVo account) {
        // 非草稿、非定时邮件 状态下 邮件直接发送
        if (Boolean.TRUE.equals(content.getIsDraft()) || Boolean.TRUE.equals(content.getIsTimed())) {
            return new MailSendResult(null, MailSendStatusEnum.UN_SEND.getKey());
        }

        // 检查是否开启读信追踪
        boolean enableTrace = checkEnableTrace(account);

        // 统一调用发送逻辑（如有需要，MailSendUtil.send 内部会处理追踪像素注入）
        return MailSendUtil.send(account, content, mailReadStatusService, enableTrace);
    }

    /**
     * 群发单显异步发送（由 MQ 消费者触发）
     * <p>
     * 加载主邮件与正文、附件，逐收件人单独发送(互不可见)，每个收件人发送完成立即落库一条明细，
     * 记录收件人、发送时间、发送状态、重试次数；全部发送完成后更新主记录发送状态。
     * 具备失败重试机制(指数退避)，消息重投时对已成功收件人幂等跳过。
     *
     * @param dto 异步发送消息体(主邮件id、账号id、租户/组织/用户id)
     */
    @Override
    public void sendMassSingleShowAsync(MassSingleShowSendDto dto) {
        // 仅兼容发布窗口内已经落到旧 Topic 的消息；有持久化任务时由数据库调度器接管。
        // 无任务代表旧消息未完成迁移，必须重试并告警，禁止 ACK 后静默丢信。
        if (mailSingleShowTaskService.getByMailId(dto.getMailId()) == null) {
            throw new IllegalStateException("legacy mass single show MQ has no durable task, mailId="
                    + dto.getMailId());
        }
        log.info("mass single show task accepted by durable dispatcher mailId={} accountId={}",
                dto.getMailId(), dto.getAccountId());
    }

    @Override
    public MailSendResult sendMassSingleShowRecipient(MailSingleShowTask task, MailSingleShowDetail detail) {
        SecurityUserInfo userInfo = new SecurityUserInfo();
        userInfo.setUserId(task.getSubmitUserId());
        userInfo.setTenantId(task.getTenantId());
        userInfo.setOrgId(task.getOrgId());
        HuakeSecurityContextHolder.setContext(userInfo);
        try {
            MailAccountVo account = mailAccountInfoService.getAccountCacheById(task.getAccountId());
            if (account == null) {
                return new MailSendResult(null, MailSendStatusEnum.FAILED.getKey(), "邮箱账号不存在");
            }
            if (!Boolean.TRUE.equals(account.getServerSyncSwitch())) {
                return new MailSendResult(null, MailSendStatusEnum.FAILED.getKey(), "邮箱账号未开启服务器同步功能");
            }
            MailInfo mainMail = mailInfoService.getMailInfoByMailId(task.getMailId());
            if (mainMail == null) {
                return new MailSendResult(null, MailSendStatusEnum.FAILED.getKey(), "群发单显主邮件不存在");
            }
            MailSendContentVo content = MailSendContentVo.convertSendContent(mainMail);
            List<MailContent> mailContents = mailContentService.selectByMailIds(
                    Collections.singletonList(task.getMailId()));
            String mainContentText = null;
            if (CollUtil.isNotEmpty(mailContents)) {
                mainContentText = mailContents.get(0).getContent();
                content.setContent(mainContentText);
            }
            Map<Long, SysObjFileVo> mailFileMap = remoteSysFileService.getFileByObjIdsIgnoreTenant(
                    Collections.singletonList(task.getMailId()),
                    FileObjTypeEnum.MAIL_ATTACHMENT.getObjType()).getData();
            if (CollUtil.isNotEmpty(mailFileMap) && mailFileMap.get(task.getMailId()) != null) {
                content.setSysFiles(mailFileMap.get(task.getMailId()).getFiles());
            }
            content.setMassSendSingleShow(false);
            content.setCcs(Collections.emptySet());
            content.setBccs(Collections.emptySet());
            content.setSendTrafficClass(MailSendTrafficClass.LOW);
            MailSendContentVo realContent = convert2RealMailSendInfo(content);
            int maxRetry = Math.max(1, Math.min(3,
                    account.getRetryCount() == null ? 3 : account.getRetryCount()));
            MailSingleShowDetail sendResultDetail = sendSingleRecipientWithRetry(account, realContent,
                    detail.getRecipient(), checkEnableTrace(account), maxRetry, task.getMailId(), userInfo);
            detail.setRetryCount(sendResultDetail.getRetryCount());

            MailSendResult result = new MailSendResult(sendResultDetail.getMessageId(),
                    sendResultDetail.getSendStatus(), sendResultDetail.getErrorMsg());
            if (CharSequenceUtil.isNotBlank(sendResultDetail.getMessageId())) {
                result.setAllMessageIds(Collections.singletonList(sendResultDetail.getMessageId()));
            }
            if (MailSendStatusEnum.SUCCESS.getKey().equals(sendResultDetail.getSendStatus())
                    && CharSequenceUtil.isNotBlank(sendResultDetail.getMessageId())) {
                try {
                    saveSingleShowSentMail(mainMail, account, detail.getRecipient(),
                            sendResultDetail.getMessageId(), sendResultDetail.getSendTime(), mainContentText,
                            detail.getId());
                } catch (MailSendOutcomeUnknownException e) {
                    throw e;
                } catch (Exception projectionError) {
                    // SMTP 结果已经确定，发件箱投影失败不得触发自动重发；后续 IMAP 同步可补齐邮件。
                    log.error("save mass single show sent projection failed taskId={} detailId={}",
                            task.getTaskId(), detail.getId(), projectionError);
                }
            }
            return result;
        } catch (MailSendDeferredException e) {
            throw e;
        } catch (MailSendOutcomeUnknownException e) {
            throw e;
        } catch (Exception e) {
            log.error("prepare mass single show recipient failed taskId={} detailId={}",
                    task.getTaskId(), detail.getId(), e);
            return new MailSendResult(null, MailSendStatusEnum.FAILED.getKey(),
                    CharSequenceUtil.blankToDefault(e.getMessage(), "发送准备失败"));
        } finally {
            HuakeSecurityContextHolder.clearContext();
        }
    }

    @Override
    public void refreshMassSingleShowMain(Long taskId) {
        mailSingleShowTaskService.refreshAggregate(taskId, null);
        MailSingleShowTask task = mailSingleShowTaskService.getById(taskId);
        if (task == null) {
            return;
        }
        // 取消会把聚合主记录还原为普通草稿；并发中的刷新不得再把草稿覆盖为发送中或成功。
        if (MassSingleShowConstants.TASK_CANCELLED.equals(task.getTaskState())) {
            return;
        }
        SecurityUserInfo taskUser = new SecurityUserInfo();
        taskUser.setUserId(task.getSubmitUserId());
        taskUser.setTenantId(task.getTenantId());
        taskUser.setOrgId(task.getOrgId());
        HuakeSecurityContextHolder.setContext(taskUser);
        try {
            MailInfo mainMail = mailSendInfoService.getById(task.getMailId());
            if (mainMail == null) {
                return;
            }
            List<MailSingleShowDetail> details = mailSingleShowDetailMapper.listCurrentByTask(
                    taskId, task.getCurrentRevision());
            List<String> messageIds = details.stream()
                    .filter(item -> MailSendStatusEnum.SUCCESS.getKey().equals(item.getSendStatus()))
                    .map(MailSingleShowDetail::getMessageId)
                    .filter(CharSequenceUtil::isNotBlank)
                    .collect(Collectors.toList());
            boolean terminal = isMassSingleShowTerminal(task.getTaskState());
            // 主记录代表聚合任务本身：全部地址处理完成即为成功完成；逐地址投递失败只在任务明细中体现。
            int mainStatus = terminal ? MailSendStatusEnum.SUCCESS.getKey()
                    : MailSendStatusEnum.SENDING.getKey();
            mainMail.setMessageId(null);
            mainMail.setSendStatus(mainStatus);
            mainMail.setSendDate(resolveMassSingleShowAggregateTime(mainMail, task));
            mainMail.setMassSendSingleShow(true);
            mainMail.setRelatedMessageIds(CollUtil.isEmpty(messageIds)
                    ? null : CharSequenceUtil.join(StringPool.COMMA, messageIds));
            mainMail.setIsDraft(false);
            mailSendInfoService.updateMailSendMessage(mainMail);
            if (terminal && MassSingleShowConstants.MODE_SCHEDULED.equals(task.getTaskMode())) {
                mailTimedRecordService.completeMassSingleShowProjection(task.getMailId(), mainStatus);
            }
            mailSingleShowTaskService.markProjectionRefreshed(taskId);
            MailAccountVo account = mailAccountInfoService.getAccountCacheById(task.getAccountId());
            if (account != null) {
                try {
                    reloadMsg(account);
                } catch (Exception notifyError) {
                    log.warn("notify mass single show projection refresh failed taskId={} error={}",
                            taskId, notifyError.getMessage());
                }
                // 主邮件关系由每个成功副本的同一可靠事件建立，失败地址不产生客户跟进事实。
            }
        } catch (Exception e) {
            log.warn("refresh mass single show main failed taskId={} error={}", taskId, e.getMessage());
        } finally {
            HuakeSecurityContextHolder.clearContext();
        }
    }

    static Date resolveMassSingleShowAggregateTime(MailInfo mainMail, MailSingleShowTask task) {
        if (mainMail.getSendDate() != null) {
            return mainMail.getSendDate();
        }
        if (task.getActualActivatedAt() != null) {
            return task.getActualActivatedAt();
        }
        return task.getCreateTime() == null ? new Date() : task.getCreateTime();
    }

    private boolean isMassSingleShowTerminal(String taskState) {
        return MassSingleShowConstants.TASK_COMPLETED.equals(taskState)
                || MassSingleShowConstants.TASK_PARTIAL_FAILED.equals(taskState)
                || MassSingleShowConstants.TASK_FAILED.equals(taskState)
                || MassSingleShowConstants.TASK_UNKNOWN.equals(taskState);
    }

    /**
     * 查询群发单显发送状态(主状态 + 各收件人明细)
     *
     * @param mailId 主邮件id
     * @return 发送状态
     */
    @Override
    public MassSingleShowStatusVo getMassSingleShowStatus(Long mailId) {
        MassSingleShowStatusVo vo = new MassSingleShowStatusVo();
        vo.setMailId(mailId);
        MailInfo mailInfo = mailInfoService.getMailInfoByMailId(mailId);
        if (mailInfo == null) {
            throw new ServiceException(MailErrorCode.MAIL_INFO_NO_EXIST);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (!Objects.equals(mailInfo.getTenantId(), user.getTenantId())
                || !Objects.equals(mailInfo.getOrgId(), user.getOrgId())) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_ACCOUNT_FORBIDDEN);
        }
        vo.setSendStatus(mailInfo.getSendStatus());
        vo.setSendDate(mailInfo.getSendDate());

        MailSingleShowTask task = mailSingleShowTaskService.getByMailId(mailId);
        List<MailSingleShowDetail> details;
        if (task != null) {
            MassSingleShowTaskVo taskVo = mailSingleShowTaskService.getTask(task.getTaskId());
            details = taskVo.getDetails();
            vo.setTaskId(taskVo.getTaskId());
            vo.setTaskState(taskVo.getTaskState());
            vo.setTaskVersion(taskVo.getTaskVersion());
        } else {
            details = mailSingleShowDetailService.listByMailId(mailId);
        }
        vo.setDetails(details);
        vo.setTotalCount(details.size());
        int success = (int) details.stream().filter(item -> MassSingleShowConstants.DETAIL_SUCCESS
                .equals(item.getState())).count();
        int failed = (int) details.stream().filter(item -> MassSingleShowConstants.DETAIL_FAILED
                .equals(item.getState())).count();
        int unknown = (int) details.stream().filter(item -> MassSingleShowConstants.DETAIL_UNKNOWN
                .equals(item.getState())).count();
        if (task == null) {
            success = (int) details.stream().filter(item -> MailSendStatusEnum.SUCCESS.getKey()
                    .equals(item.getSendStatus())).count();
            failed = (int) details.stream().filter(item -> MailSendStatusEnum.FAILED.getKey()
                    .equals(item.getSendStatus())).count();
        }
        vo.setSuccessCount(success);
        vo.setFailedCount(failed);
        vo.setUnknownCount(unknown);
        vo.setSendingCount(Math.max(0, details.size() - success - failed - unknown));
        return vo;
    }

    /**
     * 群发单显逐收件人发送主循环
     */
    private void sendMassSingleShowLoop(MailInfo mailInfo, MailAccountVo account, SecurityUserInfo userInfo) {
        Long mailId = mailInfo.getMailId();
        // 加载正文与附件，组装发送内容
        MailSendContentVo content = MailSendContentVo.convertSendContent(mailInfo);
        List<MailContent> mailContents = mailContentService.selectByMailIds(Lists.newArrayList(mailId));
        // 缓存主记录正文文本，供每个收件人发件箱副本独立上传 OSS 使用(避免每收件人重复下载)
        String mainContentText = null;
        if (CollUtil.isNotEmpty(mailContents)) {
            mainContentText = mailContents.get(0).getContent();
            content.setContent(mainContentText);
        }
        Map<Long, SysObjFileVo> mailFileMap = remoteSysFileService
                .getFileByObjIdsIgnoreTenant(Lists.newArrayList(mailId), FileObjTypeEnum.MAIL_ATTACHMENT.getObjType()).getData();
        if (CollUtil.isNotEmpty(mailFileMap) && Objects.nonNull(mailFileMap.get(mailId))) {
            content.setSysFiles(mailFileMap.get(mailId).getFiles());
        }
        content.setMassSendSingleShow(true);
        MailSendContentVo realContent = convert2RealMailSendInfo(content);

        boolean enableTrace = checkEnableTrace(account);
        Set<String> tos = realContent.getTos();
        if (CollUtil.isEmpty(tos)) {
            log.warn("sendMassSingleShowLoop recipients empty mailId = {}", mailId);
            updateMainSendMessage(mailInfo, null, MailSendStatusEnum.FAILED.getKey(), null);
            afterSendFailed(mailInfo, userInfo, true);
            return;
        }
        int maxRetry = account.getRetryCount() != null ? account.getRetryCount() : 3;
        // 幂等：消息重投时跳过已成功的收件人
        Map<String, MailSingleShowDetail> existSuccessMap = mailSingleShowDetailService.listByMailId(mailId).stream()
                .filter(d -> MailSendStatusEnum.SUCCESS.getKey().equals(d.getSendStatus()))
                .collect(Collectors.toMap(MailSingleShowDetail::getRecipient, d -> d, (a, b) -> a));

        List<String> allMessageIds = new ArrayList<>();
        String firstMessageId = null;
        boolean allSuccess = true;
        StringBuilder errorMsg = new StringBuilder();
        for (String to : tos) {
            MailSingleShowDetail detail;
            if (existSuccessMap.containsKey(to)) {
                detail = existSuccessMap.get(to);
            } else {
                detail = sendSingleRecipientWithRetry(account, realContent, to, enableTrace, maxRetry, mailId, userInfo);
                // 每个收件人发送完成立即持久化(落库与发送同步)
                mailSingleShowDetailService.save(detail);
            }
            if (MailSendStatusEnum.SUCCESS.getKey().equals(detail.getSendStatus())) {
                // 发送成功：直接落库发件箱成功状态(单收件人副本，互不可见)，参考同步发送 saveSendRecord 逻辑，
                // IMAP 同步发件箱时 filterSendMails 按 messageId 匹配回填 uid，不会重复入库。
                if (CharSequenceUtil.isNotBlank(detail.getMessageId())) {
                    saveSingleShowSentMail(mailInfo, account, to, detail.getMessageId(),
                            detail.getSendTime(), mainContentText, detail.getId());
                }
                if (firstMessageId == null) {
                    firstMessageId = detail.getMessageId();
                }
                if (CharSequenceUtil.isNotBlank(detail.getMessageId())) {
                    allMessageIds.add(detail.getMessageId());
                }
            } else {
                // SMTP 明确拒绝时只保留在聚合邮件明细中，不生成 messageId 为空的独立邮件记录。
                allSuccess = false;
                if (errorMsg.length() > 0) {
                    errorMsg.append("; ");
                }
                errorMsg.append(to).append(":").append(detail.getErrorMsg());
            }
        }
        Integer mainStatus = allSuccess ? MailSendStatusEnum.SUCCESS.getKey() : MailSendStatusEnum.SUCCESS.getKey();
        String relatedIds = CollUtil.isNotEmpty(allMessageIds) ? CharSequenceUtil.join(StringPool.COMMA, allMessageIds) : null;
        // 群发单显主记录不设 messageId(避免与各收件人副本重复，被 IMAP 同步 filterSendMails 误匹配)，
        // 仅汇总整体发送状态，relatedMessageIds 记录全部副本 messageId 便于关联查询。
        updateMainSendMessage(mailInfo, null, mainStatus, relatedIds);
        if (allSuccess) {
            log.info("sendMassSingleShowLoop all success mailId = {}", mailId);
            // CRM 按已成功的单收件人副本处理，聚合行不产生额外跟进。
        } else {
            log.error("sendMassSingleShowLoop partial/all failed mailId = {} errorMsg = {}", mailId, errorMsg);
            afterSendFailed(mailInfo, userInfo, true);
        }
        updateMailReplyMessageID(mailInfo, content, realContent, mainStatus);
    }

    /**
     * 单个收件人发送(带重试)，返回已组装好的明细记录(未落库)
     */
    private MailSingleShowDetail sendSingleRecipientWithRetry(MailAccountVo account, MailSendContentVo realContent,
                                                              String to, boolean enableTrace, int maxRetry,
                                                              Long mailId, SecurityUserInfo userInfo) {
        MailSendContentVo singleVo = new MailSendContentVo();
        BeanUtil.copyProperties(realContent, singleVo);
        singleVo.setTos(new HashSet<>(Collections.singletonList(to)));
        singleVo.setMassSendSingleShow(false);
        singleVo.setCcs(Collections.emptySet());
        singleVo.setBccs(Collections.emptySet());
        singleVo.setSendTrafficClass(MailSendTrafficClass.LOW);
        if (enableTrace) {
            MailReadStatus status = mailReadStatusService.initAndGetReadStatus(mailId, to);
            singleVo.setContent(mailReadStatusService.handleTracePixel(realContent.getContent(), status.getId(), true));
        }

        MailSingleShowDetail detail = new MailSingleShowDetail();
        detail.setId(IdWorker.getId());
        detail.setMailId(mailId);
        detail.setAccountId(account.getAccountId());
        detail.setRecipient(to);
        detail.setTenantId(userInfo.getTenantId());
        detail.setOrgId(userInfo.getOrgId());
        detail.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        detail.setRetryCount(0);

        MailSendResult result = null;
        int attempt = 0;
        while (attempt < maxRetry) {
            attempt++;
            try {
                // retryCount=1, overseas=false：MailSendUtil 内部不重试，由本方法统一重试并计数
                result = MailSendUtil.send(account, singleVo, 1, false);
                if (MailSendStatusEnum.SUCCESS.getKey().equals(result.getSendStatus())) {
                    break;
                }
                // LOW 路径只有明确的永久失败才会返回 FAILED，禁止再重试。
                break;
            } catch (MailSendOutcomeUnknownException e) {
                throw e;
            } catch (MailSendRetryableException e) {
                result = new MailSendResult(null, MailSendStatusEnum.FAILED.getKey(),
                        CharSequenceUtil.blankToDefault(e.getMessage(), "SMTP连接失败"));
            } catch (MailSendDeferredException e) {
                if (attempt == 1) {
                    // 首次 attempt 尚未触碰 SMTP，可安全交还调度器延后。
                    throw e;
                }
                // 已发生过 SMTP attempt 后不再把任务退回队列，避免负载波动造成跨轮次无限重试。
                break;
            } catch (Exception e) {
                log.warn("sendSingleRecipientWithRetry exception recipient = {} attempt = {} error = {}", to, attempt, e.getMessage());
                result = new MailSendResult(null, MailSendStatusEnum.FAILED.getKey(),
                        CharSequenceUtil.isBlank(e.getMessage()) ? "发送异常" : e.getMessage());
            }
            if (attempt < maxRetry) {
                ThreadUtil.sleep(getMassSendRetryDelay(attempt));
            }
        }
        if (result == null) {
            result = new MailSendResult(null, MailSendStatusEnum.FAILED.getKey(), "发送失败");
        }
        detail.setRetryCount(Math.max(attempt - 1, 0));
        detail.setSendStatus(result.getSendStatus());
        detail.setMessageId(result.getMessageId());
        detail.setSendTime(new Date());
        if (MailSendStatusEnum.FAILED.getKey().equals(result.getSendStatus())) {
            detail.setErrorMsg(CharSequenceUtil.isBlank(result.getErrorMsg()) ? "发送失败" : result.getErrorMsg());
        }
        return detail;
    }

    /**
     * 群发单显单收件人发送成功后，复制主记录落一条单独的发件箱记录(单收件人，互不可见)。
     * <p>
     * 参考同步发送 saveSendRecord 逻辑：folder_type=2 已发送、messageId 为实际发送返回值、uid 留空待 IMAP 同步回填。
     * 正文复用主记录 OSS 路径(不重复上传)，联系人按单收件人单独保存。
     * IMAP 同步发件箱时 filterSendMails 按 messageId 匹配回填 uid，不会重复入库。
     *
     * @param mainMail    群发单显主邮件记录
     * @param account     邮箱账号
     * @param recipient   单个收件人邮箱
     * @param messageId   该收件人发送返回的 messageId
     * @param sendDate    发送时间
     * @param contentText 主记录正文文本(用于为该副本独立上传 OSS)
     * @param projectionMailId 使用发送明细 ID 作为投影邮件 ID，保证多 Pod/重试场景幂等
     * @return 新落的发件箱记录
     */
    private MailInfo saveSingleShowSentMail(MailInfo mainMail, MailAccountVo account, String recipient,
                                            String messageId, Date sendDate, String contentText,
                                            Long projectionMailId) {
        MailFolderInfo folderInfo = account.findSendFolderThrow();
        boolean newProjection = mailSendInfoService.getById(projectionMailId) == null;
        // 复制主记录生成单独的发件箱记录(单收件人，抄送/密送清空实现互不可见)
        MailInfo sentMail = BeanUtil.copyProperties(mainMail, MailInfo.class);
        sentMail.setMailId(projectionMailId);
        sentMail.setReceiveAddress(recipient);
        sentMail.setCcAddress("");
        sentMail.setBccAddress("");
        sentMail.setMessageId(messageId);
        sentMail.setSendStatus(MailSendStatusEnum.SUCCESS.getKey());
        sentMail.setSendDate(sendDate);
        sentMail.setFolderType(folderInfo.getFolderType());
        sentMail.setFolderId(folderInfo.getFolderId());
        sentMail.setMassSendSingleShow(false);
        // 已有副本重建时不覆盖数据库通知标志，避免重复登记成功事实。
        sentMail.setCrmFollowupNotified(newProjection ? false : null);
        if (CharSequenceUtil.isNotBlank(sentMail.getCrmFollowupContext())) {
            MailFollowupActionReqVo followup = JSON.parseObject(sentMail.getCrmFollowupContext(), MailFollowupActionReqVo.class);
            followup.setAggregateMailId(mainMail.getMailId());
            sentMail.setCrmFollowupContext(JSON.toJSONString(followup));
        }
        // relatedMessageIds 记录主邮件id，便于关联查询主记录正文/明细
        sentMail.setRelatedMessageIds(String.valueOf(mainMail.getMailId()));
        sentMail.setIsDraft(false);
        sentMail.setHasRead(true);
        sentMail.setIsSeen(true);
        sentMail.setIsDeprecated(false);
        sentMail.setIsRecycle(false);
        sentMail.setUid(null);
        sentMail.setUniqueKey(null);
        sentMail.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        try {
            mailSendInfoService.saveSuccessfulSend(sentMail);
        } catch (Exception e) {
            // SMTP 已成功，数据库结果未提交时交现有 UNKNOWN 流程，禁止误判失败后重发。
            throw new MailSendOutcomeUnknownException("SMTP已成功，但保存发件结果和CRM通知失败", e);
        }

        // 每封邮件独立上传正文到 OSS(各自独立路径)，避免复用主记录 OSS 路径导致
        // 单个 OSS 文件被删除时所有关联邮件正文同时不可查看。saveOrUpdate 内部按 shouldUseOss
        // 用 sentMail.getMailId() 生成独立路径上传，上传失败自动降级 DB 存储。
        if (CharSequenceUtil.isNotBlank(contentText)) {
            MailContent sentContent = new MailContent();
            sentContent.setMailId(sentMail.getMailId());
            sentContent.setAccountId(account.getAccountId());
            sentContent.setContent(contentText);
            sentContent.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            sentContent.setOrgId(mainMail.getOrgId());
            sentContent.setTenantId(mainMail.getTenantId());
            mailContentService.saveOrUpdate(sentContent);
        }

        // 保存联系人(单收件人)，参考 saveSendRecord 的 deleteAndSaveContacts
        mailContactsService.deleteAndSaveContacts(Collections.singletonList(sentMail));

        // 复制主记录附件关联到单收件人副本：副本详情按自身 mailId 查询附件(obj_id=副本mailId)，
        // 若不复制关联，会出现"列表 has_attachment=true 但单封邮件详情无附件"的问题。
        if (newProjection && Boolean.TRUE.equals(mainMail.getHasAttachment())) {
            copySingleShowMailAttachments(mainMail, sentMail, account);
        }

        log.info("saveSingleShowSentMail success mainMailId = {} sentMailId = {} recipient = {} messageId = {}",
                mainMail.getMailId(), sentMail.getMailId(), recipient, messageId);
        return sentMail;
    }

    /**
     * 群发单显单收件人副本复制主记录附件关联。
     * <p>
     * 附件文件本体不重复上传，仅复制文件关联关系，将 obj_id 指向副本邮件自身 mailId，
     * 使单封邮件详情页(按 objId 查询附件)能展示与聚合主记录一致的附件。
     *
     * @param mainMail 群发单显主邮件记录
     * @param sentMail 单收件人副本邮件记录
     * @param account  邮箱账号
     */
    private void copySingleShowMailAttachments(MailInfo mainMail, MailInfo sentMail, MailAccountVo account) {
        try {
            BaseResult<List<BizFileResp>> fullFileResult =
                    remoteFileRelatedSearchService.getFullFileByObjId(mainMail.getMailId());
            if (!fullFileResult.isSuccess() || CollUtil.isEmpty(fullFileResult.getData())) {
                return;
            }
            BizFileReq fileReq = new BizFileReq().copyFileRelated(
                    fullFileResult.getData(),
                    FileObjTypeEnum.MAIL_ATTACHMENT.getObjType(),
                    sentMail.getMailId(),
                    account.getUserId());
            remoteSysFileService.updateFileRelatedList(Collections.singletonList(fileReq), sentMail.getMailId());
        } catch (Exception e) {
            // 附件关联复制失败不影响 SMTP 发送结果与副本邮件落库，仅记录告警
            log.warn("copy single show mail attachments failed mainMailId = {} sentMailId = {}",
                    mainMail.getMailId(), sentMail.getMailId(), e);
        }
    }

    /**
     * 更新主邮件发送状态/messageId/relatedMessageIds
     */
    private void updateMainSendMessage(MailInfo mailInfo, String messageId, Integer status, String relatedIds) {
        mailInfo.setMessageId(messageId);
        mailInfo.setSendStatus(status);
        mailInfo.setSendDate(new Date());
        mailInfo.setMassSendSingleShow(true);
        mailInfo.setRelatedMessageIds(relatedIds);
        mailInfo.setIsDraft(false);
        mailSendInfoService.updateMailSendMessage(mailInfo);
    }

    /**
     * 异常兜底：将主邮件置为发送失败
     */
    private void markMainFailed(MailInfo mailInfo) {
        try {
            updateMainSendMessage(mailInfo, mailInfo.getMessageId(),
                    MailSendStatusEnum.FAILED.getKey(), mailInfo.getRelatedMessageIds());
        } catch (Exception ex) {
            log.error("markMainFailed error mailId = {}", mailInfo.getMailId(), ex);
        }
    }

    /**
     * 构建消费者安全上下文用户信息
     */
    private SecurityUserInfo buildContextUserInfo(MassSingleShowSendDto dto, MailAccountVo account) {
        SecurityUserInfo userInfo = new SecurityUserInfo();
        userInfo.setUserId(dto.getUserId());
        userInfo.setOrgId(account.getOrgId());
        userInfo.setTenantId(account.getTenantId());
        return userInfo;
    }

    /**
     * 群发单显单收件人发送重试退避时间(指数退避: 2s, 4s, 8s...，最大30s)
     */
    private long getMassSendRetryDelay(int attempt) {
        return Math.min(2000L * (1L << (attempt - 1)), 30000L);
    }

    /**
     * 异步清理已发送文件夹中的重复邮件
     * 只保留第一封，删除其余的
     * 使用重试机制：最多6次重试，每次间隔10秒，累计约60秒
     */
    private void asyncCleanDuplicateSentMails(MailAccountVo account, List<String> allMessageIds) {
        if (CollUtil.isEmpty(allMessageIds) || allMessageIds.size() <= 1) {
            return;
        }

        // 获取已发送文件夹名称
        String sentFolderName = account.getSendFolder();
        if (CharSequenceUtil.isBlank(sentFolderName)) {
            log.warn("asyncCleanDuplicateSentMails: sentFolderName is empty for account {}", account.getAccountId());
            return;
        }

        // 需要删除的 Message-ID（除第一个外）
        List<String> messageIdsToDelete = allMessageIds.subList(1, allMessageIds.size());
        int expectedDeleteCount = messageIdsToDelete.size();

        // 异步执行清理（重试机制：最多5次，使用指数退避，累计约70秒）
        ThreadUtil.execAsync(() -> {
            final int maxRetries = 5;

            for (int attempt = 1; attempt <= maxRetries; attempt++) {
                try {
                    int finalAttempt = attempt;
                    Integer deletedCount = mailConnectionPoolManager.executeWithMailFolder(
                            account.getAccountId(), sentFolderName,
                            (folder) -> {
                                try {
                                    Folder imapFolder = folder.getFolder();
                                    if (imapFolder == null || !imapFolder.isOpen()) {
                                        log.warn("asyncCleanDuplicateSentMails: folder not open for account {}, attempt {}",
                                                account.getAccountId(), finalAttempt);
                                        return 0;
                                    }

                                    int deleted = 0;
                                    for (String messageId : messageIdsToDelete) {
                                        MessageIDTerm searchTerm = new MessageIDTerm(messageId);
                                        Message[] messages = imapFolder.search(searchTerm);
                                        for (Message msg : messages) {
                                            msg.setFlag(Flags.Flag.DELETED, true);
                                            deleted++;
                                        }
                                    }

                                    if (deleted > 0) {
                                        imapFolder.expunge();
                                    }
                                    return deleted;
                                } catch (Exception e) {
                                    log.error("asyncCleanDuplicateSentMails search error for account {}, attempt {}",
                                            account.getAccountId(), finalAttempt, e);
                                    return 0;
                                }
                            });

                    if (deletedCount != null && deletedCount >= expectedDeleteCount) {
                        log.info("asyncCleanDuplicateSentMails: deleted {} duplicate mails for account {}, attempt {}",
                                deletedCount, account.getAccountId(), attempt);
                        // 服务器删除成功后，异步删除本地同步的重复邮件
                        asyncPhysicsDeleteLocalDuplicateMails(account.getAccountId(), messageIdsToDelete);
                        return; // 删除成功，退出重试循环
                    }

                    if (deletedCount != null && deletedCount > 0) {
                        log.info("asyncCleanDuplicateSentMails: partially deleted {} of {} mails for account {}, attempt {}",
                                deletedCount, expectedDeleteCount, account.getAccountId(), attempt);
                    }

                    // 未找到所有需要删除的邮件，等待后重试（指数退避：5s, 10s, 15s, 20s, 最大20s）
                    if (attempt < maxRetries) {
                        long sleepTime = Math.min(5000L * attempt, 20000L);
                        log.debug("asyncCleanDuplicateSentMails: waiting {}ms for mail sync, attempt {} of {}, account {}",
                                sleepTime, attempt, maxRetries, account.getAccountId());
                        Thread.sleep(sleepTime);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.warn("asyncCleanDuplicateSentMails interrupted for account {}", account.getAccountId());
                    return;
                } catch (Exception e) {
                    log.error("asyncCleanDuplicateSentMails failed for account {}, attempt {}",
                            account.getAccountId(), attempt, e);
                    if (attempt < maxRetries) {
                        try {
                            long sleepTime = Math.min(5000L * attempt, 20000L);
                            Thread.sleep(sleepTime);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                    }
                }
            }

            log.warn("asyncCleanDuplicateSentMails: failed to delete all duplicate mails after {} retries for account {}",
                    maxRetries, account.getAccountId());
        });
    }

    /**
     * 异步物理删除本地同步的重复邮件
     * 延迟时间：0、1、10 分钟，删除3次
     * 防止服务器邮件同步到本地后出现重复邮件
     */
    private void asyncPhysicsDeleteLocalDuplicateMails(Long accountId, List<String> messageIdsToDelete) {
        if (CollUtil.isEmpty(messageIdsToDelete)) {
            return;
        }

        // 延迟时间：0分钟、1分钟、10分钟
        long[] delayMinutes = {0L, 1L, 10L};

        ThreadUtil.execAsync(() -> {
            for (int i = 0; i < delayMinutes.length; i++) {
                long delayMs = delayMinutes[i] * 60 * 1000L;
                int attempt = i + 1;

                try {
                    if (delayMs > 0) {
                        Thread.sleep(delayMs);
                    }

                    // 根据 messageId 批量查询本地邮件ID
                    List<Long> localMailIds = mailSendInfoService.getBaseMapper()
                            .getMailIdsByAccountAndMessageIds(accountId, messageIdsToDelete);

                    if (CollUtil.isNotEmpty(localMailIds)) {
                        // 物理删除本地邮件
                        physicsDeleteLocalMails(localMailIds);
                        log.info("asyncPhysicsDeleteLocalDuplicateMails: deleted {} local mails for account {}, attempt {}",
                                localMailIds.size(), accountId, attempt);
                    } else {
                        log.debug("asyncPhysicsDeleteLocalDuplicateMails: no local mails found for account {}, attempt {}",
                                accountId, attempt);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.warn("asyncPhysicsDeleteLocalDuplicateMails interrupted for account {}", accountId);
                    return;
                } catch (Exception e) {
                    log.error("asyncPhysicsDeleteLocalDuplicateMails failed for account {}, attempt {}",
                            accountId, attempt, e);
                }
            }
        });
    }

    /**
     * 物理删除本地邮件（包括附件和正文）
     */
    private void physicsDeleteLocalMails(List<Long> mailIds) {
        if (CollUtil.isEmpty(mailIds)) {
            return;
        }

        // 1. 物理删除邮件正文（包括 OSS 存储的正文）
        mailContentService.physicsDelMailsByMailIds(mailIds);

        // 2. 物理删除邮件联系人
        mailContactsService.physicsDelMailsByMailIds(mailIds);

        // 3. 物理删除邮件主记录
        mailInfoService.physicsMailsByMailIds(mailIds);

        // 4. 删除文件关联信息（附件）
        outboxService.sendMessage(mailIds, FileMessage.deleteFileRelatedByObjIds());
    }

    /**
     * 检查是否开启读信追踪
     */
    private boolean checkEnableTrace(MailAccountVo account) {
        try {
            BaseResult<SysParamSetting> result = remoteSysParamSettingService.getParamValueByKeyAndOrg(
                    SysParamKeyEnum.MAIL_READ_TRACE.name(),
                    account.getOrgId(),
                    account.getTenantId()
            );
            return result != null && result.getData() != null && Boolean.parseBoolean(result.getData().getParamValue());
        } catch (Exception e) {
            log.warn("checkEnableTrace error", e);
            return false;
        }
    }

    /**
     * 草稿邮件
     *
     * @param accountId   邮箱账号id
     * @param mailId      邮件id
     * @param mailContent 邮箱信息
     * @return obj
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<MailSendResult> draft(Long accountId, Long mailId, MailSendContentVo mailContent) {
        log.info("draft accountId = {} mailId = {}", accountId, mailId);
        // 验证草稿邮件是否被删除，被删除的草稿邮件不允许再次发送
        if (Objects.nonNull(mailId) && !Objects.equals(mailId, NumberConstants.LONG_ZERO)) {
            MailInfo mailInfo = mailInfoService.getMailInfoByMailId(mailId);
            // 判断草稿邮件是否不存在或已被删除
            if (Objects.isNull(mailInfo)) {
                log.warn("draft mail not exist accountId = {} mailId = {}", accountId, mailId);
                return BaseResult.ofFail(MailErrorCode.CAN_NOT_SAVE_DEL_DRAFT_MAIL);
            }
            if (NormalDeleteEnum.DELETED.getKey().equals(mailInfo.getDeleteFlag())) {
                log.warn("draft mail has been deleted accountId = {} mailId = {}", accountId, mailId);
                return BaseResult.ofFail(MailErrorCode.CAN_NOT_SAVE_DEL_DRAFT_MAIL);
            }
            // 判断草稿邮件是否已发送
            if (MailSendStatusEnum.SUCCESS.getKey().equals(mailInfo.getSendStatus())) {
                log.warn("draft mail has been sent accountId = {} mailId = {}", accountId, mailId);
                return BaseResult.ofFail(MailErrorCode.MAIL_DRAFT_HAS_SEND);
            }
        }
        mailContent.setIsDraft(true);
        // 保存草稿（含自动保存）只保存内容/定时投影，不创建任务、不预约额度。
        mailContent.setMassSingleShowAcceptance(false);
        BaseResult<MailSendResult> baseResult = selfService.prepareSend(accountId, mailId, mailContent);
        // 处理定时邮件
        dealTimedRecord(accountId, mailContent.getMailId(), mailContent);
        return baseResult;
    }


    /**
     * 发送草稿邮件
     *
     * @param accountId   邮箱账号id
     * @param mailId      邮件草稿id
     * @param mailContent 邮件内容
     * @return obj
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<MailSendResult> draftDoSend(Long accountId, Long mailId, MailSendContentVo mailContent) {
        log.info("draftDoSend accountId = {}, draftMailId = {} ", accountId, mailId);
        MailInfo mailInfo = mailInfoService.getMailInfoByMailId(mailId);
        if (ObjectUtil.isNull(mailInfo)) {
            log.error("draftDoSend mail has been deleted accountId = {}", accountId);
            return BaseResult.ofFail(MailErrorCode.E60549);
        }
        if (Boolean.FALSE.equals(mailInfo.getIsDraft()) && MailSendStatusEnum.SUCCESS.getKey().equals(mailInfo.getSendStatus())) {
            return BaseResult.ofFail(MailErrorCode.E60550);
        }
        // 处理定时邮件
        dealTimedRecord(accountId, mailId, mailContent);
        return selfService.prepareSend(accountId, mailId, mailContent);
    }

    /**
     * 处理定时邮件记录。
     * 对于给定的邮件，根据其是否设置为定时发送，进行相应的定时记录的初始化、更新或删除操作。
     *
     * @param accountId   账户ID，标识发起邮件的账户。
     * @param mailId      邮件ID，唯一标识邮件。
     * @param mailContent 邮件发送内容，包含邮件的具体信息。
     */
    private void dealTimedRecord(Long accountId, Long mailId, MailSendContentVo mailContent) {
        log.info("dealTimedRecord accountId = {}, mailId = {} isTimes = {}", accountId, mailId, mailContent.getIsTimed());
        if (isAcceptedMassSingleShow(mailContent)) {
            // 群发单显受理事务统一替换/删除定时投影，避免同一 mail_id 出现重复记录。
            return;
        }
        singleShowMutationGuard.assertNoDurableTaskForOrdinaryMutation(mailId);
        mailContent.setMailId(mailId);
        MailTimedRecord mailTimedRecord = mailTimedRecordService.getByMailId(mailId);
        if (Boolean.TRUE.equals(mailContent.getIsTimed())) {
            if (Objects.isNull(mailTimedRecord)) {
                mailTimedRecordService.initTimedRecord(accountId, mailContent);
            } else {
                if (!mailContent.getSendTime().equals(mailTimedRecord.getExpectSendTime()) || !mailContent.getZoneSendTime().equals(mailTimedRecord.getZoneSendTime())) {
                    MailTimedVo timedVo = new MailTimedVo();
                    timedVo.setMailId(mailId);
                    timedVo.setExpectSendTime(mailContent.getSendTime());
                    mailTimedRecordService.updateExpectSendTime(timedVo);
                }
            }
        } else {
            if (Objects.nonNull(mailTimedRecord)) {
                mailTimedRecordService.deleteTimedRecord(accountId, mailId);
            }
        }
    }

    /**
     * 发送失败的邮件重新发送(用户主动点击重新发送)
     *
     * @param accountId   邮箱账号id
     * @param mailId      邮件id
     * @param mailContent 邮件内容
     * @return obj
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<MailSendResult> resend(Long accountId, Long mailId, MailSendContentVo mailContent) {
        log.info("resend accountId = {} mailId = {}", accountId, mailId);
        MailInfo mailInfo = mailInfoService.getMailInfoByMailId(mailId);
        if (ObjectUtil.isNull(mailInfo)) {
            return BaseResult.ofFail(MailErrorCode.MAIL_INFO_NO_EXIST);
        }

        // 处理定时邮件
        dealTimedRecord(accountId, mailId, mailContent);
        List<Long> existFileIds = remoteFileRelatedSearchService.listRelatedIdsByObjIdsAndObjType(Lists.newArrayList(mailId), FileObjTypeEnum.MAIL_ATTACHMENT.getObjType()).getData();
        if (CollUtil.isNotEmpty(existFileIds)) {
            BizFileReq fileReq = new BizFileReq();
            fileReq.setDeleteIdList(existFileIds);
            remoteSysFileService.updateFileRelatedSimple(fileReq);
        }
        return selfService.prepareSend(accountId, mailId, mailContent);
    }

    /**
     * 发送失败的邮件重新发送（后台定时扫描）
     *
     * @param mailSendInfo 邮件内容
     * @return obj
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public MailSendResult inspectionRetrySend(MailInfo mailSendInfo, MailSendContentVo mailContent, MailAccountVo account, SecurityUserInfo userInfo) {
        return asyncDoSend(mailSendInfo, mailContent, account, userInfo, false);
    }

    /**
     * 发送邮件
     *
     * @param edmMailSendDto 邮件发送dto
     * @return #{@link MailSendResult}
     */
    @Override
    public MailSendResult sendMail(MailSendDto edmMailSendDto) {
        if (Boolean.TRUE.equals(edmMailSendDto.getMassSendSingleShow())) {
            log.warn("direct send rejected mass single show request, from={}", edmMailSendDto.getFrom());
            return new MailSendResult(null, MailSendStatusEnum.FAILED.getKey(),
                    MailErrorCode.MASS_SINGLE_SHOW_DIRECT_UNSUPPORTED.getMessage());
        }
        try {
            MimeMessage mimeMessage = buildMsg(edmMailSendDto, edmMailSendDto.getMailAccount());
            try (MailSendAdmissionGovernor.PhysicalAttemptPermit ignored = mailSendAdmissionGovernor
                    .tryAcquirePhysicalAttempt(MailSendTrafficClass.BYPASS)) {
                // 服务间直发同样以物理发送时刻生成邮件头时间。
                mimeMessage.setSentDate(new Date());
                Transport.send(mimeMessage);
            }
            return new MailSendResult(mimeMessage.getMessageID(), MailSendStatusEnum.SUCCESS.getKey());
        } catch (Exception e) {
            log.error("邮件发送失败，邮件地址：{},详细信息：{}", edmMailSendDto.getFrom(), e.getMessage(), e);
            return new MailSendResult(null, MailSendStatusEnum.FAILED.getKey());
        }
    }


    private MimeMessage buildMsg(MailSendDto mail, MailAccount mailAccount) throws MessagingException {

        MimeMessage message = new MimeMessage(MailSendUtil.getSession(mailAccount));
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        //这里可以自定义发信名称
        helper.setFrom(mail.getFrom());
        helper.setTo(mail.getTo());
        if (CharSequenceUtil.isNotBlank(mail.getReplyAddress())) {
            helper.setReplyTo(mail.getReplyAddress());
        }
        helper.setSubject(mail.getSubject());
        helper.setText(mail.getContent(), true);
        return message;
    }


    /**
     * 发送邮件回执
     *
     * @param accountId 邮箱账号id
     * @param mailId    邮件id
     * @param lang      语言
     * @return #{@link MailSendResult}
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<MailSendResult> receipt(Long accountId, Long mailId, String lang) {
        log.info("receipt accountId = {} mailId = {} lang = {}", accountId, mailId, lang);
        // 校验邮箱账号
        MailAccountVo accountVo = mailAccountInfoService.getAccountCacheById(accountId);
        // 查询收件邮件是否存在
        MailDetailVo receiveInfo = mailInfoService.getReceiveDetailByMailId(mailId);
        if (Boolean.FALSE.equals(receiveInfo.getIsReceiptSign())) {
            return BaseResult.ofFail(MailErrorCode.MAIL_RECEIPT_NOT_ENABLE);
        }
        MailSendContentVo mailContent = new MailSendContentVo();
        mailContent.setFrom(accountVo.getAccountNo());
        mailContent.setTitle("Read: " + receiveInfo.getSubject());
        mailContent.setIsHtml(false);
        mailContent.setTos(Sets.newHashSet(receiveInfo.getFromAddress()));
        String receiveAddress = receiveInfo.getReceiveAddress();
        // 回执地址
        String receiptAddress = accountVo.getAccountNo();
        if (CharSequenceUtil.isNotBlank(receiveAddress)) {
            for (String receiveMailId : receiveAddress.split(StringPool.COMMA)) {
                if (StringUtils.isNotBlank(receiveMailId) && MailIdUtil.handleContactAddress(receiveMailId).equalsIgnoreCase(accountVo.getAccountNo())) {
                    receiptAddress = receiveMailId;
                    break;
                }
            }
        }
        String person = receiveInfo.getFromPerson();
        if (CharSequenceUtil.isBlank(person)) {
            person = receiveInfo.getFromAddress();
        }
        String sendTime = Objects.isNull(receiveInfo.getSeenTime()) ? DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MINUTE_PATTERN)
                : DateUtil.format(receiveInfo.getSeenTime(), DatePattern.NORM_DATETIME_MINUTE_PATTERN);
        StringBuilder content = new StringBuilder();
        if (StringUtils.isNotBlank(lang) && lang.equals("zh-CN")) {
            content.append("这是邮件收条，收件人：")
                    .append(receiptAddress)
                    .append("\n原邮件主题：")
                    .append(receiveInfo.getSubject())
                    .append("\n此收条表明收件人的电脑上曾显示过此邮件，显示时间：")
                    .append(sendTime);
        } else {
            content.append("This is a read receipt for the message:\n")
                    .append("To: ").append(person).append("\n")
                    .append("Subject: ").append(receiveInfo.getSubject()).append("\n")
                    .append("This receipt confirms that the message was displayed on the recipient's computer at: ").append(sendTime);
        }
        mailContent.setContent(content.toString());
        BaseResult<MailSendResult> baseResult = selfService.prepareSend(accountId, null, mailContent);
        if (baseResult.isSuccess() && Boolean.FALSE.equals(receiveInfo.getIsReceipt())) {
            mailInfoService.updateMailIsReceipt(mailId);
        }
        return baseResult;
    }


    /**
     * 处理邮件附件
     *
     * @param mailId      邮件id
     * @param mailContent 邮件内容对象
     */
    private void dealMailFile(Long mailId, MailSendContentVo mailContent) {
        // 删除已有的附件关联
        remoteFileRelatedService.deleteFileRelatedByObjIdsAndObjType(Lists.newArrayList(mailId), FileObjTypeEnum.MAIL_ATTACHMENT.getObjType());
        List<BizFileReq> fileReqs = mailContent.getFileReq();
        if (CollUtil.isEmpty(fileReqs)) {
            return;
        }
        // 校验附件名称合法性（规则与前端保持一致）
        for (BizFileReq fileReq : fileReqs) {
            validateAttachmentNames(fileReq);
        }
        for (BizFileReq fileReq : fileReqs) {
            fileReq.setObjId(mailId);
        }
        // 处理邮件附件
        BaseResult<Boolean> booleanBaseResult = remoteSysFileService.updateFileRelatedList(fileReqs, mailId);
        // 查询邮件附件
        List<SysFile> sysFiles = remoteSysFileService.queryFilesByObjIdAndType(mailId, FileObjTypeEnum.MAIL_ATTACHMENT.getObjType()).getData();
        if (CollUtil.isEmpty(sysFiles)) {
            return;
        }
        mailContent.setSysFiles(BeanUtil.copyToList(sysFiles, SysObjFileRelVo.class));
    }

    /**
     * 校验单个附件请求中的附件名称合法性（新增/更新列表），规则与前端保持一致。
     */
    private void validateAttachmentNames(BizFileReq fileReq) {
        if (fileReq.getAddFileList() != null) {
            for (SysFileRelated related : fileReq.getAddFileList()) {
                if (related.getObjFileName() != null) {
                    MailAttachmentFileNameValidator.validate(related.getObjFileName());
                }
            }
        }
        if (fileReq.getUpdateFileList() != null) {
            for (SysFileRelated related : fileReq.getUpdateFileList()) {
                if (related.getObjFileName() != null) {
                    MailAttachmentFileNameValidator.validate(related.getObjFileName());
                }
            }
        }
    }


    /**
     * 保存邮件发送记录
     *
     * @param accountId   邮箱账号id
     * @param mailContent 邮件内容
     * @param account     邮箱账号信息
     * @param sendResult  邮件发送结果
     */
    private MailInfo saveSendRecord(MailInfo existSendInfo, Long accountId, MailSendContentVo mailContent, MailAccountVo account, MailSendResult sendResult) {
        SecurityUserInfo user = SecurityUtil.getUser();
        MailFolderInfo folderInfo = account.findSendFolderThrow();
        MailInfo mailSendInfo = MailSendUtil.convertInfo(existSendInfo, accountId, account, mailContent, servletRequest);
        Long mailId = mailContent.getMailId();
        mailSendInfo.setMailId(mailId);
        mailSendInfo.setOrgId(user.getOrgId());
        mailSendInfo.setMessageId(sendResult.getMessageId());
        mailSendInfo.setSendStatus(sendResult.getSendStatus());
        mailSendInfo.setReplayMailId(mailContent.getReplayMailId());
        mailSendInfo.setFolderType(folderInfo.getFolderType());
        mailSendInfo.setFolderId(folderInfo.getFolderId());

        // 群发单显：持久化标识（related_message_ids 在 asyncDoSend 发送成功后回填，此处 sendResult 尚无 allMessageIds）
        mailSendInfo.setMassSendSingleShow(Boolean.TRUE.equals(mailContent.getMassSendSingleShow()));

        // 保存更新
        mailSendInfoService.saveOrUpdate(mailSendInfo);
        // 保存邮件发件内容
        MailContent mailSendContent = BeanUtil.copyProperties(mailSendInfo, MailContent.class);
        // 处理追踪信息
        String contentContent = mailSendContent.getContent();
        if (CharSequenceUtil.isNotBlank(contentContent) && contentContent.contains(MailCommonConstant.MAIL_TRACE_FLAG)) {
            String traceAddress = mailSendTraceService.getTraceAddress();
            mailSendContent.setContent(contentContent.replace(MailCommonConstant.MAIL_TRACE_FLAG, traceAddress + "mail/trace" + "?mailId=" + mailId));
            mailContent.setContent(mailSendContent.getContent());
        }
        mailContentService.saveOrUpdate(mailSendContent);
        // 存储邮件id信息
        mailContactsService.deleteAndSaveContacts(Collections.singletonList(mailSendInfo));
        // 处理邮件回复、待处理状态变更
        if (Objects.nonNull(existSendInfo)) {
            if (Objects.nonNull(existSendInfo.getReplayMailId())) {
                mailContent.setReplayMailId(existSendInfo.getReplayMailId());
                mailContent.setIsReplay(true);
            }
            BeanUtil.copyProperties(mailSendInfo, existSendInfo);
        } else {
            existSendInfo = BeanUtil.copyProperties(mailSendInfo, MailInfo.class);
        }
        return existSendInfo;
    }

    /**
     * 保存草稿前冻结转发来源，编辑已有草稿时恢复服务端上下文，避免属性复制将其清空。
     *
     * @param existSendInfo 已有草稿或发件记录
     * @param mailContent 本次保存或发送内容
     */
    private void prepareFollowupContext(MailInfo existSendInfo, MailSendContentVo mailContent) {
        String storedContext = CharSequenceUtil.blankToDefault(mailContent.getCrmFollowupContext(),
                existSendInfo == null ? null : existSendInfo.getCrmFollowupContext());
        if (CharSequenceUtil.isNotBlank(storedContext)) {
            mailContent.setCrmFollowupContext(storedContext);
            MailFollowupActionReqVo context = JSON.parseObject(storedContext, MailFollowupActionReqVo.class);
            if (JHLongUtil.isNotNullOrZero(context.getOriginMailId())) {
                mailContent.setChangeReply(false);
                return;
            }
        }
        if (Boolean.TRUE.equals(mailContent.getIsReplay()) && Boolean.FALSE.equals(mailContent.getChangeReply())
                && JHLongUtil.isNotNullOrZero(mailContent.getReplayMailId())) {
            prepareForwardContext(mailContent.getReplayMailId(), mailContent);
        }
    }

    /**
     * 从服务端取得转发原信身份和客户地址。
     *
     * @param mailId 被转发的原邮件主键
     * @param mailContent 转发内容
     */
    private void prepareForwardContext(Long mailId, MailSendContentVo mailContent) {
        Integer sourceType = mailInfoService.getBaseMapper().getDispenseTypeByMailId(mailId);
        MailVo source = MailVo.builder().mailId(mailId).dispenseType(sourceType).build();
        List<MailInfo> originals = mailInfoService.queryFromAddressByMailVos(List.of(source));
        if (originals.isEmpty()) {
            throw new ServiceException(MailErrorCode.MAIL_INFO_NO_EXIST);
        }
        MailInfo original = originals.get(0);
        MailFollowupActionReqVo context = new MailFollowupActionReqVo();
        context.setOriginMailId(mailId);
        context.setOriginDispenseType(sourceType);
        MailFollowedVo originalAddress = new MailFollowedVo();
        originalAddress.setMail(CharSequenceUtil.blankToDefault(original.getReplayTo(), original.getFromAddress()));
        context.setMailFollowedVos(List.of(originalAddress));
        mailContent.setCrmFollowupContext(JSON.toJSONString(context));
        mailContent.setChangeReply(false);
        log.debug("保存转发来源上下文，原邮件id={}，来源类型={}", mailId, sourceType);
    }


    /**
     * 邮件转发
     *
     * @param accountId   邮箱账号id
     * @param folderType  文件夹类型 1-收件箱 2-发件箱
     * @param mailId      转发邮件id
     * @param mailContent 转发邮件内容
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<MailSendResult> forwardMail(Long accountId, Integer folderType, Long mailId, MailSendContentVo mailContent) {
        log.info("forwardMail accountId = {} folderType = {} mailId = {}", accountId, folderType, mailId);
        // 验证邮箱账号
        MailAccountVo accountVo = mailAccountInfoService.getAccountCacheById(accountId);
        // 校验邮箱账号是否有效
        mailClientService.convertAndCheckMail(accountVo);
        // 原来信身份和客户地址由服务端取得；异步实际成功后再更新原信状态。
        prepareForwardContext(mailId, mailContent);
        return selfService.prepareSend(accountId, null, mailContent);
    }


    /**
     * 定时发送邮件
     *
     * @param accountId   邮箱账号id
     * @param mailContent 邮件信息
     * @return obj
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<MailSendResult> mailTimedSend(Long accountId, MailSendContentVo mailContent) {
        log.info("mailTimedSend accountId = {}", accountId);
        Date sendTime = mailContent.getSendTime();
        mailContent.setIsTimed(true);
        mailContent.setIsDraft(true);
        if (sendTime == null) {
            return BaseResult.ofFail(MailErrorCode.MAIL_TIME_CANNOT_NULL);
        }
        if (sendTime.before(new Date())) {
            return BaseResult.ofFail(MailErrorCode.MAIL_TIME_NOT_INVALID);
        }
        long mailId = IdWorker.getId();
        mailContent.setMailId(mailId);
        if (Boolean.TRUE.equals(mailContent.getMassSendSingleShow())) {
            // 由 prepareSend 生成并识别为新邮件，避免误按“已有草稿”校验。
            mailContent.setMailId(null);
            return selfService.prepareSend(accountId, null, mailContent);
        }
        // 保存定时记录
        boolean initTimedRecord = mailTimedRecordService.initTimedRecord(accountId, mailContent);
        if (initTimedRecord) {
            return selfService.prepareSend(accountId, mailId, mailContent);
        }
        return BaseResult.ofFail(MailErrorCode.MAIL_SEND_ERROR);
    }

}
