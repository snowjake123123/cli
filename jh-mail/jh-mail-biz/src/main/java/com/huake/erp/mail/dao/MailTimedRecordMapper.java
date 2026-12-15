package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.mail.entity.MailTimedRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 邮件定时发送任务表(MailTimedRecord)表数据库访问层
 *
 * @author sunxk
 * @since 2023-10-08
 */
@Mapper
public interface MailTimedRecordMapper extends BaseMapper<MailTimedRecord> {

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    MailTimedRecord queryById(Long id);


    /**
     * 查询所有未发送的定时邮件任务
     *
     * @return #{@link MailTimedRecord}
     */
    @InterceptorIgnore(tenantLine = "true")
    List<MailTimedRecord> scanAllUnTimed();

    /**
     * 更新邮件定时发送任务状态
     *
     * @param records 任务
     * @return int
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateTimedStatus(@Param("records") List<MailTimedRecord> records);

    /**
     * 删除定时邮件
     *
     * @param accountId 邮箱账号id
     * @param mailId    邮件id
     */
    int deleteTimedRecord(@Param("accountId") Long accountId, @Param("mailId") Long mailId);

    /**
     * 删除定时邮件
     *
     * @param mailIds 邮件ids
     * @return int
     */
    int deleteTimedRecordByMailIds(@Param("mailIds") List<Long> mailIds);

    int deleteProjectionByMailId(@Param("mailId") Long mailId);

    int updateMassSingleShowProjection(@Param("mailId") Long mailId,
                                       @Param("expectSendTime") java.util.Date expectSendTime,
                                       @Param("utcZoneCode") String utcZoneCode,
                                       @Param("zoneSendTime") java.util.Date zoneSendTime);

    int cancelMassSingleShowProjection(@Param("mailId") Long mailId);

    int completeMassSingleShowProjection(@Param("mailId") Long mailId,
                                         @Param("executeStatus") Integer executeStatus);

    int deleteOrdinaryByAccountId(@Param("accountId") Long accountId);
}
