package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringPool;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.file.api.feign.RemoteFileRelatedSearchService;
import com.huake.erp.mail.api.checker.MailIdUtil;
import com.huake.erp.mail.api.enums.MailAccountTypeEnum;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.api.vo.MailVo;
import com.huake.erp.mail.constants.MailCommonConstant;
import com.huake.erp.mail.dao.MailInfoMapper;
import com.huake.erp.mail.entity.MailAccountInfo;
import com.huake.erp.mail.entity.MailContent;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.enums.MailDispenseTypeEnum;
import com.huake.erp.mail.enums.MailJiuFireBoxEnum;
import com.huake.erp.mail.enums.MailSyncStatusEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.event.MailNewMessageNotificationEvent;
import com.huake.erp.mail.folder.MailFolder;
import com.huake.erp.mail.util.MailCacheUtil;
import com.huake.erp.mail.util.MailParsingUtil;
import com.huake.erp.mail.util.MailUniqueIdGenerator;
import com.huake.erp.mail.vo.MailAllFieldVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.mail.vo.send.MailSendSimpleVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.MailCachePrefix;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.mail.MailFollowedVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.api.message.SystemMessage;
import com.huake.erp.system.api.feign.RemoteCrmFollowedUpCommonService;
import com.huake.erp.system.api.vo.ReceiveMailFollowedUpReqVo;
import com.huake.erp.system.api.vo.SendEmailFollowedUpReqVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.internet.MimeMessage;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 邮件收件记录服务实现类
 *
 * @author sunxk
 * @since 2023-02-13
 */
@Slf4j
@Service
public class MailReceiveRecordService {

    @Value("${mail.max.consecutive.folder.auth.failures:3}")
    private int maxConsecutiveFolderAuthFailures;
    @Resource
    @Lazy
    private MailReceiveRecordService selfService;

    private final ApplicationEventPublisher applicationEventPublisher;

    public MailReceiveRecordService(@Lazy MailReceiveRecordService selfService,
                                    ApplicationEventPublisher applicationEventPublisher) {
        this.selfService = selfService;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    @Resource
    private MailInfoMapper mailInfoMapper;
    @Resource
    private MailAccountInfoService mailAccountInfoService;
    @Resource
    private MailAccountAuthStateStagingService mailAccountAuthStateStagingService;
    @Resource
    private IMailClientService mailClientService;
    @Resource
    private MailInfoService mailInfoService;
    @Resource
    private MailCommonCacheService mailCommonCacheService;
    @Resource
    private RemoteFileRelatedSearchService remoteFileRelatedSearchService;
    @Resource
    private MailMergerService mailMergerService;
    @Resource
    private MailSendInfoService mailSendInfoService;
    @Resource
    private MailContentService mailContentService;
    @Resource
    private MailReceiveDispenseService mailReceiveDispenseService;
    @Resource
    private MailReceiveClueService mailReceiveClueService;
    @Resource(name = "virThreadPoolExecutor")
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;
    @Resource
    private MailFolderInfoService mailFolderInfoService;
    @Resource
    private MailFlagService mailFlagService;
    @Resource
    private MailSingleShowMutationGuard singleShowMutationGuard;
    @Resource
    private MailSendTraceService mailSendTraceService;
    @Resource
    private RemoteCrmFollowedUpCommonService remoteFollowedUpCommonService;
    @Resource
    private OutboxService outboxService;
    @Resource
    private MailAccountAuthStateService mailAccountAuthStateService;


    /**
     * 通过ID查询单条数据
     *
     * @param mailId 主键
     * @return 实例对象
     */
    public BaseResult<MailDetailVo> checkMailReceiveInfoById(Long mailId) {
        int typeByMailId = mailInfoMapper.getDispenseTypeByMailId(mailId);
        return queryMailDetailWithArchives(mailId, typeByMailId);
    }


    /**
     * 通过ID查询单条数据
     *
     * @param mailId       主键
     * @param dispenseType 分发类型: 0-原始邮件, 1-分发邮件, 3-线索邮件
     * @return 实例对象
     */
    public BaseResult<MailDetailVo> queryMailDetailWithArchives(Long mailId, Integer dispenseType) {
        RecordTimeUtil.task("queryMailDetailWithArchives");
        final MailVo mailVo = MailVo.builder().mailId(mailId).dispenseType(dispenseType).build();
        RecordTimeUtil.start("queryDetailByMailId");
        MailDetailVo detailVo = queryDetailByMailId(mailVo);
        RecordTimeUtil.stop();
        if (detailVo.isSendMail()) {
            RecordTimeUtil.start("setCrmArchives-sendMail");
            mailSendInfoService.setCrmArchives(Lists.newArrayList(detailVo));
            RecordTimeUtil.stop();
            RecordTimeUtil.printAndClear();
            return BaseResult.ofSuccess(detailVo);
        }
        // 设置邮件详情建档信息
        RecordTimeUtil.start("setCrmArchives-inboxMail");
        mailInfoService.setCrmArchives(Lists.newArrayList(detailVo), SecurityUtil.getUser());
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();
        return BaseResult.ofSuccess(detailVo);
    }


    /**
     * 查询邮件详情-不带档案匹配
     *
     * @param mailId       主键
     * @param dispenseType 分发类型: 0-原始邮件, 1-分发邮件, 3-线索邮件
     * @return 实例对象
     */
    public BaseResult<MailDetailVo> queryMailDetail(Long mailId, Integer dispenseType) {
        final MailVo mailVo = MailVo.builder().mailId(mailId).dispenseType(dispenseType).build();
        RecordTimeUtil.start("queryMailDetail");
        MailDetailVo detailVo = queryDetailByMailId(mailVo);
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();
        return BaseResult.ofSuccess(detailVo);
    }

    /**
     * 根据邮件ID获取邮件接收详情Vo
     *
     * @param mailVo 邮件Vo
     * @return 邮件接收详情Vo
     * @throws ServiceException 当邮件信息不存在时抛出异常
     */
    public MailDetailVo queryDetailByMailId(MailVo mailVo) {
        MailDetailVo detailVo = loadMailDetail(mailVo);
        // 更新邮件已读状态
        MailAccountVo accountVo = mailAccountInfoService.getAccountCacheById(detailVo.getAccountId());
        dealMailSeen(accountVo, detailVo);
        return detailVo;
    }

    /**
     * 只读查询邮件详情：不改变已读等任何邮件状态（AI Agent 读邮件用，用户没有亲自打开邮件）
     *
     * @param mailId       主键
     * @param dispenseType 分发类型: 0-原始邮件, 1-分发邮件, 3-线索邮件
     * @return 邮件详情
     * @throws ServiceException 当邮件信息不存在时抛出异常
     */
    public MailDetailVo queryMailDetailReadOnly(Long mailId, Integer dispenseType) {
        return loadMailDetail(MailVo.builder().mailId(mailId).dispenseType(dispenseType).build());
    }

    /**
     * 组装邮件详情（只读）
     */
    private MailDetailVo loadMailDetail(MailVo mailVo) {

        final Integer dispenseType = mailVo.getDispenseType();
        final Long mailId = mailVo.getMailId();
        MailDetailVo detailVo = null;

        //原始邮件
        if (MailDispenseTypeEnum.ORIGIN.getKey().equals(dispenseType)) {
            detailVo = mailInfoService.getReceiveDetailByMailId(mailId);
            //分发邮件
        } else if (MailDispenseTypeEnum.DISPENSE.getKey().equals(dispenseType)) {
            detailVo = mailReceiveDispenseService.getReceiveDetailByMail(mailId);
            //线索邮件
        } else if (MailDispenseTypeEnum.CLUE.getKey().equals(dispenseType)) {
            detailVo = mailReceiveClueService.getClueMailDetail(mailId);
        }

        if (Objects.isNull(detailVo)) {
            throw new ServiceException(MailErrorCode.MAIL_INFO_NO_EXIST);
        }

        Long sourceMailId = mailId;

        if (ObjUtil.isNotEmpty(detailVo.getSourceMailId())) {
            sourceMailId = detailVo.getSourceMailId();
            // 如果是分发|归并|线索邮件 查询源邮件内容
            MailContent mailContent = mailContentService.getMailContentByMaiId(sourceMailId);
            if (Objects.nonNull(mailContent)) {
                detailVo.setContent(mailContent.getContent());
            }
        }
        // 去除追踪标识
        cleanTraceFlag(detailVo);
        // 处理邮件文件信息
        dealMailFile(sourceMailId, detailVo);
        // 查询是否归并邮件
        detailVo.setIsMerger(mailMergerService.isMergerMail(mailId));
        return detailVo;
    }

    /**
     * 处理邮件文件信息
     *
     * @param sourceMailId 源邮件ID
     * @param detailVo     邮件接收详情Vo
     */
    private void dealMailFile(Long sourceMailId, MailDetailVo detailVo) {
        if (!detailVo.getHasAttachment()) {
            return;
        }
        // 获取附件信息 分发|归并|线索邮件 查询源邮件内容 查询源邮件的附件信息
        BaseResult<List<BizFileResp>> baseResult = remoteFileRelatedSearchService.getFullFileByObjId(sourceMailId);
        if (baseResult.isSuccess() && CollUtil.isNotEmpty(baseResult.getData())) {
            detailVo.setFileResp(baseResult.getData());
            return;
        }
        // 群发单显单封副本邮件兜底：历史副本落库时未复制附件关联(obj_id=副本mailId 无记录)，
        // related_message_ids 存的是主邮件id，回退查询主记录附件，保证详情可展示附件。
        if (isMassSingleShowProjection(detailVo)) {
            try {
                BaseResult<List<BizFileResp>> mainFileResult = remoteFileRelatedSearchService
                        .getFullFileByObjId(Long.valueOf(detailVo.getRelatedMessageIds()));
                if (mainFileResult.isSuccess() && CollUtil.isNotEmpty(mainFileResult.getData())) {
                    detailVo.setFileResp(mainFileResult.getData());
                    return;
                }
            } catch (Exception e) {
                log.warn("获取群发单显主记录附件失败, mailId: {}, relatedIds: {}, error: {}",
                        sourceMailId, detailVo.getRelatedMessageIds(), e.getMessage());
            }
        }
        log.error("获取邮件附件信息失败, mailId: {}, error: {}", sourceMailId, baseResult.getMsg());
    }

    /**
     * 判断是否为群发单显单收件人副本邮件。
     * 副本的 related_message_ids 存的是主邮件id(纯数字)；主记录存的是逗号分隔的 messageId 列表(含非数字)。
     *
     * @param detailVo 邮件详情
     * @return 是否群发单显副本邮件
     */
    private boolean isMassSingleShowProjection(MailDetailVo detailVo) {
        String relatedIds = detailVo.getRelatedMessageIds();
        if (CharSequenceUtil.isBlank(relatedIds)) {
            return false;
        }
        return relatedIds.chars().allMatch(Character::isDigit);
    }

    /**
     * 更新邮件已读状态
     *
     * @param accountVo 邮箱账号Vo
     * @param detailVo  邮件接收详情Vo
     */
    private void dealMailSeen(MailAccountVo accountVo, MailDetailVo detailVo) {
        if (MailFolderBoxEnum.SEND.getKey().equals(detailVo.getFolderType())) {
            return;
        }
        // 如果当前操作人是邮箱账号的分管人 则不需要更新邮件已读记录
        boolean updateSeenRecord = !SecurityUtil.getUser().getUserId().equals(accountVo.getUserId());
        // 更新邮件已读状态
        Map<Long, MailAccountVo> mailAccountMap = new HashMap<>();
        mailAccountMap.put(accountVo.getAccountId(), accountVo);
        Map<Long, List<MailInfo>> mailReceiveInfoMap = new HashMap<>();
        mailReceiveInfoMap.put(accountVo.getAccountId(), Lists.newArrayList(detailVo));
        Boolean updateMailSeen = mailFlagService.updateMailSeen(mailAccountMap, mailReceiveInfoMap, true, updateSeenRecord);
        detailVo.setUpdateMailSeen(updateMailSeen);
    }


    private void cleanTraceFlag(MailDetailVo detailVO) {
        String mailTrace = "mail/trace?mailId=" + detailVO.getMailId();
        if (CharSequenceUtil.isNotBlank(detailVO.getContent()) && detailVO.getContent().contains(mailTrace)) {
            String replace = detailVO.getContent().replace(mailTrace, "").replace(mailSendTraceService.getTraceAddress(), "");
            detailVO.setContent(replace);
        }
    }


    /**
     * 解析邮件回复ID。
     * 通过分析邮件内容或主题，寻找对应的发送邮件ID，用于更新接收邮件的信息，建立回复链。
     *
     * @param detailVo 邮件详细信息的VO对象，包含邮件内容、主题、发件人地址等信息。
     */
    // 如果邮件内容不包含原始消息分隔符，则尝试根据邮件主题寻找对应的发送邮件
    // 正则表达式模式，用于匹配最后一个不是"Re:"的部分
    // 编译正则表达式，用于匹配邮件主题
    Pattern pattern = Pattern.compile(MailCommonConstant.SUBJECT_PATTERN);
    Pattern pattern1 = Pattern.compile(MailCommonConstant.SUBJECT_PATTERN_1);

    private void parseEmailReplyId(MailAllFieldVo detailVo) {
        //先通过References字段，如果找到对应的发送邮件，则更新接收邮件的信息，将回复ID关联起来
        Long mailId = detailVo.getMailId();
        Long accountId = detailVo.getAccountId();
        if (StringUtils.isNotEmpty(detailVo.getReferences())) {
            List<MailInfo> sendMails = mailSendInfoService.getBaseMapper().getMailsByAccountAndMessageId(accountId, detailVo.getReferences());
            // 如果找到对应的发送邮件，则更新接收邮件的信息，将回复ID关联起来
            if (!sendMails.isEmpty()) {
                mailInfoService.updateMailReplyId(mailId, sendMails.get(0).getMailId());
                return;
            }
        }
        // 检查邮件内容是否为空，不为空则尝试解析
        //截取标识 查询对应发送邮件  更新到收件信息表
        if (StringUtils.isNotEmpty(detailVo.getContent())) {
            // 根据特定分隔符分割邮件内容，以找到原始消息部分
            String[] content = detailVo.getContent().split("<p>---------- original message ----------</p>");
            // 如果找到分隔符，则表示这是一封回复邮件
            if (content.length > 1) {
                // 定义日期和邮件地址的正则表达式
                // 正则表达式模式
                // 编译正则表达式，用于后续匹配
                Pattern dateRegex = Pattern.compile(MailCommonConstant.DATE_PATTERN);
                Pattern emailRegex = Pattern.compile(MailCommonConstant.EMAIL_PATTERN);
                // 对原始消息部分进行匹配，寻找发件人地址和发送日期
                Matcher dateMatcher = dateRegex.matcher(content[1]);
                Matcher emailMatcher = emailRegex.matcher(content[1]);
                // 如果找到匹配项，则根据发件人地址和发送日期查询对应的发送邮件信息
                if (dateMatcher.find() && emailMatcher.find()) {
                    String fromAddress = emailMatcher.group();
                    String sendDate = dateMatcher.group();
                    // 根据发件人地址和发送日期查询发送邮件信息
                    List<MailInfo> sendMails = mailSendInfoService.getBaseMapper().getMailsByFromAndSendDate(accountId, fromAddress, sendDate);
                    // 如果找到对应的发送邮件，则更新接收邮件的信息，将回复ID关联起来
                    if (!sendMails.isEmpty()) {
                        mailInfoService.updateMailReplyId(mailId, sendMails.get(0).getMailId());
                    }
                }
            }
            return;
        }
        if (StringUtils.isNotEmpty(detailVo.getSubject())) {

            // 对邮件主题进行匹配，寻找最核心的主题内容
            Matcher matcher = pattern.matcher(detailVo.getSubject().trim());
            Matcher matcher1 = pattern1.matcher(detailVo.getSubject().trim());
            // 如果匹配成功，则根据主题内容和发件人地址查询对应的发送邮件信息
            // 查找匹配项
            if (matcher.matches()) {
                log.info("邮件主题: " + matcher.group(1));
                List<MailInfo> sendMails = mailSendInfoService.getBaseMapper().getMailsLikeSubjectAndReceiveAddr(accountId, matcher1.group(1), detailVo.getFromAddress());
                // 如果找到对应的发送邮件，则更新接收邮件的信息，将回复ID关联起来
                if (!sendMails.isEmpty()) {
                    // 收件侧优先用实际接收时间比较，避免对方 MIME Date 偏差导致回复关系误关联或漏关联
                    LocalDateTime detailSendDateTime = convertToDateTime(
                            detailVo.getReceivedDate() != null ? detailVo.getReceivedDate() : detailVo.getSendDate());
                    Optional<MailInfo> mailSendInfoOptional = sendMails.stream()
                            .filter(mailSendInfo -> convertToDateTime(mailSendInfo.getSendDate()).isBefore(detailSendDateTime))
                            .findFirst();
                    mailSendInfoOptional.ifPresent(mailSendInfo -> mailInfoService.updateMailReplyId(mailId, mailSendInfo.getMailId()));
                }
            } else if (matcher1.matches()) {
                // 如果第一次匹配失败，尝试第二种匹配方式
                log.info("邮件主题: " + matcher1.group(1));
                List<MailInfo> sendMails = mailSendInfoService.getBaseMapper().getMailsLikeSubjectAndReceiveAddr(accountId, matcher1.group(1), detailVo.getFromAddress());
                // 如果找到对应的发送邮件，则更新接收邮件的信息，将回复ID关联起来
                if (!sendMails.isEmpty()) {
                    // 收件侧优先用实际接收时间比较，避免对方 MIME Date 偏差导致回复关系误关联或漏关联
                    LocalDateTime detailSendDateTime = convertToDateTime(
                            detailVo.getReceivedDate() != null ? detailVo.getReceivedDate() : detailVo.getSendDate());
                    Optional<MailInfo> mailSendInfoOptional = sendMails.stream()
                            .filter(mailSendInfo -> convertToDateTime(mailSendInfo.getSendDate()).isBefore(detailSendDateTime))
                            .findFirst();
                    mailSendInfoOptional.ifPresent(mailSendInfo -> mailInfoService.updateMailReplyId(mailId, mailSendInfo.getMailId()));
                }
            }
        }
    }


    private LocalDateTime convertToDateTime(Date date) {
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    private AccountMailReceiveResult receiveFutureAccountMail(SecurityUserInfo user, MailAuthInfo mailAuthInfo, MailFolderInfo mailFolderInfo) {
        Long accountId = mailAuthInfo.getAccountId();
        Long folderId = mailFolderInfo.getFolderId();

        // 1. 发信期间跳过发件箱，避免与发信链路重复入库。
        if (mailFolderInfo.isSendFolder() && MailCacheUtil.judgeExcludeSendFolder(user.getTenantId(), user.getOrgId(), accountId)) {
            log.info("发信期间跳过发件箱同步 accountId={} folderId={}", accountId, folderId);
            return AccountMailReceiveResult.notAttempted();
        }

        // 2. 仅用已提交的邮件过滤 IMAP 拉取结果，避免前一次回滚留下的 Redis 键跳过邮件。
        Set<String> savedKeys = mailInfoService.queryAllUidByAccountIdAndFolder(accountId, folderId);
        List<MailAllFieldVo> newMails;
        try {
            log.info("开始拉取邮件 accountId={} folderId={} lastSyncTime={}", accountId, folderId, mailFolderInfo.getLastSyncTime());
            newMails = mailClientService.receiveMailSinceLastSyncTime(mailAuthInfo, mailFolderInfo, savedKeys).stream()
                    .filter(mail -> !savedKeys.contains(mail.getUniqueKey())).toList();
        } catch (Exception e) {
            boolean authenticationFailure = mailAccountAuthStateService.isAuthenticationFailure(e);
            if (authenticationFailure) {
                mailAccountAuthStateStagingService.stageFailure(accountId, e.getMessage());
            }
            log.error("拉取邮件失败 accountId={} folderId={}", accountId, folderId, e);
            return AccountMailReceiveResult.failure(authenticationFailure);
        }

        // 3. IMAP 拉取结束后再通过代理开启写入事务。
        AccountMailReceiveResult result = selfService.saveReceivedFolderMails(user, mailAuthInfo, mailFolderInfo, newMails);
        if (result.authenticationSuccess()) {
            mailAccountAuthStateStagingService.stageSuccess(accountId);
        }
        return result;
    }

    /**
     * 按入库时的有效邮箱绑定保存同步邮件，并在同一事务登记收信待跟进事件。
     *
     * @param user          本次同步使用的用户
     * @param mailAuthInfo  拉取邮件时使用的邮箱账号及归属
     * @param mailFolder    当前同步的文件夹
     * @param pulledMails   IMAP 拉取并初步去重的邮件
     * @return 文件夹同步结果，账号变更时保留同步进度
     */
    @Transactional(rollbackFor = Exception.class)
    public AccountMailReceiveResult saveReceivedFolderMails(SecurityUserInfo user, MailAuthInfo mailAuthInfo,
                                                            MailFolderInfo mailFolder, List<MailAllFieldVo> pulledMails) {
        Long accountId = mailAuthInfo.getAccountId();
        Long folderId = mailFolder.getFolderId();

        // 1. 与换绑共用账号行锁。身份过期时保留同步进度，供新绑定人重新拉取。
        MailAccountInfo currentAccount = mailAccountInfoService.lockActiveAccount(accountId, user.getTenantId(), user.getOrgId());
        Long currentOwner = currentAccount == null ? null
                : Objects.requireNonNullElse(currentAccount.getUserId(), CommonConstants.SYSTEM_REDUNDANCY);
        if (currentAccount == null || !Boolean.TRUE.equals(currentAccount.getServerSyncSwitch())
                || !Objects.equals(EnableDisableEnum.ENABLE.getValue(), currentAccount.getAccountStatus())
                || Objects.equals(MailAccountTypeEnum.VIRTUAL.getKey(), currentAccount.getAccountType())
                || !Objects.equals(currentAccount.getAccountNo(), mailAuthInfo.getUser())
                || !Objects.equals(currentOwner, mailAuthInfo.getUserId())
                || !Objects.equals(currentOwner, user.getUserId())) {
            log.info("邮箱同步期间账号已变更 accountId={} folderId={} syncUserId={} currentOwner={}",
                    accountId, folderId, user.getUserId(), currentOwner);
            return AccountMailReceiveResult.bindingChanged();
        }

        // 2. 在锁内复核去重，覆盖同一邮箱经不同用户锁同时拉取的情况。
        List<MailAllFieldVo> newMails = pulledMails;
        if (CollUtil.isNotEmpty(newMails)) {
            Set<String> savedKeys = mailInfoService.queryAllUidByAccountIdAndFolder(accountId, folderId);
            newMails = newMails.stream().filter(mail -> !savedKeys.contains(mail.getUniqueKey())).toList();
        }
        if (mailFolder.isSendFolder() && CollUtil.isNotEmpty(newMails)) {
            newMails = reconcileSentMailUids(mailFolder, accountId, newMails);
        }

        // 3. 一起提交邮件、业务事件和同步进度。
        List<MailInfo> pushMails = List.of();
        if (CollUtil.isNotEmpty(newMails)) {
            List<MailInfo> mailInfos = mailInfoService.saveMailInfos(user, Sets.newHashSet(newMails), mailFolder, false);
            if (mailFolder.isSendFolder()) {
                handlerCustomerContentTime(user, mailInfos);
            } else {
                handlerCrmFollowed(mailAuthInfo, mailInfos);
                pushMails = mailInfos;
            }
        }
        mailFolderInfoService.updateSyncTime(user.getTenantId(), accountId, folderId, new Date());
        return AccountMailReceiveResult.success(newMails, pushMails);
    }

    private record AccountMailReceiveResult(List<MailAllFieldVo> mailAllFieldVos,
                                            List<MailInfo> pushMails,
                                            boolean accountChanged,
                                            boolean authenticationFailure,
                                            boolean authenticationSuccess) {

        private static AccountMailReceiveResult notAttempted() {
            return new AccountMailReceiveResult(CollUtil.newArrayList(), CollUtil.newArrayList(), false, false, false);
        }

        private static AccountMailReceiveResult success(List<MailAllFieldVo> mailAllFieldVos, List<MailInfo> pushMails) {
            return new AccountMailReceiveResult(mailAllFieldVos, pushMails, false, false, true);
        }

        private static AccountMailReceiveResult bindingChanged() {
            return new AccountMailReceiveResult(List.of(), List.of(), true, false, false);
        }

        private static AccountMailReceiveResult failure(boolean authenticationFailure) {
            return new AccountMailReceiveResult(List.of(), List.of(), false, authenticationFailure, false);
        }
    }


    private List<MailAllFieldVo> reconcileSentMailUids(MailFolderInfo folder, Long accountId, List<MailAllFieldVo> mailSendInfos) {
        Long tenantId = folder.getTenantId();
        Long orgId = folder.getOrgId();
        Long folderId = folder.getFolderId();
        mailSendInfos = mailSendInfos.stream().filter(v -> Objects.nonNull(v.getMessageId())).collect(Collectors.toList());
        Map<String, MailInfo> sendInfoMap = mailSendInfos.stream().collect(Collectors.toMap(MailInfo::getMessageId, o -> o));
        // 有messageId没有uid的发件
        List<MailInfo> messageMails = mailInfoService.getUidNullMailsByMessageIdsAndAccountId(mailSendInfos.stream().map(MailInfo::getMessageId).collect(Collectors.toSet()), accountId);
        if (CollUtil.isNotEmpty(messageMails)) {
            List<MailInfo> updateUidMails = new ArrayList<>();
            Set<String> uniqueKeys = Sets.newHashSet();
            for (MailInfo mailSendInfo : messageMails) {
                if (sendInfoMap.containsKey(mailSendInfo.getMessageId())) {
                    MailInfo sendInfo = sendInfoMap.get(mailSendInfo.getMessageId());
                    mailSendInfo.setUid(sendInfo.getUid());
                    mailSendInfo.setMailSize(sendInfo.getMailSize());

                    String uniqueId = MailUniqueIdGenerator.generateUniqueId(mailSendInfo.getMessageId());
                    mailSendInfo.setUniqueKey(uniqueId);
                    // 缓存本次发件的uid
                    uniqueKeys.add(mailSendInfo.getUniqueKey());
                    updateUidMails.add(mailSendInfo);
                }
            }
            if (CollUtil.isNotEmpty(updateUidMails)) {
                mailSendInfoService.updateMailSendUid(updateUidMails);
                Set<String> msgIds = updateUidMails.stream().map(MailInfo::getMessageId).collect(Collectors.toSet());
                mailSendInfos = mailSendInfos.stream().filter(o -> !msgIds.contains(o.getMessageId())).toList();
            }
            if (CollUtil.isNotEmpty(uniqueKeys)) {
                mailCommonCacheService.appendMailUniqueKey(tenantId, orgId, accountId, folderId, uniqueKeys);
            }
        }
        return mailSendInfos;
    }


    /**
     * 处理客户跟进状态
     *
     * @param mailAuthInfo 邮箱授权信息
     * @param mailInfos    收件箱信息
     */
    private void handlerCrmFollowed(MailAuthInfo mailAuthInfo, List<MailInfo> mailInfos) {
        // 处理接收邮件 将客户对应的当前账号进入到待跟进处理
        List<MailFollowedVo> mailFollowedVos = mailInfos.stream().filter(c -> CollUtil.isNotEmpty(c.getAllReplyTo())
                        || StrUtil.isNotEmpty(c.getFromAddress()))
                .map(m -> {
                    List<MailFollowedVo> mailFollowedVoList = new ArrayList<>();
                    List<String> allReplyTo = m.getAllReplyTo();
                    if (CollUtil.isNotEmpty(allReplyTo)) {
                        for (String replyTo : allReplyTo) {
                            MailFollowedVo mailFollowedVo = new MailFollowedVo();
                            mailFollowedVo.setMailId(m.getMailId());
                            mailFollowedVo.setMail(replyTo);
                            mailFollowedVo.setSubject(m.getSubject());
                            mailFollowedVo.setMailFrom(m.getFromAddress());
                            mailFollowedVo.setMailTo(m.getReceiveAddress());
                            mailFollowedVo.setType(MailFolderBoxEnum.INBOX.getKey());
                            mailFollowedVo.setDispenseType(m.getDispenseType());
                            mailFollowedVo.setReceivedDate(m.getReceivedDate());
                            mailFollowedVo.setOwnerUserId(mailAuthInfo.getUserId());
                            mailFollowedVoList.add(mailFollowedVo);
                        }
                    } else {
                        MailFollowedVo mailFollowedVo = new MailFollowedVo();
                        mailFollowedVo.setMailId(m.getMailId());
                        mailFollowedVo.setMail(m.getFromAddress());
                        mailFollowedVo.setSubject(m.getSubject());
                            mailFollowedVo.setMailFrom(m.getFromAddress());
                            mailFollowedVo.setMailTo(m.getReceiveAddress());
                        mailFollowedVo.setType(MailFolderBoxEnum.INBOX.getKey());
                        mailFollowedVo.setDispenseType(m.getDispenseType());
                        mailFollowedVo.setReceivedDate(m.getReceivedDate());
                        mailFollowedVo.setOwnerUserId(mailAuthInfo.getUserId());
                        mailFollowedVoList.add(mailFollowedVo);
                    }
                    return mailFollowedVoList;
                }).flatMap(List::stream).collect(Collectors.toList());
        ReceiveMailFollowedUpReqVo receiveMailFollowedUpReqVo = ReceiveMailFollowedUpReqVo.builder().orgId(mailAuthInfo.getOrgId()).tenantId(mailAuthInfo.getTenantId())
                .userIds(Lists.newArrayList(mailAuthInfo.getUserId())).mailFollowedVos(mailFollowedVos).isRelationCrm(true).build();
        if (!outboxService.sendMessage(receiveMailFollowedUpReqVo,
                SystemMessage.handlerReceiveMailCrmContactTime()).isSuccess()) {
            throw new MailFollowupOutboxException("保存收信待跟进事件失败");
        }
    }

    /**
     * 处理客户联系时间
     *
     * @param mailInfos 发件箱信息
     */
    private void handlerCustomerContentTime(SecurityUserInfo user, List<MailInfo> mailInfos) {
        if (CollUtil.isEmpty(mailInfos)) {
            return;
        }

        // 排序过的发件人邮箱 根据发送时间降序
        List<MailInfo> sortMailInfos = mailInfos.stream().sorted(Comparator.comparing(MailInfo::getSendDate).reversed()).toList();

        // 判重数据
        Set<String> mailInfoStrList = Sets.newHashSet();

        for (MailInfo info : sortMailInfos) {
            // 拼装数据
            String infoStr = info.getReceiveAddress() + StringPool.COMMA + info.getCcAddress();
            if (mailInfoStrList.contains(infoStr)) {
                continue;
            }
            mailInfoStrList.add(infoStr);
            List<MailFollowedVo> receiveMailFollowedVos = new ArrayList<>();
            // 收件人邮箱
            String[] receiveAddressSplit = info.getReceiveAddress().split(StringPool.COMMA);
            for (String receiveAddres : receiveAddressSplit) {
                if (StrUtil.isEmpty(receiveAddres)) {
                    continue;
                }
                String formatAddress = MailIdUtil.handleContactAddress(receiveAddres);
                MailFollowedVo mailFollowedVo = new MailFollowedVo();
                mailFollowedVo.setMailId(info.getMailId());
                mailFollowedVo.setMail(formatAddress);
                mailFollowedVo.setSubject(info.getSubject());
                mailFollowedVo.setType(MailFolderBoxEnum.SEND.getKey());
                receiveMailFollowedVos.add(mailFollowedVo);
            }
            // 抄送人邮箱
            List<MailFollowedVo> ccMailFollowedVos = new ArrayList<>();
            if (StringUtils.isNotBlank(info.getCcAddress())) {
                String[] ccAddressSplit = info.getCcAddress().split(StringPool.COMMA);
                for (String ccAddress : ccAddressSplit) {
                    if (StrUtil.isEmpty(ccAddress)) {
                        continue;
                    }
                    String formatAddress = MailIdUtil.handleContactAddress(ccAddress);
                    MailFollowedVo mailFollowedVo = new MailFollowedVo();
                    mailFollowedVo.setMailId(info.getMailId());
                    mailFollowedVo.setMail(formatAddress);
                    mailFollowedVo.setSubject(info.getSubject());
                    mailFollowedVo.setType(MailFolderBoxEnum.SEND.getKey());
                    ccMailFollowedVos.add(mailFollowedVo);
                }
            }
            // 同步时间
            SendEmailFollowedUpReqVo sendEmailFollowedUpReqVo = SendEmailFollowedUpReqVo.builder().orgId(user.getOrgId())
                    .tenantId(user.getTenantId()).userId(user.getUserId()).receiveMailFollowedVos(receiveMailFollowedVos).ccMailFollowedVos(ccMailFollowedVos)
                    .sendDate(info.getSendDate()).build();
            remoteFollowedUpCommonService.handlerSendEmailCrmContactTime(sendEmailFollowedUpReqVo);
        }
        log.info("receiveMail sent mailInfos = {}", CollUtil.size(mailInfos));
    }


    /**
     * 全部已读
     *
     * @param accountId 账号id
     * @param inboxType 收件箱类型 1-收件箱 2-发件箱
     * @param folderId
     * @return 全部已读是否成功
     */
    public Boolean readAllMails(Long accountId, Integer inboxType, Long folderId) {
        List<MailAccountVo> accountVos;
        LambdaUpdateWrapper<MailInfo> luw = new LambdaUpdateWrapper<>();
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        if (Objects.isNull(accountId)) {
            accountVos = mailAccountInfoService.getUserAllMailAccount(userInfo);
        } else {
            accountVos = Lists.newArrayList(mailAccountInfoService.getAccountCacheById(accountId));
        }
        if (CollUtil.isEmpty(accountVos)) {
            return false;
        }
        Set<Long> accountIds = accountVos.stream().map(MailAccountVo::getAccountId).collect(Collectors.toSet());
        accountIds.add(userInfo.getUserId());
        luw.in(MailInfo::getAccountId, accountIds);
        luw.eq(MailInfo::getIsSeen, false);
        luw.set(MailInfo::getIsSeen, true);
        luw.set(MailInfo::getUpdateTime, new Date());


        // 待处理 仅包含收件箱
        if (MailJiuFireBoxEnum.UN_DEAL_INBOX.getKey().equals(inboxType)) {
            luw.eq(MailInfo::getIsDeal, false);
        }
        // 重要邮件
        if (MailJiuFireBoxEnum.IMPORTANT_INBOX.getKey().equals(inboxType)) {
            luw.eq(MailInfo::getRedFlag, true);
        }

        // 分发邮件
        if (MailJiuFireBoxEnum.DISPENSE_INBOX.getKey().equals(inboxType)) {
            return mailReceiveDispenseService.readAllMails(accountIds, inboxType);
        }
        // 线索邮件
        if (MailJiuFireBoxEnum.CLUE_INBOX.getKey().equals(inboxType)) {
            return mailReceiveClueService.readAllMails(accountIds, inboxType);
        }

//        Set<Long> inboxFolderIds = new HashSet<>();
//        Set<Long> junkFolderIds = new HashSet<>();
//        for (MailAccountVo accountVo : accountVos) {
//            for (MailFolderInfo mailFolder : accountVo.getAllMailFolders()) {
//                if (mailFolder.isInboxFolder()) {
//                    inboxFolderIds.add(mailFolder.getFolderId());
//                } else if (mailFolder.isJunkFolder()) {
//                    junkFolderIds.add(mailFolder.getFolderId());
//                }
//            }
//        }
        boolean clueMailResult = false;
        boolean dispenseMailResult = false;
        if (Objects.nonNull(folderId)) {
            luw.eq(MailInfo::getFolderId, folderId);
        }
        if (!MailJiuFireBoxEnum.JUNK_INBOX.getKey().equals(inboxType)) {
            clueMailResult = mailReceiveClueService.readAllMails(accountIds, inboxType);
            dispenseMailResult = mailReceiveDispenseService.readAllMails(accountIds, inboxType);
        }

        return mailInfoService.update(luw) || clueMailResult || dispenseMailResult;
    }

    /**
     * 清空回收箱 组织内组织内邮箱回收站的所有邮件id 包括收件和发件
     *
     * @return 删除是否成功
     */
    public BaseResult<Integer> emptyRecycle() {
        Long orgId = SecurityUtil.getUser().getOrgId();
        Set<Long> recycleMailIds = mailInfoMapper.getAllRecycleMailByOrgId(orgId);
        if (CollUtil.isNotEmpty(recycleMailIds)) {
            mailInfoService.deleteByMailIds(recycleMailIds, true);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 清空已删除的邮件 (清空到回收站)
     *
     * @param accountId 账号id
     * @return 删除是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> emptyDeprecated(Long accountId) {
        if (singleShowMutationGuard.lockDeprecatedAccountAndAssertAllowed(accountId)) {
            mailInfoMapper.emptyDeprecatedByAccountId(accountId);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 清空垃圾邮件
     *
     * @param accountId 账号id
     * @return 删除是否成功
     */
    public BaseResult<Boolean> emptyJunk(Long accountId) {
        List<Long> receiveMailIds = mailInfoMapper.getAllJunkByAccountId(accountId);
        if (CollUtil.isNotEmpty(receiveMailIds)) {
            mailInfoService.deleteByMailIds(receiveMailIds, true);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 查询邮件详情
     *
     * @param accountId 账号id
     * @param folderId  文件夹id
     * @param uid       邮件uid
     * @param mailId    邮件id
     * @return #{@link MailInfo}
     */
    public BaseResult<MailAllFieldVo> queryByUId(Long accountId, Long folderId, String uid, Long mailId) {
        // 校验邮箱账号是否有效
        MailAccountVo account = mailAccountInfoService.getAccountCacheById(accountId);
        MailAuthInfo authInfo = mailClientService.convertAndCheckMail(account);
        MailFolderInfo folder = account.findFolderThrow(folderId);
        MailAllFieldVo mailReceiveInfo = mailClientService.searchMailByUid(authInfo, folder, uid);
        if (ObjectUtil.isNull(mailReceiveInfo)) {
            return BaseResult.ofFail(MailErrorCode.MAIL_INFO_NO_EXIST);
        }
        if (Objects.nonNull(mailId)) {
            mailReceiveInfo.setMailId(mailId);
        }
        List<MailContent> mailContents = mailContentService.buildMailContent(Lists.newArrayList(mailReceiveInfo));
        if (CollUtil.isNotEmpty(mailContents)) {
            mailReceiveInfo.setContent(mailContents.get(0).getContent());
        }
        return BaseResult.ofSuccess(mailReceiveInfo);
    }

    /**
     * 查询邮件详情
     *
     * @param accountId 账号id
     * @param folderId  文件夹id
     * @param messageId 邮件uid
     * @return #{@link MailInfo}
     */
    public BaseResult<MailAllFieldVo> queryByMessageId(Long accountId, Long folderId, String messageId) {
        // 校验邮箱账号是否有效
        MailAccountVo account = mailAccountInfoService.getAccountCacheById(accountId);
        MailAuthInfo authInfo = mailClientService.convertAndCheckMail(account);
        Optional<MailFolderInfo> folderInfo = account.getAllMailFolders().stream().filter(folder -> folder.getFolderId().equals(folderId)).findFirst();
        if (folderInfo.isEmpty()) {
            return BaseResult.ofFail(MailErrorCode.MAIL_FOLDER_NO_EXIST);
        }
        MailAllFieldVo mailReceiveInfo = mailClientService.searchMailAllFieldByMessageId(authInfo, folderInfo.get(), messageId);
        if (ObjectUtil.isNull(mailReceiveInfo)) {
            return BaseResult.ofFail(MailErrorCode.MAIL_INFO_NO_EXIST);
        }
        return BaseResult.ofSuccess(mailReceiveInfo);
    }

    /**
     * 按邮箱当前绑定人执行实时收信。
     *
     * <p>仅供无 HTTP 上下文的异步/MQ 入口调用（当前为 {@code MailSyncConsumer}）：
     * 方法内会重建当前线程的用户上下文，{@code finally} 中 {@link SecurityUtil#clearUser()}
     * 会清空该线程的 Spring Security 与业务上下文，HTTP 入口复用会破坏请求登录态。</p>
     *
     * @param messageUser 消息产生时的租户和组织，旧用户仅用于诊断
     * @param accountId   待同步的邮箱账号
     * @param folders     消息指定的文件夹，空集合表示按当前账号同步
     * @return 是否可以确认消息，账号换绑或同步锁繁忙时返回 false 以便重试
     */
    public boolean receiveNewMails(SecurityUserInfo messageUser, Long accountId, List<MailFolderInfo> folders) {
        // 1. 使用数据库中的当前账号，旧消息只提供账号、组织范围和文件夹选择。
        if (messageUser == null || !JHLongUtil.isNotNullOrZero(accountId)
                || !JHLongUtil.isNotNullOrZero(messageUser.getTenantId()) || !JHLongUtil.isNotNullOrZero(messageUser.getOrgId())) {
            log.warn("跳过缺少账号或组织范围的实时收信消息 accountId={}", accountId);
            return true;
        }
        MailAccountVo currentAccount = mailAccountInfoService.getSyncAccountById(accountId);
        if (currentAccount == null || !Objects.equals(currentAccount.getTenantId(), messageUser.getTenantId())
                || !Objects.equals(currentAccount.getOrgId(), messageUser.getOrgId())) {
            log.warn("跳过实时收信消息，邮箱不可同步或组织范围不匹配 accountId={} tenantId={} orgId={}",
                    accountId, messageUser.getTenantId(), messageUser.getOrgId());
            return true;
        }
        if (CollUtil.isEmpty(currentAccount.getAllMailFolders())) {
            log.info("跳过实时收信消息，当前邮箱没有文件夹 accountId={}", accountId);
            return true;
        }
        if (CollUtil.isNotEmpty(folders)) {
            Set<Long> folderIds = folders.stream().filter(Objects::nonNull).map(MailFolderInfo::getFolderId).collect(Collectors.toSet());
            List<MailFolderInfo> currentFolders = currentAccount.getAllMailFolders().stream()
                    .filter(folder -> folderIds.contains(folder.getFolderId())).toList();
            if (currentFolders.isEmpty()) {
                log.info("跳过实时收信消息，当前邮箱已无指定文件夹 accountId={}", accountId);
                return true;
            }
            currentAccount.setAllMailFolders(currentFolders);
        }

        // 2. 由当前绑定建立消费线程上下文，确保邮件、待跟进事件和通知使用同一身份。
        SecurityUserInfo user = SecurityUserInfo.build(currentAccount.getTenantId(), currentAccount.getOrgId(), currentAccount.getUserId());
        try {
            SecurityUtil.setUser(user);
            log.info("开始实时收信 accountId={} messageUserId={} currentUserId={} folderCount={}",
                    accountId, messageUser.getUserId(), user.getUserId(), currentAccount.getAllMailFolders().size());
            BaseResult<Integer> result = doReceiveFutureMails(user, List.of(currentAccount));
            boolean completed = result.isSuccess()
                    && !Objects.equals(result.getData(), MailSyncStatusEnum.CONTINUE.getKey())
                    && !Objects.equals(result.getData(), MailSyncStatusEnum.LAZY_REQUEST.getKey());
            log.info("实时收信结束 accountId={} userId={} syncStatus={} completed={}", accountId, user.getUserId(), result.getData(), completed);
            return completed;
        } finally {
            SecurityUtil.clearUser();
        }
    }

    /**
     * 发起接收请求
     *
     * @param user          用户
     * @param accountVoList 用户邮箱账号
     * @return #{@link MailSyncStatusEnum}
     */
    public BaseResult<Integer> doReceiveFutureMails(SecurityUserInfo user, List<MailAccountVo> accountVoList) {
        log.info("[mail-clue] 开始同步邮件 tenantId={} orgId={} userId={} suppliedAccountCount={}",
                user.getTenantId(), user.getOrgId(), user.getUserId(), CollUtil.size(accountVoList));
        // 1. 手动收信沿用原登录人，实时收信由调用方提供当前有效账号。
        boolean eventSync = CollUtil.isNotEmpty(accountVoList);
        if (CollUtil.isEmpty(accountVoList)) {
            accountVoList = mailAccountInfoService.getUserAllMailAccount(user);
            if (CollUtil.isNotEmpty(accountVoList)) {
                accountVoList = accountVoList.stream()
                        .filter(account -> Boolean.TRUE.equals(account.getServerSyncSwitch())).toList();
                // 过滤开启同步功能的账号
                if (CollUtil.isEmpty(accountVoList)) {
                    log.info("[mail-clue] 跳过同步：没有开启服务端同步的账号 orgId={} userId={}", user.getOrgId(), user.getUserId());
                    return BaseResult.ofSuccess(MailSyncStatusEnum.COMPLETE.getKey());
                }
            }
        }
        if (CollUtil.isEmpty(accountVoList)) {
            log.info("[mail-clue] 跳过同步：没有邮箱账号 orgId={} userId={}", user.getOrgId(), user.getUserId());
            return BaseResult.ofSuccess(MailSyncStatusEnum.NO_ACCOUNT.getKey());
        }
        // 校验邮箱账号有效性
        List<MailAuthInfo> mailAuthInfos = Lists.newArrayList();
        accountVoList.forEach(account -> {
            try {
                MailAuthInfo authInfo = mailClientService.convertAndCheckMail(account);
                mailAuthInfos.add(authInfo);
            } catch (Exception e) {
                log.error("[mail-clue] doReceiveFutureMails 账号校验失败，跳过 orgId={} userId={} accountId={}", user.getOrgId(), user.getUserId(), account.getAccountId(), e);
            }
        });
        if (CollUtil.isEmpty(mailAuthInfos)) {
            log.warn("[mail-clue] 跳过同步：所有邮箱账号校验失败 orgId={} userId={} accountCount={}", user.getOrgId(), user.getUserId(), accountVoList.size());
            return BaseResult.ofSuccess(MailSyncStatusEnum.INVALID_ACCOUNT.getKey());
        }

        // 2. 沿用用户同步锁，避免同一用户重复发起收件。
        String processKey = MailCachePrefix.buildMailSyncProcessKey(user.getTenantId(), user.getOrgId(), user.getUserId());
        Boolean tryLock = RedisUtil.tryLock(processKey, 1, NumberConstants.FIFTY, TimeUnit.SECONDS);
        if (!Boolean.TRUE.equals(tryLock)) {
            // 如果请求没拿到锁，说明当前用户邮箱账号正在同步 返回稍后继续
            log.info("[mail-clue] 跳过同步：未获取到用户同步锁 orgId={} userId={}", user.getOrgId(), user.getUserId());
            return BaseResult.ofSuccess(MailSyncStatusEnum.LAZY_REQUEST.getKey());
        }
        List<MailInfo> pushMails = new ArrayList<>();
        List<MailAllFieldVo> newMails = new ArrayList<>();
        Set<Long> skippedAccountIds = Sets.newHashSet();
        try {
            // 3. 分文件夹拉取并入库，换绑后停止使用该账号的旧快照。
            for (MailAuthInfo mailAuthInfo : mailAuthInfos) {
                Long accountId = mailAuthInfo.getAccountId();
                boolean accountChanged = receiveAccountFolders(user, mailAuthInfo, newMails, pushMails);
                if (accountChanged) {
                    skippedAccountIds.add(accountId);
                    if (eventSync) {
                        return BaseResult.ofSuccess(MailSyncStatusEnum.CONTINUE.getKey());
                    }
                    continue;
                }
                if (mailAccountAuthStateStagingService.flush(accountId)) {
                    log.warn("邮箱账号已因连续认证失败关闭同步，停止本次剩余文件夹收取: accountId={}", mailAuthInfo.getAccountId());
                    skippedAccountIds.add(accountId);
                }
            }
        } finally {
            try {
                // 只处理各文件夹已提交的邮件。
                if (CollUtil.isNotEmpty(pushMails)) {
                    applicationEventPublisher.publishEvent(new MailNewMessageNotificationEvent(user, pushMails));
                }
                parseMailReply(newMails);
            } finally {
                RedisUtil.unlock(processKey, 1);
            }
            updateAccountFolder(user, accountVoList.stream().filter(account -> !skippedAccountIds.contains(account.getAccountId())).toList());
        }
        boolean hasNewMail = CollUtil.isNotEmpty(newMails);
        log.info("邮件同步结束 orgId={} userId={} hasNewMail={} pushMailCount={}", user.getOrgId(), user.getUserId(), hasNewMail, pushMails.size());
        if (hasNewMail) {
            return BaseResult.ofSuccess(MailSyncStatusEnum.COMPLETE.getKey());
        } else {
            return BaseResult.ofSuccess(MailSyncStatusEnum.COMPLETE_WITHOUT.getKey());
        }
    }

    /**
     * 同步账号选中的文件夹，绑定变化后交由调用方决定是否重试。
     */
    private boolean receiveAccountFolders(SecurityUserInfo user, MailAuthInfo mailAuthInfo,
                                          List<MailAllFieldVo> allMails, List<MailInfo> pushMails) {
        Long accountId = mailAuthInfo.getAccountId();
        Map<Long, MailFolderInfo> foldersById = mailFolderInfoService.getFolderInfoByAccountId(accountId).stream()
                .collect(Collectors.toMap(MailFolderInfo::getFolderId, folder -> folder));
        int authenticationFailures = 0;
        for (MailFolderInfo folder : mailAuthInfo.convertMailFolder()) {
            MailFolderInfo storedFolder = foldersById.get(folder.getFolderId());
            if (storedFolder == null) {
                log.warn("跳过同步，文件夹已不存在 accountId={} folderId={}", accountId, folder.getFolderId());
                continue;
            }
            AccountMailReceiveResult result = receiveFutureAccountMail(user, mailAuthInfo, storedFolder);
            if (result.accountChanged()) {
                return true;
            }
            pushMails.addAll(result.pushMails());
            allMails.addAll(result.mailAllFieldVos());
            log.info("文件夹同步结束 accountId={} folderId={} newMailCount={} authenticationFailure={}",
                    accountId, storedFolder.getFolderId(), result.mailAllFieldVos().size(), result.authenticationFailure());
            if (result.authenticationSuccess()) {
                authenticationFailures = 0;
            } else if (result.authenticationFailure() && ++authenticationFailures >= maxConsecutiveFolderAuthFailures) {
                log.warn("账号连续认证失败，停止本轮同步 accountId={} failureCount={}", accountId, authenticationFailures);
                break;
            }
        }
        return false;
    }


    /**
     * 异步解析邮件回复id
     *
     * @param mailAllFieldVos 邮件所有字段
     */
    private void parseMailReply(List<MailAllFieldVo> mailAllFieldVos) {
        if (CollUtil.isEmpty(mailAllFieldVos)) {
            return;
        }
        threadPoolTaskExecutor.submit(() -> {
            //遍历新邮件 获取源回复邮件id
            mailAllFieldVos.forEach(mailAllFieldVo -> {
                try {
                    parseEmailReplyId(mailAllFieldVo);
                } catch (Exception e) {
                    log.error("the mail reply id has Exception {}", e.getMessage());
                }
            });
        });
    }

    private void updateAccountFolder(SecurityUserInfo user, List<MailAccountVo> finalAccountVoList) {
        if (CollUtil.isEmpty(finalAccountVoList)) {
            return;
        }
        threadPoolTaskExecutor.submit(() -> {
            try {
                HuakeSecurityContextHolder.setContext(user);
                for (MailAccountVo mailAccountVo : finalAccountVoList) {
                    MailAccountVo currentAccount = mailAccountInfoService.getSyncAccountById(mailAccountVo.getAccountId());
                    if (currentAccount == null || !Objects.equals(currentAccount.getTenantId(), user.getTenantId())
                            || !Objects.equals(currentAccount.getOrgId(), user.getOrgId())
                            || !Objects.equals(currentAccount.getUserId(), user.getUserId())) {
                        continue;
                    }
                    // 尝试获取文件夹更新锁 如果拿不到锁 说明有其他线程最近10分钟内有更新文件夹 则跳过
                    if (MailCacheUtil.tryUpdateFolderLock(currentAccount.getTenantId(), currentAccount.getAccountId())) {
                        mailFolderInfoService.updateAccountFolders(currentAccount, user);
                    }
                }
            } catch (Exception e) {
                log.error("更新邮箱账号文件夹失败", e);
            } finally {
                HuakeSecurityContextHolder.clearContext();
            }
        });
    }


    /**
     * 标记邮件为非垃圾邮件
     *
     * @param accountId   邮箱账号id
     * @param flagMailIds 邮件id
     * @return 标记结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> flagUnJunk(Long accountId, List<Long> flagMailIds) {
        log.info("flagUnJunk:{}", flagMailIds);
        if (CollUtil.isEmpty(flagMailIds)) {
            return BaseResult.ofFail(MailErrorCode.MAIL_FLAG_NOT_EMPTY);
        }
        MailAccountVo mailAccountVo = mailAccountInfoService.getAccountCacheById(accountId);
        MailFolderInfo junkFolder = mailAccountVo.findJunkFolderThrow();
        MailFolderInfo inboxFolder = mailAccountVo.findInboxFolderThrow();
        List<MailInfo> receiveInfos = mailInfoService.getAccountMailByIdsAccountIdType(flagMailIds, accountId, junkFolder.getFolderId());
        if (CollUtil.isEmpty(receiveInfos)) {
            return BaseResult.ofFail(MailErrorCode.MAIL_FLAG_NOT_EXIST);
        }
        List<Long> mailIds = receiveInfos.stream().map(MailInfo::getMailId).distinct().collect(Collectors.toList());
        List<Long> subtractToList = CollUtil.subtractToList(flagMailIds, mailIds);
        if (CollUtil.isNotEmpty(subtractToList)) {
            return BaseResult.ofFail(MailErrorCode.MAIL_FLAG_NOT_EXIST);
        }
        for (MailInfo receiveInfo : receiveInfos) {
            receiveInfo.setFolderId(inboxFolder.getFolderId());
            receiveInfo.setFolderType(inboxFolder.getFolderType());
        }
        mailInfoService.updateBatchById(receiveInfos);
        flagUnJunkMail(mailAccountVo, receiveInfos, junkFolder, inboxFolder);
        return BaseResult.ofSuccess();
    }


    /**
     * 标记邮件为非垃圾邮件
     *
     * @param mailAccountVo 邮箱账号
     * @param receiveInfos  邮件信息
     */
    public void flagUnJunkMail(MailAccountVo mailAccountVo, List<MailInfo> receiveInfos, MailFolderInfo junkFolderInfo, MailFolderInfo inboxFolderInfo) {
        MailFolder mf = new MailFolder();
        MailAuthInfo junkAuthInfo = mailClientService.convertAndCheckMail(mailAccountVo, junkFolderInfo);
        SecurityUserInfo user = SecurityUtil.getUser();
        threadPoolTaskExecutor.execute(() -> {
            Set<String> uidSet = receiveInfos.stream().map(MailInfo::getUid).filter(Objects::nonNull).collect(Collectors.toSet());
            try (Folder junkFolder = mf.getFolder(junkAuthInfo)) {
                junkFolder.open(Folder.READ_WRITE);
                HuakeSecurityContextHolder.setContext(user);
                // 得到收件箱中的所有邮件
                RecordTimeUtil.start("flagJunkMail-getMessages");
                List<Message> messages = mf.getMessageByUid(junkFolder, uidSet);
                RecordTimeUtil.stop();
                // 设置此标记后，邮件不会立即被物理删除，而是在文件夹关闭时（Folder.close(true)）才会被永久删除。
                Flags.Flag flag = Flags.Flag.DELETED;
                for (Message message : messages) {
                    message.setFlag(flag, true);
                }
                Map<String, String> uidMap = new HashMap<>();
                // 复制到收件箱
                MailAuthInfo inboxAuthInfo = mailClientService.convertAndCheckMail(mailAccountVo, inboxFolderInfo);
                try (Folder inboxFolder = mf.getFolder(inboxAuthInfo)) {
                    RecordTimeUtil.start("flagJunkMail-retryGetUid");
                    for (Message message : messages) {
                        MimeMessage msg = (MimeMessage) message;
                        junkFolder.copyMessages(new Message[]{message}, inboxFolder);
                        // 移动前uid和移动后uid映射map
                        String uid = retryGetUid(inboxAuthInfo, msg.getMessageID(), new AtomicInteger(1));
                        uidMap.put(MailParsingUtil.getMsgUid(junkFolder, message), uid);
                    }
                    RecordTimeUtil.stop();
                    // 放在这里是因为 在Folder关闭时才会被真正标记 所以这里先更新数据库 再关闭文件夹
                    RecordTimeUtil.start("flagJunkMail-updateBatchById");
                    for (MailInfo receiveInfo : receiveInfos) {
                        receiveInfo.setUid(uidMap.get(receiveInfo.getUid()));
                    }
                    mailInfoService.updateBatchById(receiveInfos);
                    RecordTimeUtil.stop();
                }
            } catch (MessagingException e) {
                log.error("flagUnJunk mail exception accountId = {} uidSet = {}", mailAccountVo.getAccountId(), uidSet, e);
                throw new ServiceException(MailErrorCode.MAIL_FLAG_FAILED);
            } finally {
                mf.closeStore();
                HuakeSecurityContextHolder.clearContext();
            }
        });
    }


    private String retryGetUid(MailAuthInfo authInfo, String messageId, AtomicInteger retryCount) {
        // 最大重试10次
        if (retryCount.get() > 10) {
            return null;
        }
        MailSendSimpleVo sendSimpleVo = null;
        try {
            sendSimpleVo = mailClientService.searchMailSimpleByMessageIdSinceToday(authInfo, messageId);
        } catch (Exception e) {
            log.error("flagJunkMail-retryGetUid exception accountId = {} messageId = {} retryCount = {}", authInfo.getAccountId(), messageId, retryCount.get());
        }
        if (null == sendSimpleVo) {
            retryCount.getAndIncrement();
            if (retryCount.get() > 3) {
                ThreadUtil.sleep(1000);
            }
            log.info("flagJunkMail-retryGetUid retryCount = {}", retryCount.get());
            return retryGetUid(authInfo, messageId, retryCount);
        } else {
            return sendSimpleVo.getUid();
        }
    }

}
