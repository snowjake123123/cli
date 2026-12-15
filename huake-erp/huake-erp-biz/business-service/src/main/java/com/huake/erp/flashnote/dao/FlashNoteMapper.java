package com.huake.erp.flashnote.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Date;

/**
 * AI 云记录音 Mapper。
 *
 * <p>后台任务（处理流水线、到期清理）没有登录用户，相关语句都忽略租户条件，按主键操作。
 * 阶段推进全部是带「当前阶段」条件的更新：多实例同时处理同一条时只有一个生效。</p>
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Mapper
public interface FlashNoteMapper extends BaseMapper<FlashNote> {

    /** 仅本次认领且租约仍有效的执行者可改变状态。 */
    String OWNED_STAGE = " WHERE note_id = #{note.noteId} AND status = #{note.status} AND delete_flag = 0 "
            + "AND redo_seq <=> #{note.redoSeq} AND stage_time <=> #{note.stageTime} "
            + "AND lease_until = #{note.leaseUntil} AND lease_until >= NOW() ";

    /**
     * 待处理的云记：还在处理中、且没有实例正在处理（租约为空或已过期），等得久的在前。
     *
     * @param limit 条数
     * @return 云记
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM fn_note WHERE delete_flag = 0 "
            + "AND status IN ('EXTRACTING', 'SUBMITTING', 'TRANSCRIBING', 'TRANSCRIBED') "
            + "AND (lease_until IS NULL OR lease_until < NOW()) ORDER BY stage_time LIMIT #{limit}")
    List<FlashNote> selectDue(@Param("limit") int limit);

    /**
     * 按主键读（后台任务用，不带租户条件）。
     *
     * @param noteId 云记
     * @return 云记
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM fn_note WHERE note_id = #{noteId} AND delete_flag = 0")
    FlashNote selectForTask(@Param("noteId") Long noteId);

    /**
     * 锁住一条云记（删除、到期清理先锁它，和后台整理推进阶段串行）。须在事务里调用，且是事务里的第一条读，
     * 之后的普通查询才看得到锁住前别的事务刚提交的数据。
     *
     * @param noteId 云记
     * @return 云记 id，不存在为 null
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT note_id FROM fn_note WHERE note_id = #{noteId} FOR UPDATE")
    Long lockNote(@Param("noteId") Long noteId);

    /**
     * 后台恢复身份前确认记录人仍是该租户、组织的有效业务账号。
     *
     * @param note 云记（取记录人、组织、租户）
     * @return 记录人是否仍有效
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT EXISTS(SELECT 1 FROM sys_user WHERE user_id = #{note.createBy} AND org_id = #{note.orgId} "
            + "AND tenant_id = #{note.tenantId} AND delete_flag = 0 AND user_status = 0)")
    boolean activeCreator(@Param("note") FlashNote note);

    /**
     * 认领一步处理：拿到租约返回 1，别的实例正在处理返回 0。
     *
     * @param note 认领前的记录快照
     * @param lease 本次租约到期时间
     * @return 是否认领到
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("UPDATE fn_note SET lease_until = #{lease} WHERE note_id = #{note.noteId} AND delete_flag = 0 "
            + "AND status = #{note.status} AND redo_seq <=> #{note.redoSeq} AND stage_time <=> #{note.stageTime} "
            + "AND lease_until <=> #{note.leaseUntil} AND (lease_until IS NULL OR lease_until < NOW()) AND #{lease} > NOW()")
    int claim(@Param("note") FlashNote note, @Param("lease") Date lease);

    /**
     * 这一步暂时没结果（转写任务还在跑）：过一会儿再看。
     *
     * @param note  云记
     * @param seconds 多少秒后再看
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("UPDATE fn_note SET lease_until = DATE_ADD(NOW(), INTERVAL #{seconds} SECOND)" + OWNED_STAGE)
    int waitFor(@Param("note") FlashNote note, @Param("seconds") long seconds);

    /**
     * 这一步出错：重试次数加一，过一会儿重试。
     *
     * @param note  云记
     * @param seconds 多少秒后重试
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("UPDATE fn_note SET retry_count = retry_count + 1, lease_until = DATE_ADD(NOW(), INTERVAL #{seconds} SECOND) "
            + OWNED_STAGE)
    int retryLater(@Param("note") FlashNote note, @Param("seconds") long seconds);

    /**
     * 原文件已整理成正式录音：记下录音文件，进入待提交。须与登记录音文件在同一事务。
     *
     * @param note        云记
     * @param audioFileId 录音文件（sys_file）
     * @param durationSec 时长（秒，读不到传 null 保持原值）
     * @return 是否推进成功
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("UPDATE fn_note SET audio_file_id = #{audioFileId}, duration_sec = IFNULL(#{durationSec}, duration_sec), "
            + "source_key = NULL, status = 'SUBMITTING', stage_time = NOW(), lease_until = NULL, retry_count = 0 "
            + OWNED_STAGE + "AND audio_cleaned = 0")
    int audioReady(@Param("note") FlashNote note, @Param("audioFileId") Long audioFileId, @Param("durationSec") Integer durationSec);

    /**
     * 转写任务已提交：记下任务号，进入转写中。
     *
     * @param note 云记
     * @param taskId jh-ai 任务号
     * @return 是否推进成功
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("UPDATE fn_note SET asr_task_id = #{taskId}, status = 'TRANSCRIBING', stage_time = NOW(), lease_until = NULL "
            + OWNED_STAGE)
    int submitted(@Param("note") FlashNote note, @Param("taskId") String taskId);

    /**
     * 转写任务因 AI 平台暂时故障失败：回到待提交，沿用原请求 ID 重新提交（重试次数加一，提交和转写共用一个上限）。
     * 供应商排队超时时原任务往往还在跑，jh-ai 按原请求 ID 接着查它，不会让供应商再转写、再计费一遍；
     * 供应商明确失败的任务 jh-ai 自己换新任务。
     *
     * @param note  云记
     * @param seconds 多少秒后再提交
     * @return 是否推进成功
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("UPDATE fn_note SET asr_task_id = NULL, status = 'SUBMITTING', stage_time = NOW(), "
            + "retry_count = retry_count + 1, lease_until = DATE_ADD(NOW(), INTERVAL #{seconds} SECOND) "
            + OWNED_STAGE)
    int resubmit(@Param("note") FlashNote note, @Param("seconds") long seconds);

    /**
     * 转写结果已入库：清任务号，进入待生成纪要。和写转写段落在同一个事务里。
     *
     * @param note 云记
     * @return 是否推进成功
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("UPDATE fn_note SET asr_task_id = NULL, transcribed_at = NOW(), status = 'TRANSCRIBED', stage_time = NOW(), "
            + "lease_until = NULL, retry_count = 0" + OWNED_STAGE)
    int transcribed(@Param("note") FlashNote note);

    /**
     * 记下生成纪要已提交的 jh-ai 任务号（纪要分段时有多个）。
     *
     * @param note  云记
     * @param tasks 幂等键 → 任务号（JSON）
     * @return 是否生效（这一步已被别人推进、云记已删时为 0）
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("UPDATE fn_note SET summary_tasks = #{tasks}" + OWNED_STAGE)
    int summaryTasks(@Param("note") FlashNote note, @Param("tasks") String tasks);

    /**
     * 纪要已生成：处理完成。
     *
     * @param note 云记
     * @param title  标题（用户没起标题时用纪要主题；不改传 null）
     * @return 是否推进成功
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("UPDATE fn_note SET title = IFNULL(#{title}, title), summarized_at = NOW(), status = 'SUMMARIZED', "
            + "stage_time = NOW(), lease_until = NULL, retry_count = 0, fail_reason = NULL, summary_tasks = NULL "
            + OWNED_STAGE)
    int summarized(@Param("note") FlashNote note, @Param("title") String title);

    /**
     * 处理失败：记下原因，等用户重试。
     *
     * @param note 云记
     * @param reason 原因（可直接展示）
     * @return 是否生效
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("UPDATE fn_note SET status = 'FAILED', fail_reason = #{reason}, asr_task_id = NULL, summary_tasks = NULL, "
            + "stage_time = NOW(), lease_until = NULL" + OWNED_STAGE)
    int failed(@Param("note") FlashNote note, @Param("reason") String reason);

    /**
     * 原文件已不存在：处理失败，并清掉原文件 key，重试入口据此不再提供「重新转写」（只能重新上传）。
     *
     * @param note   云记
     * @param reason 原因（可直接展示）
     * @return 是否生效
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("UPDATE fn_note SET status = 'FAILED', fail_reason = #{reason}, source_key = NULL, stage_time = NOW(), lease_until = NULL"
            + OWNED_STAGE)
    int sourceLost(@Param("note") FlashNote note, @Param("reason") String reason);

    /**
     * 用户重试 / 重新生成纪要：只有处理已结束（完成或失败）的云记能重来，处理中的不受影响，
     * 所以「重新生成」和后台自动生成不会同时跑。
     *
     * @param noteId 云记
     * @param status 从哪一步重来（SUBMITTING 重新转写 / TRANSCRIBED 重新生成纪要）
     * @return 是否生效
     */
    @Update("UPDATE fn_note SET status = #{status}, redo_seq = redo_seq + 1, stage_time = NOW(), lease_until = NULL, "
            + "retry_count = 0, fail_reason = NULL, summary_tasks = NULL WHERE note_id = #{noteId} AND delete_flag = 0 AND status IN ('SUMMARIZED', 'FAILED')")
    int restart(@Param("noteId") Long noteId, @Param("status") String status);

    /**
     * 录音已到期或删除后待确认 OSS 清理的云记。
     *
     * @return 云记
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT note_id, tenant_id, delete_flag, audio_file_id, source_key FROM fn_note WHERE audio_cleaned = 0 "
            + "AND (delete_flag = 1 OR audio_expire_at <= NOW()) LIMIT 500")
    List<FlashNote> selectExpiredAudio();

    /**
     * 转写已到期的云记（清理任务用）。
     *
     * @return 云记
     */
    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT note_id, tenant_id FROM fn_note WHERE delete_flag = 0 AND text_cleaned = 0 "
            + "AND text_expire_at IS NOT NULL AND text_expire_at <= NOW() LIMIT 500")
    List<FlashNote> selectExpiredText();

    /**
     * 标记录音已清理；返回 1 表示本实例标记成功（多实例只留一条审计）。
     *
     * @param note 清理前的录音快照
     * @return 是否生效
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("UPDATE fn_note SET audio_cleaned = 1, audio_file_id = NULL, source_key = NULL, update_time = NOW() "
            + "WHERE note_id = #{note.noteId} AND delete_flag = #{note.deleteFlag} AND audio_cleaned = 0 "
            + "AND audio_file_id <=> #{note.audioFileId} AND source_key <=> #{note.sourceKey}")
    int markAudioCleaned(@Param("note") FlashNote note);

    /**
     * 标记转写已清理；返回 1 表示本实例标记成功。
     *
     * @param noteId 云记
     * @return 是否生效
     */
    @InterceptorIgnore(tenantLine = "true")
    @Update("UPDATE fn_note SET text_cleaned = 1, update_time = NOW() WHERE note_id = #{noteId} AND delete_flag = 0 AND text_cleaned = 0")
    int markTextCleaned(@Param("noteId") Long noteId);
}
