package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.mail.entity.MailSendErrorLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 邮件发送异常日志 Mapper 接口
 *
 * @author xiaokang
 * @since 2024-05-09
 */
@Mapper
public interface MailSendLogMapper extends JhBaseMapper<MailSendErrorLog> {


    /**
     * 批量插入
     *
     * @param records 批量插入的数据
     */
    @InterceptorIgnore(tenantLine = "true")
    void insertBatch(@Param("records") List<MailSendErrorLog> records);


    /**
     * 批量物理删除邮件联系人
     *
     * @param mailIds 邮件ids
     * @return int
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteByMailIds(@Param("mailIds") List<Long> mailIds);

    /**
     * 查询所有发送失败的邮件记录
     *
     * @return #{@link MailSendErrorLog}
     */
    @InterceptorIgnore(tenantLine = "true")
    Set<MailSendErrorLog> scanAllSendFailMail();

    /**
     * 根据邮件id查询邮件发送失败记录
     *
     * @param mailIds 邮件id
     * @return #{@link MailSendErrorLog}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailSendErrorLog> getByMailIds(@Param("mailIds") Set<Long> mailIds);

    /**
     * 根据邮件id更新邮件发送失败记录
     *
     * @param sendErrorLogs 邮件发送
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateFinalResult(@Param("records") List<MailSendErrorLog> sendErrorLogs);

}
