package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.mail.entity.MailSendTrace;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 发件箱邮件已读追踪
 *
 * @author xiaokang
 * @since 2024-04-08
 */
@Mapper
public interface MailSendTraceMapper extends BaseMapper<MailSendTrace> {


    /**
     * 查询邮件追踪记录
     *
     * @param mailId 追踪邮件id
     * @return #{@link MailSendTrace}
     */
    @InterceptorIgnore(tenantLine = "true")
    MailSendTrace getTraceRecordByMailId(@Param("mailId") Long mailId);

    /**
     * 保存邮件追踪记录
     *
     * @param sendTrace 邮件追踪记录
     * @return int
     */
    int saveTraceRecord(@Param("record") MailSendTrace sendTrace);
}

