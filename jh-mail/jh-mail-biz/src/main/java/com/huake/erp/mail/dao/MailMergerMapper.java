package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.mail.entity.MailMerger;
import com.huake.erp.business.vo.mail.MailArchiveInfo;
import com.huake.erp.mail.vo.MailMergerUpsertVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 邮件归并表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-09-12
 */
@Mapper
public interface MailMergerMapper extends BaseMapper<MailMerger> {

    /**
     * 根据邮件ids查询归并档案信息
     *
     * @param mailIds 邮件ids
     * @return 归并记录
     */
    List<MailArchiveInfo> getMergerArchiveByMailIds(@Param("mailIds") List<Long> mailIds);

    /**
     * 根据归并业务id查询归并信息
     *
     * @param sourceBillIds 归并业务ids
     * @return 返回归并信息
     */
    List<MailMerger> getMergerRecordBySourceBillId(@Param("sourceBillIds") Set<Long> sourceBillIds);

    /**
     * 取消归并
     *
     * @param upsertVo 归并信息
     * @return 是否成功
     */
    int cancelMerger(@Param("record") MailMergerUpsertVo upsertVo);


    /**
     * 判断是否归并邮件
     *
     * @param mailId 邮件id
     * @return true or false
     */
    @InterceptorIgnore(tenantLine = "true")
    Long isMergerMail(@Param("mailId") Long mailId);

    /**
     * 取消邮件所有归并记录
     *
     * @param mailId 邮件id
     * @return 邮件归并数据
     */
    int cancelAll(@Param("mailId") Long mailId);

    /**
     * 查询邮件归并记录
     *
     * @param mailId 邮件ID
     * @return 邮件归并记录
     */
    MailMerger getMergerByMailId(@Param("mailId") Long mailId, @Param("objId") Long objId);

    List<MailMerger> getByCustomerIds(@Param("customerIds") List<Long> customerIds);

    /**
     * 查询指定账号下被归并引用的邮件ID
     * @param accountId 账号ID
     * @return 邮件ID集合
     */
    List<Long> selectReferencedMailIds(@Param("accountId") Long accountId);
}
