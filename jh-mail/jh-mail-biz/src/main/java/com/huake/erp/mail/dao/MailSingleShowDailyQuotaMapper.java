package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.mail.entity.MailSingleShowDailyQuota;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;

@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MailSingleShowDailyQuotaMapper extends BaseMapper<MailSingleShowDailyQuota> {

    @Insert("INSERT IGNORE INTO mail_single_show_daily_quota " +
            "(tenant_id, org_id, quota_subject_key, account_id, quota_date, daily_limit, " +
            "reserved_count, consumed_count) VALUES (#{tenantId}, #{orgId}, #{quotaSubjectKey}, " +
            "#{accountId}, #{quotaDate}, #{dailyLimit}, 0, 0) ON DUPLICATE KEY UPDATE " +
            "account_id=VALUES(account_id)")
    int insertIfAbsent(MailSingleShowDailyQuota quota);

    @Select("SELECT tenant_id, org_id, quota_subject_key, account_id, quota_date, daily_limit, " +
            "reserved_count, consumed_count, create_time, update_time FROM mail_single_show_daily_quota " +
            "WHERE tenant_id=#{tenantId} AND org_id=#{orgId} AND quota_subject_key=#{quotaSubjectKey} " +
            "AND quota_date=#{quotaDate}")
    MailSingleShowDailyQuota selectQuota(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
                                         @Param("quotaSubjectKey") String quotaSubjectKey,
                                         @Param("quotaDate") LocalDate quotaDate);

    @Select("SELECT tenant_id, org_id, quota_subject_key, account_id, quota_date, daily_limit, " +
            "reserved_count, consumed_count, create_time, update_time FROM mail_single_show_daily_quota " +
            "WHERE tenant_id=#{tenantId} AND org_id=#{orgId} AND quota_subject_key=#{quotaSubjectKey} " +
            "AND quota_date=#{quotaDate} FOR UPDATE")
    MailSingleShowDailyQuota selectQuotaForUpdate(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
                                                  @Param("quotaSubjectKey") String quotaSubjectKey,
                                                  @Param("quotaDate") LocalDate quotaDate);

    @Update("UPDATE mail_single_show_daily_quota SET consumed_count=consumed_count+#{count} " +
            "WHERE tenant_id=#{tenantId} AND org_id=#{orgId} AND quota_subject_key=#{quotaSubjectKey} " +
            "AND quota_date=#{quotaDate} AND reserved_count+consumed_count+#{count}<=daily_limit")
    int consume(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
                @Param("quotaSubjectKey") String quotaSubjectKey, @Param("quotaDate") LocalDate quotaDate,
                @Param("count") Integer count);

    @Update("UPDATE mail_single_show_daily_quota SET reserved_count=reserved_count+#{count} " +
            "WHERE tenant_id=#{tenantId} AND org_id=#{orgId} AND quota_subject_key=#{quotaSubjectKey} " +
            "AND quota_date=#{quotaDate} AND reserved_count+consumed_count+#{count}<=daily_limit")
    int reserve(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
                @Param("quotaSubjectKey") String quotaSubjectKey, @Param("quotaDate") LocalDate quotaDate,
                @Param("count") Integer count);

    @Update("UPDATE mail_single_show_daily_quota SET reserved_count=reserved_count-#{count}, " +
            "consumed_count=consumed_count+#{count} WHERE tenant_id=#{tenantId} AND org_id=#{orgId} " +
            "AND quota_subject_key=#{quotaSubjectKey} AND quota_date=#{quotaDate} " +
            "AND reserved_count>=#{count}")
    int activateReserved(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
                         @Param("quotaSubjectKey") String quotaSubjectKey,
                         @Param("quotaDate") LocalDate quotaDate,
                         @Param("count") Integer count);

    @Update("UPDATE mail_single_show_daily_quota SET reserved_count=#{reservedCount} " +
            "WHERE tenant_id=#{tenantId} AND org_id=#{orgId} AND quota_subject_key=#{quotaSubjectKey} " +
            "AND quota_date=#{quotaDate} AND #{reservedCount}>=0 AND #{reservedCount}+consumed_count<=daily_limit")
    int setReserved(@Param("tenantId") Long tenantId, @Param("orgId") Long orgId,
                    @Param("quotaSubjectKey") String quotaSubjectKey,
                    @Param("quotaDate") LocalDate quotaDate,
                    @Param("reservedCount") Integer reservedCount);
}
