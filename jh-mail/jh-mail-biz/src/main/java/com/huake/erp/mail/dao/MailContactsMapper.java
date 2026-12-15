package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.mail.entity.MailContacts;
import com.mysql.cj.jdbc.exceptions.MySQLTransactionRollbackException;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 邮件联系人邮箱 Mapper 接口
 *
 * @author heyangyang
 * @since 2024-03-03
 */
@Mapper
public interface MailContactsMapper extends JhBaseMapper<MailContacts> {

    /**
     * 批量收件箱信息插入
     *
     * @param records 收件箱信息
     */
    @InterceptorIgnore(tenantLine = "true")
    @Retryable(value = {MySQLTransactionRollbackException.class}, backoff = @Backoff(delay = 100))
    void insertBatch(@Param("records") List<MailContacts> records);


    /**
     * 查询邮件的联系人记录
     *
     * @param mailId 邮件id
     * @return #{@link MailContacts}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailContacts> queryByMailId(@Param("mailId") Long mailId);

    /**
     * 物理删除邮件信息
     *
     * @param mailIds 删除邮件ids
     * @return 删除条数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicsDelMailsByMailIds(@Param("mailIds") Collection<Long> mailIds);

    /**
     * 根据邮件ID集合获取联系人地址列表
     *
     * @param mailIds 邮件ID的集合
     * @return #{@link MailContacts}
     */
    List<MailContacts> getContactAddressByMailIds(@Param("mailIds") Set<Long> mailIds);

    /**
     * 游标分页查询需要迁移的联系人数据
     *
     * @param lastMaxId 上一批次最大ID（首次传0）
     * @param limit     每页数量
     * @return 联系人映射列表，包含id, account_id, contact_address, contact_alias
     */
    @InterceptorIgnore(tenantLine = "true")
    @MapKey("id")
    List<Map<String, Object>> selectContactsForMigrationCursor(@Param("lastMaxId") long lastMaxId, @Param("limit") int limit);

    /**
     * 根据邮箱地址获取邮件昵称信息
     *
     * @param orgId  组织id
     * @param addressList 邮件地址
     * @return 联系人昵称列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailContacts> searchMailNicknameFromAddress(@Param("orgId") Long orgId, @Param("addressList") Set<String> addressList);
}
