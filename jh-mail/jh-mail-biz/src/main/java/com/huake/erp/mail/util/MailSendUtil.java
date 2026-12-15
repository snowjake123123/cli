package com.huake.erp.mail.util;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.IoUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.extra.mail.MailAccount;
import cn.hutool.extra.mail.MailException;
import cn.hutool.extra.mail.MailUtil;
import cn.hutool.extra.servlet.ServletUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.mail.api.enums.MailSmtpSslEnum;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailReadStatus;
import com.huake.erp.mail.enums.MailPriorityLevelEnum;
import com.huake.erp.mail.enums.MailSendStatusEnum;
import com.huake.erp.mail.enums.MailSendTrafficClass;
import com.huake.erp.mail.exception.MailSendDeferredException;
import com.huake.erp.mail.exception.MailSendOutcomeUnknownException;
import com.huake.erp.mail.exception.MailSendRetryableException;
import com.huake.erp.mail.folder.Mail;
import com.huake.erp.mail.service.MailReadStatusService;
import com.huake.erp.mail.service.MailSendAdmissionGovernor;
import com.huake.erp.mail.service.ProxyService;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.send.ImageMailVo;
import com.huake.erp.mail.vo.send.MailSendContentVo;
import com.huake.erp.mail.vo.send.MailSendResult;
import com.sun.mail.smtp.SMTPAddressFailedException;
import com.sun.mail.smtp.SMTPSendFailedException;
import com.sun.mail.smtp.SMTPSenderFailedException;
import com.sun.mail.util.MailConnectException;
import lombok.extern.slf4j.Slf4j;

import javax.mail.Address;
import javax.mail.AuthenticationFailedException;
import javax.mail.MessagingException;
import javax.mail.SendFailedException;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;
import javax.servlet.http.HttpServletRequest;
import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.api.vo.MailFollowupActionReqVo;

/**
 * @author xiaokang
 * @since 2023-02-02
 */
@Slf4j
public final class MailSendUtil {

    private MailSendUtil() {
    }

    private static HuakePasswordEncoder passwordEncoder() {
        return SpringUtil.getBean("passwordEncoder");
    }

    private static MailSendAdmissionGovernor admissionGovernor() {
        return SpringUtil.getBean(MailSendAdmissionGovernor.class);
    }

    /**
     * 获取当前邮箱账号
     *
     * @return 邮箱账号
     */
    public static MailAccount converMailAccount(MailAccountVo accountInfo) {
        MailAccount mailAccount = new MailAccount();
        String accountNo = accountInfo.getAccountNo();
        String nickname = accountInfo.getAccountNickname();
        String from = accountNo;
        if (CharSequenceUtil.isNotEmpty(nickname)) {
            from = nickname + "<" + accountNo + ">";
        }

        mailAccount
                .setHost(accountInfo.getSmtpHost())
                .setPort(accountInfo.getSmtpPort())
                .setSocketFactoryPort(accountInfo.getSmtpPort())
                .setFrom(from)
                .setUser(accountNo)
                .setPass(passwordEncoder().decode(accountInfo.getAccountPass()))
                .setSslEnable(accountInfo.getSmtpEnableSsl())
                .setDebug(false)
                .setTimeout(600000)
                .setConnectionTimeout(300000)
                .setWriteTimeout(300000)
                .setEncodefilename(true);
        if (Boolean.TRUE.equals(accountInfo.getSmtpEnableSsl())) {
            if (MailSmtpSslEnum.SSL.getValue().equals(accountInfo.getSmtpSslType())) {
                mailAccount.setSslEnable(true);
                mailAccount.setStarttlsEnable(false);
            }
            if (MailSmtpSslEnum.STARTTLS.getValue().equals(accountInfo.getSmtpSslType())) {
                mailAccount.setStarttlsEnable(true);
                mailAccount.setSslEnable(false);
            }
        }
        return mailAccount;
    }

    /**
     * MailSendContentVo 转换 MailSendInfo
     *
     * @return #{@link MailInfo}
     */
    public static MailInfo convertInfo(MailInfo existSendInfo, Long accountId, MailAccountVo account, MailSendContentVo contentVo, HttpServletRequest request) {
        MailInfo sendInfo = new MailInfo();
        if (existSendInfo != null) {
            BeanUtil.copyProperties(existSendInfo, sendInfo);
        }
        BeanUtil.copyProperties(contentVo, sendInfo);
        sendInfo.setAccountId(accountId);
        sendInfo.setSubject(contentVo.getTitle());
        sendInfo.setContent(contentVo.getContent());
        sendInfo.setFromAddress(account.getAccountNo());
        sendInfo.setFromPerson(account.getAccountNickname());
        sendInfo.setIsRecycle(false);
        sendInfo.setHasRead(false);
        sendInfo.setIsDeprecated(false);

        sendInfo.setIpAddress(ServletUtil.getClientIP(request));
        sendInfo.setReceiveAddress(CharSequenceUtil.join(StrPool.COMMA, contentVo.getTos()));
        sendInfo.setCcAddress(CharSequenceUtil.join(StrPool.COMMA, contentVo.getCcs()));
        sendInfo.setBccAddress(CharSequenceUtil.join(StrPool.COMMA, contentVo.getBccs()));
        sendInfo.setReplayTo(contentVo.getReply());
        sendInfo.setSendDate(new Date());
        MailPriorityLevelEnum levelEnum = MailPriorityLevelEnum.parseByKey(contentVo.getPriorityLevel());
        if (levelEnum == null) {
            levelEnum = MailPriorityLevelEnum.COMMON;
        }
        sendInfo.setPriority(levelEnum.getValue());
        sendInfo.setIsReceiptSign(contentVo.getIsReceiptSign());
        sendInfo.setIsSeen(true);
        sendInfo.setRedFlag(false);
        sendInfo.setIsDraft(contentVo.getIsDraft());
        sendInfo.setHasAttachment(CollUtil.isNotEmpty(contentVo.getSysFiles()));
        // 冻结请求人的身份；定时任务和 SMTP 线程不能改算给邮箱所有者。
        String storedContext = CharSequenceUtil.blankToDefault(contentVo.getCrmFollowupContext(), sendInfo.getCrmFollowupContext());
        MailFollowupActionReqVo followup = CharSequenceUtil.isBlank(storedContext)
                ? new MailFollowupActionReqVo() : JSON.parseObject(storedContext, MailFollowupActionReqVo.class);
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        followup.setUserId(user.getUserId());
        followup.setOrgId(account.getOrgId());
        followup.setTenantId(account.getTenantId());
        sendInfo.setCrmFollowupContext(JSON.toJSONString(followup));
        sendInfo.setCrmFollowupNotified(false);
        return sendInfo;
    }

    /**
     * 发送邮件
     *
     * @param accountInfo 邮箱账号
     * @param sendMailVo  发件信息
     * @return message-id
     */
    public static MailSendResult send(MailAccountVo accountInfo, MailSendContentVo sendMailVo) {
        // 使用邮箱品牌的重试设置
        int retryCount = accountInfo.getRetryCount() != null ? accountInfo.getRetryCount() : 3;
        boolean enableOverseasRetry = accountInfo.getOverseasRetryEnabled() != null && accountInfo.getOverseasRetryEnabled() == 1;

        return send(accountInfo, sendMailVo, retryCount, enableOverseasRetry);
    }

    /**
     * 发送邮件（统一入口，支持读信追踪）
     *
     * @param accountInfo           邮箱账号
     * @param sendMailVo            发件信息
     * @param mailReadStatusService 读信状态服务
     * @param enableTrace           是否启用追踪
     * @return message-id
     */
    public static MailSendResult send(MailAccountVo accountInfo, MailSendContentVo sendMailVo,
                                      MailReadStatusService mailReadStatusService, boolean enableTrace) {
        boolean singleShow = Boolean.TRUE.equals(sendMailVo.getMassSendSingleShow());
        Collection<String> tos = sendMailVo.getTos();
        if (singleShow && CollUtil.isNotEmpty(tos) && tos.size() > 1) {
            return sendSingleShow(accountInfo, sendMailVo, mailReadStatusService, enableTrace);
        }
        if (enableTrace) {
            // 初始化读信状态 (对于普通发送，所有收件人共享一个追踪像素)
            // 获取主要收件人作为标识(取第一个)
            String recipient = "";
            if (CollUtil.isNotEmpty(sendMailVo.getTos())) {
                recipient = sendMailVo.getTos().iterator().next();
            }
            MailReadStatus status = mailReadStatusService.initAndGetReadStatus(sendMailVo.getMailId(), recipient);

            // 注入追踪像素
            String processedContent = mailReadStatusService.handleTracePixel(sendMailVo.getContent(), status.getId(), true);

            // 使用处理后的内容发送
            sendMailVo.setContent(processedContent);
        }
        return send(accountInfo, sendMailVo);
    }

    /**
     * 群发单显模式发送：每个收件人单独发送，支持读信追踪
     */
    private static MailSendResult sendSingleShow(MailAccountVo accountInfo, MailSendContentVo sendMailVo,
                                                 MailReadStatusService mailReadStatusService, boolean enableTrace) {
        int retryCount = accountInfo.getRetryCount() != null ? accountInfo.getRetryCount() : 3;
        boolean enableOverseasRetry = accountInfo.getOverseasRetryEnabled() != null && accountInfo.getOverseasRetryEnabled() == 1;

        List<String> allMessageIds = new ArrayList<>();
        String firstMessageId = null;
        boolean allSuccess = true;
        StringBuilder errorMsg = new StringBuilder();

        for (String to : sendMailVo.getTos()) {
            MailSendContentVo singleVo = new MailSendContentVo();
            BeanUtil.copyProperties(sendMailVo, singleVo);
            singleVo.setTos(new HashSet<>(Collections.singletonList(to)));

            if (enableTrace) {
                MailReadStatus status = mailReadStatusService.initAndGetReadStatus(sendMailVo.getMailId(), to);
                String processedContent = mailReadStatusService.handleTracePixel(sendMailVo.getContent(), status.getId(), true);
                singleVo.setContent(processedContent);
            }

            MailSendResult singleResult = send(accountInfo, singleVo, retryCount, enableOverseasRetry);
            if (MailSendStatusEnum.SUCCESS.getKey().equals(singleResult.getSendStatus())) {
                if (firstMessageId == null) {
                    firstMessageId = singleResult.getMessageId();
                }
                allMessageIds.add(singleResult.getMessageId());
            } else {
                allSuccess = false;
                if (errorMsg.length() > 0) {
                    errorMsg.append("; ");
                }
                errorMsg.append(to).append(":").append(singleResult.getErrorMsg());
            }
        }

        MailSendResult result = new MailSendResult();
        result.setMessageId(firstMessageId);
        result.setSendStatus(allSuccess ? MailSendStatusEnum.SUCCESS.getKey() : MailSendStatusEnum.FAILED.getKey());
        result.setErrorMsg(errorMsg.length() > 0 ? errorMsg.toString() : null);
        result.setAllMessageIds(allMessageIds);
        return result;
    }

    /**
     * 发送邮件（支持自定义重试参数）
     *
     * @param accountInfo         邮箱账号
     * @param sendMailVo          发件信息
     * @param retryCount          重试次数
     * @param enableOverseasRetry 是否启用国外重试
     * @return message-id
     */
    public static MailSendResult send(MailAccountVo accountInfo, MailSendContentVo sendMailVo, int retryCount, boolean enableOverseasRetry) {
        boolean singleShow = Boolean.TRUE.equals(sendMailVo.getMassSendSingleShow());
        Collection<String> tos = sendMailVo.getTos();
        if (singleShow && CollUtil.isNotEmpty(tos) && tos.size() > 1) {
            return sendSingleShowWithoutTrace(accountInfo, sendMailVo, retryCount, enableOverseasRetry);
        }
        return doSingleSend(accountInfo, sendMailVo, retryCount, enableOverseasRetry);
    }

    /**
     * 群发单显模式发送（无读信追踪）
     */
    private static MailSendResult sendSingleShowWithoutTrace(MailAccountVo accountInfo, MailSendContentVo sendMailVo,
                                                              int retryCount, boolean enableOverseasRetry) {
        List<String> allMessageIds = new ArrayList<>();
        String firstMessageId = null;
        boolean allSuccess = true;
        StringBuilder errorMsg = new StringBuilder();

        for (String to : sendMailVo.getTos()) {
            MailSendContentVo singleVo = new MailSendContentVo();
            BeanUtil.copyProperties(sendMailVo, singleVo);
            singleVo.setTos(new HashSet<>(Collections.singletonList(to)));

            MailSendResult singleResult = doSingleSend(accountInfo, singleVo, retryCount, enableOverseasRetry);
            if (MailSendStatusEnum.SUCCESS.getKey().equals(singleResult.getSendStatus())) {
                if (firstMessageId == null) {
                    firstMessageId = singleResult.getMessageId();
                }
                allMessageIds.add(singleResult.getMessageId());
            } else {
                allSuccess = false;
                if (errorMsg.length() > 0) {
                    errorMsg.append("; ");
                }
                errorMsg.append(to).append(":").append(singleResult.getErrorMsg());
            }
        }

        MailSendResult result = new MailSendResult();
        result.setMessageId(firstMessageId);
        result.setSendStatus(allSuccess ? MailSendStatusEnum.SUCCESS.getKey() : MailSendStatusEnum.FAILED.getKey());
        result.setErrorMsg(errorMsg.length() > 0 ? errorMsg.toString() : null);
        result.setAllMessageIds(allMessageIds);
        return result;
    }

    /**
     * 单封邮件发送（底层发送逻辑）
     */
    private static MailSendResult doSingleSend(MailAccountVo accountInfo, MailSendContentVo sendMailVo, int retryCount, boolean enableOverseasRetry) {
        MailAccount mailAccount = converMailAccount(accountInfo);
        String subject = sendMailVo.getTitle();
        String content = sendMailVo.getContent();
        String messageId;
        // 处理内嵌图片
        Map<String, ImageMailVo> imageMap = sendMailVo.getInputStreamMap();
        Mail mail;
        try {
            mail = buildMail(mailAccount, sendMailVo, subject, content, imageMap);
        } catch (ServiceException e) {
            // 附件准备失败尚未进入 SMTP，群发直接记为失败，普通发送保留业务错误码。
            if (sendMailVo.getSendTrafficClass() == MailSendTrafficClass.LOW) {
                return new MailSendResult(null, MailSendStatusEnum.FAILED.getKey(), e.getMessage());
            }
            throw e;
        }
        AtomicInteger attemptCount = new AtomicInteger(1);
        try {
            MimeMessage mimeMessage = mail.buildMsg();
            messageId = retrySend(mail, mimeMessage, attemptCount, retryCount, enableOverseasRetry,
                    accountInfo.getAccountNo(), sendMailVo.getSendTrafficClass());
            return new MailSendResult(messageId, MailSendStatusEnum.SUCCESS.getKey());
        } catch (MailSendDeferredException e) {
            throw e;
        } catch (Exception e) {
            LowSendFailure lowFailure = sendMailVo.getSendTrafficClass() == MailSendTrafficClass.LOW
                    ? classifyLowSendFailure(e) : null;
            String sendException;
            try {
                sendException = dealSendException(e);
            } catch (Exception formatError) {
                log.warn("format mail send exception failed: {}", formatError.getMessage());
                sendException = CharSequenceUtil.blankToDefault(e.getMessage(), "");
            }
            log.error("--2--2--> mail send error accountId = {} mailId = {}, msg = {}", accountInfo.getAccountId(), sendMailVo.getMailId(), sendException);
            if (lowFailure != null) {
                String message = CharSequenceUtil.blankToDefault(sendException,
                        CharSequenceUtil.blankToDefault(e.getMessage(), "SMTP发送结果未知"));
                if (lowFailure == LowSendFailure.SAFE_RETRY) {
                    throw new MailSendRetryableException(message, e);
                }
                if (lowFailure == LowSendFailure.UNKNOWN) {
                    throw new MailSendOutcomeUnknownException(message, e);
                }
            }
            return new MailSendResult(null, MailSendStatusEnum.FAILED.getKey(), CharSequenceUtil.isBlank(sendException) ? "发送失败" : sendException);
        }
    }

    static LowSendFailure classifyLowSendFailure(Exception error) {
        List<Throwable> pending = new ArrayList<>();
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        pending.add(error);
        boolean permanentInvalidAddress = false;
        while (CollUtil.isNotEmpty(pending)) {
            Throwable current = pending.remove(pending.size() - 1);
            if (current == null || !seen.add(current)) {
                continue;
            }
            if (current instanceof AuthenticationFailedException) {
                return LowSendFailure.PERMANENT;
            }
            if (current instanceof SMTPAddressFailedException addressFailure) {
                return smtpCodeFailure(addressFailure.getReturnCode());
            }
            if (current instanceof SMTPSenderFailedException senderFailure) {
                return smtpCodeFailure(senderFailure.getReturnCode());
            }
            if (current instanceof SMTPSendFailedException sendFailure
                    && isPreAcceptanceCommand(sendFailure.getCommand())) {
                return smtpCodeFailure(sendFailure.getReturnCode());
            }
            if (current instanceof SendFailedException sendFailure
                    && ArrayUtil.isNotEmpty(sendFailure.getInvalidAddresses())
                    && ArrayUtil.isEmpty(sendFailure.getValidSentAddresses())) {
                permanentInvalidAddress = true;
            }
            if (current instanceof MailConnectException || current instanceof ConnectException
                    || current instanceof NoRouteToHostException || current instanceof UnknownHostException) {
                return LowSendFailure.SAFE_RETRY;
            }
            if (current.getCause() != null) {
                pending.add(current.getCause());
            }
            if (current instanceof MessagingException messagingException
                    && messagingException.getNextException() != null) {
                pending.add(messagingException.getNextException());
            }
        }
        return permanentInvalidAddress ? LowSendFailure.PERMANENT : LowSendFailure.UNKNOWN;
    }

    private static boolean isPreAcceptanceCommand(String command) {
        if (command == null) {
            return false;
        }
        String normalized = command.trim().toUpperCase();
        return normalized.startsWith("MAIL FROM") || normalized.startsWith("RCPT TO")
                || "DATA".equals(normalized);
    }

    private static LowSendFailure smtpCodeFailure(int returnCode) {
        return returnCode >= 400 && returnCode < 500
                ? LowSendFailure.SAFE_RETRY : LowSendFailure.PERMANENT;
    }

    enum LowSendFailure {
        SAFE_RETRY,
        PERMANENT,
        UNKNOWN
    }

    public static String retrySend(Mail mail, MimeMessage mimeMessage, AtomicInteger attemptCount,
                                   int maxRetryCount, boolean enableOverseasRetry, String fromAddress) throws MessagingException {
        return retrySend(mail, mimeMessage, attemptCount, maxRetryCount, enableOverseasRetry,
                fromAddress, MailSendTrafficClass.HIGH);
    }

    /**
     * 执行一次真实 SMTP attempt，并在失败时按原策略重试。
     *
     * @param mail                邮件发送对象
     * @param mimeMessage         MIME消息
     * @param attemptCount        当前尝试次数
     * @param maxRetryCount       最大重试次数
     * @param enableOverseasRetry 是否启用海外重试
     * @param fromAddress         发件地址
     * @param trafficClass        发送流量分类，空值按HIGH
     * @return message-id
     * @throws MessagingException SMTP异常
     */
    public static String retrySend(Mail mail, MimeMessage mimeMessage, AtomicInteger attemptCount,
                                   int maxRetryCount, boolean enableOverseasRetry, String fromAddress,
                                   MailSendTrafficClass trafficClass) throws MessagingException {
        MailSendAdmissionGovernor.PhysicalAttemptPermit permit = admissionGovernor()
                .tryAcquirePhysicalAttempt(trafficClass);
        try {
            if (!permit.isAcquired()) {
                throw new MailSendDeferredException(permit.getReason(), permit.getRetryAfterMillis());
            }
            String messageId;
            try (permit) {
                messageId = mail.doSend(mimeMessage);
            }
            log.info("邮件发送成功: from={}, attempt={}", fromAddress, attemptCount.get());
            return messageId;
        } catch (MailSendDeferredException e) {
            throw e;
        } catch (Exception e) {
            // 如果还有重试次数且启用了国外重试
            if (attemptCount.get() <= maxRetryCount && enableOverseasRetry) {
                long sleepTime = getSendRetryDelay(attemptCount.get());
                log.warn("邮件发送失败: from={}, attempt={}, 等待{}ms后进行第{}次重试, error={}",
                        fromAddress, attemptCount.get(), sleepTime, attemptCount.get() + 1, e.getMessage());
                ThreadUtil.sleep(sleepTime);
                attemptCount.getAndIncrement();
                return retrySend(mail, mimeMessage, attemptCount, maxRetryCount, enableOverseasRetry,
                        fromAddress, trafficClass);
            } else if (attemptCount.get() <= maxRetryCount) {
                log.warn("邮件发送失败: from={}, attempt={}, 但未启用国外重试功能", fromAddress, attemptCount.get());
            }

            log.error("邮件发送失败: from={}, 已重试{}次", fromAddress, maxRetryCount);
            throw e;
        }
    }

    /**
     * 获取邮件发送重试延迟时间（指数退避策略）
     *
     * @param attemptNumber 尝试次数
     * @return 延迟时间（毫秒）
     */
    private static long getSendRetryDelay(int attemptNumber) {
        // 指数退避：2s, 4s, 8s, 16s...
        return Math.min(2000L * (1L << (attemptNumber - 1)), 30000L); // 最大延迟30秒
    }

    private static String dealSendException(Exception e) {
        String errorMessage = "";
        log.error("--2--1--> mailSendUtil send mail error", e);

        String accountNonExist = "550 The recipient may contain a non-existent account, "
                + "please check the recipient address.";

        String authError = "535 Login Fail. Please enter your authorization code to login. ";

        // 收件人邮箱账号不存在
        String invalidAddresses = "Invalid Addresses";
        if (e instanceof MailException) {
            String causeMessage = e.getCause() == null ? null : e.getCause().getMessage();
            String message = CharSequenceUtil.blankToDefault(causeMessage, e.getMessage());
            if (CharSequenceUtil.contains(e.getMessage(), invalidAddresses)) {
                message = e.getMessage();
                message = message.replace(invalidAddresses, "");
                errorMessage = "邮箱账号" + message + "不存在";
            }
            if (CharSequenceUtil.contains(message, accountNonExist)) {
                errorMessage = "收件人邮箱账号不存在";
            }
            if (CharSequenceUtil.contains(message, authError)) {
                errorMessage = "请检查邮箱密码或授权码是否正确";
            }
        }
        if (e instanceof SMTPAddressFailedException addressFailedException) {
            InternetAddress address = addressFailedException.getAddress();
            if (Objects.nonNull(address)) {
                errorMessage = "邮箱账号" + address.getAddress() + "不存在";
            }
        }
        if (e instanceof SendFailedException sendFailedException) {
            Address[] address = sendFailedException.getInvalidAddresses();
            if (ArrayUtil.isNotEmpty(address)) {
                errorMessage = "邮箱账号" + Arrays.toString(address) + "不存在";
            }
        }
        return errorMessage;
    }

    /**
     * 发送邮件给多人
     *
     * @param mailAccount 邮件帐户信息
     * @param subject     标题
     * @param content     正文
     * @param imageMap    图片与占位符，占位符格式为cid:${cid}
     * @return message-id
     * @since 4.6.3
     */
    private static Mail buildMail(MailAccount mailAccount, MailSendContentVo sendMailVo, String subject, String content,
                                  Map<String, ImageMailVo> imageMap) {
        final Mail mail = Mail.create(mailAccount).setUseGlobalSession(false);

        Collection<String> tos = sendMailVo.getTos();
        Collection<String> ccs = sendMailVo.getCcs();
        Collection<String> bccs = sendMailVo.getBccs();
        boolean isHtml = sendMailVo.getIsHtml();
        // 可选抄送人
        if (CollUtil.isNotEmpty(ccs)) {
            mail.setCcs(ccs.toArray(new String[0]));
        }
        // 可选密送人
        if (CollUtil.isNotEmpty(bccs)) {
            mail.setBccs(bccs.toArray(new String[0]));
        }
        if (CharSequenceUtil.isNotEmpty(sendMailVo.getReply())) {
            mail.setReply(sendMailVo.getReply());
        }

        mail.setTos(tos.toArray(new String[0]));
        mail.setTitle(subject);
        mail.setContent(content, sendMailVo.getIsHtml());
        mail.setHtml(isHtml);
        mail.setIsReceiptSign(sendMailVo.getIsReceiptSign());
        mail.setReference(sendMailVo.getMessageId());
        mail.setPriority(sendMailVo.getPriorityLevel());
        mail.setSysFiles(sendMailVo.getSysFiles());

        // 内嵌图片
        if (MapUtil.isNotEmpty(imageMap)) {
            for (Map.Entry<String, ImageMailVo> entry : imageMap.entrySet()) {
                ImageMailVo entryValue = entry.getValue();
                mail.addImage(entry.getKey(), entryValue.getImageData(), entryValue.getMimeType());
                // 关闭流
                IoUtil.close(entryValue.getImageData());
            }
        }
        return mail;
    }

    /**
     * 并行发送邮件（复用连接 + 异步并行）
     * 支持精确读信追踪，每个收件人使用独立的追踪像素
     *
     * @param accountInfo           邮箱账号
     * @param sendMailVo            发件信息
     * @param mailReadStatusService 读信状态服务
     * @param enableTrace           是否启用追踪
     * @return 只需要返回一个主 message-id（通常是第一个成功的）
     */
    public static MailSendResult sendParallel(MailAccountVo accountInfo, MailSendContentVo sendMailVo,
                                              MailReadStatusService mailReadStatusService, boolean enableTrace) {
        MailAccount mailAccount = converMailAccount(accountInfo);

        // 收集所有收件人
        Set<String> allRecipients = new HashSet<>();
        if (CollUtil.isNotEmpty(sendMailVo.getTos())) {
            allRecipients.addAll(sendMailVo.getTos());
        }
        if (CollUtil.isNotEmpty(sendMailVo.getCcs())) {
            allRecipients.addAll(sendMailVo.getCcs());
        }
        if (CollUtil.isNotEmpty(sendMailVo.getBccs())) {
            allRecipients.addAll(sendMailVo.getBccs());
        }

        if (CollUtil.isEmpty(allRecipients)) {
            return new MailSendResult(null, MailSendStatusEnum.FAILED.getKey(), "收件人为空");
        }

        // 结果容器
        AtomicReference<String> messageIdRef = new AtomicReference<>(null);
        AtomicInteger successCount = new AtomicInteger(0);
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        // 收集所有 Message-ID（用于后续清理重复邮件）
        List<String> allMessageIds = Collections.synchronizedList(new ArrayList<>());

        // 获取 Session 和 Transport
        Session session = getSession(mailAccount);

        try (Transport transport = session.getTransport("smtp")) {
            transport.connect(mailAccount.getHost(), mailAccount.getUser(), mailAccount.getPass());

            // 使用邮箱品牌的重试设置
            int retryCount = accountInfo.getRetryCount() != null ? accountInfo.getRetryCount() : 3;

            // 并行发送任务
            for (String recipient : allRecipients) {
                CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                    try {
                        // 1. 初始化读信状态
                        Long tracePixelId = null;
                        if (enableTrace) {
                            MailReadStatus status = mailReadStatusService.initAndGetReadStatus(sendMailVo.getMailId(), recipient);
                            tracePixelId = status.getId();
                        }

                        // 2. 处理内容（添加独立的追踪像素）
                        String processedContent = mailReadStatusService.handleTracePixel(sendMailVo.getContent(), tracePixelId, enableTrace);

                        // 3. 构建邮件对象 (使用处理后的内容)
                        // 注意：这里需要深拷贝或每次新建Vo，避免修改原始内容影响其他线程
                        // 但由于 buildMail 方法内部是使用 content 参数构建的，我们可以直接传不同的 content
                        Mail mail = buildMail(mailAccount, sendMailVo, sendMailVo.getTitle(), processedContent, sendMailVo.getInputStreamMap());

                        // 强制指定单个收件人（覆盖 buildMail 中设置的 To/CC/BCC）
                        MimeMessage msg = mail.buildMsg();
                        // 恢复原始邮件头中的 To/CC（为了让收件人看到正确的群发列表）
                        // 注意：Transport.send 指定的 Address 才是实际投递目标
                        // 但 msg.setRecipient(TO) 会覆盖 Header 中的 TO，所以这里保持 buildMsg 生成的 Header 不变
                        // 关键点：Transport.send(msg, addresses) 第二个参数指定实际投递给谁

                        Address[] exactRecipient = new Address[] {new InternetAddress(recipient)};

                        // 使用重试机制发送邮件
                        String msgId = retrySendWithTransport(transport, msg, exactRecipient, retryCount, recipient);

                        allMessageIds.add(msgId);
                        if (messageIdRef.get() == null) {
                            messageIdRef.set(msgId);
                        }
                        successCount.incrementAndGet();
                        log.info("sendParallel success: recipient={}, messageId={}", recipient, msgId);

                    } catch (Exception e) {
                        String sendException = dealSendException(e);
                        log.error("sendParallel failed: recipient={}, error={}", recipient,
                                CharSequenceUtil.isBlank(sendException) ? e.getMessage() : sendException);
                    }
                });
                futures.add(future);
            }

            // 等待所有任务完成
            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        } catch (Exception e) {
            log.error("sendParallel connection error", e);
            return new MailSendResult(null, MailSendStatusEnum.FAILED.getKey(), "连接邮件服务器失败: " + e.getMessage());
        }
        // ignore

        if (successCount.get() > 0) {
            MailSendResult result = new MailSendResult(messageIdRef.get(), MailSendStatusEnum.SUCCESS.getKey());
            result.setAllMessageIds(allMessageIds);
            return result;
        } else {
            return new MailSendResult(null, MailSendStatusEnum.FAILED.getKey(), "所有邮件发送失败");
        }
    }

    public static Session getSession(MailAccount mailAccount) {
        //添加代理配置
        Properties proxyProperties = ProxyService.getProxyProperties(mailAccount.getHost(), "smtp");
        if (proxyProperties != null) {
            proxyProperties.forEach((key, value) -> {
                mailAccount.setCustomProperty(String.valueOf(key), value);
            });
        }
        mailAccount.setAuth(true);
        return MailUtil.getSession(mailAccount, false);
    }

    /**
     * 带重试机制的邮件发送（用于并行发送场景）
     *
     * @param transport      共享的 Transport 连接
     * @param msg            要发送的邮件消息
     * @param recipients     收件人地址
     * @param maxRetryCount  最大重试次数
     * @param recipientEmail 收件人邮箱（用于日志）
     * @return message-id
     */
    private static String retrySendWithTransport(Transport transport, MimeMessage msg, Address[] recipients,
                                                 int maxRetryCount, String recipientEmail) throws MessagingException {
        AtomicInteger attemptCount = new AtomicInteger(1);
        MessagingException lastException = null;

        while (attemptCount.get() <= maxRetryCount) {
            try {
                // Transport 是非线程安全的，需要同步
                synchronized (transport) {
                    // 共享连接重试也必须在每次物理发送前刷新 Date。
                    msg.setSentDate(new Date());
                    msg.saveChanges();
                    transport.sendMessage(msg, recipients);
                }
                if (attemptCount.get() > 1) {
                    log.info("邮件发送成功(重试后): recipient={}, attempt={}", recipientEmail, attemptCount.get());
                }
                return msg.getMessageID();
            } catch (MessagingException e) {
                lastException = e;
                if (attemptCount.get() < maxRetryCount) {
                    long sleepTime = getSendRetryDelay(attemptCount.get());
                    log.warn("邮件发送失败: recipient={}, attempt={}, 等待{}ms后进行第{}次重试, error={}",
                            recipientEmail, attemptCount.get(), sleepTime, attemptCount.get() + 1, e.getMessage());
                    ThreadUtil.sleep(sleepTime);
                    attemptCount.getAndIncrement();
                } else {
                    break;
                }
            }
        }

        log.error("邮件发送失败: recipient={}, 已重试{}次", recipientEmail, maxRetryCount);
        throw lastException;
    }

}
