package com.huake.erp.flashnote.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.flashnote.dao.FlashNoteAdvisorMapper;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.dao.FlashNoteParticipantMapper;
import com.huake.erp.flashnote.dao.FlashNoteRelationMapper;
import com.huake.erp.flashnote.dao.FlashNoteSpeakerMapper;
import com.huake.erp.flashnote.dao.FlashNoteSummaryMapper;
import com.huake.erp.flashnote.dao.FlashNoteTranscriptMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteAdvisor;
import com.huake.erp.flashnote.entity.FlashNoteParticipant;
import com.huake.erp.flashnote.entity.FlashNoteRelation;
import com.huake.erp.flashnote.entity.FlashNoteSpeaker;
import com.huake.erp.flashnote.entity.FlashNoteTranscript;
import com.huake.erp.flashnote.service.jhai.JhAiFlashNoteEngine;
import com.huake.erp.flashnote.service.pipeline.FlashNotePipeline;
import com.huake.erp.flashnote.service.voice.PersonResolver;
import com.huake.erp.flashnote.vo.req.FlashNoteBindReq;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 对一条已有云记的修改：给说话人改名、重试 / 重新生成纪要、删除。都要求当前用户能改这条云记。
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Slf4j
@Service
public class FlashNoteService {

    /**
     * 标题最多字数
     */
    public static final int TITLE_MAX = 100;

    @Resource
    private FlashNoteMapper flashNoteMapper;
    @Resource
    private FlashNoteSpeakerMapper speakerMapper;
    @Resource
    private FlashNoteTranscriptMapper transcriptMapper;
    @Resource
    private FlashNoteSummaryMapper summaryMapper;
    @Resource
    private FlashNoteAdvisorMapper advisorMapper;
    @Resource
    private FlashNoteRelationMapper relationMapper;
    @Resource
    private FlashNoteParticipantMapper participantMapper;
    @Resource
    private FlashNotePermissionService permissionService;
    @Resource
    private FlashNoteAuditService auditService;
    @Resource
    private FlashNoteStorage storage;
    @Resource
    private PersonResolver personResolver;
    @Resource
    private FlashNotePipeline pipeline;
    @Resource
    private JhAiFlashNoteEngine engine;

    /**
     * 给说话人改名：改成系统用户或外部人员，全文里这个说话人的每一段都显示新名字（登记声纹是另一个显式操作）。
     *
     * @param req 云记、说话人编号、系统用户或外部人员姓名
     */
    public void renameSpeaker(FlashNoteBindReq req) {
        FlashNote note = permissionService.loadEditable(req.getNoteId());
        FlashNoteSpeaker speaker = speakerMapper.selectOne(new LambdaQueryWrapper<FlashNoteSpeaker>()
                .eq(FlashNoteSpeaker::getNoteId, note.getNoteId()).eq(FlashNoteSpeaker::getSpeakerKey, req.getSpeakerKey())
                .last("limit 1"));
        if (speaker == null) {
            throw new ServiceException(FlashNoteErrorCode.SPEAKER_NOT_FOUND);
        }
        PersonResolver.Person person = personResolver.resolve(note.getOrgId(), req.getUserId(), req.getDisplayName());
        speaker.setUserId(person.userId());
        speaker.setDisplayName(person.name());
        speaker.setSpeakerType(person.type());
        speaker.setBindStatus(Boolean.TRUE);
        speaker.setBindBy(permissionService.currentUserId());
        speaker.setBindTime(new Date());
        speakerMapper.update(speaker, new LambdaUpdateWrapper<FlashNoteSpeaker>().eq(FlashNoteSpeaker::getId, speaker.getId())
                .set(FlashNoteSpeaker::getUserId, speaker.getUserId()));
        auditService.record(note.getNoteId(), "BIND", req.getSpeakerKey() + " 改为 " + speaker.getDisplayName());
    }

    /**
     * 重试 / 重新生成纪要：有逐字稿就重新生成纪要，没有（转写失败过）就重新转写。
     * 只把云记放回待处理，由后台流水线去做；正在处理中的不能重来，所以不会和后台的自动处理撞在一起。
     *
     * @param noteId 云记
     */
    public void regenerate(Long noteId) {
        FlashNote note = permissionService.loadEditable(noteId);
        boolean hasTranscript = transcriptMapper.exists(new LambdaQueryWrapper<FlashNoteTranscript>()
                .eq(FlashNoteTranscript::getNoteId, noteId));
        FlashNoteStage next = retryStage(note, hasTranscript, storage.audio(note) != null);
        if (next == null) {
            if (FlashNoteStage.PENDING.contains(note.getStatus())) {
                throw new ServiceException(FlashNoteErrorCode.PROCESSING);
            }
            if (FlashNoteStage.NO_SPEECH_REASON.equals(note.getFailReason())) {
                throw new ServiceException(FlashNoteErrorCode.NO_SPEECH);
            }
            throw new ServiceException(Boolean.TRUE.equals(note.getTextCleaned())
                    ? FlashNoteErrorCode.TEXT_CLEANED : FlashNoteErrorCode.AUDIO_CLEANED);
        }
        if (flashNoteMapper.restart(noteId, next.name()) != 1) {
            throw new ServiceException(FlashNoteErrorCode.PROCESSING);
        }
        auditService.record(noteId, "REGENERATE", next == FlashNoteStage.TRANSCRIBED ? "重新生成纪要" : "重新转写");
        pipeline.kick(noteId);
    }

    /**
     * 将可重试阶段映射为前端动作。
     *
     * @param stage 重试起始阶段
     * @return 前端动作，不能重试时为空
     */
    static String retryAction(FlashNoteStage stage) {
        if (stage == null) {
            return null;
        }
        return stage == FlashNoteStage.TRANSCRIBED ? "RESUMMARIZE" : "RETRANSCRIBE";
    }

    /**
     * 列表、详情的按钮与重试入口共享的状态及素材判定。
     *
     * @param note          云记
     * @param hasTranscript 是否有逐字稿
     * @param hasAudio      录音是否可用（有有效关联，见 {@link FlashNoteStorage#audio}）
     * @return 从哪一步重来，不能重试为 null
     */
    static FlashNoteStage retryStage(FlashNote note, boolean hasTranscript, boolean hasAudio) {
        boolean finished = FlashNoteStage.SUMMARIZED.name().equals(note.getStatus())
                || FlashNoteStage.FAILED.name().equals(note.getStatus());
        if (!finished || Boolean.TRUE.equals(note.getTextCleaned())) {
            return null;
        }
        if (hasTranscript) {
            return FlashNoteStage.TRANSCRIBED;
        }
        if (Boolean.TRUE.equals(note.getAudioCleaned()) || FlashNoteStage.NO_SPEECH_REASON.equals(note.getFailReason())) {
            return null;
        }
        if (StrUtil.isNotBlank(note.getSourceKey())) {
            return FlashNoteStage.EXTRACTING;
        }
        return hasAudio ? FlashNoteStage.SUBMITTING : null;
    }

    /**
     * 改标题（只有记录人本人可以改）。
     *
     * @param noteId 云记
     * @param title  新标题
     */
    public void rename(Long noteId, String title) {
        String text = StrUtil.trim(title);
        if (StrUtil.isEmpty(text) || text.length() > TITLE_MAX) {
            throw new ServiceException(FlashNoteErrorCode.TITLE_INVALID, TITLE_MAX);
        }
        FlashNote note = permissionService.loadOwned(noteId);
        if (text.equals(note.getTitle())) {
            return;
        }
        FlashNote update = new FlashNote();
        update.setNoteId(noteId);
        update.setTitle(text);
        flashNoteMapper.updateById(update);
        auditService.record(noteId, "RENAME", "标题由「" + note.getTitle() + "」改为「" + text + "」");
    }

    /**
     * 删除云记：录音、逐字稿、说话人、纪要、智能顾问结果、关联关系、参与者一并清理，并尝试取消进行中的转写任务。
     * 录音按文件标准解除引用（没有其他引用的文件在事务提交后删除对象）；临时目录里的原文件在事务提交后删除，回滚时都保留。
     *
     * @param noteId 云记
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long noteId) {
        // 先锁云记：后台整理刚关联上的录音也能在下面一并解除
        flashNoteMapper.lockNote(noteId);
        FlashNote note = permissionService.loadOwned(noteId);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                cancelTask(note);
                deleteSource(note);
            }
        });
        storage.release(noteId);
        transcriptMapper.deleteByNoteId(noteId);
        speakerMapper.deleteByNoteId(noteId);
        summaryMapper.deleteByNoteId(noteId);
        advisorMapper.delete(new LambdaQueryWrapper<FlashNoteAdvisor>().eq(FlashNoteAdvisor::getNoteId, noteId));
        relationMapper.delete(new LambdaQueryWrapper<FlashNoteRelation>().eq(FlashNoteRelation::getNoteId, noteId));
        participantMapper.delete(new LambdaQueryWrapper<FlashNoteParticipant>().eq(FlashNoteParticipant::getNoteId, noteId));
        flashNoteMapper.deleteById(noteId);
        auditService.record(noteId, "DELETE", "删除 AI 云记：" + note.getTitle());
    }

    private void cancelTask(FlashNote note) {
        if (StrUtil.isNotBlank(note.getAsrTaskId())) {
            try {
                engine.cancelFileTask(note.getAsrTaskId(), note);
            } catch (RuntimeException e) {
                log.warn("AI 云记删除时取消转写任务失败 noteId={} taskId={}：{}", note.getNoteId(), note.getAsrTaskId(), e.getMessage());
            }
        }
    }

    private void deleteSource(FlashNote note) {
        try {
            storage.delete(note.getSourceKey());
        } catch (RuntimeException e) {
            log.error("云记已删除，原文件清理失败 noteId={} key={}", note.getNoteId(), note.getSourceKey(), e);
        }
    }
}
