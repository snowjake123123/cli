package com.huake.erp.user.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.mail.MailAccount;
import cn.hutool.extra.mail.MailUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.common.config.ExternalMailConfig;
import com.huake.erp.common.config.NotifyMailAccount;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.contants.SecCacheKey;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHStrUtil;
import com.huake.erp.common.tools.util.RedisKeyCacheUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.i18n.util.business.SysI18nParamUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.AdminConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.ClientTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.PvEnum;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.model.base.model.SysTenant;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.UserErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.event.AccountPasswordChangedEvent;
import com.huake.erp.user.dao.SysAccountMapper;
import com.huake.erp.user.dao.SysTenantMapper;
import com.huake.erp.user.entity.SysAccount;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.AccountSourceEnum;
import com.huake.erp.user.enums.LangEnum;
import com.huake.erp.user.event.AccountSyncEvent;
import com.huake.erp.user.vo.req.BizFileReqVo;
import com.huake.erp.user.vo.req.SysAccountChangePwdVo;
import com.huake.erp.user.vo.req.SysAccountReqVo;
import com.huake.erp.user.vo.req.SysAccountUpsertVo;
import com.huake.erp.user.vo.req.SysRegisterVo;
import com.huake.erp.user.vo.req.SysUserForgetPwdVo;
import com.huake.erp.user.vo.req.UserEmployeeSyncDTO;
import com.huake.erp.user.vo.resp.SysAccountRespVo;
import com.huake.erp.user.vo.resp.SysAccountUserRespVo;
import com.huake.erp.user.vo.resp.SysTenantOrgVo;
import com.huake.erp.user.vo.resp.SysUserAvatarVo;
import com.huake.erp.user.vo.resp.SysUserElectronicSignatureVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.fory.util.StringUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import com.huake.erp.common.tools.util.ClientTypeUtil;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 系统账号
 *
 * @author xiaokang
 * @since 2024-08-19
 */
@Slf4j
@Service
public class SysAccountService extends ServiceImpl<SysAccountMapper, SysAccount> {

    @Resource
    private SysFileService sysFileService;
    @Resource
    private SysUserSignatureService userSignatureService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private HuakePasswordEncoder passwordEncoder;
    @Resource
    private ExternalMailConfig systemMailConfig;
    @Resource
    private SysTenantMapper sysTenantMapper;
    @Resource
    private ThreadPoolTaskExecutor executor;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private SysOrganizationService organizationService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private ApplicationEventPublisher applicationEventPublisher;

    private static final String USER_FORGET_PWD_CODE = RedisKeyCacheUtil.PREFIX + "user_forget_pwd_code:";

    /** 退出登录提示中的端 */
    private static final String CLIENT_PC = "PC";

    private static final String CLIENT_APP = "APP";


    public SysAccount getByPhone(String accountPhone) {
        return baseMapper.getByPhone(accountPhone);
    }

    public SysAccount getByEmail(String accountEmail) {
        return baseMapper.getByEmail(accountEmail);
    }

    public SysAccount getByPhoneOrEmail(String accountPhone, String accountEmail) {
        return baseMapper.getByPhoneOrEmail(accountPhone, accountEmail);
    }

    public SysAccount getByUserNameNoTenant(String userName, Integer accountSource) {
        return baseMapper.getByUserNameNoTenant(userName, accountSource);
    }

    public Long getCountByPhoneOrEmailOrCard(String accountPhone, String accountEmail, String idCardNumber) {
        return baseMapper.getCountByPhoneOrEmailOrCard(accountPhone, accountEmail, idCardNumber);
    }

    public SysAccount getByKeyword(String keyword, Long orgId) {
        SysAccount byKeyword = baseMapper.getByKeyword(keyword);
        if (Objects.isNull(byKeyword)) {
            return null;
        }
        sysUserService.verifyAccountUnique(byKeyword.getAccountId(), orgId);
        return byKeyword;
    }

    public SysAccount getByKeyword(String keyword) {
        return baseMapper.getByKeyword(keyword);
    }

    /**
     * 生成系统账号
     *
     * @param accountUpsertVo 账号信息
     * @param fileReq         文件信息
     * @param currentUser     当前操作人信息
     */
    @Transactional(rollbackFor = Exception.class)
    public SysAccount generateAccount(SysAccountUpsertVo accountUpsertVo, List<BizFileReqVo> fileReq, SecurityUserInfo currentUser) {
        SysAccount sysAccount = getByPhoneOrEmail(accountUpsertVo.getAccountPhone(), accountUpsertVo.getAccountEmail());
        if (sysAccount != null) {
            if (CharSequenceUtil.equals(sysAccount.getAccountEmail(), accountUpsertVo.getAccountEmail())
                    && !CharSequenceUtil.equals(sysAccount.getAccountPhone(), accountUpsertVo.getAccountPhone())) {
                throw new ServiceException(UserErrorCode.EMAIL_EXIST);
            }
            if (CharSequenceUtil.equals(sysAccount.getAccountPhone(), accountUpsertVo.getAccountPhone())
                    && !CharSequenceUtil.equals(sysAccount.getAccountEmail(), accountUpsertVo.getAccountEmail())) {
                throw new ServiceException(UserErrorCode.PHONE_EXIST);
            }
            // 如果是删除状态或禁用状态 修改状态为正常
            if (NormalDeleteEnum.DELETED.getKey().equals(sysAccount.getDeleteFlag()) || NormalDeleteEnum.DELETED.getKey().equals(sysAccount.getAccountStatus())) {
                sysAccount.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
                sysAccount.setAccountStatus(NormalDeleteEnum.NORMAL.getKey());
                baseMapper.updateById(sysAccount);
            }
            return sysAccount;
        }
        // 新增说明第一次绑定 第一次绑定的默认为默认组织
        sysAccount = new SysAccount();
        accountUpsertVo.setIsDefaultOrg(true);
        BeanUtil.copyProperties(accountUpsertVo, sysAccount);
        sysAccount.setAccountId(IdWorker.getId());
        sysAccount.setAccountPassword(passwordEncoder.encode(AdminConstants.PRESET_INIT_PASSWORD));
        sysAccount.setAccountSource(0);
        sysAccount.setAccountStatus(0);
        Date date = new Date();
        sysAccount.setCreateTime(date);
        sysAccount.setCreateBy(currentUser.getUserId());
        sysAccount.setCreateName(currentUser.getRealName());
        sysAccount.setUpdateBy(currentUser.getUserId());
        sysAccount.setUpdateTime(date);
        baseMapper.insert(sysAccount);
        return sysAccount;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> forgetPwd(SysUserForgetPwdVo pwdVo) {
        String newPassword = pwdVo.getNewPassword();
        if (!newPassword.equals(pwdVo.getConfirmPassword())) {
            return BaseResult.ofFail(UserErrorCode.PWD_NOT_SAME);
        }
        SysAccount account = baseMapper.selectByUserName(pwdVo.getUserName());
        if (ObjectUtil.isNull(account)) {
            return BaseResult.ofFail(UserErrorCode.USER_NOT_EXIST);
        }
        String key = USER_FORGET_PWD_CODE + account.getAccountId() + ":";
        if (pwdVo.getCodeType() == 0) {
            key += "phone";
        } else {
            key += "email";
        }
        String code = RedisUtil.strGet(key);
        if (CharSequenceUtil.isBlank(code) || !CharSequenceUtil.equals(pwdVo.getVerificationCode(), code)) {
            return BaseResult.ofFail(UserErrorCode.VERIFICATION_CODE_ERROR);
        }
        // 原始密码
        String password = account.getAccountPassword();
        // 校验新旧密码是否一样
        String newEncodePassword = passwordEncoder.encode(newPassword);
        if (passwordEncoder.matches(password, newEncodePassword)) {
            return BaseResult.ofFail(UserErrorCode.PWD_SAME);
        }
        // 更新用户密码
        account.setIsDefaultPwd(false);
        account.setAccountPassword(newEncodePassword);
        baseMapper.updateById(account);
        applicationEventPublisher.publishEvent(new AccountPasswordChangedEvent(this, Collections.singletonList(account.getAccountId())));
        RedisUtil.delete(key);
        removeSignInfo(Collections.singletonList(account.getAccountId()));
        return BaseResult.ofSuccess();
    }

    /**
     * 账号密码修改后（本人修改、忘记密码、管理员重置），账号下各用户已登录的网页、APP 都退出登录，下次请求时提示密码已修改
     *
     * @param event 密码修改事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onAccountPasswordChanged(AccountPasswordChangedEvent event) {
        String client = CharSequenceUtil.blankToDefault(event.getClient(), currentClient());
        I18nParam changeUserPwd = SysI18nParamUtil.getChangeUserPwd(event.getChangedAt(), client);
        // 各端语言可能不同，按语言分别存储提示
        Map<String, String> messageMap = new HashMap<>();
        for (LangEnum langEnum : LangEnum.values()) {
            String msg = i18nConverter.convert(changeUserPwd, langEnum.getLang());
            if (StringUtils.isNotBlank(msg)) {
                messageMap.put(langEnum.getLang(), msg);
            }
        }
        for (Long accountId : CollUtil.emptyIfNull(event.getAccountIds())) {
            for (Long userId : CollUtil.emptyIfNull(getUserIdsByAccountId(accountId))) {
                if (Boolean.TRUE.equals(RedisUtil.strExistKey(SecCacheKey.ACCOUNT_TO_ACCESS_PC + userId))) {
                    RedisUtil.hashSet(SecCacheKey.ACCOUNT_LOGOUT_PC + userId, messageMap);
                }
                if (Boolean.TRUE.equals(RedisUtil.strExistKey(SecCacheKey.ACCOUNT_TO_ACCESS_APP + userId))) {
                    RedisUtil.hashSet(SecCacheKey.ACCOUNT_LOGOUT_APP + userId, messageMap);
                }
            }
        }
    }

    /**
     * 当前请求来自 PC 还是 APP（无请求上下文时按 PC）
     */
    private static String currentClient() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                && ClientTypeUtil.isMobileDevice(attributes.getRequest())) {
            return CLIENT_APP;
        }
        return CLIENT_PC;
    }

    public BaseResult<Object> getCode(String userName, Integer codeType) {
        SysAccount account = baseMapper.selectByUserName(userName);
        if (ObjectUtil.isNull(account)) {
            return BaseResult.ofFail(UserErrorCode.USER_NOT_EXIST);
        }
        //生成验证码
        String verificationCode = RandomUtil.randomNumbers(6);
        String key = USER_FORGET_PWD_CODE + account.getAccountId() + ":";
        // 验证码有效期5分钟
        int time = 5;
        String content = String.format("【久火erp】验证码%s，有效期%s分钟。该验证码仅用于重置密码，请勿泄露给他人，如非本人操作，请忽略。", verificationCode, time);

        if (codeType == 0) {
            // todo 手机验证码发送
            key += "phone";
        } else {
            key += "email";
            executor.execute(() -> {
                try {
                    // 邮箱验证码发送
                    //邮件配置
                    MailAccount mailAccount = new NotifyMailAccount(systemMailConfig, passwordEncoder, 10000L);
                    MailUtil.send(mailAccount, CollUtil.toList(account.getAccountEmail()), "【久火安全中心】验证码通知", content, Boolean.FALSE);
                } catch (Exception e) {
                    log.error("发送邮箱验证码失败", e);
                }
            });
        }
        RedisUtil.strSet(key, verificationCode, 60L * time);
        return BaseResult.ofSuccess(CommonErrorCode.SENT_SUCCESSFULLY);
    }

    /**
     * 处理用户头像上传
     *
     * @param sysAccount 用户信息
     */
    private void saveUserAvatarAndSign(SysAccount sysAccount, List<BizFileReqVo> fileReqs) {
        List<BizFileReq> bizFileReqs = sysUserService.convertBizFile(fileReqs);
        if (ObjectUtil.isNotNull(sysAccount.getAccountAvatarId())) {
            sysAccount.setAccountAvatarPath(sysFileService.getFilePathByFileId(sysAccount.getAccountAvatarId()));
        }
        sysFileService.updateFileRelated(bizFileReqs, sysAccount.getAccountId());
    }


    /**
     * 根据用户ID查询账号信息
     *
     * @param userId 用户ID
     * @return #{@link SysAccount}
     */
    public SysAccount getAccountByUserId(Long userId) {
        return baseMapper.getAccountByUserId(userId);
    }

    public List<SysAccount> getAccountsByIdsIgnoreTenant(List<Long> accountIds) {
        if (CollUtil.isEmpty(accountIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getAccountsByIdsIgnoreTenant(accountIds);
    }


    /**
     * 根据用户ID集合查询账号信息
     *
     * @param userIds 用户ID
     * @return #{@link SysAccount}
     */
    public List<SysUserElectronicSignatureVo> getElectronicSignatureByUserIds(List<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return Lists.newArrayList();
        }
        return baseMapper.getElectronicSignatureByUserIds(userIds);
    }


    /**
     * 批量查询用户对应账号头像
     *
     * @param userIds 用户ids
     * @return #{@link List<SysUserAvatarVo>}
     */
    public Map<Long, String> getAvatarMapByUserIds(List<Long> userIds) {
        List<SysUserAvatarVo> userAvatarVos = getAvatarByUserIds(userIds);
        return CollUtil.toMap(userAvatarVos, new HashMap<>(), SysUserAvatarVo::getUserId, SysUserAvatarVo::getAccountAvatarPath);
    }


    /**
     * 批量查询用户对应账号头像
     *
     * @param userIds 用户ids
     * @return #{@link List<SysUserAvatarVo>}
     */
    public List<SysUserAvatarVo> getAvatarByUserIds(List<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return new ArrayList<>();
        }
        List<SysUserAvatarVo> userAvatarVos = baseMapper.getAvatarByUserIds(userIds);
        List<Long> avatarIds = userAvatarVos.stream().map(SysUserAvatarVo::getAccountAvatarId).filter(Objects::nonNull).toList();
        Map<Long, SysFileRelated> fileRelatedIdMap = fileRelatedSearchService.getFileRelatedIdMap(avatarIds);
        for (SysUserAvatarVo userAvatarVo : userAvatarVos) {
            SysFileRelated fileRelated = fileRelatedIdMap.get(userAvatarVo.getAccountAvatarId());
            if (Objects.nonNull(fileRelated) && CharSequenceUtil.isNotBlank(fileRelated.getFilePath())) {
                userAvatarVo.setAccountAvatarPath(fileRelated.getFilePath());
            } else {
                userAvatarVo.setAccountAvatarPath(StrUtil.EMPTY);
            }
        }
        return userAvatarVos;
    }


    /**
     * 查询用户对应账号的头像
     *
     * @param userId 用户ids
     * @return #{@link SysUserAvatarVo}
     */
    public SysUserAvatarVo getAvatarByUserId(Long userId) {
        List<SysUserAvatarVo> userAvatarVos = getAvatarByUserIds(Lists.newArrayList(userId));
        if (CollUtil.isNotEmpty(userAvatarVos)) {
            return userAvatarVos.get(0);
        }
        return null;
    }


    @CacheEvict(cacheNames = {"user"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> updateUserAvatar(Long userId, Long avatarId) {
        SysUser sysUser = sysUserService.getUserInfoByUserId(userId);
        if (Objects.isNull(sysUser)) {
            return BaseResult.ofFail(UserErrorCode.USER_NOT_EXIST);
        }
        SysAccount sysAccount = getAccountByUserId(userId);
        if (Objects.isNull(sysAccount)) {
            return BaseResult.ofFail(UserErrorCode.USER_NOT_EXIST);
        }
        Long accountId = sysAccount.getAccountId();
        Long accountAvatarId = sysAccount.getAccountAvatarId();
        if (!Objects.equals(accountAvatarId, avatarId)) {
            BizFileReq fileReq = new BizFileReq()
                    .withObjType(FileObjTypeEnum.USER_AVATAR.getObjType())
                    .withObjId(accountId);
            if (Objects.nonNull(accountAvatarId)) {
                fileReq.withDeleteRelatedIdList(CollUtil.toList(accountAvatarId));
            }
            if (Objects.nonNull(avatarId)) {
                fileReq.withAddFileIdList(CollUtil.toList(avatarId));
            }
            sysFileService.updateFileRelated(fileReq);
            sysAccount.setAccountAvatarPath(sysFileService.getFilePathByFileId(avatarId));
        }
        Long accountAvatarRelatedId = null;
        List<BizFileResp> file = fileRelatedSearchService.getFullFileByObjIdAndObjType(accountId, FileObjTypeEnum.USER_AVATAR.getObjType());
        if (CollUtil.isNotEmpty(file)) {
            accountAvatarRelatedId = file.get(0).getRelatedId();
        }
        LambdaUpdateWrapper<SysAccount> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(SysAccount::getAccountId, accountId)
                .set(SysAccount::getAccountAvatarId, accountAvatarRelatedId);
        update(updateWrapper);
        SecurityUtil.reSetAuth(getUserIdsByAccountId(accountId), sysAccount.getAccountPhone());
        return BaseResult.ofSuccess(sysAccount.getAccountAvatarPath());
    }

    /**
     * 查询账号对应的所有用户
     *
     * @param accountId 账号id
     * @return #{@link Set<Long>}
     */
    public Set<Long> getUserIdsByAccountId(Long accountId) {
        return baseMapper.getUserIdsByAccountId(accountId);
    }

    /**
     * 修改密码
     *
     * @param pwdVo 密码信息
     * @return 修改结果
     */
    @CacheEvict(cacheNames = {"user"}, allEntries = true)
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> changePwd(SysAccountChangePwdVo pwdVo, ClientTypeEnum clientTypeEnum) {
        String newPassword = pwdVo.getNewPassword();
        String oldPassword = pwdVo.getOldPassword();
        if (!newPassword.equals(pwdVo.getConfirmPassword())) {
            return BaseResult.ofFail(UserErrorCode.PWD_NOT_SAME);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Long accountId = user.getAccountId();
        if (Boolean.TRUE.equals(user.getIsTenantAdmin())) {
            SysTenant tenant = sysTenantMapper.selectById(user.getTenantId());
            if (tenant == null) {
                return BaseResult.ofFail(UserErrorCode.USER_NOT_EXIST);
            }
            // 原始密码
            String password = tenant.getPassword();
            String newEncodePassword = validatePassword(newPassword, oldPassword, password);
            tenant.setPassword(newEncodePassword);
            // 更新用户密码
            if (tenant.getIsDefaultPwd().equals(true)) {
                tenant.setIsDefaultPwd(false);
            }
            sysTenantMapper.updateById(tenant);
            return BaseResult.ofSuccess();
        } else {
            SysAccount sysAccount = getById(accountId);
            if (sysAccount == null) {
                return BaseResult.ofFail(UserErrorCode.USER_NOT_EXIST);
            }
            // 原始密码
            String password = sysAccount.getAccountPassword();
            String newEncodePassword = validatePassword(newPassword, oldPassword, password);
            sysAccount.setAccountPassword(newEncodePassword);
            if (sysAccount.getAccountSource().equals(AccountSourceEnum.TRIAL.getValue())) {
                sysAccount.setPassword(newPassword);
            }
            // 更新用户密码
            if (sysAccount.getIsDefaultPwd().equals(true)) {
                sysAccount.setIsDefaultPwd(false);
            }
            updateById(sysAccount);
            String client = CharSequenceUtil.equals(clientTypeEnum.name(), ClientTypeEnum.mobile.name()) ? CLIENT_APP : CLIENT_PC;
            applicationEventPublisher.publishEvent(new AccountPasswordChangedEvent(this, Collections.singletonList(accountId), client));
        }

        removeSignInfo(Lists.newArrayList(accountId));
        return BaseResult.ofSuccess();
    }

    private String validatePassword(String newPassword, String oldPassword, String password) {
        // 强制修改密码不用验证旧密码
        if (CharSequenceUtil.isNotBlank(oldPassword)) {
            // 校验旧密码是否正确
            if (!passwordEncoder.matches(password, passwordEncoder.encode(oldPassword))) {
                throw new ServiceException(UserErrorCode.OLD_PWD_ERROR);
            }
        }

        // 校验新旧密码是否一样
        String newEncodePassword = passwordEncoder.encode(newPassword);
        if (passwordEncoder.matches(password, newEncodePassword)) {
            throw new ServiceException(UserErrorCode.PWD_SAME);
        }
        return newEncodePassword;
    }

    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"user"}, allEntries = true)
    public BaseResult<Integer> updateAccount(SysAccountUpsertVo sysAccountUpsertVo) {
        SysAccount account = baseMapper.selectById(sysAccountUpsertVo.getAccountId());
        if (account == null) {
            throw new ServiceException(UserErrorCode.USER_NOT_EXIST);
        }
        String oldAccountPhone = account.getAccountPhone();
        String oldAccountEmail = account.getAccountEmail();
        String oldIdCardNumber = account.getIdCardNumber();
        String oldIdCardName = account.getIdCardName();
        Integer oldIdCardSex = account.getIdCardSex();
        String oldNickName = account.getNickName();
        long count = count(new LambdaQueryWrapper<SysAccount>()
                .eq(SysAccount::getAccountPhone, sysAccountUpsertVo.getAccountPhone())
                .ne(SysAccount::getAccountId, account.getAccountId()));
        if (count > 0) {
            throw new ServiceException(UserErrorCode.PHONE_EXIST);
        }
        count = count(new LambdaQueryWrapper<SysAccount>()
                .eq(SysAccount::getAccountEmail, sysAccountUpsertVo.getAccountEmail())
                .ne(SysAccount::getAccountId, account.getAccountId()));
        if (count > 0) {
            throw new ServiceException(UserErrorCode.EMAIL_EXIST);
        }

        BeanUtil.copyProperties(sysAccountUpsertVo, account);
        account.setUpdateBy(account.getAccountId());
        account.setUpdateTime(new Date());
        // 修改头像信息
        updateAvatar(account, sysAccountUpsertVo.getFileReq());
        updateById(account);
        // 重置用户信息
        Set<Long> userIds = getUserIdsByAccountId(account.getAccountId());
        SecurityUtil.reSetAuth(userIds, account.getAccountPhone());

        // 根据最新账号信息，组装全量 DTO 并为每一个 userId 抛出 AccountSyncEvent，通知下游模块联动
        for (Long uid : userIds) {
            Set<String> changedFields = new HashSet<>();
            if (!CharSequenceUtil.equals(oldIdCardName, account.getIdCardName())) {
                changedFields.add("employeeName");
            }
            if (!CharSequenceUtil.equals(oldNickName, account.getNickName())) {
                changedFields.add("englishName");
            }
            if (!CharSequenceUtil.equals(oldAccountPhone, account.getAccountPhone())) {
                changedFields.add("phone");
            }
            if (!CharSequenceUtil.equals(oldAccountEmail, account.getAccountEmail())) {
                changedFields.add("personalEmail");
            }
            if (!Objects.equals(oldIdCardSex, account.getIdCardSex())) {
                changedFields.add("gender");
            }
            if (!CharSequenceUtil.equals(oldIdCardNumber, account.getIdCardNumber())) {
                changedFields.add("credentialNumber");
            }
            if (CollUtil.isEmpty(changedFields)) {
                continue;
            }
            UserEmployeeSyncDTO syncDTO = new UserEmployeeSyncDTO();
            syncDTO.setUserId(uid);
            syncDTO.setAccountId(account.getAccountId());
            syncDTO.setRealName(account.getIdCardName());
            syncDTO.setEnglishName(account.getNickName());
            syncDTO.setAccountPhone(account.getAccountPhone());
            syncDTO.setAccountEmail(account.getAccountEmail());
            syncDTO.setIdNo(account.getIdCardNumber());
            syncDTO.setChangedFields(changedFields);
            if (account.getIdCardSex() != null) {
                syncDTO.setGender(String.valueOf(account.getIdCardSex()));
            }
            syncDTO.setSyncSource("ACCOUNT_TO_HR");

            applicationEventPublisher.publishEvent(new AccountSyncEvent(this, syncDTO, AccountSyncEvent.ACTION_UPDATE));
        }

        //任一端在登录状态则需要退出
        // 因登录账号和登录邮箱无法修改，退出逻辑不生效所以注释掉 sunxk 2025.02.17
        // 账号手机号或邮箱修改则退出登录
//        boolean isLogout = !(CharSequenceUtil.equals(account.getAccountPhone(), sysAccountUpsertVo.getAccountPhone())
//                && CharSequenceUtil.equals(account.getAccountEmail(), sysAccountUpsertVo.getAccountEmail()));
//        Long userId = SecurityUtil.getUser().getUserId();
//        Date now = DateUtil.date();
//        if (isLogout && Boolean.TRUE.equals(RedisUtil.strExistKey(SecCacheKey.ACCOUNT_TO_ACCESS_PC + userId))) {
//            // 退出登录key
//            RedisUtil.strSet(SecCacheKey.ACCOUNT_LOGOUT_PC + userId,
//                    " 您的登录账户于" + DateUtil.format(now, "HH:mm")
//                            + "在PC端修改，请重新登录，如非本人操作，请联系管理员", 3600L);
//        }
//        if (isLogout && Boolean.TRUE.equals(RedisUtil.strExistKey(SecCacheKey.ACCOUNT_TO_ACCESS_APP + userId))) {
//            // 退出登录key
//            RedisUtil.strSet(SecCacheKey.ACCOUNT_LOGOUT_PC + userId,
//                    " 您的登录账户于" + DateUtil.format(now, "HH:mm")
//                            + "在PC端修改，请重新登录，如非本人操作，请联系管理员", 3600L);
//        }
        return BaseResult.ofSuccess();
    }

    private void updateAvatar(SysAccount sysAccount, List<BizFileReqVo> fileReq) {
        List<BizFileReq> bizFileReqs = sysUserService.convertBizFile(fileReq);
        userSignatureService.saveAccountFiles(sysAccount, bizFileReqs);
        //获取当前最新的用户头像文件
        Map<Long, List<BizFileResp>> data = fileRelatedSearchService.getFullFileMapByObjId(Collections.singletonList(sysAccount.getAccountId()),
                FileObjTypeEnum.USER_AVATAR.getObjType());
        if (data.containsKey(sysAccount.getAccountId())) {
            //获取最晚创建时间的文件
            List<BizFileResp> fileResps = data.get(sysAccount.getAccountId());
            if (CollUtil.isNotEmpty(fileResps)) {
                BizFileResp resp = fileResps.stream().max(Comparator.comparing(BizFileResp::getCreateTime)).orElse(new BizFileResp());
                // 头像处理
                sysAccount.setAccountAvatarId(resp.getRelatedId());
            }
        }
    }

    public List<SysTenantOrgVo> getSwitchOrg() {
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        return sysUserQueryService.getAccountTenantOrg(userInfo.getAccountId(), userInfo.getTenantId());
    }

    /**
     * 根据用户id删除账户的签名信息
     *
     * @param userIds 用户id集合
     */
    public void removeSignInfoByUserIds(List<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return;
        }

        List<SysUserElectronicSignatureVo> electronicSignatureList = getElectronicSignatureByUserIds(userIds);
        if (CollUtil.isEmpty(electronicSignatureList)) {
            return;
        }
        List<Long> accountIdList = electronicSignatureList.stream().map(SysUserElectronicSignatureVo::getAccountId).toList();
        removeSignInfo(accountIdList);
    }

    /**
     * 移除账户签名信息
     *
     * @param accountIds 用户id集合
     */
    private void removeSignInfo(List<Long> accountIds) {
        if (CollUtil.isEmpty(accountIds)) {
            return;
        }
        LambdaUpdateWrapper<SysAccount> updateWrapper = new LambdaUpdateWrapper<SysAccount>()
                .set(SysAccount::getElectronicSignature, null)
                .in(SysAccount::getAccountId, accountIds);
        update(updateWrapper);
        sysFileRelatedService.deleteFileRelatedByObjIdsAndObjType(accountIds, FileObjTypeEnum.USER_ELECTRONIC_SIGNATURE.getObjType());
    }

    /**
     * 分页查询账户信息
     *
     * @param reqVo 查询参数
     * @return {@link Page }<{@link SysAccountRespVo }>
     */
    public Page<SysAccountRespVo> getPage(SysAccountReqVo reqVo) {
        Integer pageNum = reqVo.getPageNum();
        Integer pageSize = reqVo.getPageSize();
        Page<SysAccountRespVo> page = new Page<>(pageNum, pageSize);
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setOrgId(user.getOrgId());
        return baseMapper.getPage(page, reqVo);
    }

    public SysAccountRespVo detail(Long accountId) {
        SysAccount account = baseMapper.selectById(accountId);
        if (Objects.isNull(account)) {
            throw new ServiceException(UserErrorCode.ACCOUNT_NOT_EXIST);
        }
        return BeanUtil.copyProperties(account, SysAccountRespVo.class);
    }

    @Transactional(rollbackFor = Exception.class)
    public SysAccount createAccount(SysRegisterVo sysRegisterVo, Long currentUserId, String currentRealName) {
        SysAccount sysAccount = new SysAccount();
        sysAccount.setAccountId(IdWorker.getId());
        sysAccount.setAccountPhone(sysRegisterVo.getPhone());
        sysAccount.setAccountEmail(sysRegisterVo.getEmail());
        sysAccount.setIdCardNumber(sysRegisterVo.getIdCardNumber());
        sysAccount.setIdCardName(sysRegisterVo.getName());
        sysAccount.setIdCardSex(sysRegisterVo.getSex());
        sysAccount.setAccountPassword(passwordEncoder.encode(AdminConstants.PRESET_INIT_PASSWORD));
        sysAccount.setAccountSource(AccountSourceEnum.REGISTER.getValue());
        sysAccount.setAccountStatus(EnableDisableEnum.ENABLE.getValue());
        Date date = new Date();
        sysAccount.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        sysAccount.setCreateTime(date);
        sysAccount.setCreateBy(currentUserId);
        sysAccount.setCreateName(currentRealName);
        sysAccount.setUpdateBy(currentUserId);
        sysAccount.setUpdateTime(date);
        baseMapper.insertBatchSomeColumn(Lists.newArrayList(sysAccount));
        return sysAccount;
    }

    /**
     * 查询账号是否还有启用的用户
     *
     * @param accountIds 账号id集合
     */
    public List<Long> getEnableUserAccountIds(List<Long> accountIds) {
        return baseMapper.getEnableUserAccountIds(accountIds);
    }

    public void updateStatus(List<Long> accountIds, Integer accountStatus) {
        baseMapper.updateStatus(accountIds, accountStatus);
    }

    /**
     * 更新账户推送语言信息
     *
     * @param lang 语言
     * @return 是否更新成功
     */
    public BaseResult<Object> updateAccountLang(String lang) {
        if (!LangEnum.existsLang(lang)) {
            return BaseResult.ofFail(UserErrorCode.ACCOUNT_LANG_NOT_EXIST);
        }

        // 更新账户的推送语言信息
        SecurityUserInfo user = SecurityUtil.getUser();
        // 如果语言没有变化，则返回成功
//        if (StringUtils.equals(lang, user.getLang())) {
//            return BaseResult.ofSuccess();
//        }

        SecurityUserInfo originalUser = user.getOriginalUser();
        LambdaUpdateWrapper<SysAccount> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(SysAccount::getAccountId, user.getAccountId())
                .set(SysAccount::getLang, lang)
                .set(SysAccount::getUpdateTime, new Date())
                .set(SysAccount::getUpdateBy, originalUser.getUserId());
        update(updateWrapper);

        // 设置缓存信息
//        SecurityUtil.reSetAuth(Collections.singleton(user.getUserId()), user.getAccountPhone());
        return BaseResult.ofSuccess();
    }

    public List<SysTenantOrgVo> getAllOrg(Long accountId) {
        List<SysTenantOrgVo> tenantOrgList = sysUserQueryService.getTenantOrgByAccountId(accountId);
        for (SysTenantOrgVo tenantOrgVo : tenantOrgList) {
            tenantOrgVo.setPvName(PvEnum.get(tenantOrgVo.getPvId()));
        }
        return tenantOrgList;
    }

    public List<SysTenantOrgVo> getOrg(String userName) {
        SysAccount account = baseMapper.selectByUserName(userName);
        if (null == account) {
            return null;
        }
        return sysUserQueryService.getAccountTenantOrg(account.getAccountId(), null);
    }

    public BaseResult<String> getAdminCode(String tenantName, String userName, Long orgId, Long tenantId) {
        SysUser adminUser = organizationService.getOrgGeneralManager(orgId, tenantId);
        if (null == adminUser || null == adminUser.getUserId()) {
            throw new ServiceException(UserErrorCode.GENERAL_MANAGER_NOT_BEEN_SET_UP_CANNOT_BE_SUBMITTED);
        }
        SysAccount account = baseMapper.selectByUserName(userName);
        //【验证申请】【xxx】组织的****请求重置密码，验证码为：xxxxxxx，谨防泄露，有效期n分钟
        String verificationCode = RandomUtil.randomNumbers(6);
        String key = USER_FORGET_PWD_CODE + account.getAccountId() + ":";
        key += "email";
        int time = 5;
        RedisUtil.strSet(key, verificationCode, 60L * time);
        Object[] contentParams = {tenantName, userName, verificationCode, time};
        MessagePushParam pushParam = new MessagePushParam(Collections.singleton(adminUser.getUserId()), adminUser.getTenantId(), adminUser.getOrgId());
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        pushParam.setIsPersistence(true);
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.FORGET_PASSWORD_MSG, pushParam);
        return BaseResult.ofSuccess(adminUser.getUserCode());
    }

    public SysAccountUserRespVo getAccountUserByKeyword(String keyword, Long orgId, boolean isMaskIdCardNumber) {
        SysAccountUserRespVo accountUserByKeyword = baseMapper.getAccountUserByKeyword(keyword, orgId);
        if (Objects.isNull(accountUserByKeyword)) {
            return null;
        }
        if (isMaskIdCardNumber) {
            Map<Long, List<BizFileResp>> data = fileRelatedSearchService.getFullFileMapByObjId(Collections.singletonList(accountUserByKeyword.getAccountId()),
                    FileObjTypeEnum.USER_AVATAR.getObjType());
            if (CollUtil.isNotEmpty(data)) {
                accountUserByKeyword.setAccountAvatarPath(data.get(accountUserByKeyword.getAccountId()).get(0).getFilePath());
            }
            //身份证脱敏
            accountUserByKeyword.setIdCardNumber(JHStrUtil.masking64(accountUserByKeyword.getIdCardNumber()));
        }
        return accountUserByKeyword;
    }

    /**
     * 【内部静默更新】由人事模块修改员工档案后反向回写至全局账号。
     * ⚠️ 此方法严格隔离 accountPhone 和 accountEmail，不做任何修改！
     * 不刷新缓存、不抛出事件，防止死循环。
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateAccountSilent(Long accountId, UserEmployeeSyncDTO dto) {
        if (accountId == null || dto == null) {
            return;
        }
        if (CollUtil.isEmpty(dto.getChangedFields())) {
            log.warn("skip updateAccountSilent because changedFields missing, syncSource={}, userId={}, accountId={}",
                    dto.getSyncSource(), dto.getUserId(), accountId);
            return;
        }
        boolean updateRealName = hasChangedField(dto, "employeeName");
        boolean updateNickName = hasChangedField(dto, "englishName");
        boolean updateGender = hasChangedField(dto, "gender");
        boolean updateCredentialNumber = hasChangedField(dto, "idNo");
        if (!updateRealName && !updateNickName && !updateGender && !updateCredentialNumber) {
            return;
        }
        Integer sex = null;
        if (updateGender && StrUtil.isNotEmpty(dto.getGender())) {
            sex = Integer.parseInt(dto.getGender());
        }
        LambdaUpdateWrapper<SysAccount> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(SysAccount::getAccountId, accountId)
                .set(updateRealName, SysAccount::getIdCardName, dto.getRealName())
                .set(updateNickName, SysAccount::getNickName, dto.getEnglishName())
                .set(updateGender, SysAccount::getIdCardSex, sex)
                .set(updateCredentialNumber, SysAccount::getIdCardNumber, dto.getIdNo())
                .set(SysAccount::getUpdateTime, new Date());
        update(updateWrapper);
    }

    private boolean hasChangedField(UserEmployeeSyncDTO dto, String... fieldNames) {
        if (dto == null || CollUtil.isEmpty(dto.getChangedFields())) {
            return false;
        }
        for (String fieldName : fieldNames) {
            if (dto.getChangedFields().contains(fieldName)) {
                return true;
            }
        }
        return false;
    }

    public Boolean checkKeyword(String keyword, Integer type) {
        if (type == NumberConstants.ZERO) {
            return count(new LambdaQueryWrapper<SysAccount>()
                    .eq(SysAccount::getAccountPhone, keyword)
                    .eq(SysAccount::getAccountSource, AccountSourceEnum.REGISTER.getValue())) > NumberConstants.ZERO;
        }
        return count(new LambdaQueryWrapper<SysAccount>()
                .eq(SysAccount::getAccountEmail, keyword)
                .eq(SysAccount::getAccountSource, AccountSourceEnum.REGISTER.getValue())) > NumberConstants.ZERO;

    }
}

