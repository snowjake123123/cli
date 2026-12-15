package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.model.base.constants.MailCachePrefix;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Set;

/**
 * 邮箱信息配置表(MailAccountInfo)表服务实现类
 *
 * @author sunxk
 * @since 2022-12-01
 */
@Service
public class MailCommonCacheService {


    private static final Long TIME_EXPIRE = 86400L;

    @Resource
    private MailInfoService mailInfoService;


    /**
     * 指定账号收件uid缓存，并设置过期时间。
     * 该方法用于记录发送邮件的UID，以供后续查询和管理。
     *
     * @param tenantId   租户ID，用于区分不同租户的数据。
     * @param orgId      组织ID，用于区分同一租户内不同组织的数据。
     * @param accountId  账户ID，用于区分同一组织内不同账户的数据。
     * @param folderId   文件夹ID，用于区分同一账户内不同文件夹的数据。
     * @param uniqueKeys 需要添加的UID集合，代表不同的邮件。
     */
    public void appendMailUniqueKey(Long tenantId, Long orgId, Long accountId, Long folderId, Set<String> uniqueKeys) {
        String accountKey = MailCachePrefix.buildMailAccountKey(tenantId, orgId, accountId, folderId);
        RedisUtil.setAddWithExpire(accountKey, TIME_EXPIRE, uniqueKeys.toArray());
    }


    /**
     * 获取收件箱已接收邮件key集合
     * <p>
     * 该方法首先会构建一个特定格式的邮件账户键（基于租户ID、组织ID、账户ID和发送邮件夹标识），
     * 然后查询该账户所有的邮件UID，接着从Redis中获取该账户在发送邮件夹中的成员（UID），
     * 如果Redis中存在成员数据，则将其添加到查询到的UID集合中。最后返回合并后的UID集合。
     *
     * @param tenantId  租户ID，用于构建邮件账户键。
     * @param orgId     组织ID，用于构建邮件账户键。
     * @param accountId 账户ID，用于构建邮件账户键以及查询该账户的邮件UID。
     * @return 返回一个包含所有收件邮件的UID的集合。
     */
    public Set<String> getFolderAllUniqueKey(Long tenantId, Long orgId, Long accountId, MailFolderInfo mailFolderInfo) {
        Long folderId = mailFolderInfo.getFolderId();
        String accountKey = MailCachePrefix.buildMailAccountKey(tenantId, orgId, accountId, folderId);
        Set<String> allUidByAccountId = mailInfoService.queryAllUidByAccountIdAndFolder(accountId, folderId);
        Set<String> members = RedisUtil.getSetMembers(accountKey);
        if (CollUtil.isNotEmpty(members)) {
            allUidByAccountId.addAll(members);
        }
        return allUidByAccountId;
    }
}
