package com.huake.erp.mail.service;

import cn.hutool.core.lang.Tuple;
import com.huake.erp.mail.entity.MailFolderInfo;
import com.huake.erp.mail.vo.MailAllFieldVo;
import com.huake.erp.mail.vo.MailAuthTestVo;
import com.huake.erp.mail.api.vo.account.MailAccountTestVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.box.MailFolderCountVo;
import com.huake.erp.mail.vo.receive.MailAuthInfo;
import com.huake.erp.mail.vo.send.MailSendSimpleVo;
import com.huake.erp.model.base.response.BaseResult;

import java.util.List;
import java.util.Set;

/**
 * 邮件客户端
 *
 * @author xiaokang
 * @since 2023-02-02
 */
public interface IMailClientService {


    /**
     * 校验邮箱账号是否有效
     *
     * @param account 收件人账号信息
     * @return #{@link MailAuthInfo}
     */
    MailAuthInfo convertAndCheckMail(MailAccountVo account);

    /**
     * 校验邮箱账号是否有效
     *
     * @param account 收件人账号信息
     * @return #{@link MailAuthInfo}
     */
    MailAuthInfo convertAndCheckMail(MailAccountVo account, MailFolderInfo mailFolderInfo);

    void fillFolderInfo(MailAuthInfo mailAuthInfo, MailFolderInfo mailFolderInfo);

    /**
     * 接收上次同步后的邮件
     *
     * @param mailAuthInfo   收件人账号信息
     * @param mailFolderInfo 邮箱文件夹
     * @param existUidSet    已存在的uid
     * @return #{@link MailAllFieldVo}
     */
    List<MailAllFieldVo> receiveMailSinceLastSyncTime(MailAuthInfo mailAuthInfo, MailFolderInfo mailFolderInfo, Set<String> existUidSet);

    /**
     * 接收邮件
     *
     * @param mailAuthInfo   收件人账号信息
     * @param mailFolderInfo 邮箱文件夹
     * @param uidList        邮件uid Unique Identifier
     * @return #{@link MailAllFieldVo}
     */
    List<MailAllFieldVo> receiveMailByUidList(MailAuthInfo mailAuthInfo, MailFolderInfo mailFolderInfo, Set<Long> uidList);

    Tuple scanMailByUid(MailAuthInfo mailAuthInfo, MailFolderInfo mailFolderInfo, Long uid);

    /**
     * 通过uid查询邮件信息
     *
     * @param mailAuthInfo   收件人账号信息
     * @param mailFolderInfo 邮箱文件夹
     * @param uid            邮件id
     * @return #{@link MailAllFieldVo}
     */
    MailAllFieldVo searchMailByUid(MailAuthInfo mailAuthInfo, MailFolderInfo mailFolderInfo, String uid);


    /**
     * 通过messageId查询邮件信息
     *
     * @param mailAuthInfo   收件人账号信息
     * @param mailFolderInfo 邮箱文件夹
     * @param messageId      邮件messageId
     * @return #{@link MailAllFieldVo}
     */
    MailAllFieldVo searchMailAllFieldByMessageId(MailAuthInfo mailAuthInfo, MailFolderInfo mailFolderInfo, String messageId);

    /**
     * 通过messageId查询邮件基础信息
     *
     * @param mailAuthInfo 收件人账号信息
     * @param messageId    邮件messageId
     * @return #{@link MailSendSimpleVo}
     */
    MailSendSimpleVo searchMailSimpleByMessageIdSinceToday(MailAuthInfo mailAuthInfo, String messageId);

    /**
     * 通过messageId查询邮件基础信息
     *
     * @param mailAuthInfo 收件人账号信息
     * @param messageId    邮件messageId
     * @return #{@link MailSendSimpleVo}
     */
    MailSendSimpleVo searchSendMailByMsgId(MailAuthInfo mailAuthInfo, String messageId);

    /**
     * 测试邮箱账号是否有效
     *
     * @param authTestVo 邮箱账号信息
     * @return boo
     */
    BaseResult<MailAccountTestVo> mailAccountTest(MailAuthTestVo authTestVo);


    /**
     * 获取邮箱账户的邮件数量。
     *
     * @param mailAuthInfo 包含邮箱认证信息的对象，用于连接和验证邮箱账户。
     * @return 返回邮箱邮件数量的统计信息，如果发生异常则返回null。
     */
    List<MailFolderCountVo> getMailBoxCount(MailAuthInfo mailAuthInfo);

    /**
     * 测试邮箱账号是否有效（EDM）
     *
     * @param authTestVo 邮箱账号信息
     * @return boo
     */
    BaseResult<MailAccountTestVo> mailAccountTest4Edm(MailAuthTestVo authTestVo);
}
