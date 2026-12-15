package com.huake.erp.mail.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.mail.dao.MailInfoMapper;
import com.huake.erp.mail.dao.MailSendInfoMapper;
import com.huake.erp.mail.entity.MailAccountInfo;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.folder.MailFolder;
import com.huake.erp.mail.service.IMailClientService;
import com.huake.erp.mail.service.MailAccountCacheService;
import com.huake.erp.mail.service.MailAccountInfoService;
import com.huake.erp.mail.util.MailUniqueIdGenerator;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.security.model.SecurityUserInfo;
import com.sun.mail.imap.IMAPFolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.mail.Address;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.internet.InternetAddress;
import javax.mail.search.AndTerm;
import javax.mail.search.ComparisonTerm;
import javax.mail.search.FromTerm;
import javax.mail.search.ReceivedDateTerm;
import javax.mail.search.SearchTerm;
import javax.mail.search.SentDateTerm;
import javax.mail.search.SubjectTerm;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;


/**
 * 邮件uniqueKey生成策略
 *
 * @author xiaokang
 * @since 2025-03-04
 */
@Service
@Slf4j
public class MailHistoryUpdateService {

    /**
     * 默认接收时间延迟：5分钟
     */
    private static final long DEFAULT_RECEIVE_DELAY_MS = 5 * 60 * 1000;
    private static final int BATCH_SIZE = 500;
    private static final String PROCESS_KEY_PREFIX = "mail:uniquekey:process:";
    @Resource
    private MailInfoMapper mailInfoMapper;
    @Resource
    private MailSendInfoMapper mailSendInfoMapper;
    @Resource
    private MailAccountInfoService mailAccountInfoService;
    @Resource
    private MailAccountCacheService mailAccountCacheService;
    @Resource
    private IMailClientService mailClientService;


    /**
     * 批量更新历史邮件的uniqueKey
     *
     * @param forceRestart 是否强制重新开始
     */
    public void updateHistoryMailUniqueKey(boolean forceRestart) {
        List<MailAccountVo> accounts = mailAccountInfoService.getAllAccount();
        // 账号缓存也只需删除一次 这里不存在必然关联 只是为了方便一次请求
        log.info("begin delete account cache");
        mailAccountCacheService.batchDeleteAccountCache(accounts);
        log.info("end delete account cache");
        if (CollUtil.isEmpty(accounts)) {
            log.info("没有需要处理的邮箱账号");
            return;
        }

        // 获取未处理完成的账号
        List<MailAccountVo> unfinishedAccounts = getUnfinishedAccounts(accounts, forceRestart);
        if (CollUtil.isEmpty(unfinishedAccounts)) {
            log.info("所有邮箱账号都已处理完成");
            return;
        }
        ExecutorService executorService = Executors.newCachedThreadPool();

        AtomicInteger completedCount = new AtomicInteger(1);
        CountDownLatch latch = new CountDownLatch(unfinishedAccounts.size());

        // 处理每个未完成的账号
        int index = 0;
        for (MailAccountInfo account : unfinishedAccounts) {
            index++;
            int finalIndex = index;
            MailAccountVo mailAccountVo = BeanUtil.copyProperties(account, MailAccountVo.class);
            SecurityUserInfo user = HuakeSecurityContextHolder.getContext();
            executorService.execute(() -> {
                try {
                    HuakeSecurityContextHolder.setContext(user);
                    updateAccountMailUniqueKey(mailAccountVo, finalIndex);
                    completedCount.incrementAndGet();
                    // 标记处理完成
                    RedisUtil.strSet(PROCESS_KEY_PREFIX + mailAccountVo.getAccountId(), "COMPLETED");
                    RedisUtil.setExpireByKey(PROCESS_KEY_PREFIX + mailAccountVo.getAccountId(), CommonConstants.ONE_DAY_MILLIONS);
                } catch (Exception e) {
                    log.error("处理账号{}失败", mailAccountVo.getAccountNo(), e);
                } finally {
                    HuakeSecurityContextHolder.clearContext();
                    latch.countDown();
                }
            });
        }

        // 等待处理完成或定时输出进度
        waitForCompletion(latch, completedCount, unfinishedAccounts.size());
    }

    private List<MailAccountVo> getUnfinishedAccounts(List<MailAccountVo> accounts, boolean forceRestart) {
        if (forceRestart) {
            // 强制重新开始，清除所有进度
            accounts.forEach(account -> RedisUtil.delete(PROCESS_KEY_PREFIX + account.getAccountId()));
            return accounts;
        }

        return accounts.stream()
                .filter(account -> !"COMPLETED".equals(RedisUtil.strGet(PROCESS_KEY_PREFIX + account.getAccountId())))
                .collect(Collectors.toList());
    }

    private void waitForCompletion(CountDownLatch latch, AtomicInteger completedCount, int totalCount) {
        // 创建自定义的定时任务线程池
        ScheduledExecutorService scheduler = new ScheduledThreadPoolExecutor(
                1, // 核心线程数
                r -> {
                    Thread thread = new Thread(r);
                    thread.setName("mail-progress-monitor-");
                    thread.setDaemon(true); // 设置为守护线程
                    return thread;
                },
                new ThreadPoolExecutor.CallerRunsPolicy() // 拒绝策略
        );


        try {
            // 每5分钟输出一次进度
            scheduler.scheduleAtFixedRate(() -> {
                int completed = completedCount.get();
                log.info("处理进度: {}/{} 账号完成", completed, totalCount);
            }, 5, 5, TimeUnit.MINUTES);

            // 等待所有任务完成
            while (!latch.await(1, TimeUnit.HOURS)) {
                log.warn("已等待1小时，仍有任务未完成，继续等待...");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("等待任务完成被中断", e);
        } finally {
            scheduler.shutdown();
        }
    }

    /**
     * 更新指定账号的所有邮件uniqueKey
     */
    public void updateAccountMailUniqueKey(MailAccountInfo account, int index) {
        String processKey = PROCESS_KEY_PREFIX + account.getAccountId();

        try {
            log.info("开始处理账号{}-{}", index, account.getAccountNo());

            // 处理收件箱
            processReceiveMails(account);
            RedisUtil.strSet(processKey + ":receive", "COMPLETED");
            RedisUtil.setExpireByKey(processKey + ":receive", CommonConstants.ONE_DAY_MILLIONS);

            // 处理发件箱
            processSendMails(account);
            RedisUtil.strSet(processKey + ":send", "COMPLETED");
            RedisUtil.setExpireByKey(processKey + ":send", CommonConstants.ONE_DAY_MILLIONS);

            log.info("账号{}-{}全部处理完成", index, account.getAccountNo());
        } catch (Exception e) {
            log.error("账号{}-{}处理异常", index, account.getAccountNo(), e);
            throw e;
        }
    }

    private void processReceiveMails(MailAccountInfo account) {
        long startTime = System.currentTimeMillis();
        int totalCount = 0;

        long current = 1;
        while (true) {
            Page<MailDetailVo> page = new Page<>(current, BATCH_SIZE);
            Page<MailDetailVo> receivePage = mailInfoMapper.selectUniqueKeyIsNullMails(page, account.getAccountId());
            List<MailDetailVo> records = receivePage.getRecords();
            if (CollUtil.isEmpty(records)) {
                break;
            }
            // 批量处理
            try {
                processBatchReceiveMails(records);
                totalCount += records.size();
            } catch (Exception e) {
                log.error("第{}页数据处理异常，跳过该页继续处理", current, e);
            }
            if (page.getCurrent() >= receivePage.getPages()) {
                break;
            }
            current++;
        }

        long costTime = System.currentTimeMillis() - startTime;
        log.info("账号{}收件箱处理完成，共处理{}条记录，耗时{}秒",
                account.getAccountNo(), totalCount, costTime / 1000);
    }

    private void processSendMails(MailAccountInfo account) {
        long startTime = System.currentTimeMillis();
        int totalCount = 0;
        int current = 1;
        while (true) {
            Page<MailInfo> page = new Page<>(current, BATCH_SIZE);
            Page<MailInfo> receivePage = mailSendInfoMapper.selectUniqueKeyIsNullMails(page, account.getAccountId());
            List<MailInfo> records = receivePage.getRecords();
            if (CollUtil.isEmpty(records)) {
                break;
            }

            // 批量处理
            try {
                processBatchSendMails(records);
                totalCount += records.size();
            } catch (Exception e) {
                log.error("第{}页数据处理异常，跳过该页继续处理", current, e);
            }

            if (page.getCurrent() >= receivePage.getPages()) {
                break;
            }
            current++;
        }

        long costTime = System.currentTimeMillis() - startTime;
        log.info("账号{}发件箱处理完成，共处理{}条记录，耗时{}秒", account.getAccountNo(), totalCount, costTime / 1000);
    }

    @Transactional(rollbackFor = Exception.class)
    public void processBatchReceiveMails(List<MailDetailVo> mails) {
        List<MailDetailVo> updateBatch = new ArrayList<>(mails.size());
        List<MailDetailVo> needRetrieveMails = new ArrayList<>();

        for (MailDetailVo mail : mails) {
            String uniqueKey = generateUniqueKeyForMail(mail);
            if (uniqueKey != null) {
                mail.setUniqueKey(uniqueKey);
                updateBatch.add(mail);
            } else {
                // 需要重新从服务器获取邮件的情况
                needRetrieveMails.add(mail);
            }
        }

        // 批量更新有uniqueKey的邮件
        if (!updateBatch.isEmpty()) {
            mailInfoMapper.updateBatchUniqueKey(updateBatch);
            log.info("直接更新了{}条邮件的uniqueKey", updateBatch.size());
        }

        // 处理需要重新获取的邮件
        if (!needRetrieveMails.isEmpty()) {
            processMailsNeedRetrieve(needRetrieveMails);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void processBatchSendMails(List<MailInfo> mails) {
        List<MailInfo> updateBatch = new ArrayList<>(mails.size());
        List<MailInfo> needRetrieveMails = new ArrayList<>();

        for (MailInfo mail : mails) {
            String uniqueKey = generateUniqueKeyForSendMail(mail);
            if (uniqueKey != null) {
                mail.setUniqueKey(uniqueKey);
                updateBatch.add(mail);
            } else {
                // 需要重新从服务器获取邮件的情况
                needRetrieveMails.add(mail);
            }
        }

        // 批量更新有uniqueKey的邮件
        if (!updateBatch.isEmpty()) {
            mailSendInfoMapper.updateBatchUniqueKey(updateBatch);
            log.info("直接更新了{}条发件邮件的uniqueKey", updateBatch.size());
        }

        // 处理需要重新获取的邮件
        if (!needRetrieveMails.isEmpty()) {
            processSendMailsNeedRetrieve(needRetrieveMails);
        }
    }

    /**
     * 为收件邮件生成uniqueKey
     *
     * @param mail 邮件信息
     * @return uniqueKey，如果无法生成则返回null（需要重新获取）
     * @author 杨海生
     * @since 2025-8-23
     */
    private String generateUniqueKeyForMail(MailDetailVo mail) {
        // 1. 优先使用messageId生成hash
        if (StrUtil.isNotBlank(mail.getMessageId())) {
            return MailUniqueIdGenerator.generateUniqueId(mail.getMessageId());
        }

        // 2. 没有messageId的情况，都需要从服务器重新获取
        return null; // 需要重新从服务器获取
    }

    /**
     * 为发件邮件生成uniqueKey
     *
     * @param mail 发件邮件信息
     * @return uniqueKey，如果无法生成则返回null（需要重新获取）
     * @author 杨海生
     * @since 2025-8-23
     */
    private String generateUniqueKeyForSendMail(MailInfo mail) {
        // 1. 优先使用messageId生成hash
        if (StrUtil.isNotBlank(mail.getMessageId())) {
            return MailUniqueIdGenerator.generateUniqueId(mail.getMessageId());
        }

        // 2. 没有messageId的情况，都需要从服务器重新获取
        return null; // 需要重新从服务器获取
    }

    /**
     * 基于邮件字段从服务器检索并生成uniqueKey（用于没有messageId的情况）
     *
     * @param mail 邮件信息
     * @return uniqueKey，如果无法从服务器获取则返回null
     * @author 杨海生
     * @since 2025-8-23
     */
    private String generateUniqueKeyFromMailFields(MailInfo mail) {
        try {
            // 获取账号信息
            MailAccountVo account = mailAccountInfoService.getAccountCacheById(mail.getAccountId());
            if (account == null) {
                log.warn("账号{}不存在，无法生成uniqueKey", mail.getAccountId());
                return null;
            }

            // 获取文件夹信息
            MailFolderInfo folderInfo = account.findFolderThrow(mail.getFolderId());

            // 获取邮箱认证信息
            MailAuthInfo authInfo = mailClientService.convertAndCheckMail(account);

            // 优先通过uid获取邮件（如果有uid）
            if (StrUtil.isNotBlank(mail.getUid())) {
                Message message = getMessageByUid(authInfo, folderInfo, mail.getUid());
                if (message != null) {
                    return MailUniqueIdGenerator.generateUniqueId(message);
                }
            }

            // 如果通过uid获取失败或没有uid，尝试通过字段搜索邮件
            Message message = searchMessageByFields(authInfo, folderInfo, mail);
            if (message != null) {
                return MailUniqueIdGenerator.generateUniqueId(message);
            }
        } catch (Exception e) {
            log.warn("从服务器检索邮件失败: {}", e.getMessage());
        }

        // 无法从服务器获取邮件，返回null（不生成uniqueKey）
        return null;
    }

    /**
     * 处理需要重新从服务器获取的发件邮件
     *
     * @param needRetrieveMails 需要重新获取的发件邮件列表
     * @author 杨海生
     * @since 2025-8-23
     */
    private void processSendMailsNeedRetrieve(List<MailInfo> needRetrieveMails) {
        log.info("开始处理需要重新获取的发件邮件，共{}条", needRetrieveMails.size());

        // 按账号分组处理
        Map<Long, List<MailInfo>> mailsByAccount = needRetrieveMails.stream()
                .collect(Collectors.groupingBy(MailInfo::getAccountId));

        for (Map.Entry<Long, List<MailInfo>> entry : mailsByAccount.entrySet()) {
            Long accountId = entry.getKey();
            List<MailInfo> accountMails = entry.getValue();

            try {
                processAccountSendMailsNeedRetrieve(accountId, accountMails);
            } catch (Exception e) {
                log.error("处理账号{}的发件邮件重新获取失败", accountId, e);
            }
        }
    }

    /**
     * 处理单个账号需要重新获取的发件邮件
     *
     * @param accountId    账号ID
     * @param accountMails 该账号下需要处理的发件邮件列表
     * @author 杨海生
     * @since 2025-8-23
     */
    private void processAccountSendMailsNeedRetrieve(Long accountId, List<MailInfo> accountMails) {
        // 获取账号信息
        MailAccountVo account = mailAccountInfoService.getAccountCacheById(accountId);
        if (account == null) {
            log.warn("账号{}不存在，跳过处理", accountId);
            return;
        }

        log.info("开始处理账号{}的{}条发件邮件", account.getAccountNo(), accountMails.size());

        List<MailInfo> successBatch = new ArrayList<>();
        List<MailInfo> failedBatch = new ArrayList<>();

        for (MailInfo mail : accountMails) {
            try {
                String uniqueKey = generateUniqueKeyFromSendMailFields(account, mail);
                if (uniqueKey != null) {
                    mail.setUniqueKey(uniqueKey);
                    successBatch.add(mail);
                } else {
                    failedBatch.add(mail);
                }
            } catch (Exception e) {
                log.warn("处理发件邮件{}失败: {}", mail.getMailId(), e.getMessage());
                failedBatch.add(mail);
            }
        }

        // 批量更新成功获取的邮件
        if (!successBatch.isEmpty()) {
            mailSendInfoMapper.updateBatchUniqueKey(successBatch);
            log.info("账号{}成功更新了{}条发件邮件的uniqueKey", account.getAccountNo(), successBatch.size());
        }

        // 对失败的邮件不生成uniqueKey，保持为空
        if (!failedBatch.isEmpty()) {
            log.info("账号{}有{}条发件邮件无法从服务器获取，uniqueKey保持为空", account.getAccountNo(), failedBatch.size());
        }
    }

    /**
     * 基于发件邮件字段从服务器检索并生成uniqueKey
     *
     * @param account 邮箱账号
     * @param mail    发件邮件信息
     * @return uniqueKey，如果无法从服务器获取则返回null
     * @author 杨海生
     * @since 2025-8-23
     */
    private String generateUniqueKeyFromSendMailFields(MailAccountVo account, MailInfo mail) {
        try {
            // 发件邮件通常在"已发送"文件夹中，需要找到对应的发件文件夹
            MailFolderInfo sentFolder = findSentFolder(account);
            if (sentFolder == null) {
                log.warn("账号{}没有找到发件文件夹", account.getAccountNo());
                return null;
            }

            // 获取邮箱认证信息
            MailAuthInfo authInfo = mailClientService.convertAndCheckMail(account);

            // 尝试通过字段搜索发件邮件
            Message message = searchSendMessageByFields(authInfo, sentFolder, mail);
            if (message != null) {
                return MailUniqueIdGenerator.generateUniqueId(message);
            }
        } catch (Exception e) {
            log.warn("从服务器检索发件邮件失败: {}", e.getMessage());
        }

        // 无法从服务器获取邮件，返回null（不生成uniqueKey）
        return null;
    }

    /**
     * 查找发件文件夹
     *
     * @param account 邮箱账号
     * @return 发件文件夹信息，未找到返回null
     * @author 杨海生
     * @since 2025-8-23
     */
    private MailFolderInfo findSentFolder(MailAccountVo account) {
        // 常见的发件文件夹名称
        String[] sentFolderNames = {"Sent", "已发送", "Sent Items", "Sent Messages", "发件箱"};

        for (MailFolderInfo folder : account.getAllMailFolders()) {
            String folderName = folder.getFolderName();
            if (folderName != null) {
                for (String sentName : sentFolderNames) {
                    if (folderName.equalsIgnoreCase(sentName) || folderName.contains(sentName)) {
                        return folder;
                    }
                }
            }
        }

        return null;
    }

    /**
     * 通过发件邮件字段搜索服务器上的邮件
     *
     * @param authInfo   邮箱认证信息
     * @param folderInfo 文件夹信息
     * @param mail       发件邮件信息
     * @return Message对象，未找到返回null
     * @author 杨海生
     * @since 2025-8-23
     */
    private Message searchSendMessageByFields(MailAuthInfo authInfo, MailFolderInfo folderInfo, MailInfo mail) throws Exception {
        // 填充文件夹信息
        if (mailClientService instanceof MailClientImpl mailClientImpl) {
            mailClientImpl.fillFolderInfo(authInfo, folderInfo);
        } else {
            // 手动填充文件夹信息
            authInfo.setFolderId(folderInfo.getFolderId());
            authInfo.setFolderFullName(folderInfo.getFolderFullName());
            authInfo.setFolderType(folderInfo.getFolderType());
        }

        // 创建MailFolder实例
        MailFolder mailFolder = new MailFolder();

        try (Folder folder = mailFolder.getFolder(authInfo, 1)) {

            // 精准检索：必须有发件人和接收时间条件
            if (StrUtil.isBlank(mail.getFromAddress())) {
                log.warn("缺少发件人条件，无法进行精准检索");
                return null;
            }

            // 通过sendDate计算receiveDate
            if (mail.getSendDate() == null) {
                log.warn("缺少发送时间条件，无法进行精准检索");
                return null;
            }

            // 默认假设接收时间比发送时间晚5分钟
            Date receiveDate = new Date(mail.getSendDate().getTime() + DEFAULT_RECEIVE_DELAY_MS);
            log.debug("通过sendDate计算receiveDate: {} -> {}", mail.getSendDate(), receiveDate);

            // 第一步：先尝试时间范围搜索（receiveDate到receiveDate+1天）
            Message[] candidates = searchByFromAndReceiveDate(folder, mail.getFromAddress(), receiveDate);
            log.debug("时间范围搜索找到{}个候选邮件", candidates.length);

            // 第二步：在内存中进行全条件过滤（主题、收发件人都要匹配）
            List<Message> matchedMessages = filterCandidatesByAllCriteria(candidates, mail.getSendDate(), mail.getSubject(), mail.getReceiveAddress());

            // 如果5分钟搜索无结果，或者内存过滤后无匹配，则使用发件人搜索
            if (matchedMessages.isEmpty()) {
                log.debug("5分钟搜索无结果或全条件匹配失败，改用发件人搜索+内存过滤");
                candidates = searchByFromOnly(folder, mail.getFromAddress());
                log.debug("发件人搜索找到{}个候选邮件", candidates.length);

                if (candidates.length == 0) {
                    log.debug("发件人搜索也无结果");
                    return null;
                }

                // 在内存中根据发送时间、主题、收件人进行过滤
                matchedMessages = filterCandidatesByAllCriteria(candidates, mail.getSendDate(), mail.getSubject(), mail.getReceiveAddress());
            }

            int matchCount = matchedMessages.size();
            Message matchedMessage = matchCount > 0 ? matchedMessages.get(0) : null;

            // 只有唯一匹配才返回，0个或多个匹配都返回null
            if (matchCount == 1) {
                log.debug("找到唯一匹配的邮件: 主题={}, 发送时间={}",
                        matchedMessage.getSubject(), matchedMessage.getSentDate());
                return matchedMessage;
            } else if (matchCount > 1) {
                log.debug("找到{}个主题匹配的邮件，不是唯一匹配，返回null", matchCount);
                return null;
            } else {
                log.debug("在{}个候选邮件中未找到主题匹配的邮件", candidates.length);
                return null;
            }

        } finally {
            mailFolder.closeStore();
        }
    }

    /**
     * 使用时间范围进行搜索（receiveDate到receiveDate+1天）
     *
     * @param folder      邮件文件夹
     * @param fromAddress 发件人邮箱地址
     * @param receiveDate 接收时间（通过sendDate计算得出）
     * @return 匹配的邮件数组
     */
    private Message[] searchByFromAndReceiveDate(Folder folder, String fromAddress, Date receiveDate) throws MessagingException {
        // 计算时间范围（receiveDate到receiveDate+1天）
        Date startTime = receiveDate;
        Date endTime = DateUtil.offsetDay(receiveDate, 1);

        log.debug("使用时间范围搜索：发件人{}在接收时间范围[{} - {}]内的邮件", fromAddress, startTime, endTime);

        try {
            // 使用时间范围搜索 + 内存过滤发件人
            Message[] timeResults = tryTimeRangeSearchWithMemoryFilter(folder, fromAddress, null, null, startTime, endTime);
            log.debug("时间范围搜索找到{}个邮件", timeResults.length);
            return timeResults;
        } catch (Exception e) {
            log.debug("时间范围搜索失败: {}", e.getMessage());
            return new Message[0];
        }
    }

    /**
     * 尝试复杂搜索（发件人 + 时间范围组合）
     */
    private Message[] tryComplexSearch(Folder folder, String fromAddress, Date startTime, Date endTime) {
        try {
            // 构建发件人搜索条件
            SearchTerm fromTerm = new FromTerm(new InternetAddress(fromAddress));

            // 构建接收时间范围搜索条件
            SearchTerm afterTerm = new ReceivedDateTerm(ComparisonTerm.GE, startTime);
            SearchTerm beforeTerm = new ReceivedDateTerm(ComparisonTerm.LE, endTime);
            SearchTerm dateRangeTerm = new AndTerm(afterTerm, beforeTerm);

            // 组合搜索条件：发件人 + 接收时间范围
            SearchTerm combinedTerm = new AndTerm(fromTerm, dateRangeTerm);

            // 执行搜索
            return folder.search(combinedTerm);
        } catch (Exception e) {
            log.debug("复杂搜索失败: {}", e.getMessage());
            return new Message[0];
        }
    }

    /**
     * 尝试分步搜索（先时间范围，再内存过滤发件人、收件人、主题）
     */
    private Message[] tryStepByStepSearch(Folder folder, String fromAddress, Date startTime, Date endTime) {
        return tryTimeRangeSearchWithMemoryFilter(folder, fromAddress, null, null, startTime, endTime);
    }


    private Message[] tryTimeRangeSearchWithMemoryFilter(Folder folder, String fromAddress, String toAddress,
                                                         String subject, Date startTime, Date endTime) {
        try {
            // 第一步：先按时间范围搜索（服务器端搜索）
            SearchTerm afterTerm = new ReceivedDateTerm(ComparisonTerm.GE, startTime);
            SearchTerm beforeTerm = new ReceivedDateTerm(ComparisonTerm.LE, endTime);
            SearchTerm dateRangeTerm = new AndTerm(afterTerm, beforeTerm);

            Message[] timeFilteredMessages = folder.search(dateRangeTerm);
            log.debug("时间范围[{} - {}]搜索找到{}个邮件", startTime, endTime, timeFilteredMessages.length);

            if (timeFilteredMessages.length == 0) {
                return new Message[0];
            } else {
                return timeFilteredMessages;
            }

        } catch (Exception e) {
            log.debug("时间范围搜索 {}", e.getMessage());
            return new Message[0];
        }
    }

    /**
     * 检查邮件是否匹配所有条件（内存过滤）
     *
     * @param message     邮件对象
     * @param fromAddress 发件人邮箱地址（可为null）
     * @param toAddress   收件人邮箱地址（可为null）
     * @param subject     邮件主题（可为null）
     * @return 是否匹配所有条件
     * @author 杨海生
     * @since 2025-8-25
     */
    private boolean matchesAllCriteria(Message message, String fromAddress, String toAddress, String subject) {
        try {
            // 检查发件人
            if (StrUtil.isNotBlank(fromAddress)) {
                if (!matchesFromAddress(message, fromAddress)) {
                    return false;
                }
            }

            // 检查收件人
            if (StrUtil.isNotBlank(toAddress)) {
                if (!matchesToAddress(message, toAddress)) {
                    return false;
                }
            }

            // 检查主题
            if (StrUtil.isNotBlank(subject)) {
                if (!matchesSubject(message, subject)) {
                    return false;
                }
            }

            return true;
        } catch (Exception e) {
            log.debug("检查邮件匹配条件时出错: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 检查发件人是否匹配
     */
    private boolean matchesFromAddress(Message message, String fromAddress) {
        try {
            Address[] fromAddresses = message.getFrom();
            if (fromAddresses != null && fromAddresses.length > 0) {
                for (Address address : fromAddresses) {
                    String messageFromAddress;
                    try {
                        // 尝试获取纯邮件地址
                        if (address instanceof InternetAddress) {
                            messageFromAddress = ((InternetAddress) address).getAddress();
                        } else {
                            // 如果不是InternetAddress，使用toString()作为后备
                            messageFromAddress = address.toString();
                        }

                        // 检查目标地址是否包含当前地址
                        if (messageFromAddress != null && fromAddress.toLowerCase().contains(messageFromAddress.toLowerCase())) {
                            return true;
                        }
                    } catch (Exception e) {
                        log.debug("获取发件人地址时出错: {}", e.getMessage());
                        // 如果获取地址失败，尝试使用toString()
                        String fallbackStr = address.toString();
                        if (fromAddress.toLowerCase().contains(fallbackStr.toLowerCase())) {
                            return true;
                        }
                    }
                }
            }
            return false;
        } catch (Exception e) {
            log.debug("检查发件人时出错: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 检查收件人是否匹配
     */
    private boolean matchesToAddress(Message message, String toAddress) {
        try {
            // 检查TO收件人
            Address[] toAddresses = message.getRecipients(Message.RecipientType.TO);
            if (matchesAddressArray(toAddresses, toAddress)) {
                return true;
            }

            // 检查CC收件人
            Address[] ccAddresses = message.getRecipients(Message.RecipientType.CC);
            if (matchesAddressArray(ccAddresses, toAddress)) {
                return true;
            }

            // 检查BCC收件人（通常获取不到，但尝试一下）
            Address[] bccAddresses = message.getRecipients(Message.RecipientType.BCC);
            if (matchesAddressArray(bccAddresses, toAddress)) {
                return true;
            }

            return false;
        } catch (Exception e) {
            log.debug("检查收件人时出错: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 检查地址数组是否包含指定地址
     */
    private boolean matchesAddressArray(Address[] addresses, String targetAddress) {
        if (addresses != null) {
            for (Address address : addresses) {
                String addressStr;
                try {
                    // 尝试获取纯邮件地址
                    if (address instanceof InternetAddress) {
                        addressStr = ((InternetAddress) address).getAddress();
                    } else {
                        // 如果不是InternetAddress，使用toString()作为后备
                        addressStr = address.toString();
                    }

                    // 检查目标地址是否包含当前地址
                    if (addressStr != null && targetAddress.toLowerCase().contains(addressStr.toLowerCase())) {
                        return true;
                    }
                } catch (Exception e) {
                    log.debug("获取邮件地址时出错: {}", e.getMessage());
                    // 如果获取地址失败，尝试使用toString()
                    String fallbackStr = address.toString();
                    if (targetAddress.toLowerCase().contains(fallbackStr.toLowerCase())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * 检查主题是否匹配
     */
    private boolean matchesSubject(Message message, String subject) {
        try {
            String messageSubject = message.getSubject();
            if (messageSubject != null) {
                // 支持精确匹配和包含匹配
                return messageSubject.toLowerCase().contains(subject.toLowerCase());
            }
            return false;
        } catch (Exception e) {
            log.debug("检查主题时出错: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 发件人搜索 + 内存多条件过滤（时间、主题、收件人等）
     */
    private Message[] tryFromSearchWithMemoryFilter(Folder folder, String fromAddress, Date startTime, Date endTime) {
        return tryFromSearchWithMemoryFilter(folder, fromAddress, null, null, startTime, endTime);
    }

    /**
     * 发件人搜索 + 内存多条件过滤（支持更多过滤条件）
     *
     * @param folder      邮件文件夹
     * @param fromAddress 发件人邮箱地址
     * @param toAddress   收件人邮箱地址（可为null）
     * @param subject     邮件主题（可为null）
     * @param startTime   开始时间
     * @param endTime     结束时间
     * @return 匹配的邮件数组
     * @author 杨海生
     * @since 2025-8-25
     */
    private Message[] tryFromSearchWithMemoryFilter(Folder folder, String fromAddress, String toAddress,
                                                    String subject, Date startTime, Date endTime) {
        try {
            // 仅按发件人搜索
            SearchTerm fromTerm = new FromTerm(new InternetAddress(fromAddress));
            Message[] fromFilteredMessages = folder.search(fromTerm);
            log.debug("发件人搜索找到{}个邮件", fromFilteredMessages.length);

            if (fromFilteredMessages.length == 0) {
                return new Message[0];
            }

            // 在内存中进行多条件过滤
            return Arrays.stream(fromFilteredMessages)
                    .filter(message -> {
                        try {
                            // 检查时间范围
                            if (!matchesTimeRange(message, startTime, endTime)) {
                                return false;
                            }

                            // 检查收件人（如果指定）
                            if (StrUtil.isNotBlank(toAddress)) {
                                if (!matchesToAddress(message, toAddress)) {
                                    return false;
                                }
                            }

                            // 检查主题（如果指定）
                            if (StrUtil.isNotBlank(subject)) {
                                if (!matchesSubject(message, subject)) {
                                    return false;
                                }
                            }

                            return true;
                        } catch (Exception e) {
                            log.debug("检查邮件过滤条件时出错: {}", e.getMessage());
                            return false;
                        }
                    })
                    .toArray(Message[]::new);

        } catch (Exception e) {
            log.debug("发件人搜索+内存过滤失败: {}", e.getMessage());
            return new Message[0];
        }
    }

    /**
     * 检查邮件是否在指定时间范围内
     */
    private boolean matchesTimeRange(Message message, Date startTime, Date endTime) {
        try {
            Date receivedDate = message.getReceivedDate();
            if (receivedDate == null) {
                // 如果没有接收时间，尝试使用发送时间
                receivedDate = message.getSentDate();
            }
            if (receivedDate != null) {
                return receivedDate.compareTo(startTime) >= 0 && receivedDate.compareTo(endTime) <= 0;
            }
            return false;
        } catch (Exception e) {
            log.debug("检查邮件时间范围时出错: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 处理需要重新从服务器获取的邮件
     *
     * @param needRetrieveMails 需要重新获取的邮件列表
     * @author 杨海生
     * @since 2025-8-23
     */
    private void processMailsNeedRetrieve(List<MailDetailVo> needRetrieveMails) {
        log.info("开始处理需要重新获取的邮件，共{}条", needRetrieveMails.size());

        // 按账号分组处理
        Map<Long, List<MailDetailVo>> mailsByAccount = needRetrieveMails.stream()
                .collect(Collectors.groupingBy(MailDetailVo::getAccountId));

        for (Map.Entry<Long, List<MailDetailVo>> entry : mailsByAccount.entrySet()) {
            Long accountId = entry.getKey();
            List<MailDetailVo> accountMails = entry.getValue();

            try {
                processAccountMailsNeedRetrieve(accountId, accountMails);
            } catch (Exception e) {
                log.error("处理账号{}的邮件重新获取失败", accountId, e);
            }
        }
    }

    /**
     * 处理单个账号需要重新获取的邮件
     *
     * @param accountId    账号ID
     * @param accountMails 该账号下需要处理的邮件列表
     * @author 杨海生
     * @since 2025-8-23
     */
    private void processAccountMailsNeedRetrieve(Long accountId, List<MailDetailVo> accountMails) {
        // 获取账号信息
        MailAccountVo account = mailAccountInfoService.getAccountCacheById(accountId);
        if (account == null) {
            log.warn("账号{}不存在，跳过处理", accountId);
            return;
        }

        log.info("开始处理账号{}的{}条邮件", account.getAccountNo(), accountMails.size());

        // 按文件夹分组处理
        Map<Long, List<MailDetailVo>> mailsByFolder = accountMails.stream()
                .collect(Collectors.groupingBy(MailDetailVo::getFolderId));

        List<MailDetailVo> successBatch = new ArrayList<>();
        List<MailDetailVo> failedBatch = new ArrayList<>();

        for (Map.Entry<Long, List<MailDetailVo>> folderEntry : mailsByFolder.entrySet()) {
            Long folderId = folderEntry.getKey();
            List<MailDetailVo> folderMails = folderEntry.getValue();

            try {
                processFolderMails(account, folderId, folderMails, successBatch, failedBatch);
            } catch (Exception e) {
                log.error("处理账号{}文件夹{}的邮件失败", accountId, folderId, e);
                failedBatch.addAll(folderMails);
            }
        }

        // 批量更新成功获取的邮件
        if (!successBatch.isEmpty()) {
            mailInfoMapper.updateBatchUniqueKey(successBatch);
            log.info("账号{}成功更新了{}条邮件的uniqueKey", account.getAccountNo(), successBatch.size());
        }

        // 对失败的邮件不生成uniqueKey，保持为空
        if (!failedBatch.isEmpty()) {
            log.info("账号{}有{}条邮件无法从服务器获取，uniqueKey保持为空", account.getAccountNo(), failedBatch.size());
        }
    }

    /**
     * 处理单个文件夹的邮件
     *
     * @param account      邮箱账号
     * @param folderId     文件夹ID
     * @param folderMails  文件夹下的邮件列表
     * @param successBatch 成功处理的邮件列表
     * @param failedBatch  失败处理的邮件列表
     */
    private void processFolderMails(MailAccountVo account, Long folderId, List<MailDetailVo> folderMails,
                                    List<MailDetailVo> successBatch, List<MailDetailVo> failedBatch) throws Exception {

        // 获取文件夹信息
        MailFolderInfo folderInfo;
        try {
            folderInfo = account.findFolderThrow(folderId);
        } catch (Exception e) {
            log.warn("账号{}的文件夹{}不存在: {}", account.getAccountNo(), folderId, e.getMessage());
            failedBatch.addAll(folderMails);
            return;
        }

        // 获取邮箱认证信息
        MailAuthInfo authInfo = mailClientService.convertAndCheckMail(account);

        // 填充文件夹信息
        if (mailClientService instanceof MailClientImpl mailClientImpl) {
            mailClientImpl.fillFolderInfo(authInfo, folderInfo);
        } else {
            // 手动填充文件夹信息
            authInfo.setFolderId(folderInfo.getFolderId());
            authInfo.setFolderFullName(folderInfo.getFolderFullName());
            authInfo.setFolderType(folderInfo.getFolderType());
        }

        log.info("开始处理账号{}文件夹{}的{}条邮件", account.getAccountNo(), folderInfo.getFolderName(), folderMails.size());

        // 创建MailFolder实例，复用连接处理所有邮件
        MailFolder mailFolder = new MailFolder();

        try (Folder folder = mailFolder.getFolder(authInfo, 3)) {
            // 在同一个连接中处理所有邮件
            for (MailDetailVo mail : folderMails) {
                try {
                    String uniqueKey = null;

                    // 如果有uid，优先通过uid获取
                    if (StrUtil.isNotBlank(mail.getUid())) {
                        uniqueKey = retrieveUniqueKeyByUidWithFolder(folder, mail);
                    }

                    // 如果通过uid获取失败，尝试通过其他字段搜索
                    if (uniqueKey == null) {
                        uniqueKey = retrieveUniqueKeyByFieldsWithFolder(folder, mail);
                    }

                    if (uniqueKey != null) {
                        mail.setUniqueKey(uniqueKey);
                        successBatch.add(mail);
                    } else {
                        failedBatch.add(mail);
                    }

                } catch (Exception e) {
                    log.warn("处理邮件{}失败: {}", mail.getMailId(), e.getMessage());
                    failedBatch.add(mail);
                }
            }
        } finally {
            mailFolder.closeStore();
        }
    }

    /**
     * 通过uid从已打开的文件夹获取uniqueKey（复用连接版本）
     *
     * @param folder 已打开的文件夹
     * @param mail   邮件信息
     * @return uniqueKey，获取失败返回null
     */
    private String retrieveUniqueKeyByUidWithFolder(Folder folder, MailInfo mail) {
        try {
            // 通过uid获取邮件
            if (folder instanceof IMAPFolder imapFolder) {
                long uidLong = Long.parseLong(mail.getUid());
                Message message = imapFolder.getMessageByUID(uidLong);
                if (message != null) {
                    return MailUniqueIdGenerator.generateUniqueId(message);
                }
            } else {
                log.warn("文件夹类型不支持UID操作: {}", folder.getClass().getName());
            }
        } catch (Exception e) {
            log.debug("通过UID获取邮件失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 通过字段从已打开的文件夹搜索uniqueKey（复用连接版本）
     *
     * @param folder 已打开的文件夹
     * @param mail   邮件信息
     * @return uniqueKey，获取失败返回null
     * @author 杨海生
     * @since 2025-8-25
     */
    private String retrieveUniqueKeyByFieldsWithFolder(Folder folder, MailDetailVo mail) {
        try {
            Message message = searchMessageByFieldsWithFolder(folder, mail);
            if (message != null) {
                return MailUniqueIdGenerator.generateUniqueId(message);
            }
        } catch (Exception e) {
            log.debug("通过字段搜索邮件失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 在已打开的文件夹中通过字段搜索邮件（复用连接版本）
     *
     * @param folder 已打开的文件夹
     * @param mail   邮件信息
     * @return Message对象，未找到返回null
     * @author 杨海生
     * @since 2025-8-25
     */
    private Message searchMessageByFieldsWithFolder(Folder folder, MailDetailVo mail) throws Exception {
        // 精准检索：必须有发件人条件
        if (StrUtil.isBlank(mail.getFromAddress())) {
            log.warn("缺少发件人条件，无法进行精准检索");
            return null;
        }

        // 通过sendDate计算receiveDate
        if (mail.getSendDate() == null) {
            log.warn("缺少发送时间条件，无法进行精准检索");
            return null;
        }

        // 默认假设接收时间比发送时间晚5分钟
        Date receiveDate = mail.getSendDate();
        log.debug("通过sendDate计算receiveDate: {} -> {}", mail.getSendDate(), receiveDate);

        // 第一步：先尝试时间范围搜索（receiveDate到receiveDate+1天）
        Message[] candidates = searchByFromAndReceiveDateWithFolder(folder, mail.getFromAddress(), receiveDate);
        log.debug("时间范围搜索找到{}个候选邮件", candidates.length);

        // 第二步：在内存中进行全条件过滤（主题、收发件人都要匹配）
        List<Message> matchedMessages = filterCandidatesByAllCriteria(candidates, mail.getSendDate(), mail.getSubject(), mail.getReceiveAddress());

        // 如果5分钟搜索无结果，或者内存过滤后无匹配，则使用发件人搜索
        if (matchedMessages.isEmpty()) {
            log.debug("5分钟搜索无结果或全条件匹配失败，改用发件人搜索+内存过滤");
            candidates = searchByFromOnlyWithFolder(folder, mail.getFromAddress());
            log.debug("发件人搜索找到{}个候选邮件", candidates.length);

            if (candidates.length == 0) {
                log.debug("发件人搜索也无结果");
                return null;
            }

            // 在内存中根据发送时间、主题、收件人进行过滤
            matchedMessages = filterCandidatesByAllCriteria(candidates, mail.getSendDate(), mail.getSubject(), mail.getReceiveAddress());
        }

        int matchCount = matchedMessages.size();
        Message matchedMessage = matchCount > 0 ? matchedMessages.get(0) : null;

        // 只有唯一匹配才返回，0个或多个匹配都返回null
        if (matchCount == 1) {
            log.debug("找到唯一匹配的邮件: 主题={}, 发送时间={}",
                    matchedMessage.getSubject(), matchedMessage.getSentDate());
            return matchedMessage;
        } else if (matchCount > 1) {
            log.debug("找到{}个主题匹配的邮件，不是唯一匹配，返回null", matchCount);
            return null;
        } else {
            log.debug("在{}个候选邮件中未找到主题匹配的邮件", candidates.length);
            return null;
        }
    }

    /**
     * 在已打开的文件夹中使用时间范围进行搜索（复用连接版本）
     *
     * @param folder      已打开的文件夹
     * @param fromAddress 发件人邮箱地址
     * @param receiveDate 接收时间（通过sendDate计算得出）
     * @return 匹配的邮件数组
     * @author 杨海生
     * @since 2025-8-25
     */
    private Message[] searchByFromAndReceiveDateWithFolder(Folder folder, String fromAddress, Date receiveDate) throws MessagingException {
        // 计算时间范围（receiveDate到receiveDate+1天）
        Date startTime = receiveDate;
        Date endTime = DateUtil.offsetDay(receiveDate, 1);

        log.debug("使用时间范围搜索：发件人{}在接收时间范围[{} - {}]内的邮件", fromAddress, startTime, endTime);

        try {
            // 使用时间范围搜索 + 内存过滤发件人
            Message[] timeResults = tryTimeRangeSearchWithMemoryFilter(folder, fromAddress, null, null, startTime, endTime);
            log.debug("时间范围搜索找到{}个邮件", timeResults.length);
            return timeResults;
        } catch (Exception e) {
            log.debug("时间范围搜索失败: {}", e.getMessage());
            return new Message[0];
        }
    }

    /**
     * 通过uid从服务器获取邮件并生成uniqueKey
     *
     * @param authInfo   邮箱认证信息
     * @param folderInfo 文件夹信息
     * @param mail       邮件信息
     * @return uniqueKey，获取失败返回null
     * @author 杨海生
     * @since 2025-8-23
     */
    private String retrieveUniqueKeyByUid(MailAuthInfo authInfo, MailFolderInfo folderInfo, MailInfo mail) {
        try {
            // 通过uid从服务器重新获取完整的邮件对象
            Message message = getMessageByUid(authInfo, folderInfo, mail.getUid());
            if (message != null) {
                // 使用完整的邮件对象生成uniqueKey，这样可以利用邮件头、内容、附件等信息
                return MailUniqueIdGenerator.generateUniqueId(message);
            }
        } catch (Exception e) {
            log.warn("通过uid{}从服务器获取邮件失败: {}", mail.getUid(), e.getMessage());
        }
        return null;
    }

    /**
     * 通过uid从服务器获取原始Message对象
     *
     * @param authInfo   邮箱认证信息
     * @param folderInfo 文件夹信息
     * @param uid        邮件uid
     * @return Message对象，获取失败返回null
     * @author 杨海生
     * @since 2025-8-23
     */
    private Message getMessageByUid(MailAuthInfo authInfo, MailFolderInfo folderInfo, String uid) throws Exception {
        // 填充文件夹信息
        if (mailClientService instanceof MailClientImpl mailClientImpl) {
            mailClientImpl.fillFolderInfo(authInfo, folderInfo);
        } else {
            // 手动填充文件夹信息
            authInfo.setFolderId(folderInfo.getFolderId());
            authInfo.setFolderFullName(folderInfo.getFolderFullName());
            authInfo.setFolderType(folderInfo.getFolderType());
        }

        // 创建MailFolder实例
        MailFolder mailFolder = new MailFolder();

        try (Folder folder = mailFolder.getFolder(authInfo, 3)) {
            // 通过uid获取邮件
            if (folder instanceof IMAPFolder imapFolder) {
                long uidLong = Long.parseLong(uid);
                Message message = imapFolder.getMessageByUID(uidLong);
                return message;
            } else {
                log.warn("文件夹类型不支持UID操作: {}", folder.getClass().getName());
                return null;
            }
        } finally {
            mailFolder.closeStore();
        }
    }

    /**
     * 通过其他字段从服务器搜索邮件并生成uniqueKey
     *
     * @param authInfo   邮箱认证信息
     * @param folderInfo 文件夹信息
     * @param mail       邮件信息
     * @return uniqueKey，获取失败返回null
     * @author 杨海生
     * @since 2025-8-23
     */
    private String retrieveUniqueKeyByFields(MailAuthInfo authInfo, MailFolderInfo folderInfo, MailInfo mail) {
        try {
            Message message = searchMessageByFields(authInfo, folderInfo, mail);
            if (message != null) {
                return MailUniqueIdGenerator.generateUniqueId(message);
            }
        } catch (Exception e) {
            log.warn("通过字段搜索邮件失败: {}", e.getMessage());
        }
        return null;
    }

    /**
     * 通过邮件字段搜索服务器上的邮件
     *
     * @param authInfo   邮箱认证信息
     * @param folderInfo 文件夹信息
     * @param mail       邮件信息
     * @return Message对象，未找到返回null
     * @author 杨海生
     * @since 2025-8-23
     */
    private Message searchMessageByFields(MailAuthInfo authInfo, MailFolderInfo folderInfo, MailInfo mail) throws Exception {
        // 填充文件夹信息 - 需要通过实现类调用
        if (mailClientService instanceof MailClientImpl mailClientImpl) {
            mailClientImpl.fillFolderInfo(authInfo, folderInfo);
        } else {
            // 手动填充文件夹信息
            authInfo.setFolderId(folderInfo.getFolderId());
            authInfo.setFolderFullName(folderInfo.getFolderFullName());
            authInfo.setFolderType(folderInfo.getFolderType());
        }

        // 创建MailFolder实例
        MailFolder mailFolder = new MailFolder();

        try (Folder folder = mailFolder.getFolder(authInfo, 3)) {
            // 构建搜索条件
            List<SearchTerm> terms = new ArrayList<>();

            // 必须匹配的字段
            if (StrUtil.isNotBlank(mail.getSubject())) {
                terms.add(new SubjectTerm(mail.getSubject()));
            }

            if (StrUtil.isNotBlank(mail.getFromAddress())) {
                terms.add(new FromTerm(new InternetAddress(mail.getFromAddress())));
            }

            if (mail.getSendDate() != null) {
                // 精确匹配发送时间
                terms.add(new SentDateTerm(ComparisonTerm.EQ, mail.getSendDate()));
            }


            if (terms.isEmpty()) {
                log.warn("没有可用的搜索条件");
                return null;
            }

            // 组合搜索条件
            SearchTerm searchTerm = terms.size() == 1 ?
                    terms.get(0) :
                    new AndTerm(terms.toArray(new SearchTerm[0]));

            // 执行搜索
            Message[] messages = folder.search(searchTerm);

            if (messages.length == 0) {
                return null;
            } else if (messages.length == 1) {
                return messages[0]; // 唯一匹配
            } else {
                // 多个匹配，返回第一个
                log.debug("找到{}个匹配的邮件，返回第一个", messages.length);
                return messages[0];
            }
        } finally {
            mailFolder.closeStore();
        }
    }

    /**
     * 仅使用发件人进行搜索
     *
     * @param folder      邮件文件夹
     * @param fromAddress 发件人邮箱地址
     * @return 匹配的邮件数组
     */
    private Message[] searchByFromOnly(Folder folder, String fromAddress) throws MessagingException {
        try {
            SearchTerm fromTerm = new FromTerm(new InternetAddress(fromAddress));
            return folder.search(fromTerm);
        } catch (Exception e) {
            log.debug("发件人搜索失败: {}", e.getMessage());
            return new Message[0];
        }
    }

    /**
     * 在已打开的文件夹中仅使用发件人进行搜索
     *
     * @param folder      已打开的文件夹
     * @param fromAddress 发件人邮箱地址
     * @return 匹配的邮件数组
     * @author 杨海生
     * @since 2025-8-25
     */
    private Message[] searchByFromOnlyWithFolder(Folder folder, String fromAddress) throws MessagingException {
        try {
            SearchTerm fromTerm = new FromTerm(new InternetAddress(fromAddress));
            return folder.search(fromTerm);
        } catch (Exception e) {
            log.debug("发件人搜索失败: {}", e.getMessage());
            return new Message[0];
        }
    }

    /**
     * 根据主题过滤候选邮件
     *
     * @param candidates 候选邮件数组
     * @param subject    目标主题
     * @return 匹配的邮件列表
     * @author 杨海生
     * @since 2025-8-25
     */
    private List<Message> filterCandidatesBySubject(Message[] candidates, String subject) {
        if (candidates.length == 0) {
            return new ArrayList<>();
        }

        return Arrays.stream(candidates)
                .filter(candidate -> {
                    try {
                        // 检查主题精确匹配
                        if (StrUtil.isNotBlank(subject)) {
                            String candidateSubject = candidate.getSubject();
                            return subject.equals(candidateSubject);
                        } else {
                            // 如果没有主题条件，所有候选邮件都算匹配
                            return true;
                        }
                    } catch (Exception e) {
                        log.debug("处理候选邮件时出错: {}", e.getMessage());
                        return false;
                    }
                })
                .limit(2) // 最多取2个，如果超过1个就可以直接判断为非唯一匹配
                .toList();
    }

    /**
     * 根据所有条件过滤候选邮件（发送时间、主题、收件人）
     *
     * @param candidates     候选邮件数组
     * @param sendDate       发送时间（可为null）
     * @param subject        邮件主题（可为null）
     * @param receiveAddress 收件人地址（可为null）
     * @return 匹配的邮件列表
     * @author 杨海生
     * @since 2025-8-25
     */
    private List<Message> filterCandidatesByAllCriteria(Message[] candidates, Date sendDate, String subject, String receiveAddress) {
        if (candidates.length == 0) {
            return new ArrayList<>();
        }

        return Arrays.stream(candidates)
                .filter(candidate -> {
                    try {
                        // 检查发送时间匹配（允许一定的时间误差）
                        if (sendDate != null) {
                            Date candidateSentDate = candidate.getSentDate();
                            if (candidateSentDate != null) {
                                long timeDiff = Math.abs(candidateSentDate.getTime() - sendDate.getTime());
                                // 允许30秒误差：本方记录为发送成功时刻、服务器 Date 头为 SMTP 尝试开始时刻，
                                // 大附件投递时二者相差可达数秒；过小会误杀唯一匹配
                                if (timeDiff > 30_000L) {
                                    return false;
                                }
                            }
                        }

                        // 检查主题精确匹配
                        if (StrUtil.isNotBlank(subject)) {
                            String candidateSubject = candidate.getSubject();
                            if (!subject.equals(candidateSubject)) {
                                return false;
                            }
                        }

                        // 检查收件人匹配（如果有收件人信息）
                        if (StrUtil.isNotBlank(receiveAddress)) {
                            if (!matchesToAddress(candidate, receiveAddress)) {
                                return false;
                            }
                        }

                        return true;
                    } catch (Exception e) {
                        log.debug("处理候选邮件时出错: {}", e.getMessage());
                        return false;
                    }
                })
                .limit(2) // 最多取2个，如果超过1个就可以直接判断为非唯一匹配
                .toList();
    }
}
