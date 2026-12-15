package com.huake.erp.mail.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.huake.erp.business.api.feign.RemoteCrmMailRelationService;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.api.feign.RemoteSysFileRelatedService;
import com.huake.erp.file.api.feign.RemoteSysFileService;
import com.huake.erp.mail.api.dto.CountByReceivedNumDto;
import com.huake.erp.mail.api.dto.CountByReplyNumDto;
import com.huake.erp.mail.api.dto.EmailArchiveMailDto;
import com.huake.erp.mail.api.dto.MailNumDto;
import com.huake.erp.mail.api.dto.MailResponseRateDto;
import com.huake.erp.mail.api.dto.MyMailsDto;
import com.huake.erp.mail.api.dto.ReceiveMailCountDto;
import com.huake.erp.mail.api.enums.MailAccountTypeEnum;
import com.huake.erp.mail.api.vo.CountByReceivedNumVo;
import com.huake.erp.mail.api.vo.MailResponseRateVo;
import com.huake.erp.mail.api.vo.ReceiveMailCountVo;
import com.huake.erp.mail.dao.MailAccountInfoMapper;
import com.huake.erp.mail.dao.MailInfoMapper;
import com.huake.erp.mail.dao.MailSingleShowTaskMapper;
import com.huake.erp.mail.entity.MailAccountInfo;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.error.MailErrorCode;
import com.huake.erp.mail.event.MailListenerWatchManager;
import com.huake.erp.mail.folder.MailFolderHelper;
import com.huake.erp.mail.pool.MailConnectionPoolManager;
import com.huake.erp.mail.vo.MailAccountSortVo;
import com.huake.erp.mail.vo.account.MailAccountOverviewVo;
import com.huake.erp.mail.vo.account.MailAccountReqVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.account.MailFolderUnReadCountVo;
import com.huake.erp.mail.vo.account.MailUserAccountOverviewVo;
import com.huake.erp.mail.vo.box.MailFolderCountVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.MailCachePrefix;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.security.api.feign.RemoteSecurityUserInfoService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.api.feign.RemoteSysParamSettingService;
import com.huake.erp.user.api.feign.RemoteSysRoleDataPermissionService;
import com.huake.erp.user.entity.SysUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * 邮箱信息配置表(MailAccountInfo)表服务实现类
 *
 * @author sunxk
 * @since 2022-12-01
 */
@Slf4j
@Service
public class MailAccountInfoService extends ServiceImpl<MailAccountInfoMapper, MailAccountInfo> {

    private static final String ACCOUNT_ENABLE_LOCK_PREFIX = "mail:account:enable:";
    private static final int ACCOUNT_ENABLE_LOCK_LEASE_SECONDS = 60;

    @Resource
    @Lazy
    private MailAccountInfoService selfService;

    @Resource
    private MailAccountCacheService mailAccountCacheService;
    @Resource
    private MailAccountSettingService mailAccountSettingService;

    @Resource
    private MailSyncTaskService mailSyncTaskService;

    @Resource
    private MailAccountInfoMapper mailAccountInfoMapper;

    @Resource
    private MailInfoService mailInfoService;

    @Resource
    private MailReceiveClueService mailReceiveClueService;

    @Resource
    private HuakePasswordEncoder passwordEncoder;

    @Resource
    private RemoteSecurityUserInfoService remoteSecurityUserInfoService;

    @Resource
    private RemoteSysRoleDataPermissionService roleDataPermissionService;

    @Resource
    @Lazy
    private RemoteSysParamSettingService remoteSysParamSettingService;

    @Resource
    private MailFolderInfoService mailFolderInfoService;

    @Resource
    private MailInfoMapper receiveInfoMapper;

    @Resource
    private MailChainService mailChainService;
    @Resource
    private MailReceiveSeenRecordService mailReceiveSeenRecordService;
    @Resource
    private MailSendLogService mailSendLogService;
    @Resource
    private MailSendTraceService mailSendTraceService;
    @Resource
    private MailTimedRecordService mailTimedRecordService;
    @Resource
    private MailSignService mailSignService;
    @Resource
    private MailTemplateService mailTemplateService;
    @Resource
    private MailContentService mailContentService;
    @Resource
    private MailContactsService mailContactsService;
    @Resource
    private RemoteCrmMailRelationService remoteCrmMailRelationService;
    @Resource
    private RemoteSysFileService remoteSysFileService;
    @Resource
    private RemoteSysFileRelatedService remoteSysFileRelatedService;
    @Resource
    private MailMergerService mailMergerService;
    @Resource
    private MailReceiveDispenseService mailReceiveDispenseService;

    @Resource
    private MailConnectionPoolManager mailConnectionPoolManager;

    @Resource
    private MailSingleShowTaskMapper mailSingleShowTaskMapper;

    @Resource
    private MailSingleShowMutationGuard mailSingleShowMutationGuard;

    @Resource
    @Lazy
    private MailListenerWatchManager mailListenerWatchManager;

    /**
     * 通过ID查询单条数据
     *
     * @param accountId 主键
     * @return 实例对象
     */
    public BaseResult<MailAccountVo> queryDetailById(Long accountId) {
        MailAccountVo accountVo = getAccountById(accountId);
        if (ObjectUtil.isNotNull(accountVo) && (CharSequenceUtil.isNotBlank(accountVo.getAccountPass()))) {
            try {
                accountVo.setAccountPass(passwordEncoder.decode(accountVo.getAccountPass()));
            } catch (Exception e) {
                log.error("decode mail account error", e);
            }
        }
        return BaseResult.ofSuccess(accountVo);
    }


    /**
     * 查询mailAccount
     *
     * @param accountId 邮箱账号id
     * @return #{@link MailAccountVo}
     */
    public MailAccountVo getAccountById(Long accountId) {
        MailAccountVo mailAccount = mailAccountInfoMapper.queryById(accountId);
        if (null == mailAccount) {
            throw new ServiceException(MailErrorCode.MAIL_ACCOUNT_NO_EXIST);
        }
        return mailAccount;
    }

    /**
     * 从redis缓存加载mailAccount
     *
     * @param accountId 邮箱账号id
     * @return #{@link MailAccountVo}
     */
    public MailAccountVo getAccountCacheById(Long accountId) {
        MailAccountVo mailAccount = mailAccountCacheService.getMailAccountCache(accountId);
        if (Objects.nonNull(mailAccount)) {
            return mailAccount;
        }
        return getAccountById(accountId);
    }


    /**
     * 批量查询邮箱账号
     *
     * @param accountIds 邮箱账号ids
     * @return #{@link MailAccountVo}
     */
    public List<MailAccountVo> getAccountByAccountIds(Collection<Long> accountIds) {
        if (CollUtil.isEmpty(accountIds)) {
            return Lists.newArrayList();
        }
        return mailAccountInfoMapper.queryByAccountIds(accountIds);
    }


    /**
     * 查询所有租户的启用且开启同步的邮箱账号
     *
     * @return #{@link MailAccountVo}
     */
    public List<MailAccountVo> getAllEnableAndSyncAccount() {
        return mailAccountInfoMapper.getAllEnableAndSyncAccount();
    }


    /**
     * 查询所有租户开启同步的邮箱账号
     *
     * @return #{@link MailAccountVo}
     */
    public List<MailAccountVo> getAllSyncAccount() {
        return mailAccountInfoMapper.getAllSyncAccount();
    }

    /**
     * 根据accountId查询单个同步账号
     *
     * @param accountId 邮箱账号ID
     * @return #{@link MailAccountVo}
     */
    public MailAccountVo getSyncAccountById(Long accountId) {
        return mailAccountInfoMapper.getSyncAccountById(accountId);
    }

    /**
     * 根据accountIds查询所有租户的启用邮箱账号
     *
     * @return #{@link MailAccountVo}
     */
    public List<MailAccountVo> getAllEnableAccountByAccountIds(List<Long> accountIds) {
        return mailAccountInfoMapper.getAllEnableAccountByAccountIds(accountIds);
    }

    /**
     * 查询组织全部的邮箱账号
     *
     * @param orgId 组织id 可为空 为空查所有组织的
     * @return #{@link MailAccountVo}
     */
    public List<MailAccountVo> getAllOrgSyncAccount(Long orgId) {
        return mailAccountInfoMapper.getAllOrgSyncAccount(orgId);
    }


    /**
     * 查询所有的非虚拟邮箱账号 慎用（会查询已删除和未删除的邮箱账号）
     *
     * @return #{@link MailAccountVo}
     */
    public List<MailAccountVo> getAllAccount() {
        return mailAccountInfoMapper.getAllAccount();
    }


    /**
     * 查询组织下所有未删除的邮箱账号
     *
     * @return #{@link MailAccountVo}
     */
    public List<MailAccountVo> getAllAccountByOrgId(Long orgId) {
        return mailAccountInfoMapper.getAllAccountByOrgId(orgId);
    }

    /**
     * 查询组织下非虚拟账号的所有未删除的邮箱账号
     *
     * @return #{@link MailAccountVo}
     */
    public List<MailAccountVo> getAllNonVirtualAccountByOrgId(Long orgId) {
        return mailAccountInfoMapper.getAllNonVirtualAccountByOrgId(orgId);
    }


    /**
     * 分页查询
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    public BaseResult<Page<MailAccountVo>> getPage(MailAccountReqVo reqVo) {
        int pageNum = reqVo.getPageNum();
        int pageSize = reqVo.getPageSize();
        Page<MailAccountVo> page = new Page<>(pageNum, pageSize);
        if (Objects.isNull(reqVo.getOrgId())) {
            reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        }
        return BaseResult.ofSuccess(mailAccountInfoMapper.getPage(page, reqVo));
    }

    /**
     * 查询当前登录人的所有邮箱概览信息
     * 一、常用文件夹统计
     * 待处理邮件数：包含收件箱、自定义文件夹、线索邮件、分发邮件中的待处理邮件总数
     * 未读邮件数：包含收件箱、垃圾箱、自定义文件夹、分发邮件中的未读邮件总数（不包括线索邮件）
     * 重要邮件数：统计除“已删除”文件夹外所有邮件中的重要邮件总数
     * 线索邮件数：线索邮件中的未读邮件总数
     * 二、邮箱账号统计
     * 待处理：收件箱和自定义文件夹中未删除的待处理邮件数
     * 收件箱：收件箱中的未读邮件数
     * 草稿箱：草稿邮件数量
     * 已发送：发送失败的邮件数量
     * 已删除：已删除邮件数量
     * 关联邮件：分发邮件数量
     * 垃圾邮件：垃圾箱中的未读邮件数
     * 自定义文件夹：各自定义文件夹的未读邮件数
     *
     * @return #{@link MailAccountOverviewVo}
     */
    @SuppressWarnings("unchecked")
    public MailUserAccountOverviewVo getMyAccountOverview() {
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        List<MailAccountVo> accountVos = getUserAllMailAccount(userInfo);
        MailUserAccountOverviewVo accountOverviewVo = new MailUserAccountOverviewVo();
        if (CollUtil.isEmpty(accountVos)) {
            return withOutOverview(userInfo);
        }
        // 填充别名
        accountVos.forEach(v -> v.getAllMailFolders().forEach(MailFolderInfo::fillAliasName));

        Set<Long> accountIds = accountVos.stream().map(MailAccountVo::getAccountId).collect(Collectors.toSet());
        List<MailAccountOverviewVo> overviewVos = BeanUtil.copyToList(accountVos, MailAccountOverviewVo.class);
        List<MailAccountOverviewVo> overview = receiveInfoMapper.getMyAccountOverview(userInfo.getOrgId(), accountIds, userInfo.getUserId());
        // 重要邮件数
        accountOverviewVo.setRedFlagNum(overview.stream().mapToInt(MailAccountOverviewVo::getRedFlagNum).sum());
        // 查询邮箱账号各文件夹未读邮件数
        List<MailFolderUnReadCountVo> unReadOverviews = receiveInfoMapper.getUnReadCountByAccountIds(accountIds);
        Map<Long, MailFolderUnReadCountVo> unReadMap = unReadOverviews.stream().collect(Collectors.toMap(MailFolderUnReadCountVo::getFolderId, Function.identity()));
        Map<Long, MailAccountOverviewVo> overviewMap =
                overview.stream().collect(Collectors.toMap(MailAccountOverviewVo::getAccountId, Function.identity()));


        accountOverviewVo.setUnDealNum(overview.stream().mapToInt(MailAccountOverviewVo::getUnDealNum).sum());
        for (MailAccountOverviewVo vo : overviewVos) {
            if (overviewMap.containsKey(vo.getAccountId())) {
                CopyOptions copyOptions = new CopyOptions();
                copyOptions.ignoreNullValue();
                copyOptions.setIgnoreProperties(MailAccountOverviewVo::getAllMailFolders);
                BeanUtil.copyProperties(overviewMap.get(vo.getAccountId()), vo, copyOptions);
            }
            // 填充文件夹未读邮件数
            vo.getAllMailFolders().forEach(folder -> folder.setUnReadNum(unReadMap.getOrDefault(folder.getFolderId(), new MailFolderUnReadCountVo()).getUnReadNum()));
        }
        // 排序
        accountOverviewVo.setAccountOverviews(overviewVos.stream().sorted(Comparator.comparingInt(MailAccountOverviewVo::getSortOrder)).collect(Collectors.toList()));
        int unReadNum = unReadOverviews.stream().mapToInt(MailFolderUnReadCountVo::getUnReadNum).sum();
        int dispenseUnReadNum = overviewVos.stream().mapToInt(MailAccountOverviewVo::getDispenseUnReadNum).sum();
        // 填充用户收件箱未读邮件数=收件箱未读+分发邮件未读
        accountOverviewVo.setUnReadNum(unReadNum + dispenseUnReadNum);
        accountOverviewVo.setClueNum(mailReceiveClueService.getUserClueMailUnReadNum(userInfo.getUserId()));
        return accountOverviewVo;
    }


    /**
     * 无邮箱账号时的默认返回值
     *
     * @param userInfo 用户信息
     * @return 邮箱账号总览-用户视角
     */
    private MailUserAccountOverviewVo withOutOverview(SecurityUserInfo userInfo) {
        // 无邮箱时 只查询线索未读数
        List<MailAccountOverviewVo> accountOverview = receiveInfoMapper.getWithOutAccountOverview(userInfo.getOrgId(), userInfo.getUserId());
        MailUserAccountOverviewVo accountOverviewVo = new MailUserAccountOverviewVo();
        if (Objects.nonNull(accountOverview)) {
            accountOverviewVo.setUnDealNum(accountOverview.get(0).getUnDealNum());
            accountOverviewVo.setRedFlagNum(accountOverview.get(0).getRedFlagNum());
        }
        accountOverviewVo.setUnReadNum(getClueNum());
        return accountOverviewVo;
    }


    /**
     * 查询当前登录人-线索未读数
     *
     * @return 线索数
     */
    public Integer getClueNum() {
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        return mailReceiveClueService.getUserClueMailUnReadNum(userInfo.getUserId());
    }


    /**
     * 统计各邮箱账号邮件收发件数量
     *
     * @return #{@link MailFolderCountVo}
     */
    public List<MailFolderCountVo> getMailFolderCountFromDb(List<MailAccountVo> allSyncAccounts) {
        if (CollUtil.isEmpty(allSyncAccounts)) {
            return new ArrayList<>();
        }
        return receiveInfoMapper.getMailBoxCount(allSyncAccounts);
    }


    /**
     * 查询当前登录组织的所有邮箱账号
     *
     * @return #{@link MailAccountVo}
     */
    public List<MailAccountVo> getUserAllMailAccount(SecurityUserInfo user) {
        String mailAccountKey = MailCachePrefix.buildMailAccountKey(user.getTenantId(), user.getOrgId(), user.getUserId());
        // 优先查询redis
        List<MailAccountVo> mailAccountCache = RedisUtil.hashGetValues(mailAccountKey);
        if (CollUtil.isEmpty(mailAccountCache)) {
            mailAccountCache = mailAccountCacheService.reloadUserAllAccountCache(user);
        }
        return mailAccountCache;
    }

    /**
     * 查询当前组织的垃圾邮件开关是否开启
     *
     * @param orgId 组织id
     * @return 不可拾取天数
     */
    public Boolean judgeReceiveJunkMail(Long orgId) {
        BaseResult<Boolean> baseResult = remoteSysParamSettingService.getBooleanValue(SysParamKeyEnum.MAIL_JUNK_RECEIVE, orgId);
        if (!baseResult.isSuccess() || baseResult.getData() == null) {
            log.error("judgeReceiveJunkMail error, orgId: {}, baseResult: {}", orgId, JSONUtil.toJsonStr(baseResult));
            return false;
        }
        return baseResult.getData();
    }


    /**
     * 新增邮箱账号
     *
     * @param mailAccountInfo 邮箱账号信息
     * @return 邮箱账号信息
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<MailAccountVo> insertAccount(MailAccountVo mailAccountInfo) {
        BaseResult<MailAccountVo> inserted = insert(mailAccountInfo);
        if (inserted.isSuccess() && mailAccountInfo.getTestPassed()) {
            // 初始化邮箱账号的所有文件夹
            MailAccountVo accountVo = inserted.getData();
            mailSyncTaskService.syncAllFolderMails(accountVo);
        }
        return inserted;
    }

    /**
     * 新增邮箱账号
     *
     * @param mailAccountInfo 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<MailAccountVo> insert(MailAccountVo mailAccountInfo) {
        log.info("mail account insert start, accountInfo: {}", JSONUtil.toJsonStr(mailAccountInfo));
        // 校验邮箱账号是否存在
        boolean accountUnique = checkAccountUnique(mailAccountInfo);
        if (!accountUnique) {
            return BaseResult.ofFail(MailErrorCode.MAIL_ACCOUNT_EXIST);
        }
        if (isEnabled(mailAccountInfo.getAccountStatus())) {
            return withEnabledAccountLocks(Collections.singletonList(mailAccountInfo), () -> {
                if (hasGlobalEnabledAccountConflict(Collections.singletonList(mailAccountInfo))) {
                    return BaseResult.ofFail(MailErrorCode.MAIL_ACCOUNT_ENABLED_IN_OTHER_ORG);
                }
                return doInsert(mailAccountInfo);
            });
        }
        return doInsert(mailAccountInfo);
    }

    private BaseResult<MailAccountVo> doInsert(MailAccountVo mailAccountInfo) {
        RecordTimeUtil.task("新建邮箱账号计时统计");
        RecordTimeUtil.start("insert");
        SecurityUserInfo user = SecurityUtil.getUser();
        Long orgId = user.getOrgId();
        mailAccountInfo.setOrgId(orgId);
        if (!judgeReceiveJunkMail(orgId)) {
            mailAccountInfo.setJunkSwitch(false);
        }
        // 如果是无分管人类型 则设置为默认-999
        if (mailAccountInfo.getUserId() == null) {
            mailAccountInfo.setUserId(CommonConstants.SYSTEM_REDUNDANCY);
        }
        // 邮箱账号密码加密 只有修改密码后才会重新加密
        mailAccountInfo.setAccountPass(passwordEncoder.encode(mailAccountInfo.getAccountPass()));
        mailAccountInfoMapper.insert(mailAccountInfo);
        RecordTimeUtil.stop();
        RecordTimeUtil.start("batchDeleteUserAccountCache and initMailAccountSetting");
        // 初始化限制建档邮箱信息
        mailAccountSettingService.initMailAccountSetting(mailAccountInfo);
        RecordTimeUtil.stop();
        Long accountId = mailAccountInfo.getAccountId();
        MailAccountVo accountVo = getAccountById(accountId);
        // 非仅保存时 初始化邮件同步任务
        if (mailAccountInfo.getTestPassed()) {
            // 初始化邮箱账号的所有文件夹
            RecordTimeUtil.start("initAccountFolders");
            mailFolderInfoService.initAccountFolders(accountVo);
            RecordTimeUtil.stop();
        }
        // 删掉缓存信息
        mailAccountCacheService.batchDeleteUserAccountCache(orgId, Sets.newHashSet(mailAccountInfo.getUserId()));
        RecordTimeUtil.printAndClear();
        return BaseResult.ofSuccess(accountVo);
    }


    /**
     * 编辑邮箱账号
     *
     * @param mailAccountInfo 实例对象
     * @return 实例对象
     */
    @SuppressWarnings("unchecked")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> update(MailAccountVo mailAccountInfo) {
        log.info("mail account update start, accountInfo: {}", JSONUtil.toJsonStr(mailAccountInfo));
        Long accountId = mailAccountInfo.getAccountId();
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        MailAccountInfo account = lockActiveAccount(accountId, currentUser.getTenantId(), currentUser.getOrgId());
        if (account == null) {
            return BaseResult.ofFail(MailErrorCode.MAIL_ACCOUNT_NO_EXIST);
        }
        if (isSendConfigurationChanged(account, mailAccountInfo)) {
            assertNoNonTerminalSingleShowTask(account);
        }
        // 校验邮箱账号是否存在
        boolean accountUnique = checkAccountUnique(mailAccountInfo);
        if (!accountUnique) {
            return BaseResult.ofFail(MailErrorCode.MAIL_ACCOUNT_EXIST);
        }
        if (isEnabled(mailAccountInfo.getAccountStatus())) {
            return withEnabledAccountLocks(Collections.singletonList(mailAccountInfo), () -> {
                if (hasGlobalEnabledAccountConflict(Collections.singletonList(mailAccountInfo))) {
                    return BaseResult.ofFail(MailErrorCode.MAIL_ACCOUNT_ENABLED_IN_OTHER_ORG);
                }
                return doUpdate(account, mailAccountInfo);
            });
        }
        return doUpdate(account, mailAccountInfo);
    }

    private BaseResult<Integer> doUpdate(MailAccountInfo account, MailAccountVo mailAccountInfo) {
        Boolean junkSwitch = account.getJunkSwitch();
        boolean enablingServerSync = Boolean.FALSE.equals(account.getServerSyncSwitch())
                && Boolean.TRUE.equals(mailAccountInfo.getServerSyncSwitch());
        if (!judgeReceiveJunkMail(account.getOrgId())) {
            mailAccountInfo.setJunkSwitch(false);
        }
        // 如果是无分管人类型 则设置为默认-999
        if (mailAccountInfo.getUserId() == null) {
            mailAccountInfo.setUserId(CommonConstants.SYSTEM_REDUNDANCY);
        }
        Set<Long> userIds = Sets.newHashSet(account.getUserId(), mailAccountInfo.getUserId());
        CopyOptions copyOptions = CopyOptions.create().setIgnoreProperties(
                MailAccountInfo::getCreateTime,
                MailAccountInfo::getUpdateTime,
                MailAccountInfo::getAuthFailDays,
                MailAccountInfo::getLastAuthFailDate,
                MailAccountInfo::getLastAuthFailReason,
                MailAccountInfo::getLastAuthSuccessDate
        );
        BeanUtil.copyProperties(mailAccountInfo, account, copyOptions);
        // 邮箱账号密码加密
        account.setAccountPass(passwordEncoder.encode(mailAccountInfo.getAccountPass()));
        if (enablingServerSync) {
            account.setAuthFailDays(0);
            account.setLastAuthFailDate(null);
            account.setLastAuthFailReason(null);
        }
        mailAccountInfoMapper.updateById(account);
        if (enablingServerSync) {
            mailAccountInfoMapper.clearAuthFailureState(account.getAccountId());
        }

        // 测试通过
        MailAccountVo accountVo = getAccountById(account.getAccountId());
        if (mailAccountInfo.getTestPassed()) {
            // 原来是关的，现在打开之后需要重新同步垃圾箱邮件
            if (Boolean.FALSE.equals(junkSwitch) && Boolean.TRUE.equals(account.getJunkSwitch())) {
                MailFolderInfo junkFolder = accountVo.findJunkFolderThrow();
                if (Objects.nonNull(junkFolder)) {
                    mailSyncTaskService.syncSpecFolderMails(accountVo, Lists.newArrayList(junkFolder));
                }
            }
            // 更新账号文件夹
            mailFolderInfoService.updateAccountFolders(accountVo, SecurityUtil.getUser());
        }
        // 删除修改前后修改后分管人邮箱账号缓存
        mailAccountCacheService.batchDeleteUserAccountCache(account.getOrgId(), userIds);
        return BaseResult.ofSuccess();
    }


    /**
     * 校验邮箱账号是否存在 不同组织下邮箱账号可能会重复
     *
     * @param mailAccountInfo 邮箱账号
     * @return true or false
     */
    private boolean checkAccountUnique(MailAccountInfo mailAccountInfo) {
        // 校验同组织下 是否存在同名部门
        SecurityUserInfo user = SecurityUtil.getUser();
        String accountNo = mailAccountInfo.getAccountNo();
        LambdaQueryWrapper<MailAccountInfo> qw = new LambdaQueryWrapper<>();
        qw.eq(MailAccountInfo::getAccountNo, accountNo);
        qw.eq(MailAccountInfo::getOrgId, user.getOrgId());
        qw.eq(MailAccountInfo::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        if (Objects.nonNull(mailAccountInfo.getAccountId())) {
            qw.ne(MailAccountInfo::getAccountId, mailAccountInfo.getAccountId());
        }
        Long count = baseMapper.selectCount(qw);
        if (count > 0) {
            log.error("邮箱账号已存在" + accountNo);
            return false;
        }
        return true;
    }

    private boolean isEnabled(Integer accountStatus) {
        return Objects.equals(EnableDisableEnum.ENABLE.getValue(), accountStatus);
    }

    /**
     * 检查邮箱在全平台是否已被其他启用账号占用。
     * 调用方必须在对应邮箱的分布式锁内执行本方法。
     */
    boolean hasGlobalEnabledAccountConflict(Collection<? extends MailAccountInfo> accounts) {
        if (CollUtil.isEmpty(accounts)) {
            return false;
        }
        Map<String, List<MailAccountInfo>> accountsByNo = accounts.stream()
                .filter(Objects::nonNull)
                .filter(account -> CharSequenceUtil.isNotBlank(account.getAccountNo()))
                .map(account -> (MailAccountInfo) account)
                .collect(Collectors.groupingBy(account -> normalizeAccountNo(account.getAccountNo())));
        if (accountsByNo.values().stream().anyMatch(accountList -> accountList.size() > 1)) {
            return true;
        }
        if (accountsByNo.isEmpty()) {
            return false;
        }
        List<MailAccountInfo> enabledAccounts = mailAccountInfoMapper
                .selectEnabledAccountForUpdateByAccountNos(accountsByNo.keySet());
        return enabledAccounts.stream().anyMatch(enabledAccount -> accountsByNo
                .getOrDefault(normalizeAccountNo(enabledAccount.getAccountNo()), Collections.emptyList())
                .stream()
                .anyMatch(account -> !Objects.equals(account.getAccountId(), enabledAccount.getAccountId())));
    }

    private <T> T withEnabledAccountLocks(Collection<? extends MailAccountInfo> accounts, Supplier<T> action) {
        List<String> lockKeys = accounts.stream()
                .filter(Objects::nonNull)
                .map(MailAccountInfo::getAccountNo)
                .filter(CharSequenceUtil::isNotBlank)
                .map(this::normalizeAccountNo)
                .distinct()
                .sorted()
                .map(accountNo -> ACCOUNT_ENABLE_LOCK_PREFIX + accountNo)
                .collect(Collectors.toList());
        List<String> acquiredLockKeys = new ArrayList<>(lockKeys.size());
        try {
            for (String lockKey : lockKeys) {
                RedissonUtil.lock(lockKey, ACCOUNT_ENABLE_LOCK_LEASE_SECONDS);
                acquiredLockKeys.add(lockKey);
            }
            return action.get();
        } finally {
            for (int i = acquiredLockKeys.size() - 1; i >= 0; i--) {
                RedissonUtil.unlock(acquiredLockKeys.get(i));
            }
        }
    }

    private String normalizeAccountNo(String accountNo) {
        return accountNo.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * 通过主键删除数据
     *
     * @param accountIds 主键
     */
    @InterceptorIgnore(tenantLine = "true")
    @Transactional(rollbackFor = Exception.class)
    public void deleteByIdsNoTenant(List<Long> accountIds) {
        List<Long> cleanupIds = mailSingleShowMutationGuard.lockDeletedAccountsForCleanup(accountIds);
        if (CollUtil.isEmpty(cleanupIds)) {
            return;
        }
        selfService.cleanAccountRelatedData(cleanupIds, Collections.emptyList());
    }

    /**
     * 通过主键删除数据（两阶段删除）
     * 第一阶段：快速删除账号和缓存（用户立即感知）
     * 第二阶段：清理关联数据（耗时操作）
     *
     * @param accountIds 主键
     * @return 是否成功
     */
    public BaseResult<Integer> deleteByIds(List<Long> accountIds) {
        if (CollUtil.isEmpty(accountIds)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }

        List<MailAccountVo> accountVos = getAccountByAccountIds(accountIds);
        // 第一阶段：快速删除账号和缓存
        int deleted = selfService.quickDeleteAccounts(accountIds);

        // 第二阶段：清理关联数据
        selfService.cleanAccountRelatedData(accountIds, accountVos);

        return BaseResult.ofSuccess(deleted);
    }

    /**
     * 第一阶段：快速删除账号和缓存
     * 先删除账号和缓存，让用户立即感知账号已删除
     *
     * @param accountIds 账号ID列表
     * @return 删除的账号数量
     */
    @Transactional(rollbackFor = Exception.class)
    public int quickDeleteAccounts(List<Long> accountIds) {
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        List<Long> lockedAccountIds = lockOwnedActiveAccountIds(accountIds, currentUser, true);
        List<MailAccountVo> accountVos = getAccountByAccountIds(lockedAccountIds);
        Long orgId = currentUser.getOrgId();

        // 1. 删除用户账号缓存
        Set<Long> userIds = accountVos.stream().map(MailAccountVo::getUserId).collect(Collectors.toSet());
        if (CollUtil.isNotEmpty(userIds)) {
            mailAccountCacheService.batchDeleteUserAccountCache(orgId, userIds);
        }

        // 2. 逻辑删除账号信息
        int deleted = baseMapper.deleteByIds(lockedAccountIds);

        // 3. 删除账号缓存
        mailAccountCacheService.batchDeleteAccountCache(accountVos);

        log.info("第一阶段完成：已删除 {} 个账号及缓存", deleted);
        return deleted;
    }

    public MailAccountInfo lockActiveAccount(Long accountId, Long tenantId, Long orgId) {
        return mailAccountInfoMapper.selectActiveByIdForUpdate(accountId, tenantId, orgId);
    }

    List<Long> lockOwnedActiveAccountIds(Collection<Long> accountIds, SecurityUserInfo currentUser,
                                         boolean checkActiveTasks) {
        if (CollUtil.isEmpty(accountIds) || accountIds.stream().anyMatch(Objects::isNull)) {
            throw new ServiceException(MailErrorCode.MAIL_ACCOUNT_NO_EXIST);
        }
        List<Long> lockedAccountIds = accountIds.stream().distinct().sorted().collect(Collectors.toList());
        for (Long accountId : lockedAccountIds) {
            MailAccountInfo account = lockActiveAccount(accountId, currentUser.getTenantId(), currentUser.getOrgId());
            if (account == null || !Objects.equals(account.getTenantId(), currentUser.getTenantId())
                    || !Objects.equals(account.getOrgId(), currentUser.getOrgId())) {
                throw new ServiceException(MailErrorCode.MAIL_ACCOUNT_NO_EXIST);
            }
            if (checkActiveTasks) {
                assertNoNonTerminalSingleShowTask(account);
            }
        }
        return lockedAccountIds;
    }

    private void assertNoNonTerminalSingleShowTask(MailAccountInfo account) {
        if (CollUtil.isNotEmpty(mailSingleShowTaskMapper.selectNonTerminalTaskIdsByAccountIdForUpdate(
                account.getTenantId(), account.getOrgId(), account.getAccountId()))) {
            throw new ServiceException(MailErrorCode.MASS_SINGLE_SHOW_ACCOUNT_BUSY);
        }
    }

    private boolean isSendConfigurationChanged(MailAccountInfo current, MailAccountVo updated) {
        boolean passwordChanged;
        try {
            passwordChanged = !Objects.equals(passwordEncoder.decode(current.getAccountPass()),
                    updated.getAccountPass());
        } catch (Exception e) {
            passwordChanged = true;
        }
        return passwordChanged
                || !Objects.equals(current.getAccountNo(), updated.getAccountNo())
                || !Objects.equals(current.getBrandId(), updated.getBrandId())
                || !Objects.equals(current.getAccountType(), updated.getAccountType())
                || !Objects.equals(current.getNeedAuth(), updated.getNeedAuth())
                || !Objects.equals(current.getSmtpName(), updated.getSmtpName())
                || !Objects.equals(current.getSmtpPass(), updated.getSmtpPass())
                || (!Objects.equals(current.getAccountStatus(), updated.getAccountStatus())
                && Objects.equals(EnableDisableEnum.DISABLE.getValue(), updated.getAccountStatus()))
                || (!Objects.equals(current.getServerSyncSwitch(), updated.getServerSyncSwitch())
                && Boolean.FALSE.equals(updated.getServerSyncSwitch()));
    }

    /**
     * 第二阶段：清理账号关联数据
     * 清理邮件、附件、设置等关联数据
     *
     * @param accountIds 账号ID列表
     * @param accountVos
     */
    @Transactional
    public void cleanAccountRelatedData(List<Long> accountIds, List<MailAccountVo> accountVos) {
        log.info("第二阶段开始：清理 {} 个账号的关联数据", accountIds.size());
        Map<Long, MailAccountVo> accountVoMap = accountVos.stream().collect(Collectors.toMap(MailAccountVo::getAccountId, Function.identity()));
        for (Long accountId : accountIds) {
            try {
                // 1. 识别需要保留的邮件 (被线索、分发、归并引用的邮件)
                Set<Long> keepMailIds = new HashSet<>();
                keepMailIds.addAll(mailReceiveClueService.selectReferencedMailIds(accountId));
                keepMailIds.addAll(mailReceiveDispenseService.selectReferencedMailIds(accountId));
                keepMailIds.addAll(mailMergerService.selectReferencedMailIds(accountId));

                // 2. 获取账号下所有的邮件ID (包括逻辑删除的)
                List<Long> allMailIds = mailInfoService.selectMailIdsByAccountId(accountId);

                // 3. 计算需要删除的邮件ID集合
                List<Long> deleteMailIds = allMailIds.stream()
                        .filter(id -> !keepMailIds.contains(id))
                        .distinct()
                        .collect(Collectors.toList());

                // 4. 批量物理删除邮件及其关联数据
                if (CollUtil.isNotEmpty(deleteMailIds)) {
                    List<List<Long>> batches = Lists.partition(deleteMailIds, 500);
                    for (List<Long> batch : batches) {
                        mailChainService.deleteByMailIds(batch);
                        mailReceiveSeenRecordService.deleteByMailIds(batch);
                        mailSendLogService.deleteByMailIds(batch);
                        mailSendTraceService.deleteByMailIds(batch);
                        mailMergerService.deleteByMailIds(batch);
                        mailContactsService.physicsDelMailsByMailIds(batch);
                        mailContentService.physicsDelMailsByMailIds(batch);
                        remoteSysFileRelatedService.deleteFileRelatedByObjIds(batch);
                        remoteCrmMailRelationService.deleteByMailIds(batch);
                        mailInfoService.physicsMailsByMailIds(batch);
                    }
                }

                // 5. 删除账号级关联数据
                mailFolderInfoService.deleteByAccountId(accountId);
                mailAccountSettingService.deleteByAccountId(accountId);
                MailAccountVo accountVo = accountVoMap.get(accountId);
                if (Objects.nonNull(accountVo)) {
                    mailAccountSettingService.deleteRestrictCreateArchivesMail(accountVo.getAccountNo(), accountVo.getOrgId());
                }
                mailTimedRecordService.deleteByAccountId(accountId);
                mailSignService.deleteByAccountId(accountId);
                mailTemplateService.deleteByAccountId(accountId);

                // 6. 移除监听文件夹和连接
                MailFolderHelper.removeAccount(accountId);
                mailListenerWatchManager.removeListener(accountId);
                mailConnectionPoolManager.clearPool(accountId);

                // 7. 删除账号关联的其他信息
                mailReceiveClueService.deleteByAccountId(accountId);
                mailReceiveDispenseService.deleteByAccountId(accountId);

                log.info("账号 {} 关联数据清理完成", accountId);
            } catch (Exception e) {
                log.error("清理账号 {} 关联数据失败", accountId, e);
            }
        }

        log.info("第二阶段完成：所有账号关联数据清理完成");
    }

    /**
     * 根据分管人id获取分管人设置的邮箱账号信息
     *
     * @param userId 分管人id
     * @return 账号信息
     */
    public List<MailAccountInfo> getMailAccountByUserId(Long userId) {
        return getMailAccountByUserIds(Sets.newHashSet(userId), SecurityUtil.getUser().getOrgId());
    }

    /**
     * 查询用户指定类型邮箱账号信息
     *
     * @param userId      分管人id
     * @param accountType 邮箱类型
     * @return 账号信息
     */
    public MailAccountInfo getUserMailAccountByType(Long userId, Integer accountType) {
        List<MailAccountInfo> mailAccountInfos = getMailAccountByUserId(userId);
        return mailAccountInfos.stream().filter(v -> accountType.equals(v.getAccountType())).findFirst().orElse(null);
    }

    /**
     * 根据分管人id获取分管人设置的邮箱账号信息
     *
     * @param userIds 分管人id
     * @return 账号信息
     */
    public List<MailAccountInfo> getMailAccountByUserIds(Set<Long> userIds, Long orgId) {
        if (CollUtil.isEmpty(userIds)) {
            return Lists.newArrayList();
        }

        LambdaQueryWrapper<MailAccountInfo> lambdaQueryWrapper = new LambdaQueryWrapper<MailAccountInfo>()
                .eq(MailAccountInfo::getOrgId, orgId)
                .eq(MailAccountInfo::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                .ne(MailAccountInfo::getAccountType, MailAccountTypeEnum.VIRTUAL.getKey())
                .in(MailAccountInfo::getUserId, userIds)
                .orderByAsc(MailAccountInfo::getAccountType);
        return list(lambdaQueryWrapper);
    }


    /**
     * 是否可以分配指定的邮箱类型给某个分管人
     *
     * @param accountType  邮箱类型
     * @param targetUserId 分管人id
     * @param accountId    邮箱账号id
     * @return true or false
     */
    public BaseResult<Boolean> canAddMail(Integer accountType, Long targetUserId, Long accountId) {
        List<MailAccountInfo> mailAccountInfos = getMailAccountByUserId(targetUserId);
        if (CollUtil.isEmpty(mailAccountInfos)) {
            return BaseResult.ofSuccess(true);
        }
        if (Objects.nonNull(accountId)) {
            mailAccountInfos = mailAccountInfos.stream().filter(v -> !v.getAccountId().equals(accountId)).toList();
        }
        Map<Integer, List<MailAccountInfo>> typeMap =
                mailAccountInfos.stream().collect(Collectors.groupingBy(MailAccountInfo::getAccountType));
        return BaseResult.ofSuccess(!typeMap.containsKey(accountType));
    }


    /**
     * 查询当前登录人的所有邮箱账号的最小同步频率 时间单位：分钟
     *
     * @return 查询结果
     */
    public Integer getReceiveFrequency() {
        List<MailAccountInfo> accountInfos = getMailAccountByUserId(SecurityUtil.getUser().getUserId());
        if (CollUtil.isEmpty(accountInfos)) {
            return -1;
        }
        accountInfos = accountInfos.stream().filter(account -> Objects.nonNull(account.getReceiveFrequency())).toList();
        if (CollUtil.isEmpty(accountInfos)) {
            return -1;
        }
        Optional<MailAccountInfo> accountInfo =
                accountInfos.stream().min(Comparator.comparing(MailAccountInfo::getReceiveFrequency));
        return accountInfo.isPresent() ? accountInfos.get(0).getReceiveFrequency() : -1;
    }


    /**
     * 查询某邮箱品牌的所有邮箱账号
     *
     * @param brandId 品牌id
     * @return #{@link MailAccountInfo}
     */
    public List<MailAccountVo> getAccountByBrandId(Long brandId) {
        LambdaQueryWrapper<MailAccountInfo> queryWrapper = new LambdaQueryWrapper<MailAccountInfo>()
                .eq(MailAccountInfo::getBrandId, brandId)
                .eq(MailAccountInfo::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        List<MailAccountInfo> mailAccountInfos = baseMapper.selectList(queryWrapper);
        Set<Long> accountIds = mailAccountInfos.stream().map(MailAccountInfo::getAccountId).collect(Collectors.toSet());
        return getAccountByAccountIds(accountIds);
    }


    /**
     * 根据邮箱品牌ID列表查询品牌对应的邮箱账户信息总数
     *
     * @param brandIds 邮箱品牌ID列表
     * @return 邮箱账户信息总数
     */
    public long selectByMailBrandIds(List<Long> brandIds) {
        LambdaQueryWrapper<MailAccountInfo> queryWrapper = new LambdaQueryWrapper<MailAccountInfo>()
                .in(MailAccountInfo::getBrandId, brandIds)
                .eq(MailAccountInfo::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey());
        return baseMapper.selectCount(queryWrapper);
    }

    /**
     * 启用禁用切换
     *
     * @param ids 邮箱id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> toggleActivation(Integer state, List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.OPERATE_IS_EMPTY_INVALID);
        }
        SecurityUserInfo currentUser = SecurityUtil.getUser();
        boolean disabling = Objects.equals(EnableDisableEnum.DISABLE.getValue(), state);
        List<Long> lockedAccountIds = lockOwnedActiveAccountIds(ids, currentUser, disabling);
        List<MailAccountVo> accountVos = getAccountByAccountIds(lockedAccountIds);
        if (CollUtil.isEmpty(accountVos)) {
            return BaseResult.ofFail(MailErrorCode.MAIL_ACCOUNT_NO_EXIST);
        }
        if (isEnabled(state)) {
            return withEnabledAccountLocks(accountVos, () -> {
                if (hasGlobalEnabledAccountConflict(accountVos)) {
                    return BaseResult.ofFail(MailErrorCode.MAIL_ACCOUNT_ENABLED_IN_OTHER_ORG);
                }
                return doToggleActivation(state, lockedAccountIds, accountVos, currentUser.getOrgId());
            });
        }
        return doToggleActivation(state, lockedAccountIds, accountVos, currentUser.getOrgId());
    }

    private BaseResult<Integer> doToggleActivation(Integer state, List<Long> lockedAccountIds,
                                                    List<MailAccountVo> accountVos, Long orgId) {
        Set<Long> userIds = accountVos.stream().map(MailAccountVo::getUserId).collect(Collectors.toSet());
        mailAccountCacheService.batchDeleteUserAccountCache(orgId, userIds);
        update(new LambdaUpdateWrapper<MailAccountInfo>()
                .set(MailAccountInfo::getAccountStatus, state)
                .in(MailAccountInfo::getAccountId, lockedAccountIds));
        return BaseResult.ofSuccess();
    }

    public List<SecurityUserInfo> dealMailAccountUser(List<MailAccountVo> mailAccountVos) {
        List<SecurityUserInfo> securityUserInfos = Lists.newArrayList();
        if (CollUtil.isEmpty(mailAccountVos)) {
            return securityUserInfos;
        }
        // 1、过滤没有分管人的账号
        Set<MailAccountVo> virtualUserAccounts = mailAccountVos.stream().filter(vo -> CommonConstants.SYSTEM_REDUNDANCY.equals(vo.getUserId())).collect(Collectors.toSet());
        List<SecurityUserInfo> virtualUserInfos = Lists.newArrayList();
        if (CollUtil.isNotEmpty(virtualUserAccounts)) {
            for (MailAccountVo mailAccountVo : virtualUserAccounts) {
                // 没有分管人的虚拟一个用户ID为-999
                SecurityUserInfo virtualUser = new SecurityUserInfo();
                virtualUser.setUserId(mailAccountVo.getUserId());
                virtualUser.setOrgId(mailAccountVo.getOrgId());
                virtualUser.setTenantId(mailAccountVo.getTenantId());
                virtualUserInfos.add(virtualUser);
            }
        }
        // 2、查询没有分管人的邮箱账号 并将虚拟用户添加到所有用户中
        Set<Long> userIds = mailAccountVos.stream().map(MailAccountVo::getUserId).collect(Collectors.toSet());
        securityUserInfos.addAll(remoteSecurityUserInfoService.getSecurityUserByUserIds(userIds).getData());
        // 3、虚拟用户添加到所有用户中
        securityUserInfos.addAll(virtualUserInfos);
        return securityUserInfos;
    }


    public List<MailAccountInfo> loadMailAccountInfoByEmails(List<String> emailList) {
        if (CollUtil.isEmpty(emailList)) {
            return new ArrayList<>();
        }
        return mailAccountInfoMapper.loadMailAccountInfoByEmails(emailList);
    }

    /**
     * 查询我管辖范围内的邮箱账号
     *
     * @return 邮箱账号
     */
    public List<MailAccountInfo> getAuthAccount(Set<Long> userIds, Long orgId) {
        if (CollUtil.isNotEmpty(userIds)) {
            return getMailAccountByUserIds(userIds, orgId);
        }
        return Lists.newArrayList();
    }


    /**
     * 初始化用户虚拟邮箱账号
     */
    @Transactional(rollbackFor = Exception.class)
    public void initUserVirtualMailAccount(SysUser sysUser) {
        MailAccountInfo mailAccountInfo = new MailAccountInfo();
        // 这里 accountId和userId 相同
        mailAccountInfo.setAccountId(sysUser.getUserId());
        mailAccountInfo.setUserId(sysUser.getUserId());
        mailAccountInfo.setOrgId(sysUser.getOrgId());
        mailAccountInfo.setTenantId(sysUser.getTenantId());
        mailAccountInfo.setAccountType(MailAccountTypeEnum.VIRTUAL.getKey());
        mailAccountInfo.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        mailAccountInfo.setAccountStatus(EnableDisableEnum.ENABLE.getValue());
        saveOrUpdate(mailAccountInfo);
    }

    /**
     * 初始化用户虚拟邮箱账号
     */
    @Transactional(rollbackFor = Exception.class)
    public void initUserVirtualMailAccountNoTenant(SysUser sysUser) {
        Date now = new Date();
        // 查询该用户的虚拟邮箱是否已存在（account_type = -1）
        MailAccountInfo existAccount = baseMapper.queryVirtualAccountByUserId(sysUser.getUserId());

        if (existAccount != null) {
            // 虚拟邮箱已存在，更新信息
            existAccount.setAccountId(existAccount.getAccountId());
            existAccount.setOrgId(sysUser.getOrgId());
            existAccount.setTenantId(sysUser.getTenantId());
            existAccount.setAccountStatus(EnableDisableEnum.ENABLE.getValue());
            existAccount.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            existAccount.setUpdateTime(now);
            existAccount.setUpdateBy(sysUser.getUserId());
            baseMapper.updateById(existAccount);
            log.info("更新用户虚拟邮箱，userId: {}, accountId: {}, tenantId: {}", sysUser.getUserId(), existAccount.getAccountId(), sysUser.getTenantId());
        } else {
            // 虚拟邮箱不存在，新增（accountId = userId）
            MailAccountInfo mailAccountInfo = new MailAccountInfo();
            mailAccountInfo.setAccountId(sysUser.getUserId());
            mailAccountInfo.setUserId(sysUser.getUserId());
            mailAccountInfo.setOrgId(sysUser.getOrgId());
            mailAccountInfo.setTenantId(sysUser.getTenantId());
            mailAccountInfo.setAccountType(MailAccountTypeEnum.VIRTUAL.getKey());
            mailAccountInfo.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            mailAccountInfo.setAccountStatus(EnableDisableEnum.ENABLE.getValue());
            mailAccountInfo.setCreateTime(now);
            mailAccountInfo.setCreateBy(sysUser.getUserId());
            baseMapper.batchInsertPartColumn(Lists.newArrayList(mailAccountInfo));
            log.info("创建用户虚拟邮箱，userId: {}, tenantId: {}", sysUser.getUserId(), sysUser.getTenantId());
        }
    }

    /**
     * 邮箱账号排序
     *
     * @param sortVos 排序信息
     * @return 是否成功
     */
    public Boolean sortAccount(List<MailAccountSortVo> sortVos) {
        if (CollUtil.isEmpty(sortVos)) {
            return false;
        }
        List<Long> accountIds = sortVos.stream().map(MailAccountSortVo::getAccountId).collect(Collectors.toList());
        List<MailAccountVo> accountVos = getAccountByAccountIds(accountIds);
        if (CollUtil.isEmpty(accountVos)) {
            return false;
        }
        boolean b = baseMapper.sortAccount(sortVos) > 0;
        if (b) {
            // 删除修改前后修改后分管人邮箱账号缓存
            Set<Long> userIds = accountVos.stream().map(MailAccountVo::getUserId).collect(Collectors.toSet());
            mailAccountCacheService.batchDeleteUserAccountCache(accountVos.get(0).getOrgId(), userIds);
        }
        return b;
    }


    /**
     * 关闭组织的垃圾邮件开关
     *
     * @param orgId 组织id
     */
    @Transactional(rollbackFor = Exception.class)
    public void closeJunkSwitch(Long orgId) {
        baseMapper.closeJunkSwitch(orgId);
        List<MailAccountVo> accountVos = getAllNonVirtualAccountByOrgId(orgId);
        Set<Long> userIds = accountVos.stream().map(MailAccountVo::getUserId).filter(Objects::nonNull).collect(Collectors.toSet());
        mailAccountCacheService.batchDeleteUserAccountCache(orgId, userIds);
    }

    /**
     * 获取账号邮件地址列表
     *
     * @param reqDto 请求参数
     * @return 邮件地址列表
     */
    public List<String> getAccountMailList(EmailArchiveMailDto reqDto) {
        return baseMapper.getAccountMailList(reqDto);
    }

    /**
     * 获取我的邮件数量
     *
     * @param reqDto 请求参数
     * @return 邮件数量
     */
    public Integer getMyMails(MyMailsDto reqDto) {
        return receiveInfoMapper.getMyMails(reqDto);
    }

    /**
     * 获取待处理邮件数量
     *
     * @param reqDto 请求参数
     * @return 待处理邮件数量
     */
    public Integer getMailNum(MailNumDto reqDto) {
        log.info("获取待处理邮件数量，用户ID：{}", reqDto.getUserId());
        List<MailAccountInfo> accountVos = getMailAccountByUserIds(Sets.newHashSet(reqDto.getUserId()), reqDto.getOrgId());
        if (CollUtil.isEmpty(accountVos)) {
            log.warn("用户 {} 没有邮箱账号", reqDto.getUserId());
            return 0;
        }
        Set<Long> accountIds = accountVos.stream().map(MailAccountInfo::getAccountId).collect(Collectors.toSet());
        reqDto.setAccountIds(accountIds);
        return receiveInfoMapper.getMailNum(reqDto);
    }

    /**
     * 收件邮件统计
     *
     * @param reqDto 请求参数
     * @return 收件邮件统计结果
     */
    public List<ReceiveMailCountVo> receiveMailCount(ReceiveMailCountDto reqDto) {
        log.info("收件邮件统计，参数：{}", JSON.toJSONString(reqDto));
        List<ReceiveMailCountVo> receiveMailCountVos = receiveInfoMapper.receiveMailCount(reqDto);
        log.info("收件邮件统计结果：{}", JSON.toJSONString(receiveMailCountVos));
        return receiveMailCountVos;
    }

    /**
     * 收件数量统计
     *
     * @param reqDto 请求参数
     * @return 收件数量统计结果
     */
    public List<CountByReceivedNumVo> countByReceivedNum(CountByReceivedNumDto reqDto) {
        return receiveInfoMapper.countByReceivedNum(reqDto);
    }

    /**
     * 邮件回复率统计
     *
     * @param reqDto 请求参数
     * @return 邮件回复率统计结果
     */
    public List<MailResponseRateVo> mailResponseRate(MailResponseRateDto reqDto) {
        return receiveInfoMapper.mailResponseRate(reqDto);
    }

    /**
     * 回复数量统计
     *
     * @param reqDto 请求参数
     * @return 回复数量统计结果
     */
    public List<DownListVo> countByReplyNum(CountByReplyNumDto reqDto) {
        return receiveInfoMapper.countByReplyNum(reqDto);
    }

    public List<Long> getAccountIdsByUserId(Long userId) {
        if (userId == null) {
            return Collections.emptyList();
        }
        List<Object> accountIds = baseMapper.selectObjs(
                new LambdaQueryWrapper<MailAccountInfo>()
                        .select(MailAccountInfo::getAccountId)
                        .eq(MailAccountInfo::getUserId, userId)
                        .ne(MailAccountInfo::getAccountType, MailAccountTypeEnum.VIRTUAL.getKey())
                        .eq(MailAccountInfo::getAccountStatus, EnableDisableEnum.ENABLE.getValue())
        );

        if (CollUtil.isEmpty(accountIds)) {
            return Collections.emptyList();
        }

        return accountIds.stream()
                .filter(Objects::nonNull)
                .map(Long.class::cast)
                .distinct()
                .collect(Collectors.toList());
    }

    public void updateAccountSupportWatch(Set<Long> notSupportWatchAccountIds) {
        if (CollUtil.isEmpty(notSupportWatchAccountIds)) {
            return;
        }
        baseMapper.updateAccountSupportWatch(notSupportWatchAccountIds);
    }


    public List<MailAccountInfo> listAll() {
        return mailAccountInfoMapper.listAll();
    }

    /**
     * 查询所有逻辑已删除的邮箱账号ID
     *
     * @return 账号ID列表
     */
    public List<Long> listDeletedAccountIds() {
        return mailAccountInfoMapper.selectDeletedAccountIds();
    }

    /**
     * 查询我权限范围的人员分管的邮箱账号
     *
     * @return #{@link List<MailAccountInfo>}
     */
    public List<MailAccountInfo> getAuthScopeUserAccount() {
        // 查询我的授权范围用户ID
        BaseResult<Set<Long>> baseResult = roleDataPermissionService.getCurrentUserAuthScopeUserIds();
        if (!baseResult.isSuccess()) {
            return new ArrayList<>();
        }
        Set<Long> userIds = baseResult.getData();
        SecurityUserInfo user = SecurityUtil.getUser();
        // 查询我的授权范围内所有分管人邮箱账号
        return getAuthAccount(userIds, user.getOrgId());
    }

}
