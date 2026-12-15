package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.mail.entity.MailReceiveSeenRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 收件箱邮件已读记录 mapper
 *
 * @author xiaokang
 * @since 2024-04-01
 */
@Mapper
public interface MailReceiveSeenRecordMapper extends BaseMapper<MailReceiveSeenRecord> {


    /**
     * 根据邮件id、userId查询已读记录
     *
     * @param mailIds 邮件ids
     * @param userId  用户id
     * @return #{@link MailReceiveSeenRecord} 已读记录
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailReceiveSeenRecord> getMailSeenRecord(@Param("mailIds") Set<Long> mailIds, @Param("userId") Long userId);

    /**
     * 保存收件箱邮件已读记录
     *
     * @param recordList 邮件接收已读记录列表
     * @return 保存数量
     */
    int saveMailReceiveSeenRecord(@Param("records") List<MailReceiveSeenRecord> recordList);

    /**
     * 删除收件箱邮件已读记录
     *
     * @param mailIds 邮件ids
     * @param userId  用户id
     */
    @InterceptorIgnore(tenantLine = "true")
    void deleteSeenRecord(@Param("mailIds") Set<Long> mailIds, @Param("userId") Long userId);
}

