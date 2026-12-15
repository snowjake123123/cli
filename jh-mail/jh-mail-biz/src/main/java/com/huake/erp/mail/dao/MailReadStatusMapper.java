package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.mail.entity.MailReadStatus;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 邮件读信状态表数据访问层
 *
 * @author 杨海生
 * @since 2026-01-29
 */
@Mapper
public interface MailReadStatusMapper extends BaseMapper<MailReadStatus> {

    /**
     * 根据邮件ID查询读信状态列表
     *
     * @param mailId 邮件ID
     * @return 读信状态列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailReadStatus> getByMailId(@Param("mailId") Long mailId);

    /**
     * 根据邮件ID和邮箱账号查询读信状态
     *
     * @param mailId    邮件ID
     * @param accountNo 邮箱账号
     * @return 读信状态
     */
    @InterceptorIgnore(tenantLine = "true")
    MailReadStatus getByMailIdAndAccountNo(@Param("mailId") Long mailId, @Param("accountNo") String accountNo);

    /**
     * 根据主键ID查询
     * @param id 主键ID
     * @return 读信状态
     */
    @InterceptorIgnore(tenantLine = "true")
    MailReadStatus getById(@Param("id") Long id);

    /**
     * 批量查询邮件的读信状态
     *
     * @param mailIds 邮件ID列表
     * @return 读信状态列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailReadStatus> getByMailIds(@Param("mailIds") List<Long> mailIds);
}
