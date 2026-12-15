package com.huake.erp.flashnote.task;

import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.dao.FlashNoteTranscriptMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.service.FlashNoteAuditService;
import com.huake.erp.flashnote.service.FlashNoteStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * AI 云记到期清理：录音到期解除对录音文件的引用（没有其他引用的文件随之删除），转写到期删逐字稿；纪要不清理。
 *
 * <p>解除引用和标记「已清理」在同一事务里：失败就都不生效，下一轮接着来，不会出现标记了已清理、文件其实还在。
 * 标记是带条件的更新，多个实例同时跑也只有一个标记成功并写审计。</p>
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Slf4j
@Component
public class FlashNoteCleanTask {
    private static final long FIRST_DELAY_SECONDS = 60L;
    private static final long INTERVAL_SECONDS = 1800L;

    @Value("${flash-note.clean.enabled:true}")
    private boolean enabled;

    @Resource
    private FlashNoteMapper flashNoteMapper;
    @Resource
    private FlashNoteTranscriptMapper transcriptMapper;
    @Resource
    private FlashNoteStorage storage;
    @Resource
    private FlashNoteAuditService auditService;
    @Resource
    private TransactionTemplate transactionTemplate;

    private ScheduledExecutorService scheduler;

    /**
     * 启动定时清理
     */
    @PostConstruct
    public void init() {
        if (!enabled) {
            log.info("AI 云记清理任务未启用（flash-note.clean.enabled=false）");
            return;
        }
        scheduler = new ScheduledThreadPoolExecutor(1, r -> {
            Thread thread = new Thread(r, "flash-note-cleaner");
            thread.setDaemon(true);
            return thread;
        });
        scheduler.scheduleWithFixedDelay(this::run, FIRST_DELAY_SECONDS, INTERVAL_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * 停止定时清理
     */
    @PreDestroy
    public void destroy() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }

    /**
     * 执行一轮清理。接住所有异常：抛出去定时任务就不再执行了。
     */
    public void run() {
        try {
            for (FlashNote note : flashNoteMapper.selectExpiredAudio()) {
                cleanAudio(note);
            }
            for (FlashNote note : flashNoteMapper.selectExpiredText()) {
                cleanText(note);
            }
        } catch (Throwable e) {
            log.error("AI 云记清理任务执行异常", e);
        }
    }

    /**
     * 同一事务里锁云记 → 解除录音引用（没有其他引用的文件随之删除）→ 标记已清理；标记不上（云记刚变过）就整体回滚，下一轮再来。
     * 提交后再删临时目录里的原文件，删不掉的由临时目录清理任务兜底。
     */
    private void cleanAudio(FlashNote note) {
        try {
            boolean cleaned = Boolean.TRUE.equals(transactionTemplate.execute(tx -> {
                flashNoteMapper.lockNote(note.getNoteId());
                // 后台没有登录身份：按云记主键解除录音引用，不需要租户条件
                TenantIgnoreContext.setIgnore(true);
                try {
                    storage.release(note.getNoteId());
                } finally {
                    TenantIgnoreContext.clear();
                }
                if (flashNoteMapper.markAudioCleaned(note) != 1) {
                    tx.setRollbackOnly();
                    return false;
                }
                return true;
            }));
            if (!cleaned) {
                return;
            }
            auditService.recordSystem(note, "CLEAN_AUDIO", Integer.valueOf(1).equals(note.getDeleteFlag())
                    ? "云记已删除，已清理录音" : "录音到期，已按存储策略清理");
            storage.delete(note.getSourceKey());
        } catch (RuntimeException e) {
            log.warn("AI 云记录音清理失败，下一轮重试 noteId={}：{}", note.getNoteId(), e.getMessage());
        }
    }

    private void cleanText(FlashNote note) {
        try {
            transcriptMapper.deleteByNoteId(note.getNoteId());
            if (flashNoteMapper.markTextCleaned(note.getNoteId()) == 1) {
                auditService.recordSystem(note, "CLEAN_TEXT", "转写到期，已按存储策略清理，纪要保留");
            }
        } catch (RuntimeException e) {
            log.warn("AI 云记转写清理失败，下一轮重试 noteId={}：{}", note.getNoteId(), e.getMessage());
        }
    }
}
