package com.huake.erp.mail.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.google.common.collect.Lists;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.box.MailBoxCountVo;
import com.huake.erp.mail.vo.box.MailFolderCountVo;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 邮箱收件箱|发件箱统计
 *
 * @author xiaokang
 * @since 2024-04-10
 */
@Slf4j
@Service
public class MailFolderStatisticService {

    @Resource
    private IMailClientService mailClientService;

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    /**
     * 统计邮箱账号服务器收件发件箱数量
     *
     * @param orgId 组织id
     */
    public List<MailBoxCountVo> folderCountFromServer(Long orgId) {
        // 统计所有邮箱账号
        List<MailAccountVo> mailAccountVos = mailAccountInfoService.getAllOrgSyncAccount(orgId);
        // 过滤开启同步的邮箱账号
        return findFolderCountFromServer(mailAccountVos);
    }

    @NotNull
    public List<MailBoxCountVo> findFolderCountFromServer(List<MailAccountVo> mailAccountVos) {
        if (CollUtil.isEmpty(mailAccountVos)) {
            return new ArrayList<>();
        }
        List<MailBoxCountVo> mailBoxCountVos = new ArrayList<>();
        Map<Long, List<MailFolderCountVo>> folderCountFromServer = getFolderCountFromServer(mailAccountVos);
        for (MailAccountVo mailAccountVo : mailAccountVos) {
            List<MailFolderCountVo> mailFolderCountVos = folderCountFromServer.get(mailAccountVo.getAccountId());
            if (CollUtil.isEmpty(mailFolderCountVos)) {
                continue;
            }
            MailBoxCountVo mailBoxCountVo = BeanUtil.copyProperties(mailAccountVo, MailBoxCountVo.class);
            mailBoxCountVo.setFolderCountVos(mailFolderCountVos);
            mailBoxCountVos.add(mailBoxCountVo);
        }
        return mailBoxCountVos;
    }


    /**
     * 统计指定邮箱账号服务器收件发件箱数量
     *
     * @param accountId 账号ID
     */
    public MailBoxCountVo folderCountFromServerSingle(Long accountId) {
        // 统计所有邮箱账号
        MailAccountVo mailAccount = mailAccountInfoService.getAccountCacheById(accountId);
        List<MailBoxCountVo> boxCountVos = findFolderCountFromServer(Lists.newArrayList(mailAccount));
        if (CollUtil.isNotEmpty(boxCountVos)) {
            return boxCountVos.get(0);
        }
        return null;
    }

    public List<MailBoxCountVo> folderCountFromDb(Long orgId) {
        // 统计所有邮箱账号
        List<MailAccountVo> mailAccountVos = mailAccountInfoService.getAllOrgSyncAccount(orgId);
        return findFolderCountFromDb(mailAccountVos);
    }

    public MailBoxCountVo folderCountFromDbSingle(Long accountId) {
        // 统计所有邮箱账号
        MailAccountVo mailAccount = mailAccountInfoService.getAccountCacheById(accountId);
        List<MailBoxCountVo> boxCountVos = findFolderCountFromDb(Lists.newArrayList(mailAccount));
        if (CollUtil.isNotEmpty(boxCountVos)) {
            return boxCountVos.get(0);
        }
        return null;
    }

    /**
     * 统计指定邮箱账号数据库各文件夹数量
     *
     * @param mailAccountVos 邮箱账号列表
     * @return 邮箱账号的各文件夹数量列表
     */
    @NotNull
    private List<MailBoxCountVo> findFolderCountFromDb(List<MailAccountVo> mailAccountVos) {
        if (CollUtil.isEmpty(mailAccountVos)) {
            return new ArrayList<>();
        }
        List<MailBoxCountVo> mailBoxCountVos = new ArrayList<>();
        List<MailFolderCountVo> countFromDb = mailAccountInfoService.getMailFolderCountFromDb(mailAccountVos);
        Map<Long, List<MailFolderCountVo>> dbCountMap = countFromDb.stream().collect(Collectors.groupingBy(MailFolderCountVo::getAccountId));
        for (MailAccountVo mailAccountVo : mailAccountVos) {
            List<MailFolderCountVo> mailFolderCountVos = dbCountMap.get(mailAccountVo.getAccountId());
            if (CollUtil.isEmpty(mailFolderCountVos)) {
                continue;
            }
            MailBoxCountVo mailBoxCountVo = BeanUtil.copyProperties(mailAccountVo, MailBoxCountVo.class);
            mailBoxCountVo.setFolderCountVos(mailFolderCountVos);
            mailBoxCountVos.add(mailBoxCountVo);
        }
        return mailBoxCountVos;
    }


    /**
     * 从服务器获取邮箱账号的文件夹数量
     *
     * @param mailAccountVos 邮箱账号列表
     * @return 邮箱账号的文件夹数量映射，键为邮箱账号ID，值为文件夹数量列表
     */
    private Map<Long, List<MailFolderCountVo>> getFolderCountFromServer(List<MailAccountVo> mailAccountVos) {
        Map<Long, List<MailFolderCountVo>> mailFolderCountMap = new HashMap<>();
        for (MailAccountVo mailAccountVo : mailAccountVos) {
            MailAuthInfo authInfo;
            try {
                authInfo = mailClientService.convertAndCheckMail(mailAccountVo);
            } catch (Exception e) {
                continue;
            }
            List<MailFolderCountVo> boxCountVos = mailClientService.getMailBoxCount(authInfo);
            if (boxCountVos == null) {
                continue;
            }
            for (MailFolderCountVo folderCountVo : boxCountVos) {
                for (MailFolderInfo mailFolder : mailAccountVo.getAllMailFolders()) {
                    if (folderCountVo.getFolderFullName().equals(mailFolder.getFolderFullName())) {
                        folderCountVo.setFolderId(mailFolder.getFolderId());
                        break;
                    }
                }
            }
            mailFolderCountMap.put(mailAccountVo.getAccountId(), boxCountVos);
        }
        return mailFolderCountMap;
    }


    /**
     * 获取异常账户ID列表。该方法通过比较邮件箱的发送和接收数量，来识别那些在邮件发送或接收数量上存在异常的账户。
     * 具体比较是基于邮件服务器的统计和数据库中的记录进行的。
     *
     * @return List<Long> 包含异常账户ID的列表。如果不存在异常账户，则返回空列表。
     */
    public List<MailAccountVo> getTroubleAccount() {
        // 获取所有启用同步的邮箱账号
        return filterTroubleAccount(mailAccountInfoService.getAllEnableAndSyncAccount());
    }

    /**
     * 过滤异常账户
     *
     * @param allSyncAccounts 所有同步账户
     * @return 异常账户列表
     */
    @Nullable
    public List<MailAccountVo> filterTroubleAccount(List<MailAccountVo> allSyncAccounts) {
        if (CollUtil.isEmpty(allSyncAccounts)) {
            return Lists.newArrayList();
        }
        // 需要同步的邮箱账号 精确到每个账号的每个文件夹
        List<MailAccountVo> needSyncAccounts = Lists.newArrayList();
        // 获取服务器端各账号文件夹邮件数量
        Map<Long, List<MailFolderCountVo>> serverMailBoxCountMap = getFolderCountFromServer(allSyncAccounts);
        if (CollUtil.isEmpty(serverMailBoxCountMap)) {
            return needSyncAccounts;
        }

        // 获取数据库中各账号文件夹邮件数量
        List<MailFolderCountVo> countFromDb = mailAccountInfoService.getMailFolderCountFromDb(allSyncAccounts);
        if (CollUtil.isEmpty(countFromDb)) {
            return needSyncAccounts;
        }
        // 将数据库数据按账号ID和文件夹ID分组
        Map<Long, List<MailFolderCountVo>> dbCountMap = countFromDb.stream().collect(Collectors.groupingBy(MailFolderCountVo::getAccountId));

        // 比较服务器和数据库的数量差异
        for (MailAccountVo accountVo : allSyncAccounts) {
            Long accountId = accountVo.getAccountId();
            String accountNo = accountVo.getAccountNo();
            // 服务器端文件夹数量
            List<MailFolderCountVo> serverFolderCounts = serverMailBoxCountMap.get(accountId);
            // 数据库端文件夹数量
            List<MailFolderCountVo> accountDbCounts = dbCountMap.get(accountId);
            if (CollUtil.isEmpty(accountDbCounts) || CollUtil.isEmpty(serverFolderCounts)) {
                continue;
            }
            Map<String, MailFolderCountVo> dbFolderCountMap = accountDbCounts.stream().collect(Collectors.toMap(MailFolderCountVo::getFolderFullName, Function.identity()));
            Set<Long> syncFolderIds = new HashSet<>();
            Map<Long, Integer> syncFolderCountMap = new HashMap<>();

            for (MailFolderCountVo serverFolderCount : serverFolderCounts) {
                String folderFullName = serverFolderCount.getFolderFullName();
                MailFolderCountVo dbFolderCount = dbFolderCountMap.get(folderFullName);
                if (dbFolderCount == null) {
                    continue;
                }

                // 如果数据库邮件数量小于服务器邮件数量，标记为需要同步的文件夹
                if (dbFolderCount.getCount() < serverFolderCount.getCount()) {
                    syncFolderIds.add(dbFolderCount.getFolderId());
                    log.warn("巡检需要同步的邮箱账号 accountId = {}, accountNo = {}, folderName = {}, folderId = {}, dbCount = {}, serverCount = {}", accountId, accountNo, folderFullName,
                            dbFolderCount.getFolderId(), dbFolderCount.getCount(), serverFolderCount.getCount());
                    syncFolderCountMap.put(dbFolderCount.getFolderId(), serverFolderCount.getCount());
                }
            }
            // 需要同步的文件夹
            if (CollUtil.isNotEmpty(syncFolderIds)) {
                // 过滤出需要同步的文件夹
                List<MailFolderInfo> syncFolders = accountVo.getAllMailFolders().stream().filter(folder -> syncFolderIds.contains(folder.getFolderId())).collect(Collectors.toList());
                MailAccountVo mailAccountVo = BeanUtil.copyProperties(accountVo, MailAccountVo.class);
                for (MailFolderInfo syncFolder : syncFolders) {
                    syncFolder.setMailCount(syncFolderCountMap.get(syncFolder.getFolderId()));
                }
                mailAccountVo.setAllMailFolders(syncFolders);
                needSyncAccounts.add(mailAccountVo);
            }
        }
        return needSyncAccounts;
    }

    /**
     * 判断指定账号是否需要巡检
     *
     * @param accountId 账号id
     * @return 问题账户列表
     */
    public List<MailAccountVo> getTroubleAccountByAccountId(Long accountId) {
        MailAccountVo accountVo = mailAccountInfoService.getAccountCacheById(accountId);
        return filterTroubleAccount(Lists.newArrayList(accountVo));
    }

}

