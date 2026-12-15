package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailReceiveDispense;
import com.huake.erp.mail.vo.receive.MailDispenseAccountVo;
import com.huake.erp.mail.vo.receive.MailDispenseRecordVo;
import com.huake.erp.mail.vo.receive.MailDispenseSearchVo;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 邮件收件分发信息
 *
 * @author xiaokang
 * @since 2024-03-31
 */
@Mapper
public interface MailReceiveDispenseMapper extends JhBaseMapper<MailReceiveDispense> {


    /**
     * 根据邮件ID获取邮件派发详情
     *
     * @param dispenseIds 邮件的唯一标识符
     * @return MailReceiveDispense 邮件派发的详细信息对象
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailReceiveDispense> getMailByDispenseIds(@Param("dispenseIds") List<Long> dispenseIds);

    /**
     * 根据源邮件ID查询分发邮件id
     *
     * @param sourceMailIds 源邮件ID
     * @param dispenseType  类型 1-分发 2-归并
     * @return 分发邮件id
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailReceiveDispense> getMailsBySourceMailIds(@Param("sourceMailIds") Collection<Long> sourceMailIds, @Param("dispenseType") Integer dispenseType);


    /**
     * 物理删除邮件信息
     *
     * @param mailIds 删除邮件ids
     * @return 删除条数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicsMailsByDispenseIds(@Param("dispenseIds") Collection<Long> mailIds);

    /**
     * 分发记录查询
     *
     * @param searchVo 查询条件
     * @return 分发记录
     */
    Page<MailDispenseRecordVo> getAuthDispenseRecord(Page<MailDispenseRecordVo> page, @Param("condition") MailDispenseSearchVo searchVo);

    /**
     * 查询邮件分发记录
     *
     * @param sourceMailId 被分发邮件ID
     * @param dispenseType 类型 1-分发 2-归并
     */
    List<MailDispenseAccountVo> getDispenseRecord(@Param("sourceMailId") Long sourceMailId, @Param("dispenseType") Integer dispenseType);

    /**
     * 查询管辖范围内的邮件分发记录的被分发人
     *
     * @param searchVo 查询条件
     * @return 分发人
     */
    List<DownListVo> getAuthDispensePerson(@Param("condition") MailDispenseSearchVo searchVo);

    /**
     * 查询管辖范围内的邮件分发记录的分发人
     *
     * @param searchVo 搜索条件
     * @return 源邮件分发人
     */
    List<DownListVo> getAuthSourcePerson(@Param("condition") MailDispenseSearchVo searchVo);

    /**
     * 根据分发记录ID查询邮件信息
     *
     * @param dispenseIds 邮件分发ID列表
     * @return 发送人邮箱列表
     */
    List<MailInfo> query4MailsByDispenseIds(@Param("dispenseIds") List<Long> dispenseIds);

    /**
     * 查询指定账号下被分发引用的原始邮件ID
     * @param accountId 账号ID
     * @return 原始邮件ID集合
     */
    List<Long> selectReferencedMailIds(@Param("accountId") Long accountId);

    /**
     * 根据账号ID物理删除分发记录
     * @param accountId 账号ID
     */
    void deleteByAccountId(@Param("accountId") Long accountId);
}

