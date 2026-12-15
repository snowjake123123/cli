package com.huake.erp.mail.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.dao.MailFolderInfoMapper;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.folder.FolderInfo;
import com.huake.erp.mail.folder.MailFolder;
import com.huake.erp.mail.folder.MailFolderHelper;
import com.huake.erp.mail.util.MailCacheUtil;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.folder.UpdateMailFolderVo;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.mail.MessagingException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * 邮件文件夹信息表(MailFolderInfo)表服务实现类
 *
 * @author sunxk
 * @since 2025-01-08
 */
@Slf4j
@Service
public class MailFolderInfoService extends ServiceImpl<MailFolderInfoMapper, MailFolderInfo> {


    @Resource
    private IMailClientService mailClientService;

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    @Resource
    private MailInfoService mailInfoService;

    @Resource
    private MailSendInfoService mailSendInfoService;

    @Resource
    private MailFolderInfoMapper mailFolderInfoMapper;
    @Resource
    private MailAccountCacheService mailAccountCacheService;


    /**
     * 根据邮箱账户ID查询文件夹列表
     *
     * @param accountId 邮箱账户ID
     * @return 文件夹列表
     */
    public List<MailFolderInfo> getFolderInfoByAccountId(Long accountId) {
        return mailFolderInfoMapper.getFolderInfoByAccountId(accountId);
    }


    /**
     * 更新文件夹同步信息
     *
     * @param folderId    文件夹ID
     * @param lastSyncUid 最后同步UID
     * @return 更新结果
     */
    public int updateSyncInfo(Long folderId, String lastSyncUid) {
        return mailFolderInfoMapper.updateSyncInfo(folderId, lastSyncUid);
    }


    /**
     * 更新文件夹同步信息
     *
     * @param tenantId     租户ID
     * @param accountId    邮箱账户ID
     * @param folderId     文件夹ID
     * @param lastSyncTime 最后同步时间
     */
    public void updateSyncTime(Long tenantId, Long accountId, Long folderId, Date lastSyncTime) {
        // 这里上锁, 防止重复同步 imap协议只支持文件夹按天搜索，这里同一文件夹一天内同步一次即可
        if (MailCacheUtil.tryUpdateFolderSyncTimeLock(tenantId, accountId, folderId)) {
            mailFolderInfoMapper.updateSyncTime(folderId, lastSyncTime);
        }
    }

    /**
     * 获取文件夹最后同步时间
     *
     * @param folderId 文件夹ID
     * @return 更新结果
     */
    public Long getLastSyncUid(Long folderId) {
        return mailFolderInfoMapper.getLastSyncUid(folderId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void initAccountFoldersSafety(MailAccountVo accountVo, List<MailAccountVo> initFailedAccounts) {
        try {
            initAccountFolders(accountVo);
        } catch (Exception e) {
            log.error("获取邮箱文件夹失败, 开始兜底文件夹, accountId: {}", accountVo.getAccountId(), e);
            if (e instanceof ServiceException se && se.getResultCode() == MailErrorCode.MAIL_FOLDER_NOT_FOUND) {
                List<FolderInfo> allFolders = new ArrayList<>();
                if (CharSequenceUtil.isNotBlank(accountVo.getInboxFolder())) {
                    FolderInfo inboxFolderInfo = new FolderInfo();
                    inboxFolderInfo.setFolderName(accountVo.getInboxFolder());
                    inboxFolderInfo.setFolderType(MailFolderBoxEnum.INBOX.getKey());
                    inboxFolderInfo.setFolderFullName(accountVo.getInboxFolder());
                    allFolders.add(inboxFolderInfo);
                }
                if (CharSequenceUtil.isNotBlank(accountVo.getJunkFolder())) {
                    FolderInfo junkFolderInfo = new FolderInfo();
                    junkFolderInfo.setFolderName(accountVo.getJunkFolder());
                    junkFolderInfo.setFolderType(MailFolderBoxEnum.JUNK.getKey());
                    junkFolderInfo.setFolderFullName(accountVo.getJunkFolder());
                    allFolders.add(junkFolderInfo);
                }
                if (CharSequenceUtil.isNotBlank(accountVo.getSendFolder())) {
                    FolderInfo sendFolderInfo = new FolderInfo();
                    sendFolderInfo.setFolderName(accountVo.getSendFolder());
                    sendFolderInfo.setFolderType(MailFolderBoxEnum.SEND.getKey());
                    sendFolderInfo.setFolderFullName(accountVo.getSendFolder());
                    allFolders.add(sendFolderInfo);
                }
                if (CollUtil.isEmpty(allFolders)) {
                    log.error("初始化邮箱账号文件夹失败, accountId: {} accountNo = {}", accountVo.getAccountId(), accountVo.getAccountNo(), e);
                    initFailedAccounts.add(accountVo);
                    return;
                }
                doSaveMailFolder(accountVo, allFolders);
                return;
            }
            log.error("初始化邮箱账号文件夹失败, accountId: {} accountNo = {}", accountVo.getAccountId(), accountVo.getAccountNo(), e);
            initFailedAccounts.add(accountVo);
        }
    }


    /**
     * 初始化邮箱账号的所有文件夹
     *
     * @param accountVo 邮箱账号信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void initAccountFolders(MailAccountVo accountVo) {
        log.info("开始初始化邮箱账号文件夹, accountId: {}, accountNo: {}", accountVo.getAccountId(), accountVo.getAccountNo());
        // 转换邮箱认证信息
        MailAuthInfo authInfo = mailClientService.convertAndCheckMail(accountVo);

        // 获取所有文件夹
        List<FolderInfo> allFolders;
        try {
            allFolders = new MailFolder().getAllFolderInfos(authInfo, null);
        } catch (MessagingException e) {
            throw new ServiceException(MailErrorCode.MAIL_FOLDER_NOT_FOUND);
        }

        if (CollUtil.isEmpty(allFolders)) {
            log.debug("未获取到邮箱文件夹, accountId: {}", accountVo.getAccountId());
            return;
        }
        doSaveMailFolder(accountVo, allFolders);
    }

    private void doSaveMailFolder(MailAccountVo accountVo, List<FolderInfo> allFolders) {
        if (CollUtil.isEmpty(allFolders)) {
            return;
        }
        Long orgId = accountVo.getOrgId();
        Long tenantId = accountVo.getTenantId();
        Long userId = accountVo.getUserId();
        Long accountId = accountVo.getAccountId();
        try {
            Date now = new Date();
            List<MailFolderInfo> existing = getFolderInfoByAccountId(accountId);
            Set<String> existingNames = existing.stream().map(MailFolderInfo::getFolderFullName).collect(Collectors.toSet());
            List<MailFolderInfo> folderInfoList = new ArrayList<>();
            for (FolderInfo folder : allFolders) {
                if (existingNames.contains(folder.getFolderFullName())) {
                    continue;
                }
                MailFolderInfo folderInfo = BeanUtil.copyProperties(folder, MailFolderInfo.class);
                folderInfo.setAccountId(accountId);
                folderInfo.setLastSyncTime(now);
                folderInfo.setFolderOrder(folder.getFolderOrder());
                // 正常状态
                folderInfo.setFolderStatus(EnableDisableEnum.ENABLE.getValue());
                folderInfo.setOrgId(orgId);
                folderInfo.setTenantId(tenantId);
                folderInfo.setCreateBy(userId);
                folderInfo.setCreateTime(now);
                folderInfo.setUpdateBy(accountVo.getUserId());
                folderInfo.setUpdateTime(now);
                folderInfo.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
                folderInfoList.add(folderInfo);
                // 已存在的文件夹，不处理
                existingNames.add(folder.getFolderFullName());
            }

            // 批量保存
            if (CollUtil.isNotEmpty(folderInfoList)) {
                baseMapper.batchInsert(folderInfoList);
                List<MailFolderInfo> persisted = getFolderInfoByAccountId(accountId);
                log.info("成功初始化邮箱文件夹, accountId: {}, accountNo = {}, folderCount: {}", accountId, accountVo.getAccountNo(), folderInfoList.size());
                accountVo.setAllMailFolders(persisted);
                // 收件箱加入监听
                persisted.stream().filter(folderInfo -> MailFolderBoxEnum.INBOX.getKey().equals(folderInfo.getFolderType())).findFirst()
                        .ifPresent(inboxFolderInfo -> MailFolderHelper.add(accountId, Sets.newHashSet(inboxFolderInfo)));
            } else {
                accountVo.setAllMailFolders(existing);
            }
            // 删掉缓存信息
            mailAccountCacheService.batchDeleteUserAccountCache(orgId, Sets.newHashSet(userId));
        } catch (Exception e) {
            log.error("初始化邮箱账号文件夹失败, accountId: {}", accountId, e);
            throw new ServiceException(MailErrorCode.MAIL_FOLDER_INIT_ERROR);
        }
    }


    /**
     * 更新邮箱账号的所有文件夹
     *
     * @param accountVo 邮箱账号信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateAccountFolders(MailAccountVo accountVo, SecurityUserInfo user) {
        log.info("开始更新邮箱账号文件夹, accountId: {}, accountNo: {}", accountVo.getAccountId(), accountVo.getAccountNo());
        Date now = new Date();
        List<FolderInfo> allFolders;
        // 转换邮箱认证信息
        MailAuthInfo authInfo = mailClientService.convertAndCheckMail(accountVo);
        // 查询已同步的文件夹
        List<MailFolderInfo> folderInfoList = getFolderInfoByAccountId(accountVo.getAccountId());
        try {
            // 获取所有文件夹
            allFolders = new MailFolder().getAllFolderInfos(authInfo, BeanUtil.copyToList(folderInfoList, FolderInfo.class));
        } catch (Exception e) {
            log.error("更新邮箱账号文件夹失败, accountId: {} accountNo: {}", accountVo.getAccountId(), accountVo.getAccountNo(), e);
            throw new ServiceException(MailErrorCode.MAIL_FOLDER_INIT_ERROR);
        }
        if (CollUtil.isEmpty(allFolders)) {
            log.info("未获取到邮箱文件夹, accountId: {}", accountVo.getAccountId());
            if (CollUtil.isNotEmpty(folderInfoList)) {
                log.info("更新邮箱文件夹状态, accountId: {}, accountNo: {}", accountVo.getAccountId(), accountVo.getAccountNo());
                for (MailFolderInfo mailFolderInfo : folderInfoList) {
                    mailFolderInfo.setFolderStatus(EnableDisableEnum.DISABLE.getValue());
                    mailFolderInfo.setUpdateBy(user.getUserId());
                    mailFolderInfo.setUpdateTime(now);
                }
                baseMapper.updateBatchById(folderInfoList);
            }
            return;
        }

        // 比较文件夹 判断哪些是新增的  哪些是已经删除的
        Map<String, FolderInfo> folderMap = allFolders.stream().collect(Collectors.toMap(FolderInfo::getFolderFullName,
                f -> f, (oldVal, newVal) -> newVal));
        Set<String> allFolderNames = allFolders.stream().map(FolderInfo::getFolderFullName).collect(Collectors.toSet());
        Set<String> dbFolderNames = folderInfoList.stream().map(MailFolderInfo::getFolderFullName).collect(Collectors.toSet());

        // 新增的文件夹
        Set<String> newFolderNames = allFolderNames.stream().filter(name -> !dbFolderNames.contains(name)).collect(Collectors.toSet());
        // 删除的文件夹
//        List<MailFolderInfo> deleteFolders = folderInfoList.stream().filter(v -> !allFolderNames.contains(v.getFolderFullName())).collect(Collectors.toList());

        // 处理新增的文件夹信息
        Set<MailFolderInfo> newFolderInfoList = new HashSet<>();
        Map<String, Long> dbFolderMap = folderInfoList.stream().collect(Collectors.toMap(MailFolderInfo::getFolderFullName, MailFolderInfo::getFolderId));
        for (String folderFullName : newFolderNames) {
            try {
                FolderInfo folder = folderMap.get(folderFullName);
                if (folder == null) {
                    continue;
                }
                if (dbFolderNames.contains(folderFullName)) {
                    continue;
                }
                MailFolderInfo folderInfo = BeanUtil.copyProperties(folder, MailFolderInfo.class);
                folderInfo.setAccountId(accountVo.getAccountId());
                folderInfo.setLastSyncTime(new Date());
                // 正常状态
                folderInfo.setFolderStatus(EnableDisableEnum.ENABLE.getValue());
                folderInfo.setOrgId(user.getOrgId());
                folderInfo.setTenantId(user.getTenantId());
                folderInfo.setCreateBy(user.getUserId());
                folderInfo.setCreateTime(now);
                folderInfo.setUpdateBy(user.getUserId());
                folderInfo.setUpdateTime(now);
                folderInfo.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());

                dbFolderMap.put(folderFullName, folderInfo.getFolderId());
                newFolderInfoList.add(folderInfo);
            } catch (Exception e) {
                log.error("处理文件夹信息失败, folder: {}, accountId: {}, accountNo: {}", folderFullName, accountVo.getAccountId(), accountVo.getAccountNo(), e);
                throw new ServiceException(MailErrorCode.MAIL_FOLDER_INIT_ERROR);
            }
        }

        // 批量保存
        if (CollUtil.isNotEmpty(newFolderInfoList)) {
            baseMapper.batchInsert(newFolderInfoList);
            MailFolderHelper.add(accountVo.getAccountId(), newFolderInfoList);
            log.info("成功新增邮箱文件夹, accountId: {}, accountNo = {}, folderCount: {}", accountVo.getAccountId(), accountVo.getAccountNo(), newFolderInfoList.size());
        }
//        if (CollUtil.isNotEmpty(deleteFolders)) {
//            Set<Long> deleteFolderIds = deleteFolders.stream().map(MailFolderInfo::getFolderId).collect(Collectors.toSet());
//            baseMapper.deleteByIds(deleteFolderIds);
//            MailFolderHelper.removeFolder(accountVo.getAccountId(), deleteFolderIds);
//            log.info("成功删除邮箱文件夹, accountId: {}, accountNo = {}, folderCount: {}", accountVo.getAccountId(), accountVo.getAccountNo(), deleteFolders.size());
//        }
    }

    /**
     * 已创建的邮箱账号，初始化账号文件夹 同时删除账号缓存key
     */
    @Transactional(rollbackFor = Exception.class)
    public List<MailAccountVo> initMailFolder(List<Long> accountIds) {
        log.info("开始初始化邮箱文件夹, accountIds: {}", accountIds);
        List<MailAccountVo> mailAccountVos;
        if (CollUtil.isNotEmpty(accountIds)) {
            mailAccountVos = mailAccountInfoService.getAccountByAccountIds(accountIds);
        } else {
            mailAccountVos = mailAccountInfoService.getAllAccount();
        }
        if (CollUtil.isEmpty(mailAccountVos)) {
            log.error("初始化邮箱文件夹失败, accountIds: {}", accountIds);
            return new ArrayList<>();
        }
        // 账号文件夹只需要初始化一次
        SecurityUserInfo user = SecurityUtil.getUser();
        ExecutorService executorService = Executors.newCachedThreadPool();

        mailAccountVos.forEach(mailAccountVo -> {
            Long accountId = mailAccountVo.getAccountId();
            boolean locked = MailCacheUtil.tryInitAccountLock(mailAccountVo.getTenantId(), mailAccountVo.getOrgId(), accountId, NumberConstants.TWO_HUNDRED);
            if (!locked) {
                return;
            }
            executorService.submit(() -> {
                List<UpdateMailFolderVo> updateMailFolderVos = new ArrayList<>();
                List<MailAccountVo> initFailedAccounts = new ArrayList<>();
                List<MailFolderInfo> updateUidFolders = new ArrayList<>();
                try {
                    HuakeSecurityContextHolder.setContext(user);
                    List<MailFolderInfo> exists = getFolderInfoByAccountId(accountId);
                    if (CollUtil.isNotEmpty(exists)) {
                        updateAccountFolders(mailAccountVo, user);
                    } else {
                        initAccountFoldersSafety(mailAccountVo, initFailedAccounts);
                    }
                    UpdateMailFolderVo folderMaxUid = mailInfoService.getFolderMaxUid(accountId);
                    List<MailFolderInfo> allMailFolders = mailAccountVo.getAllMailFolders();
                    if (CollUtil.isEmpty(allMailFolders)) {
                        allMailFolders = exists;
                    }
                    UpdateMailFolderVo updateMailFolderVo = new UpdateMailFolderVo();
                    Long inboxFolderId = null;
                    Long junkFolderId = null;
                    Long sendFolderId = null;

                    for (MailFolderInfo mailFolder : allMailFolders) {
                        if (MailFolderBoxEnum.INBOX.getKey().equals(mailFolder.getFolderType())) {
                            inboxFolderId = mailFolder.getFolderId();
                        } else if (MailFolderBoxEnum.JUNK.getKey().equals(mailFolder.getFolderType())) {
                            junkFolderId = mailFolder.getFolderId();
                        } else if (MailFolderBoxEnum.SEND.getKey().equals(mailFolder.getFolderType())) {
                            sendFolderId = mailFolder.getFolderId();
                        }

                        mailFolder.setFolderId(mailFolder.getFolderId());
                        if (folderMaxUid != null) {
                            if (MailFolderBoxEnum.INBOX.getKey().equals(mailFolder.getFolderType())) {
                                mailFolder.setLastSyncUid(folderMaxUid.getInboxMaxUid() == null ? NumberConstants.LONG_MINUS_ONE : folderMaxUid.getInboxMaxUid());
                            } else if (MailFolderBoxEnum.JUNK.getKey().equals(mailFolder.getFolderType())) {
                                mailFolder.setLastSyncUid(folderMaxUid.getJunkMaxUid() == null ? NumberConstants.LONG_MINUS_ONE : folderMaxUid.getJunkMaxUid());
                            } else if (MailFolderBoxEnum.SEND.getKey().equals(mailFolder.getFolderType())) {
                                mailFolder.setLastSyncUid(folderMaxUid.getSendMaxUid() == null ? NumberConstants.LONG_MINUS_ONE : folderMaxUid.getSendMaxUid());
                            }
                            updateUidFolders.add(mailFolder);
                        }
                    }
                    if (ObjectUtil.hasNull(inboxFolderId, junkFolderId, sendFolderId)) {
                        log.error("initMailFolder, accountId: {}, accountNo: {}, inboxFolderId: {}, junkFolderId: {}, sendFolderId: {}",
                                accountId, mailAccountVo.getAccountNo(), inboxFolderId, junkFolderId, sendFolderId);
                    }
                    updateMailFolderVo.setAccountId(accountId);
                    updateMailFolderVo.setInboxFolderId(inboxFolderId);
                    updateMailFolderVo.setJunkFolderId(junkFolderId);
                    updateMailFolderVo.setSendFolderId(sendFolderId);
                    updateMailFolderVos.add(updateMailFolderVo);
                    mailSendInfoService.updateMailFolderId(Lists.newArrayList(updateMailFolderVo));

                    if (CollUtil.isNotEmpty(updateUidFolders)) {
                        baseMapper.updateLastSyncUid(updateUidFolders);
                    }
                    if (CollUtil.isNotEmpty(updateMailFolderVos)) {
                        mailInfoService.updateMailFolderId(updateMailFolderVos);
                    }
                    if (CollUtil.isNotEmpty(initFailedAccounts)) {
                        log.error("initMailFolder init failed accounts: {}", JSONUtil.toJsonStr(initFailedAccounts));
                    }
                    log.info("initMailFolder init success, accountId: {}, accountNo: {}", accountId, mailAccountVo.getAccountNo());
                } catch (Exception e) {
                    log.error("initMailFolder error account = {}", JSONUtil.toJsonStr(mailAccountVo));
                } finally {
                    try {
                        MailCacheUtil.releaseInitAccountLock(mailAccountVo.getTenantId(), mailAccountVo.getOrgId(), accountId);
                    } catch (Exception ignored) {
                    }
                    HuakeSecurityContextHolder.clearContext();
                }
            });
        });
        // 删除邮箱账号缓存
        RedisUtil.delByPattern(":ma:", RedisUtil.LikeType.ALL);
        return null;
    }

    /**
     * 根据账号ID物理删除文件夹
     * @param accountId 账号ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteByAccountId(Long accountId) {
        baseMapper.delete(new LambdaQueryWrapper<MailFolderInfo>()
                .eq(MailFolderInfo::getAccountId, accountId));
    }
}
