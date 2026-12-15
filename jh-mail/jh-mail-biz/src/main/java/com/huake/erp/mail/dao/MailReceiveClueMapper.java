package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailReceiveClue;
import com.huake.erp.mail.vo.MailSearchVo;
import com.huake.erp.mail.vo.receive.MailDetailVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 线索邮件表数据库访问层
 *
 * @author 杨海生
 * @since 2025-8-1
 */
@Mapper
public interface MailReceiveClueMapper extends JhBaseMapper<MailReceiveClue> {

    /**
     * 批量插入线索邮件信息
     *
     * @param mailReceiveClues 线索邮件信息
     * @return 插入数量
     */
    int saveMailReceiveClues(@Param("records") List<MailReceiveClue> mailReceiveClues);

    /**
     * 根据原始邮件ID查询线索邮件
     *
     * @param sourceMailId 原始邮件ID
     * @return 线索邮件列表
     */
    List<MailReceiveClue> selectBySourceMailId(@Param("sourceMailId") Long sourceMailId);

    /**
     * 根据邮箱账户ID查询线索邮件
     *
     * @param accountId 邮箱账户ID
     * @return 线索邮件列表
     */
    List<MailReceiveClue> selectByAccountId(@Param("accountId") Long accountId);

    /**
     * 分页查询线索邮件
     *
     * @param page      分页对象
     * @param accountId 邮箱账户ID
     * @param isSeen    是否已读
     * @param isDeal    是否处理
     * @param isReplay  是否已回复
     * @return 线索邮件分页列表
     */
    Page<MailReceiveClue> selectPageByCondition(Page<MailReceiveClue> page,
                                                @Param("accountId") Long accountId,
                                                @Param("isSeen") Boolean isSeen,
                                                @Param("isDeal") Boolean isDeal,
                                                @Param("isReplay") Boolean isReplay);

    /**
     * 更新线索邮件处理状态
     *
     * @param mailId 邮件ID
     * @param isDeal 是否处理
     * @return 更新行数
     */
    int updateDealStatus(@Param("mailId") Long mailId, @Param("isDeal") Boolean isDeal);

    /**
     * 更新线索邮件已读状态
     *
     * @param mailId 邮件ID
     * @param isSeen 是否已读
     * @return 更新行数
     */
    int updateSeenStatus(@Param("mailId") Long mailId, @Param("isSeen") Boolean isSeen);

    /**
     * 更新线索邮件回复状态
     *
     * @param mailId   邮件ID
     * @param isReplay 是否已回复
     * @return 更新行数
     */
    int updateReplayStatus(@Param("mailId") Long mailId, @Param("isReplay") Boolean isReplay);

    /**
     * 根据组织ID统计线索邮件数量
     *
     * @param orgId 组织ID
     * @return 线索邮件数量
     */
    int countByOrgId(@Param("orgId") Long orgId);

    /**
     * 根据分发人查询线索邮件
     *
     * @param dispensePerson 分发人名称
     * @return 线索邮件列表
     */
    List<MailReceiveClue> selectByDispensePerson(@Param("dispensePerson") String dispensePerson);

    /**
     * 根据邮箱地址和用户ID查询线索邮件
     *
     * @param emails  邮箱地址
     * @param userIds 用户ID
     * @return 线索邮件列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailReceiveClue> getClueMailsByEmailsAndUserIds(@Param("emails") Set<String> emails, @Param("userIds") Set<Long> userIds);

    /**
     * 根据邮箱地址和用户ID查询要删除的线索邮件ID列表
     *
     * @param emails  邮箱地址
     * @param userIds 用户ID
     * @return 线索邮件ID列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> getClueMailIdsByEmailsAndUserIds(@Param("emails") Set<String> emails, @Param("userIds") Set<Long> userIds);

    /**
     * 物理删除线索邮件
     *
     * @param mailIds 邮件ID列表
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicsDeleteByMailIds(@Param("mailIds") List<Long> mailIds);

    /**
     * 线索邮件分页查询
     *
     * @param page      分页对象
     * @param condition 查询条件
     * @return 线索邮件分页列表
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<MailDetailVo> getClueMailPage(Page<MailDetailVo> page, @Param("condition") MailSearchVo condition);

    /**
     * 线索邮件列表查询
     *
     * @param condition 查询条件
     * @return 线索邮件分页列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailDetailVo> getClueMailPage(@Param("condition") MailSearchVo condition);

    /**
     * 查询用户所有的线索未读数
     *
     * @param userId 用户id
     * @return 线索未读数
     */
    Integer getUserClueMailUnReadNum(@Param("userId") Long userId);

    /**
     * 根据线索邮件ID查询线索邮件信息
     *
     * @param mailIds 线索邮件ID列表
     * @return 线索邮件信息列表
     */
    List<MailInfo> query4MailsByClueMailIds(@Param("mailIds") List<Long> mailIds);

    /**
     * 查询指定账号下被线索引用的邮件ID
     * @param accountId 账号ID
     * @return 邮件ID集合
     */
    List<Long> selectReferencedMailIds(@Param("accountId") Long accountId);

    /**
     * 根据账号ID物理删除线索邮件
     * @param accountId 账号ID
     * @return 删除行数
     */
    void deleteByAccountId(@Param("accountId") Long accountId);
}
