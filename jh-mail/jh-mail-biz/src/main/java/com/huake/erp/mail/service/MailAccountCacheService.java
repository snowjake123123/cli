package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.google.common.collect.Lists;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.dao.MailAccountInfoMapper;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.vo.account.MailAccountReqVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.model.base.constants.MailCachePrefix;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.api.feign.RemoteSysUserQueryService;
import com.huake.erp.user.entity.SysUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 邮箱信息配置表(MailAccountInfo)表服务实现类
 *
 * @author sunxk
 * @since 2022-12-01
 */
@Service
@Slf4j
public class MailAccountCacheService {

    @Resource
    private RemoteSysUserQueryService remoteSysUserQueryService;

    @Resource
    private MailAccountInfoService mailAccountInfoService;

    @Resource
    private MailAccountInfoMapper mailAccountInfoMapper;


    /**
     * 删除邮箱品牌下所有账号缓存信息
     *
     * @param mailBrandId 邮箱品牌id
     */
    public void delMailBrandAccountCache(Long mailBrandId) {
        List<MailAccountVo> mailAccountVos = mailAccountInfoService.getAccountByBrandId(mailBrandId);
        if (CollUtil.isEmpty(mailAccountVos)) {
            return;
        }
        // del 邮箱账号缓存信息
        Set<Long> userIds = mailAccountVos.stream().map(MailAccountVo::getUserId).collect(Collectors.toSet());
        batchDeleteUserAccountCache(SecurityUtil.getUser().getOrgId(), userIds);
    }


    /**
     * 删除同组织下邮箱账号缓存信息
     *
     * @param orgId   当前操作的组织id
     * @param userIds 用户ids
     */
    public void batchDeleteUserAccountCache(Long orgId, Set<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return;
        }
        List<SysUser> sysUsers = remoteSysUserQueryService.getUserByIds(Lists.newArrayList(userIds), true).getData();
        if (CollUtil.isEmpty(sysUsers)) {
            return;
        }
        List<Object> keys = Lists.newArrayList();
        for (SysUser user : sysUsers) {
            keys.add(MailCachePrefix.buildMailAccountKey(user.getTenantId(), orgId, user.getUserId()));
        }
        if (CollUtil.isNotEmpty(keys)) {
            long deletedCount = RedisUtil.delete(keys);
            if (deletedCount > 0) {
                log.info("成功删除 {} 个用户的邮箱账号缓存", deletedCount);
            }
        }
    }

    /**
     * 删除指定用户的邮箱账号列表缓存。
     */
    public void deleteUserAccountCache(Long tenantId, Long orgId, Long userId) {
        String mailAccountKey = MailCachePrefix.buildMailAccountKey(tenantId, orgId, userId);
        RedisUtil.delete(mailAccountKey);
    }


    /**
     * 缓存邮箱账号到redis
     *
     * @param mailAccountKey redis key
     * @param mailAccounts   邮箱账号
     */
    public void cachedMailAccount(String mailAccountKey, List<MailAccountVo> mailAccounts) {
        if (CharSequenceUtil.isEmpty(mailAccountKey) || CollUtil.isEmpty(mailAccounts)) {
            return;
        }
        // 缓存到redis
        Map<String, MailAccountVo> mailCacheMap = new HashMap<>();
        for (MailAccountVo mailAccount : mailAccounts) {
            mailCacheMap.put(String.valueOf(mailAccount.getAccountId()), mailAccount);
        }
        RedisUtil.hashSet(mailAccountKey, mailCacheMap, Long.valueOf(NumberConstants.ONE_HOURS_SECONDS));
    }


    /**
     * 根据邮件账户key和账号ID获取邮件账户信息
     *
     * @param accountId 账号ID
     * @return 邮件账户信息对象MailAccountVo
     */
    public MailAccountVo getMailAccountCache(Long accountId) {
        SecurityUserInfo user;
        try {
            user = SecurityUtil.getUser();
        } catch (Exception e) {
            log.info("没有用户信息");
            return null;
        }
        String mailAccountKey = MailCachePrefix.buildMailAccountKey(user.getTenantId(),
                user.getOrgId(), user.getUserId());
        return RedisUtil.hashGet(mailAccountKey, String.valueOf(accountId));
    }


    /**
     * 重载邮箱账号缓存信息
     *
     * @return #{@link MailAccountVo}
     */
    public List<MailAccountVo> reloadUserAllAccountCache(SecurityUserInfo user) {
        // reload缓存到redis
        MailAccountReqVo reqVo = new MailAccountReqVo();
        reqVo.setUserId(user.getUserId());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setAccountStatus(EnableDisableEnum.ENABLE.getValue());
        List<MailAccountVo> accountVos = mailAccountInfoMapper.getList(reqVo);
        // 缓存到redis
        cachedMailAccount(buildMailAccountKey(user), accountVos);
        return accountVos;
    }

    private String buildMailAccountKey(SysUser user) {
        return MailCachePrefix.buildMailAccountKey(user.getTenantId(),
                user.getOrgId(), user.getUserId());
    }


    /**
     * 批量删除邮箱账号缓存信息
     *
     * @param accountVos 邮箱账号信息
     */
    public void batchDeleteAccountCache(List<MailAccountVo> accountVos) {
        if (CollUtil.isEmpty(accountVos)) {
            return;
        }
        for (MailAccountVo accountVo : accountVos) {
            // 账户 ma 缓存
            String mailAccountKey = MailCachePrefix.buildMailAccountKey(accountVo.getTenantId(), accountVo.getOrgId(), accountVo.getUserId());
            RedisUtil.delete(mailAccountKey);

            // 账户同步状态 mhss 缓存
            String syncStatusKey = MailCachePrefix.buildMailHisSyncStatusKey(accountVo.getTenantId(), accountVo.getOrgId(), accountVo.getUserId(), accountVo.getAccountId());
            RedisUtil.delete(syncStatusKey);

            // 账户同步状态 mhss 缓存
            String processKey = MailCachePrefix.buildMailSyncProcessKey(accountVo.getTenantId(), accountVo.getOrgId(), accountVo.getUserId());
            RedisUtil.delete(processKey);

            for (MailFolderInfo mailFolderInfo : accountVo.getAllMailFolders()) {
                String accountKey = MailCachePrefix.buildMailAccountKey(accountVo.getTenantId(), accountVo.getOrgId(), accountVo.getAccountId(), mailFolderInfo.getFolderId());
                RedisUtil.delete(accountKey);
            }
        }
    }


}
