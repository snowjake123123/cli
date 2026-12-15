package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.exceptions.MybatisPlusException;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.mail.api.dto.CountByReceivedNumDto;
import com.huake.erp.mail.api.dto.CountByReplyNumDto;
import com.huake.erp.mail.api.dto.MailNumDto;
import com.huake.erp.mail.api.dto.MailResponseRateDto;
import com.huake.erp.mail.api.dto.MyMailsDto;
import com.huake.erp.mail.api.dto.ReceiveMailCountDto;
import com.huake.erp.mail.api.vo.CountByReceivedNumVo;
import com.huake.erp.mail.api.vo.MailResponseRateVo;
import com.huake.erp.mail.api.vo.ReceiveMailCountVo;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.vo.MailSearchVo;
import com.huake.erp.mail.api.vo.MailUserMailFromVo;
import com.huake.erp.mail.vo.account.MailAccountOverviewVo;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.mail.vo.account.MailFolderUnReadCountVo;
import com.huake.erp.mail.vo.box.MailFolderCountVo;
import com.huake.erp.mail.vo.folder.UpdateMailFolderVo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.mysql.cj.jdbc.exceptions.MySQLTransactionRollbackException;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;

import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * (MailInfo)表数据库访问层
 *
 * @author sunxk
 * @since 2023-02-08
 */
@Mapper
public interface MailInfoMapper extends JhBaseMapper<MailInfo> {

    @Select("SELECT * FROM mail_info WHERE mail_id=#{mailId} FOR UPDATE")
    MailInfo selectMailByIdForUpdate(@Param("mailId") Long mailId);

    @Update("UPDATE mail_info SET is_timed=0,is_draft=1,send_status=-1," +
            "message_id=NULL,related_message_ids=NULL WHERE mail_id=#{mailId}")
    int resetMassSingleShowToDraft(@Param("mailId") Long mailId);

    /**
     * 按主键批量锁定邮件行，供群发单显任务守卫在删除、改写前按 mail_id 顺序加锁。
     * 邮件清理、垃圾邮件清理等免鉴权定时任务也会调用，无登录用户上下文，必须忽略租户拦截器。
     *
     * @param mailIds 邮件id集合
     * @return 锁定的邮件列表，调用方仅用于加锁，不使用返回值
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select({"<script>",
            "SELECT * FROM mail_info WHERE mail_id IN",
            "<foreach collection='mailIds' item='mailId' open='(' separator=',' close=')'>",
            "#{mailId}",
            "</foreach>",
            "ORDER BY mail_id FOR UPDATE",
            "</script>"})
    List<MailInfo> selectMailsByIdsForUpdate(@Param("mailIds") java.util.Collection<Long> mailIds);

    /**
     * 更新邮件为已回复状态 待处理变为已处理
     *
     * @param mailId  被回复邮件id
     * @param isReply 是否已回复
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateMailIsReplay(@Param("mailId") Long mailId, @Param("isReply") boolean isReply);

    /**
     * 批量插入邮件收件信息
     *
     * @param mailInfos 邮件收件信息
     * @return 插入数量
     */
    @Retryable(value = {MybatisPlusException.class, MySQLTransactionRollbackException.class}, backoff = @Backoff(delay = 100))
    int saveMailInfos(@Param("records") List<MailInfo> mailInfos);

    /**
     * 通过ID查询单条数据
     *
     * @param mailId 主键
     * @return 实例对象
     */
    MailDetailVo queryDetailById(@Param("mailId") Long mailId);

    /**
     * 查询列表数据
     *
     * @param mailSearchVO 查询条件
     * @return 对象列表
     */
    List<MailDetailVo> getUserUnDealPage(@Param("condition") MailSearchVo mailSearchVO);

    /**
     * 查询分页数据
     *
     * @param mailSearchVO 查询条件
     * @return 对象列表
     */
    Page<MailDetailVo> getUserUnDealPage(Page<MailDetailVo> page, @Param("condition") MailSearchVo mailSearchVO);

    /**
     * 查询发件邮件分页数据
     *
     * @param mailSearchVO 查询条件
     * @return 对象列表
     */
    List<MailDetailVo> getSendMailPage(@Param("condition") MailSearchVo mailSearchVO);

    /**
     * 查询发件邮件列表数据
     *
     * @param mailSearchVO 查询条件
     * @return 对象列表
     */
    Page<MailDetailVo> getSendMailPage(Page<MailDetailVo> page, @Param("condition") MailSearchVo mailSearchVO);

    /**
     * 查询待处理邮件分页数据
     *
     * @param page         分页对象
     * @param mailSearchVO 查询条件
     * @return 对象列表
     */
    Page<MailDetailVo> getUnDealPage(Page<MailDetailVo> page, @Param("condition") MailSearchVo mailSearchVO);

    /**
     * 查询待处理邮件列表数据
     *
     * @param mailSearchVO 查询条件
     * @return 对象列表
     */
    List<MailDetailVo> getUnDealPage(@Param("condition") MailSearchVo mailSearchVO);

    /**
     * 查询文件夹邮件分页数据
     *
     * @param page         分页对象
     * @param mailSearchVO 查询条件
     * @return 对象列表
     */
    Page<MailDetailVo> getFolderMailPage(Page<MailDetailVo> page, @Param("condition") MailSearchVo mailSearchVO);

    /**
     * 查询文件夹邮件列表数据
     *
     * @param mailSearchVO 查询条件
     * @return 对象列表
     */
    List<MailDetailVo> getFolderMailPage(@Param("condition") MailSearchVo mailSearchVO);

    /**
     * 查询用户未读邮件分页数据
     *
     * @param page         分页对象
     * @param mailSearchVO 查询条件
     * @return 对象列表
     */
    Page<MailDetailVo> getUserUnReadPage(Page<MailDetailVo> page, @Param("condition") MailSearchVo mailSearchVO);

    /**
     * 查询用户未读邮件列表数据
     *
     * @param mailSearchVO 查询条件
     * @return 对象列表
     */
    List<MailDetailVo> getUserUnReadPage(@Param("condition") MailSearchVo mailSearchVO);

    /**
     * 关联邮件分页查询(仅分发邮件)
     *
     * @param mailSearchVO 查询条件
     * @return 对象列表
     */
    Page<MailDetailVo> getRelationMailPage(Page<MailDetailVo> page, @Param("condition") MailSearchVo mailSearchVO);


    /**
     * 关联箱邮件分页查询
     *
     * @param mailSearchVO 查询条件
     * @return 对象列表
     */
    Page<MailDetailVo> getClueMailPage(Page<MailDetailVo> page, @Param("condition") MailSearchVo mailSearchVO);

    /**
     * 重新加载我关联的邮箱账号概览信息
     *
     * @param orgId      组织ID
     * @param accountIds 邮箱账号ids
     * @param userId     用户ID
     * @return #{@link MailAccountOverviewVo}
     */
    List<MailAccountOverviewVo> getMyAccountOverview(@Param("orgId") Long orgId, @Param("accountIds") Set<Long> accountIds, @Param("userId") Long userId);

    /**
     * 查询无关联邮箱账号概览信息
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @return #{@link MailAccountOverviewVo}
     */
    List<MailAccountOverviewVo> getWithOutAccountOverview(@Param("orgId") Long orgId, @Param("userId") Long userId);


    /**
     * 查询组织内组织内邮箱回收站的所有邮件 包括收件和发件
     *
     * @param orgId 组织Id
     * @return int
     */
    Set<Long> getAllRecycleMailByOrgId(@Param("orgId") Long orgId);

    /**
     * 统计各邮箱账号邮件收发件数量
     *
     * @return #{@link MailFolderCountVo}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailFolderCountVo> getMailBoxCount(@Param("accountList") List<MailAccountVo> allSyncAccounts);

    /**
     * 查询用户邮件联系人
     *
     * @param userIds 用户ids
     * @return mailFrom
     */
    List<MailUserMailFromVo> getInboxMailFromByUserIds(@Param("userIds") List<Long> userIds, @Param("orgId") Long orgId);


    /**
     * 查询用户邮件联系人
     *
     * @param userIds   用户ids
     * @param startDate 开始时间
     * @param endDate   结束时间
     * @return #{@link MailUserMailFromVo}
     */
    List<MailUserMailFromVo> getSendMailFromByUserIds(@Param("userIds") List<Long> userIds,
                                                      @Param("orgId") Long orgId,
                                                      @Param("startDate") Date startDate,
                                                      @Param("endDate") Date endDate);

    /**
     * 根据发件人地址获取接收的邮件信息
     *
     * @param fromAddress 发件人地址的集合
     * @return 根据发件人地址获取的接收的邮件信息列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailInfo> getReceiveMailByFromAddress(@Param("fromAddress") Set<String> fromAddress);


    /**
     * 查询某段时间内某账号的所有未删除的邮件
     *
     * @param accountId 账号id
     * @param startDate 起始日期
     * @param endDate   截止日期
     * @return #{@link MailInfo}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailDetailVo> selectReceiveMails(@Param("accountId") Long accountId, @Param("startDate") Date startDate, @Param("endDate") Date endDate);

    /**
     * 物理删除邮件信息
     *
     * @param mailIds 删除邮件ids
     * @return 删除条数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicsMailsByMailIds(@Param("mailIds") List<Long> mailIds);

    /**
     * 更新被分发的邮件状态
     *
     * @param mailId       被分发的邮件id
     * @param isBeDispense 是否被分发
     */
    int updateBeDispenseMail(@Param("mailId") Long mailId, @Param("isBeDispense") Boolean isBeDispense, @Param("beDispenseType") Integer beDispenseType);

    /**
     * 清空已删除的邮件 (清空到回收站)
     *
     * @param accountId 邮箱账号id
     * @return 删除条数
     */
    List<Long> selectDeprecatedMailIdsForUpdate(@Param("accountId") Long accountId);

    int emptyDeprecatedByAccountId(@Param("accountId") Long accountId);

    /**
     * 覆盖更新邮件附件标识、主题、抄送人、密送人等字段
     *
     * @param mailInfos 收件收件
     */
    @InterceptorIgnore(tenantLine = "true")
    void coverUpdateReceiveMails(@Param("records") List<MailInfo> mailInfos);


    @InterceptorIgnore(tenantLine = "true", blockAttack = "true")
    void updateBatchUniqueKey(@Param("records") List<MailDetailVo> updateBatch);

    /**
     * 分页查询邮件列表
     *
     * @param accountId 账号ID
     * @return 邮件列表
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<MailDetailVo> selectUniqueKeyIsNullMails(Page<MailDetailVo> page, @Param("accountId") Long accountId);

    /**
     * 分页查询邮件列表
     *
     * @param accountId 账号ID
     * @return 邮件列表
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<MailInfo> selectReceiveMailsByAccountId(Page<MailInfo> page, @Param("accountId") Long accountId);

    /**
     * 获取用户线索邮件未读数量
     *
     * @param userId 用户id 等同于虚拟邮箱账号id
     * @return 线索邮件未读数量
     */
    int getUserClueMailNum(@Param("userId") Long userId);

    /**
     * 查询账号下所有未删除的垃圾邮件id
     *
     * @param accountId 账号id
     * @return 垃圾邮件id
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> getAllJunkByAccountId(@Param("accountId") Long accountId);


    /**
     * 查询一段时间内的垃圾邮件id
     *
     * @param saveTime 保存时间
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return 垃圾邮件id
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> getJunkMailIdsBySaveTime(@Param("saveTime") Integer saveTime, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 获取我的邮件数量
     *
     * @param reqDto 请求参数
     * @return 邮件数量
     */
    Integer getMyMails(@Param("reqDto") MyMailsDto reqDto);

    /**
     * 获取待处理邮件数量
     *
     * @param reqDto 请求参数
     * @return 邮件数量
     */
    @InterceptorIgnore(tenantLine = "true")
    Integer getMailNum(@Param("reqDto") MailNumDto reqDto);

    /**
     * 收件邮件统计
     *
     * @param reqDto 请求参数
     * @return 收件邮件统计结果
     */
    List<ReceiveMailCountVo> receiveMailCount(@Param("reqDto") ReceiveMailCountDto reqDto);

    /**
     * 收件数量统计
     *
     * @param reqDto 请求参数
     * @return 收件数量统计结果
     */
    List<CountByReceivedNumVo> countByReceivedNum(@Param("reqDto") CountByReceivedNumDto reqDto);

    /**
     * 邮件回复率统计
     *
     * @param reqDto 请求参数
     * @return 邮件回复率统计结果
     */
    List<MailResponseRateVo> mailResponseRate(@Param("reqDto") MailResponseRateDto reqDto);

    /**
     * 回复数量统计
     *
     * @param reqDto 请求参数
     * @return 回复数量统计结果
     */
    List<DownListVo> countByReplyNum(@Param("reqDto") CountByReplyNumDto reqDto);

    /**
     * 根据账号id和文件夹id查询所有邮件的uid
     *
     * @param accountId 账号id
     * @param folderId  文件夹id
     * @return 邮件uid集合
     */
    @InterceptorIgnore(tenantLine = "true")
    Set<String> queryAllUidByAccountIdAndFolder(@Param("accountId") Long accountId, @Param("folderId") Long folderId);

    /**
     * 更新邮件文件夹id
     *
     * @param updateMailFolderVos 更新邮件文件夹vo列表
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateMailFolderId(@Param("list") List<UpdateMailFolderVo> updateMailFolderVos);

    /**
     * 更新邮件回复id
     *
     * @param mailId      邮件id
     * @param replyMailId 回复邮件id
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateMailReplyId(@Param("mailId") Long mailId, @Param("replyMailId") Long replyMailId);

    /**
     * 获取最大uid
     *
     * @param accountId 账号id
     * @return 最大uid
     */
    @InterceptorIgnore(tenantLine = "true")
    UpdateMailFolderVo getFolderMaxUid(@Param("accountId") Long accountId);


    /**
     * 查询邮件详情
     *
     * @param messageIds 邮件messageIds
     * @param accountId  账号id
     * @return #{@link ist<MailInfo>}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailInfo> getUidNullMailsByMessageIdsAndAccountId(@Param("messageIds") Set<String> messageIds, @Param("accountId") Long accountId);

    /**
     * 查询回复邮件
     *
     * @param mailId 邮件id
     * @return 邮件基本信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailDetailVo> getReplayMailsByMailId(@Param("mailId") Long mailId);


    /**
     * 按账号和文件夹分组查询未读邮件数量
     *
     * @param accountIds 账号ids
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailFolderUnReadCountVo> getUnReadCountByAccountIds(@Param("accountIds") Set<Long> accountIds);

    /**
     * 根据邮件id查询邮件类型
     *
     * @param mailId 邮件id
     * @return 邮件类型
     */
    int getDispenseTypeByMailId(@Param("mailId") Long mailId);

    /**
     * 查询账号下的所有邮件ID (包括逻辑删除的)
     * @param accountId 账号ID
     * @return mailIds
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectMailIdsByAccountId(@Param("accountId") Long accountId);
}
