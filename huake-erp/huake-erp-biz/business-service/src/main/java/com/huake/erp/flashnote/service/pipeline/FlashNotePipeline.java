package com.huake.erp.flashnote.service.pipeline;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteSummary;
import com.huake.erp.flashnote.service.FlashNoteAudioFormat;
import com.huake.erp.flashnote.service.FlashNoteAuditService;
import com.huake.erp.flashnote.service.FlashNoteIngestService;
import com.huake.erp.flashnote.service.FlashNoteMeetingWriter;
import com.huake.erp.flashnote.service.FlashNoteStage;
import com.huake.erp.flashnote.service.FlashNoteStorage;
import com.huake.erp.flashnote.service.FlashNoteSummaryService;
import com.huake.erp.flashnote.service.FlashNoteTranscriptService;
import com.huake.erp.flashnote.service.jhai.JhAiFlashNoteEngine;
import com.huake.erp.flashnote.service.media.FlashNoteMediaException;
import com.huake.erp.flashnote.service.media.FlashNoteMediaService;
import com.huake.erp.flashnote.service.voice.SpeakerResolver;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * AI 云记的后台处理流水线：整理原文件 → 提交转写 → 取转写结果 → 生成纪要（提交任务、取结果）。
 *
 * <p>每条云记处理到哪一步都记在库里（fn_note.status，见 {@link FlashNoteStage}）。这里每 15 秒扫一遍
 * 「还在处理中、且没人在处理」的云记，逐条：<b>认领</b>（带租约的条件更新，多实例只有一个拿到）→ <b>执行这一步</b> →
 * <b>推进到下一步</b>（带当前阶段条件的更新）。新建云记后会立刻叫一次（{@link #kick}），不用等下一轮。</p>
 *
 * <p>所以：实例重启、发版、线程池满，都只是晚一点处理，不会丢、不会卡死；
 * 一步失败按退避重试，超过次数或遇到重试也没用的错误（如积分不足）才置为失败，用户可以再点重试。</p>
 *
 * @author kian
 * @since 2026-11-20
 */
@Slf4j
@Component
public class FlashNotePipeline {
    private static final long TICK_SECONDS = 15L;
    private static final int BATCH = 100;
    private static final int MAX_RETRY = 4;
    /**
     * 转写任务偶发失败后重新提交的退避基数（秒），逐次翻倍
     */
    private static final long RESUBMIT_BASE_SECONDS = 10L;
    /**
     * 各步的租约（秒）：这一步正常情况下最长要多久。抽音轨按视频大小另算。
     */
    private static final long LEASE_CALL = 120L;
    private static final long LEASE_STORE = 1800L;
    /**
     * 转写任务最长等多久，超过算失败
     */
    private static final long TRANSCRIBE_TIMEOUT_MILLIS = 12 * 3600 * 1000L;
    /**
     * 纪要任务最长等多久（jh-ai 文字对话最长 30 分钟，分段时还要再合并一次），超过算失败
     */
    private static final long SUMMARY_TIMEOUT_MILLIS = 3600 * 1000L;
    /**
     * 转写超时的失败原因
     */
    private static final String TRANSCRIBE_TIMEOUT_REASON = "转写超时，请重试";
    private static final int REASON_MAX = 480;

    @Value("${flash-note.pipeline.enabled:true}")
    private boolean enabled;

    @Resource
    private FlashNoteMapper flashNoteMapper;
    @Resource
    private ThreadPoolTaskExecutor flashNoteExecutor;
    @Resource
    private FlashNoteStorage storage;
    @Resource
    private FlashNoteMediaService mediaService;
    @Resource
    private JhAiFlashNoteEngine engine;
    @Resource
    private SpeakerResolver speakerResolver;
    @Resource
    private FlashNoteTranscriptService transcriptService;
    @Resource
    private FlashNoteSummaryService summaryService;
    @Resource
    private FlashNoteMeetingWriter meetingWriter;
    @Resource
    private FlashNoteAuditService auditService;
    @Resource
    private TransactionTemplate transactionTemplate;

    private ScheduledExecutorService scheduler;

    /**
     * 启动定时扫描
     */
    @PostConstruct
    public void init() {
        if (!enabled) {
            log.info("AI 云记后台处理未启用（flash-note.pipeline.enabled=false）");
            return;
        }
        scheduler = new ScheduledThreadPoolExecutor(1, r -> {
            Thread thread = new Thread(r, "flash-note-pipeline");
            thread.setDaemon(true);
            return thread;
        });
        scheduler.scheduleWithFixedDelay(this::tick, TICK_SECONDS, TICK_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * 停止定时扫描
     */
    @PreDestroy
    public void destroy() {
        if (scheduler != null) {
            scheduler.shutdownNow();
        }
    }

    /**
     * 立刻处理一条云记（新建、用户点重试后调用）。线程池满了也没关系，下一轮扫库会处理。
     *
     * @param noteId 云记
     */
    public void kick(Long noteId) {
        if (enabled) {
            flashNoteExecutor.execute(() -> process(noteId));
        }
    }

    /**
     * 扫一轮。扫描线程只负责分发，不做任何耗时的事；这里必须接住所有异常，
     * 否则定时任务会被取消，之后全平台的云记都不再处理。
     */
    void tick() {
        try {
            for (FlashNote note : flashNoteMapper.selectDue(BATCH)) {
                flashNoteExecutor.execute(() -> process(note.getNoteId()));
            }
        } catch (Throwable e) {
            log.error("AI 云记后台处理扫描失败", e);
        }
    }

    /**
     * 处理一条云记当前的这一步。
     *
     * @param noteId 云记
     */
    void process(Long noteId) {
        FlashNote note = null;
        try {
            FlashNote candidate = flashNoteMapper.selectForTask(noteId);
            if (candidate == null || !FlashNoteStage.PENDING.contains(candidate.getStatus())) {
                return;
            }
            FlashNoteStage stage = FlashNoteStage.valueOf(candidate.getStatus());
            Date lease = new Date((System.currentTimeMillis() / 1000 + leaseOf(stage, candidate)) * 1000);
            if (flashNoteMapper.claim(candidate, lease) != 1) {
                return;
            }
            note = candidate;
            note.setLeaseUntil(lease);
            if (note.getOrgId() == null || note.getTenantId() == null || !flashNoteMapper.activeCreator(note)) {
                fail(note, "记录人缺少有效组织身份");
                return;
            }
            // 后面的入库走租户拦截器、调 AI 记创建人的积分，都要用这条云记创建人的身份
            SecurityUserInfo user = SecurityUserInfo.build(note.getTenantId(), note.getOrgId(), note.getCreateBy());
            user.setRealName(note.getCreateName());
            SecurityUtil.setUser(user);
            step(stage, note);
        } catch (JhAiException e) {
            // AI 平台明确拒绝（积分不足、未开通等）重试也没用；只有「暂不可用」才重试
            if (JhAiException.UNAVAILABLE.equals(e.getCode())) {
                retryOrFail(note, e, "AI 服务暂不可用");
            } else {
                fail(note, e.getMessage());
            }
        } catch (Throwable e) {
            retryOrFail(note, e, e instanceof FlashNoteStepException ? e.getMessage() : "处理出错");
        } finally {
            SecurityUtil.clearUser();
        }
    }

    private void step(FlashNoteStage stage, FlashNote note) throws Exception {
        switch (stage) {
            case EXTRACTING:
                prepare(note);
                break;
            case SUBMITTING:
                submit(note);
                break;
            case TRANSCRIBING:
                fetchTranscript(note);
                break;
            case TRANSCRIBED:
                summarize(note);
                break;
            default:
                log.warn("AI 云记不在处理中的阶段被分发 noteId={} status={}", note.getNoteId(), stage);
        }
    }

    /**
     * 整理原文件（临时目录里的直传录音、导入音视频、APP 传来的非 mp3 录音）：要转码的用 ffmpeg 直接读 OSS 转成 mp3，
     * 能直接转写的原样下载 → 存成正式录音并登记关联（计入租户空间）→ 删原文件。
     */
    private void prepare(FlashNote note) throws Exception {
        String source = note.getSourceKey();
        String ext = FlashNoteAudioFormat.extOf(source);
        long size = storage.size(source);
        if (size < 0) {
            // 对象已不存在（临时目录超过保留期会被清理），重试也找不回来：直接失败，并清掉原文件 key，不再提供重新转写
            String reason = "原文件已不存在，请重新上传";
            if (flashNoteMapper.sourceLost(note, reason) == 1) {
                auditService.recordSystem(note, "FAILED", FlashNoteStage.labelOf(note.getStatus()) + "失败：" + reason);
            }
            return;
        }
        FlashNoteMediaService.Extracted converted = convert(note, source, ext, size);
        Path local = converted != null ? converted.file().toPath() : storage.download(source);
        try {
            int probed = converted != null ? converted.seconds() : mediaService.probeSeconds(local);
            // 读不到时长按码率估：抽轨输出固定 48 kbps，原样保留的 wav 按 16k 单声道、其余按 96 kbps
            int bytesPerSecond = converted != null ? 6000 : "wav".equals(ext) ? 32000 : 12000;
            int duration = probed > 0 ? probed : FlashNoteAudioFormat.estimatedSeconds(Files.size(local), bytesPerSecond);
            SysFile file = storage.store(local, note.getTitle() + "." + (converted != null ? "mp3" : ext));
            // 推进阶段和关联录音同进同退；没推进成功（别的实例已处理、云记已删）时录音没被引用，由孤儿清理回收
            boolean ready = Boolean.TRUE.equals(transactionTemplate.execute(tx -> {
                if (flashNoteMapper.audioReady(note, file.getFileId(), duration) != 1) {
                    return false;
                }
                storage.relate(file, note.getNoteId());
                return true;
            }));
            if (!ready) {
                return;
            }
        } finally {
            Files.deleteIfExists(local);
        }
        storage.delete(source);
        if (converted != null) {
            boolean video = FlashNoteAudioFormat.isVideo(ext);
            auditService.recordSystem(note, video ? "IMPORT_VIDEO" : "IMPORT_AUDIO", video ? "导入视频，已抽取音轨" : "录音已转成 mp3");
        }
        kick(note.getNoteId());
    }

    /**
     * 按 {@link FlashNoteAudioFormat#needsConvert} 转成 mp3；不需要转返回 null。可以直接转写的格式（wav）转失败时保留原文件。
     */
    private FlashNoteMediaService.Extracted convert(FlashNote note, String source, String ext, long size) throws IOException {
        if (!FlashNoteAudioFormat.needsConvert(ext, size)) {
            return null;
        }
        try {
            return mediaService.extractAudio(storage.fetchUrl(source), extractSeconds(note));
        } catch (FlashNoteMediaException e) {
            if (FlashNoteAudioFormat.needsExtract(ext, size)) {
                throw new FlashNoteStepException(e.getMessage());
            }
            log.warn("AI 云记录音转 mp3 失败，保留原文件 noteId={}：{}", note.getNoteId(), e.getMessage());
            return null;
        }
    }

    /**
     * 提交转写任务。同一次处理里重复提交拿到同一个任务，不重复扣积分；用户点重试时换新任务（见 JhAiFlashNoteEngine.requestId）。
     */
    private void submit(FlashNote note) {
        String taskId = engine.submitFileTask(note);
        if (flashNoteMapper.submitted(note, taskId) != 1) {
            // 删除可能发生在远端接单与本地记录任务号之间。租约换手时由新执行者继续使用同一任务。
            if (flashNoteMapper.selectForTask(note.getNoteId()) == null) {
                engine.cancelFileTask(taskId, note);
            }
            return;
        }
        log.info("AI 云记已提交转写任务 noteId={} taskId={}", note.getNoteId(), taskId);
    }

    /**
     * 看转写任务结束没有：没结束过一会儿再看；结束了定说话人、入库。
     */
    private void fetchTranscript(FlashNote note) {
        if (StrUtil.isBlank(note.getAsrTaskId())) {
            throw new FlashNoteStepException("转写任务丢失，请重试");
        }
        if (System.currentTimeMillis() - note.getStageTime().getTime() > TRANSCRIBE_TIMEOUT_MILLIS) {
            if (fail(note, TRANSCRIBE_TIMEOUT_REASON)) {
                engine.cancelFileTask(note.getAsrTaskId(), note);
            }
            return;
        }
        JhAiFlashNoteEngine.FileTask task;
        try {
            task = engine.fetchFileTask(note);
        } catch (JhAiException e) {
            if (!JhAiException.UNAVAILABLE.equals(e.getCode())) {
                throw e;
            }
            log.warn("转写查询暂不可用，将继续轮询 noteId={}", note.getNoteId(), e);
            flashNoteMapper.waitFor(note, TICK_SECONDS);
            return;
        } catch (RuntimeException e) {
            log.warn("转写查询失败，将继续轮询 noteId={}", note.getNoteId(), e);
            flashNoteMapper.waitFor(note, TICK_SECONDS);
            return;
        }
        if (!task.finished()) {
            flashNoteMapper.waitFor(note, TICK_SECONDS);
            return;
        }
        int retried = note.getRetryCount() == null ? 0 : note.getRetryCount();
        if (task.transientFailure() && retried < MAX_RETRY) {
            // AI 平台偶发故障或供应商排队超时：过一会儿沿用原请求号重提（jh-ai 接着查原任务），不让用户看到「AI 服务繁忙」再手动重试（10、20、40、80 秒）
            log.warn("AI 云记转写任务失败，稍后重新提交 noteId={} 已重试={} reason={}", note.getNoteId(), retried, task.errorMsg());
            flashNoteMapper.resubmit(note, RESUBMIT_BASE_SECONDS << retried);
            return;
        }
        if (!task.succeeded()) {
            fail(note, StrUtil.blankToDefault(task.errorMsg(), "转写任务失败，请重试"));
            return;
        }
        if (task.segments().isEmpty()) {
            fail(note, FlashNoteStage.NO_SPEECH_REASON);
            return;
        }
        SpeakerResolver.Result speakers = speakerResolver.resolve(note, task.segments());
        if (transcriptService.store(note, task.segments(), speakers)) {
            auditService.recordSystem(note, "TRANSCRIBE", "转写完成，段落数：" + task.segments().size());
            kick(note.getNoteId());
        }
    }

    /**
     * 推进纪要任务：没完成过一会儿再看；完成了保存，关联了会议的顺带把主题、议程回写到会议上（只填空着的字段，失败不影响纪要）。
     */
    private void summarize(FlashNote note) {
        if (System.currentTimeMillis() - note.getStageTime().getTime() > SUMMARY_TIMEOUT_MILLIS) {
            fail(note, "生成纪要超时，请重新生成");
            return;
        }
        FlashNoteSummary summary = summaryService.advance(note);
        if (summary == null) {
            flashNoteMapper.waitFor(note, TICK_SECONDS);
            return;
        }
        String title = FlashNoteIngestService.isDefaultTitle(note.getTitle()) ? summary.getTopic() : null;
        if (!summaryService.store(note, summary, title)) {
            return;
        }
        try {
            String changed = meetingWriter.writeBack(note, summary, transcriptService.list(note.getNoteId()));
            if (StrUtil.isNotBlank(changed)) {
                auditService.recordSystem(note, "UPDATE", "回写会议信息：" + changed);
            }
        } catch (RuntimeException e) {
            log.warn("AI 云记回写会议失败 noteId={}：{}", note.getNoteId(), e.getMessage());
        }
    }

    private void retryOrFail(FlashNote note, Throwable error, String reason) {
        if (note == null) {
            log.error("AI 云记后台处理读取失败", error);
            return;
        }
        int retried = note.getRetryCount() == null ? 0 : note.getRetryCount();
        log.warn("AI 云记处理出错 noteId={} status={} 已重试={}", note.getNoteId(), note.getStatus(), retried, error);
        try {
            if (retried >= MAX_RETRY) {
                fail(note, reason);
            } else {
                // 退避：1、2、4、8 分钟后重试
                flashNoteMapper.retryLater(note, 60L << retried);
            }
        } catch (RuntimeException e) {
            // 连库都写不了：什么都不做，租约到期后会被重新捡起来
            log.error("AI 云记记录重试失败 noteId={}", note.getNoteId(), e);
        }
    }

    private boolean fail(FlashNote note, String reason) {
        if (flashNoteMapper.failed(note, StrUtil.subPre(reason, REASON_MAX)) == 1) {
            auditService.recordSystem(note, "FAILED", FlashNoteStage.labelOf(note.getStatus()) + "失败：" + reason);
            return true;
        }
        return false;
    }

    private long leaseOf(FlashNoteStage stage, FlashNote note) {
        return switch (stage) {
            case EXTRACTING -> extractSeconds(note) + 600L;
            case TRANSCRIBING -> LEASE_STORE;
            default -> LEASE_CALL;
        };
    }

    /**
     * 抽音轨给多少时间：文件大小未知，按时长估（没有时长按最长给）。
     */
    private long extractSeconds(FlashNote note) {
        int seconds = note.getDurationSec() == null ? 0 : note.getDurationSec();
        return seconds > 0 ? Math.max(600L, seconds) : mediaService.maxExtractSeconds();
    }

    /**
     * 这一步处理不下去，带一句可以给用户看的原因。
     */
    private static final class FlashNoteStepException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        private FlashNoteStepException(String message) {
            super(message);
        }
    }
}
