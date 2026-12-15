package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.mail.entity.MailContent;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 收件箱邮件正文
 *
 * @author xiaokang
 * @since 2024-01-24
 */
@Mapper
public interface MailContentMapper extends JhBaseMapper<MailContent> {

    /**
     * 批量插入收件箱邮件正文
     *
     * @param mailContents 收件箱邮件正文
     * @return 插入数量
     */
    int saveMailContents(@Param("records") List<MailContent> mailContents);

    /**
     * 批量修改收件箱邮件正文
     *
     * @param mailContents 收件箱邮件正文
     * @return 插入数量
     */
    int updateMailContents(@Param("records") List<MailContent> mailContents);

    /**
     * 物理删除邮件信息
     *
     * @param mailIds 删除邮件ids
     * @return 删除条数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicsDelMailsByMailIds(@Param("mailIds") Collection<Long> mailIds);


    /**
     * 批量查询邮件内容
     *
     * @param mailIds 邮件ids
     * @return #{@link MailSendContent}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailContent> selectByMailIds(@Param("mailIds") Collection<Long> mailIds);

    /**
     * 查询待迁移到OSS的邮件内容（过滤掉账号不存在的邮件）
     *
     * @param storageType          存储类型
     * @param limit                查询数量限制
     * @return 待迁移的邮件列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailContent> selectPendingMigrationBatch(@Param("storageType") Integer storageType, @Param("limit") Integer limit);
}

