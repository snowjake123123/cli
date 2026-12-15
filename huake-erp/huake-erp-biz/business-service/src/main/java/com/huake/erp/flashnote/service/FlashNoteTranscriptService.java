package com.huake.erp.flashnote.service;

import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.toolkit.Db;
import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.dao.FlashNoteSpeakerMapper;
import com.huake.erp.flashnote.dao.FlashNoteTranscriptMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteSpeaker;
import com.huake.erp.flashnote.entity.FlashNoteTranscript;
import com.huake.erp.flashnote.service.asr.AsrSegment;
import com.huake.erp.flashnote.service.jhai.JhAiFlashNoteEngine;
import com.huake.erp.flashnote.service.voice.SpeakerResolver;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * AI 云记的逐字稿：转写结果入库、读取，以及录音过程中的分段转写。
 *
 * @author kian
 * @since 2026-11-20
 */
@Slf4j
@Service
public class FlashNoteTranscriptService {

    @Resource
    private FlashNoteMapper flashNoteMapper;
    @Resource
    private FlashNoteTranscriptMapper transcriptMapper;
    @Resource
    private FlashNoteSpeakerMapper speakerMapper;
    @Resource
    private FlashNoteConfigService configService;
    @Resource
    private JhAiFlashNoteEngine engine;
    @Resource
    private FlashNotePointsService pointsService;

    /**
     * 转写结果入库并把云记推进到「待生成纪要」，在一个事务里；先清掉这条云记旧的段落和说话人，
     * 所以这一步失败重试、或者用户重新转写，都不会留下重复数据。
     *
     * @param note     云记
     * @param segments 转写出来的句子
     * @param speakers 说话人（{@link SpeakerResolver#resolve} 的结果）
     * @return 是否入库成功；false 表示这条云记已经不在「转写中」（被别的实例处理过，或用户删了），什么都没写
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean store(FlashNote note, List<AsrSegment> segments, SpeakerResolver.Result speakers) {
        FlashNotePermissionService.requireNoteOrg(note);
        if (flashNoteMapper.transcribed(note) != 1) {
            return false;
        }
        transcriptMapper.deleteByNoteId(note.getNoteId());
        speakerMapper.deleteByNoteId(note.getNoteId());
        List<FlashNoteTranscript> rows = new ArrayList<>(segments.size());
        for (int i = 0; i < segments.size(); i++) {
            AsrSegment segment = segments.get(i);
            FlashNoteTranscript row = new FlashNoteTranscript();
            row.setNoteId(note.getNoteId());
            row.setSeq(i);
            row.setSpeakerKey(speakers.keys().get(i));
            row.setStartMs(segment.getStartMs());
            row.setEndMs(segment.getEndMs());
            row.setContent(segment.getContent());
            rows.add(row);
        }
        Db.saveBatch(rows);
        Db.saveBatch(speakers.speakers().stream().map(s -> {
            FlashNoteSpeaker row = new FlashNoteSpeaker();
            row.setNoteId(note.getNoteId());
            row.setSpeakerKey(s.key());
            row.setDisplayName(s.displayName());
            row.setSpeakerType(s.speakerType());
            row.setUserId(s.userId());
            row.setBindStatus(Boolean.FALSE);
            return row;
        }).toList());
        return true;
    }

    /**
     * 一条云记的逐字稿，按顺序。
     *
     * @param noteId 云记
     * @return 段落
     */
    public List<FlashNoteTranscript> list(Long noteId) {
        return transcriptMapper.selectList(FlashNotePermissionService.<FlashNoteTranscript>scopedChildren()
                .eq(FlashNoteTranscript::getNoteId, noteId).orderByAsc(FlashNoteTranscript::getSeq));
    }

    /**
     * 一条云记的说话人。
     *
     * @param noteId 云记
     * @return 说话人
     */
    public List<FlashNoteSpeaker> speakers(Long noteId) {
        return speakerMapper.selectList(FlashNotePermissionService.<FlashNoteSpeaker>scopedChildren().eq(FlashNoteSpeaker::getNoteId, noteId));
    }

    /**
     * 带说话人姓名的逐字稿文本（「张三：……」每句一行），给纪要和智能顾问用。
     *
     * @param noteId 云记
     * @return 文本
     */
    public String text(Long noteId) {
        List<FlashNoteSpeaker> speakers = speakers(noteId);
        Map<String, String> names = MapUtil.newHashMap(speakers.size());
        speakers.forEach(s -> names.put(s.getSpeakerKey(), StrUtil.blankToDefault(s.getDisplayName(), s.getSpeakerKey())));
        return list(noteId).stream()
                .map(t -> names.getOrDefault(t.getSpeakerKey(), t.getSpeakerKey()) + "：" + StrUtil.nullToEmpty(t.getContent()))
                .collect(Collectors.joining("\n"));
    }

    /**
     * 边录边转：录音过程中转写一段（前端每 N 秒切一段上传，这里同步返回该段文字）。
     * 只在存储策略选了「边录边转写」时可用；这部分积分另算，录完后整段还会再识别一次。积分不多时先保住录完后的整理：
     * 每段都要求付完后还留得出整理到本段为止的积分，留不出就结束这次的边录边转（多冻结的积分退回），提示前端停止实时转写。
     *
     * @param file        该段音频
     * @param recordingId 本次录音的会话号（前端生成）：同一段重传用同一个幂等键，不重复扣积分
     * @param seq         段序号，从 0 开始
     * @param durationSec 该段时长（秒）
     * @param recordedSec 到这一段为止已录的总时长（秒），旧版客户端不传时按段序号推算
     * @return seq、segments（speakerKey/startMs/endMs/content）、noVoice
     */
    public Map<String, Object> transcribeChunk(MultipartFile file, String recordingId, int seq, int durationSec,
                                               Integer recordedSec) {
        if (!configService.isLiveTranscribe()) {
            throw new ServiceException(FlashNoteErrorCode.LIVE_TRANSCRIBE_OFF);
        }
        String ext = FlashNoteAudioFormat.requireAudio(file.getOriginalFilename(), file.getSize(), FlashNoteAudioFormat.MAX_CHUNK,
                FlashNoteAudioFormat.ASR_EXTS);
        List<AsrSegment> result;
        try {
            // 没带录音会话号（旧版客户端）的段没法合并结算，按段单独计费
            result = StrUtil.isBlank(recordingId)
                    ? engine.transcribeChunk(file.getBytes(), ext, durationSec, "fn-chunk-" + IdUtil.fastSimpleUUID(), seq + 1)
                    : transcribeLive(file.getBytes(), ext, recordingId, seq, durationSec,
                    recordedSec != null ? recordedSec : seq * configService.getOrCreate().getChunkSeconds() + durationSec);
        } catch (JhAiException e) {
            // 积分不足、AI 服务繁忙等：原样提示，前端照常录音
            throw new ServiceException(FlashNoteErrorCode.AI_REJECTED, e.getMessage());
        } catch (IOException e) {
            throw new ServiceException(FlashNoteErrorCode.FILE_READ_FAILED);
        }
        Map<String, Object> map = MapUtil.newHashMap(3);
        map.put("seq", seq);
        map.put("segments", result);
        map.put("noVoice", result.isEmpty());
        return map;
    }

    /**
     * 边录边转的一段，要求付完后还留得出录完后整理到本段为止的积分。整理费用暂时估不出来（AI 平台抖动）时不留，
     * 不因为预估失败打断实时转写。
     *
     * @param audio       该段音频
     * @param ext         扩展名
     * @param recordingId 本次录音的会话号
     * @param seq         段序号，从 0 开始
     * @param durationSec 该段时长（秒）
     * @param recordedSec 到这一段为止已录的总时长（秒）
     * @return 转写分句
     * @throws ServiceException 积分只够录完后整理，已结束边录边转
     */
    private List<AsrSegment> transcribeLive(byte[] audio, String ext, String recordingId, int seq, int durationSec,
                                            int recordedSec) {
        String liveSession = FlashNoteAuditService.currentLiveSession(recordingId);
        long reserve;
        try {
            reserve = pointsService.finalCost(SecurityUtil.getSimpleUser(), Math.max(recordedSec, durationSec));
        } catch (JhAiException e) {
            log.warn("预估录完后整理积分失败，本段不预留 recordingId={}：{}", recordingId, e.getMessage());
            reserve = 0;
        }
        try {
            return engine.transcribeLiveChunk(audio, ext, durationSec, liveSession, seq, reserve);
        } catch (JhAiException e) {
            if (e.pointsNotEnough()) {
                closeQuietly(liveSession);
                throw new ServiceException(FlashNoteErrorCode.LIVE_POINTS_RESERVED);
            }
            if (e.sessionInvalid()) {
                // 会话已被提前结束：通常是积分让路后上次的 96025 响应没收到（弱网超时重传这一段）；极少数是暂停超过 2 小时被 jh-ai
                // 自动结算。都只能停止边录边转，录音照常
                throw new ServiceException(FlashNoteErrorCode.LIVE_POINTS_RESERVED);
            }
            throw e;
        }
    }

    /**
     * 结束边录边转会话、退回多冻结的积分；失败只记日志：录音交上来时还会再结束一次，jh-ai 也会在 2 小时没有新分段后自动结算。
     *
     * @param liveSession 录音会话
     */
    private void closeQuietly(String liveSession) {
        try {
            engine.closeLiveSession(liveSession);
        } catch (RuntimeException e) {
            log.warn("结束边录边转会话失败，等录音上传或 jh-ai 自动结算 session={}：{}", liveSession, e.getMessage());
        }
    }
}
