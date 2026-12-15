package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.mail.api.dto.CountBySendNumDto;
import com.huake.erp.mail.api.dto.SelectMailInfoDto;
import com.huake.erp.mail.api.dto.SendMailCountDto;
import com.huake.erp.mail.api.dto.TotalBySendDto;
import com.huake.erp.mail.api.vo.CountBySendNumVo;
import com.huake.erp.mail.api.vo.SelectMailInfoVo;
import com.huake.erp.mail.api.vo.SendMailCountVo;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.vo.MailSearchVo;
import com.huake.erp.mail.vo.folder.UpdateMailFolderVo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 邮件发件内容信息表(MailSendInfo)表数据库访问层
 *
 * @author sunxk
 * @since 2023-02-23
 */
@Mapper
public interface MailSendInfoMapper extends BaseMapper<MailInfo> {

    /**
     * 重要邮件分页查询
     *
     * @param mailSearchVO 查询条件
     * @param page         分页对象
     * @return 对象列表
     */
    Page<MailDetailVo> getImportantlyPage(Page<MailDetailVo> page, @Param("condition") MailSearchVo mailSearchVO);

    /**
     * 发件箱收件箱已标记废弃邮件列表查询
     *
     * @param mailSearchVO 查询条件
     * @return 对象列表
     */
    List<MailDetailVo> getImportantlyPage(@Param("condition") MailSearchVo mailSearchVO);

    /**
     * 重要邮件列表查询
     *
     * @param mailSearchVO 查询条件
     * @return 对象列表
     */
    List<MailDetailVo> getDeprecatedPage(@Param("condition") MailSearchVo mailSearchVO);

    /**
     * 发件箱收件箱已标记废弃邮件分页查询
     *
     * @param mailSearchVO 查询条件
     * @param page         分页对象
     * @return 对象列表
     */
    Page<MailDetailVo> getDeprecatedPage(Page<MailDetailVo> page, @Param("condition") MailSearchVo mailSearchVO);

    /**
     * 回收站邮件分页查询 包含收件和发件
     *
     * @param mailSearchVO 查询条件
     * @param page         分页对象
     * @return 对象列表
     */
    Page<MailDetailVo> getRecyclePage(Page<MailDetailVo> page, @Param("condition") MailSearchVo mailSearchVO);


    /**
     * 更新邮件发送状态和messageId
     *
     * @param mailInfo 邮件内容信息
     * @return 实例对象
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateMailSendMessage(@Param("record") MailInfo mailInfo);

    /**
     * 只更新邮件发送状态
     *
     * @param mailIds    邮件id
     * @param sendStatus 发送状态
     * @return 实例对象
     */
    @InterceptorIgnore(tenantLine = "true")
    int onlyUpdateMailSendStatus(@Param("mailIds") Set<Long> mailIds, @Param("sendStatus") Integer sendStatus);

    /**
     * 物理删除邮件发件信息
     *
     * @param mailIds mailId
     * @return int
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicsDeleteMailSendInfo(@Param("mailIds") List<Long> mailIds);

    /**
     * 查询某段时间内某账号的所有未删除的邮件
     *
     * @param accountId 账号id
     * @param startDate 起始日期
     * @param endDate   截止日期
     * @return #{@link MailInfo}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailInfo> selectSendMailsByDate(@Param("accountId") Long accountId, @Param("startDate") Date startDate, @Param("endDate") Date endDate);

    @InterceptorIgnore(tenantLine = "true", blockAttack = "true")
    void updateBatchUniqueKey(@Param("records") List<MailInfo> updateBatch);

    /**
     * 分页查询邮件列表
     *
     * @param accountId 账号ID
     * @return 邮件列表
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<MailInfo> selectUniqueKeyIsNullMails(Page<MailInfo> page, @Param("accountId") Long accountId);

    /**
     * 更新发送邮件uid等字段
     *
     * @param mailSendInfos 需要更新的邮件信息
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateMailSendUid(@Param("records") List<MailInfo> mailSendInfos);

    /**
     * 发件数量统计
     *
     * @param reqDto 查询条件
     * @return 发件数量统计结果
     */
    List<SendMailCountVo> sendMailCount(@Param("reqDto") SendMailCountDto reqDto);

    /**
     * 查询邮件信息
     *
     * @param reqDto 查询条件
     * @return 邮件信息列表
     */
    List<SelectMailInfoVo> selectMailInfo(@Param("reqDto") SelectMailInfoDto reqDto);

    /**
     * 发件数量统计 (供应链报表)
     *
     * @param reqDto 查询条件
     * @return 发件数量统计结果
     */
    List<CountBySendNumVo> countBySendNum(@Param("reqDto") CountBySendNumDto reqDto);

    /**
     * 发件总数统计 (供应链报表)
     *
     * @param reqDto 查询条件
     * @return 发件总数
     */
    Long totalBySend(@Param("reqDto") TotalBySendDto reqDto);


    /**
     * 更新发件箱文件夹ID
     *
     * @param updateMailFolderVos 更新邮件文件夹信息VO列表
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateMailFolderId(@Param("list") List<UpdateMailFolderVo> updateMailFolderVos);

    /**
     * 根据账号ID和消息ID查询发件箱邮件
     *
     * @param accountId 账号ID
     * @param messageId 消息ID
     * @return 发件箱邮件列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailInfo> getMailsByAccountAndMessageId(@Param("accountId") Long accountId, @Param("messageId") String messageId);

    /**
     * 根据账号ID和消息ID列表批量查询邮件ID（仅查询mailId字段）
     *
     * @param accountId  账号ID
     * @param messageIds 消息ID列表
     * @return 邮件ID列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> getMailIdsByAccountAndMessageIds(@Param("accountId") Long accountId, @Param("messageIds") List<String> messageIds);

    /**
     * 根据发件人地址和发送日期查询发件箱邮件
     *
     * @param accountId   账号ID
     * @param fromAddress 发件人地址
     * @param sendDate    发送日期
     * @return 发件箱邮件列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailInfo> getMailsByFromAndSendDate(@Param("accountId") Long accountId, @Param("fromAddress") String fromAddress, @Param("sendDate") String sendDate);

    /**
     * 根据主题和接收地址查询发件箱邮件
     *
     * @param accountId   账号ID
     * @param subject     主题
     * @param fromAddress 接收地址
     * @return 发件箱邮件列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailInfo> getMailsLikeSubjectAndReceiveAddr(@Param("accountId") Long accountId, @Param("subject") String subject, @Param("fromAddress") String fromAddress);

    /**
     * 查询某账号下所有群发单显主记录的关联messageId（含主记录自身messageId与related_message_ids字段）
     * 用于发件箱IMAP同步时关联去重，避免群发单显副本被误判为新邮件入库。
     *
     * @param accountId 账号ID
     * @return 群发单显主记录列表（含messageId与relatedMessageIds字段）
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailInfo> getMassSingleShowMails(@Param("accountId") Long accountId);

}

