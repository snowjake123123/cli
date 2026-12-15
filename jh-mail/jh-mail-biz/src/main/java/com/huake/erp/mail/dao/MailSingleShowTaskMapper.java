package com.huake.erp.mail.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.mail.entity.MailSingleShowTask;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.Collection;
import java.util.List;

@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MailSingleShowTaskMapper extends BaseMapper<MailSingleShowTask> {

    @Insert("INSERT IGNORE INTO mail_single_show_task " +
            "(task_id,mail_id,tenant_id,org_id,account_id,submit_user_id,request_id,request_payload_hash," +
            "task_mode,quota_date,planned_start_at,actual_activated_at,recipient_count,quota_state,task_state," +
            "version,current_revision,min_interval_seconds,max_interval_seconds,quota_subject_key," +
            "sender_fingerprint,projection_pending,success_count,failed_count,unknown_count,create_time,update_time) " +
            "VALUES " +
            "(#{taskId},#{mailId},#{tenantId},#{orgId},#{accountId},#{submitUserId},#{requestId}," +
            "#{requestPayloadHash},#{taskMode},#{quotaDate},#{plannedStartAt},#{actualActivatedAt}," +
            "#{recipientCount},#{quotaState},#{taskState},#{version},#{currentRevision}," +
            "#{minIntervalSeconds},#{maxIntervalSeconds},#{quotaSubjectKey},#{senderFingerprint},1," +
            "0,0,0,NOW(),NOW())")
    int insertIgnore(MailSingleShowTask task);

    @Select("SELECT * FROM mail_single_show_task WHERE tenant_id=#{tenantId} AND org_id=#{orgId} " +
            "AND account_id=#{accountId} AND request_id=#{requestId} FOR UPDATE")
    MailSingleShowTask selectByRequestIdForUpdate(@Param("tenantId") Long tenantId,
                                                  @Param("orgId") Long orgId,
                                                  @Param("accountId") Long accountId,
                                                  @Param("requestId") String requestId);

    @Select("SELECT * FROM mail_single_show_task WHERE mail_id=#{mailId}")
    MailSingleShowTask selectByMailId(@Param("mailId") Long mailId);

    @Select("SELECT * FROM mail_single_show_task WHERE mail_id=#{mailId} FOR UPDATE")
    MailSingleShowTask selectByMailIdForUpdate(@Param("mailId") Long mailId);

    @Select({"<script>",
            "SELECT * FROM mail_single_show_task WHERE mail_id IN",
            "<foreach collection='mailIds' item='mailId' open='(' separator=',' close=')'>",
            "#{mailId}",
            "</foreach>",
            "ORDER BY task_id FOR UPDATE",
            "</script>"})
    List<MailSingleShowTask> selectByMailIdsForUpdate(@Param("mailIds") Collection<Long> mailIds);

    @Select("SELECT task.* FROM mail_info mail INNER JOIN mail_single_show_task task " +
            "ON task.mail_id=mail.mail_id WHERE mail.account_id=#{accountId} " +
            "AND mail.is_deprecated=1 ORDER BY task.task_id FOR UPDATE")
    List<MailSingleShowTask> selectByDeprecatedAccountForUpdate(@Param("accountId") Long accountId);

    @Select("SELECT * FROM mail_single_show_task WHERE task_id=#{taskId} FOR UPDATE")
    MailSingleShowTask selectByIdForUpdate(@Param("taskId") Long taskId);

    @Select("SELECT * FROM mail_single_show_task WHERE task_state='WAITING_START' " +
            "AND actual_activated_at IS NULL AND planned_start_at<=NOW() ORDER BY planned_start_at,task_id LIMIT #{limit}")
    List<MailSingleShowTask> selectDueActivation(@Param("limit") int limit);

    @Select("SELECT task_id FROM mail_single_show_task WHERE tenant_id=#{tenantId} AND org_id=#{orgId} " +
            "AND account_id=#{accountId} " +
            "AND (task_state IN ('WAITING_START','BLOCKED_REVIEW','READY','SENDING') " +
            "OR (projection_pending=1 " +
            "AND task_state IN ('COMPLETED','PARTIAL_FAILED','FAILED','UNKNOWN'))) " +
            "ORDER BY task_id FOR UPDATE")
    List<Long> selectNonTerminalTaskIdsByAccountIdForUpdate(@Param("tenantId") Long tenantId,
                                                             @Param("orgId") Long orgId,
                                                             @Param("accountId") Long accountId);

    @Select("SELECT task.task_id FROM mail_single_show_task task " +
            "INNER JOIN mail_info mail ON mail.mail_id=task.mail_id " +
            "WHERE task.projection_pending=1 " +
            "AND task.task_state IN ('COMPLETED','PARTIAL_FAILED','FAILED','UNKNOWN') " +
            "ORDER BY task.update_time,task.task_id LIMIT #{limit}")
    List<Long> selectProjectionRepairTaskIds(@Param("limit") int limit);

    @Update("UPDATE mail_single_show_task SET quota_state='CONSUMED',task_state='READY'," +
            "actual_activated_at=NOW(),min_interval_seconds=#{minInterval},max_interval_seconds=#{maxInterval}," +
            "sender_fingerprint=#{senderFingerprint},version=version+1,update_time=NOW() " +
            "WHERE task_id=#{taskId} AND version=#{expectedVersion} AND task_state='WAITING_START' " +
            "AND actual_activated_at IS NULL AND planned_start_at<=NOW()")
    int activate(@Param("taskId") Long taskId, @Param("expectedVersion") Long expectedVersion,
                 @Param("minInterval") Integer minInterval, @Param("maxInterval") Integer maxInterval,
                 @Param("senderFingerprint") String senderFingerprint);

    @Update("UPDATE mail_single_show_task SET quota_state='UNRESERVED',task_state='BLOCKED_REVIEW'," +
            "last_error=#{reason},version=version+1,update_time=NOW() WHERE task_id=#{taskId} " +
            "AND version=#{expectedVersion} AND task_state='WAITING_START' AND actual_activated_at IS NULL")
    int blockExpiredReservation(@Param("taskId") Long taskId,
                                @Param("expectedVersion") Long expectedVersion,
                                @Param("reason") String reason);

    @Update("UPDATE mail_single_show_task SET task_state=#{taskState},quota_state=#{quotaState}," +
            "quota_date=#{quotaDate},planned_start_at=#{plannedStartAt},recipient_count=#{recipientCount}," +
            "current_revision=#{currentRevision},version=version+1,modified_at=NOW(),modified_by=#{modifiedBy}," +
            "update_time=NOW() WHERE task_id=#{taskId} AND version=#{version} " +
            "AND actual_activated_at IS NULL AND task_state IN ('WAITING_START','BLOCKED_REVIEW')")
    int updateBeforeStart(MailSingleShowTask task);

    @Update("UPDATE mail_single_show_task SET submit_user_id=#{task.submitUserId}," +
            "request_id=#{task.requestId},request_payload_hash=#{task.requestPayloadHash}," +
            "task_mode=#{task.taskMode},quota_date=#{task.quotaDate},planned_start_at=#{task.plannedStartAt}," +
            "actual_activated_at=#{task.actualActivatedAt},actual_first_send_at=NULL," +
            "recipient_count=#{task.recipientCount},quota_state=#{task.quotaState},task_state=#{task.taskState}," +
            "current_revision=#{task.currentRevision},min_interval_seconds=#{task.minIntervalSeconds}," +
            "max_interval_seconds=#{task.maxIntervalSeconds},quota_subject_key=#{task.quotaSubjectKey}," +
            "sender_fingerprint=#{task.senderFingerprint},projection_pending=1,success_count=0,failed_count=0," +
            "unknown_count=0,cancelled_at=NULL,cancelled_by=NULL,modified_at=NOW()," +
            "modified_by=#{task.submitUserId},last_error=NULL,version=version+1,update_time=NOW() " +
            "WHERE task_id=#{task.taskId} AND version=#{expectedVersion} AND actual_activated_at IS NULL " +
            "AND task_state IN ('WAITING_START','BLOCKED_REVIEW')")
    int replaceBeforeStart(@Param("task") MailSingleShowTask task,
                           @Param("expectedVersion") Long expectedVersion);

    @Update("UPDATE mail_single_show_task SET task_state='CANCELLED',quota_state=#{quotaState}," +
            "cancelled_at=NOW(),cancelled_by=#{cancelledBy},version=version+1,update_time=NOW() " +
            "WHERE task_id=#{taskId} AND version=#{expectedVersion} AND actual_activated_at IS NULL " +
            "AND task_state IN ('WAITING_START','BLOCKED_REVIEW')")
    int cancelBeforeStart(@Param("taskId") Long taskId, @Param("expectedVersion") Long expectedVersion,
                          @Param("quotaState") String quotaState, @Param("cancelledBy") Long cancelledBy);

    @Update("UPDATE mail_single_show_task SET submit_user_id=#{task.submitUserId}," +
            "request_id=#{task.requestId},request_payload_hash=#{task.requestPayloadHash}," +
            "task_mode=#{task.taskMode},quota_date=#{task.quotaDate},planned_start_at=#{task.plannedStartAt}," +
            "actual_activated_at=#{task.actualActivatedAt},actual_first_send_at=NULL," +
            "recipient_count=#{task.recipientCount},quota_state=#{task.quotaState},task_state=#{task.taskState}," +
            "current_revision=#{task.currentRevision},min_interval_seconds=#{task.minIntervalSeconds}," +
            "max_interval_seconds=#{task.maxIntervalSeconds},quota_subject_key=#{task.quotaSubjectKey}," +
            "sender_fingerprint=#{task.senderFingerprint},projection_pending=1,success_count=0,failed_count=0," +
            "unknown_count=0,cancelled_at=NULL,cancelled_by=NULL,modified_at=NOW()," +
            "modified_by=#{task.submitUserId},last_error=NULL,version=version+1,update_time=NOW() " +
            "WHERE task_id=#{task.taskId} AND version=#{expectedVersion} AND task_state='CANCELLED' " +
            "AND actual_activated_at IS NULL")
    int rearmCancelled(@Param("task") MailSingleShowTask task,
                       @Param("expectedVersion") Long expectedVersion);

    @Update("UPDATE mail_single_show_task SET task_state=#{taskState},success_count=#{successCount}," +
            "failed_count=#{failedCount},unknown_count=#{unknownCount},last_error=#{lastError}," +
            "actual_first_send_at=COALESCE(actual_first_send_at,#{firstSendAt}),projection_pending=1," +
            "update_time=NOW() " +
            "WHERE task_id=#{taskId}")
    int updateAggregate(@Param("taskId") Long taskId, @Param("taskState") String taskState,
                        @Param("successCount") Integer successCount, @Param("failedCount") Integer failedCount,
                        @Param("unknownCount") Integer unknownCount, @Param("lastError") String lastError,
                        @Param("firstSendAt") java.util.Date firstSendAt);

    @Update("UPDATE mail_single_show_task SET projection_pending=0 WHERE task_id=#{taskId}")
    int markProjectionRefreshed(@Param("taskId") Long taskId);
}
