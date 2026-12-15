package com.huake.erp.flashnote.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.util.OssUtil;
import com.huake.erp.model.base.vo.FileTokenVo;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteConfig;
import com.huake.erp.flashnote.service.jhai.JhAiFlashNoteEngine;
import com.huake.erp.flashnote.service.media.FlashNoteMediaService;
import com.huake.erp.flashnote.service.pipeline.FlashNotePipeline;
import com.huake.erp.flashnote.vo.req.FlashNoteImportReq;
import com.huake.erp.flashnote.vo.req.FlashNoteUploadReq;
import com.huake.erp.flashnote.vo.resp.FlashNoteImportTokenResp;
import com.huake.erp.model.system.entity.SysFile;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 录音进来的三条路，最后都落成一条「待处理」的云记，交给 {@link FlashNotePipeline}：
 * <ul>
 *   <li>APP 录音：文件经主服务上传（{@link #upload}），能直接转写的当场存成正式录音；</li>
 *   <li>网页录音：浏览器边录边分片直传 OSS 临时目录，录完提交（{@link #token} + {@link #submit}，用途 RECORD）；</li>
 *   <li>导入音视频：浏览器分片直传 OSS 临时目录后提交（同上，用途 IMPORT）。</li>
 * </ul>
 * 直传和需要转码的录音先作为「原文件」留在临时目录，由后台整理成正式录音（转 mp3 或原样登记）后再转写；
 * 正式录音按《文件存储标准》登记 sys_file 并关联云记，计入租户存储空间（见 {@link FlashNoteStorage}）。
 *
 * <p>直传凭证只能写一个对象。发凭证时在 Redis 记一张「票」（谁发起的、做什么用、允许多大），
 * 续期和提交都核对这张票，提交即作废：别人拿不到这个对象的凭证，同一个对象也不能提交两次，
 * 提交时复制出客户端写不到的快照，之后再也改不了要处理的文件。大小和格式以 OSS 上的实际对象为准，不信前端报的。</p>
 *
 * <p>事务只包「建云记 + 关联录音 + 幂等回执 + 业务关联」，OSS 和 AI 调用都在事务外。</p>
 *
 * @author kian
 * @since 2026-11-20
 */
@Slf4j
@Service
public class FlashNoteIngestService {
    /**
     * 直传用途
     */
    public static final String PURPOSE_RECORD = "RECORD";
    public static final String PURPOSE_IMPORT = "IMPORT";

    private static final long TOKEN_SECONDS = 3600L;
    /**
     * 票的有效期：网页录音意外中断后，这段时间内可以回来续传
     */
    private static final long TICKET_SECONDS = 3 * 24 * 3600L;
    private static final String TICKET_PREFIX = "flash-note:upload-ticket:";
    private static final String UPLOAD_DONE_PREFIX = "flash-note:upload-done:";
    private static final String UPLOAD_LOCK_PREFIX = "flash-note:upload-lock:";
    private static final String DEFAULT_TITLE_PREFIX = "AI 云记 ";
    /**
     * APP 一次录音最多几段（暂停分段 + 边录边转写自动轮转分段，60 分钟按 15 秒切段约 240 段，留足暂停余量）
     */
    public static final int MAX_PARTS = 400;

    @Resource
    private RedissonClient redisson;
    @Resource
    private FlashNoteMapper flashNoteMapper;
    @Resource
    private FlashNoteConfigService configService;
    @Resource
    private FlashNotePermissionService permissionService;
    @Resource
    private FlashNoteRelationWriter relationWriter;
    @Resource
    private FlashNoteAuditService auditService;
    @Resource
    private FlashNoteStorage storage;
    @Resource
    private FlashNotePipeline pipeline;
    @Resource
    private FlashNoteMediaService mediaService;
    @Resource
    private JhAiFlashNoteEngine engine;
    @Resource
    private TransactionTemplate transactionTemplate;

    /**
     * 直传票。
     *
     * @param userId  发起人
     * @param purpose 用途
     */
    private record Ticket(Long userId, String purpose) {
        String encode() {
            return userId + ":" + purpose;
        }

        static Ticket decode(String text) {
            String[] parts = StrUtil.nullToEmpty(text).split(":");
            return parts.length == 2 ? new Ticket(Long.valueOf(parts[0]), parts[1]) : null;
        }
    }

    /**
     * 默认标题是不是系统起的（纪要生成后会换成纪要主题）。
     *
     * @param title 标题
     * @return 是否
     */
    public static boolean isDefaultTitle(String title) {
        return StrUtil.isBlank(title) || title.startsWith(DEFAULT_TITLE_PREFIX);
    }

    /**
     * APP 录音：文件经主服务转存 OSS 后建云记。
     *
     * <p>APP 的录音接口不支持暂停：暂停 = 结束这一段、继续 = 新录一段，暂停过的录音按录制顺序分几段上传，这里拼成一个文件。</p>
     *
     * @param files 录音：一段，或按录制顺序的几段 mp3
     * @param req   标题、关联业务等
     * @return 云记 id
     */
    public Long upload(List<MultipartFile> files, FlashNoteUploadReq req) {
        FlashNotePermissionService.requireOrgUser();
        String recordingId = StrUtil.trimToNull(req.getRecordingId());
        String doneKey = recordingId == null ? null : uploadDoneKey(recordingId);
        String lockKey = recordingId == null ? null : uploadLockKey(recordingId);
        RLock lock = lockKey == null ? null : redisson.getLock(lockKey + ":submit");
        if (lock != null && !lock.tryLock()) {
            Long existing = readDoneId(doneKey);
            if (existing != null) {
                return existing;
            }
            throw new ServiceException(FlashNoteErrorCode.SUBMITTING);
        }
        try {
            if (doneKey != null) {
                Long existing = completed(doneKey);
                if (existing != null) {
                    return existing;
                }
            }
            List<MultipartFile> parts = CollUtil.emptyIfNull(files).stream().filter(f -> f != null && !f.isEmpty()).toList();
            if (req.getPartCount() != null && !Objects.equals(req.getPartCount(), parts.size())) {
                throw new ServiceException(FlashNoteErrorCode.UPLOAD_INCOMPLETE);
            }
            if (parts.isEmpty()) {
                throw new ServiceException(FlashNoteErrorCode.RECORDING_EMPTY);
            }
            if (parts.size() > MAX_PARTS) {
                throw new ServiceException(FlashNoteErrorCode.RECORDING_TOO_MANY_PARTS, MAX_PARTS);
            }
            long total = parts.stream().mapToLong(MultipartFile::getSize).sum();
            String ext = "mp3";
            for (MultipartFile part : parts) {
                ext = FlashNoteAudioFormat.requireAudio(StrUtil.blankToDefault(part.getOriginalFilename(), "record.webm"),
                        total, FlashNoteAudioFormat.MAX_UPLOAD, FlashNoteAudioFormat.AUDIO_EXTS);
                if (parts.size() > 1 && !"mp3".equals(ext)) {
                    throw new ServiceException(FlashNoteErrorCode.FILE_FORMAT_UNSUPPORTED, ext);
                }
            }
            storage.requireCapacity();
            Recording recording = parts.size() == 1 ? saveSingle(parts.get(0), ext, req) : saveMerged(parts, req);
            Long noteId = create(req, recording, "创建 AI 云记", doneKey);
            if (doneKey != null) {
                try {
                    RedisUtil.strSet(doneKey, noteId, TICKET_SECONDS);
                } catch (RuntimeException e) {
                    log.warn("写入 APP 录音幂等标记失败 recordingId={} noteId={}：{}", recordingId, noteId, e.getMessage());
                }
            }
            return noteId;
        } finally {
            if (lock != null && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /** 能直接转写的存成正式录音；要转码的先放临时目录，由后台转。 */
    private Recording saveSingle(MultipartFile part, String ext, FlashNoteUploadReq req) {
        Path file = null;
        try {
            file = Files.createTempFile("flash-note-part-", "." + ext);
            part.transferTo(file);
            if (FlashNoteAudioFormat.needsConvert(ext, part.getSize())) {
                String source = storage.newTempKey(ext);
                try (InputStream in = Files.newInputStream(file)) {
                    storage.upload(in, source);
                }
                return Recording.ofSource(source);
            }
            if (req.getDurationSec() == null || req.getDurationSec() <= 0) {
                int seconds = mediaService.probeSeconds(file);
                req.setDurationSec(seconds > 0 ? seconds : FlashNoteAudioFormat.estimatedSeconds(part.getSize(), 12000));
            }
            return Recording.ofFile(storage.store(file, recordingName(req, ext)));
        } catch (ServiceException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            log.error("AI 云记录音保存失败", e);
            throw new ServiceException(FlashNoteErrorCode.RECORDING_SAVE_FAILED);
        } finally {
            deleteLocal(file);
        }
    }

    /**
     * 几段落到本机临时文件 → ffmpeg 按顺序拼成一个 mp3 → 存成正式录音；临时文件都删掉。
     */
    private Recording saveMerged(List<MultipartFile> parts, FlashNoteUploadReq req) {
        List<File> files = new ArrayList<>();
        File merged = null;
        try {
            try {
                for (MultipartFile part : parts) {
                    File file = Files.createTempFile("flash-note-part-", ".mp3").toFile();
                    files.add(file);
                    part.transferTo(file);
                }
                FlashNoteMediaService.Extracted audio = mediaService.concatAudio(files);
                merged = audio.file();
                // 合并输出固定为 96 kbps，探测失败时仍可按实际输出大小计时。
                req.setDurationSec(audio.seconds() > 0 ? audio.seconds() : FlashNoteAudioFormat.estimatedSeconds(merged.length(), 12000));
            } catch (IOException e) {
                log.warn("AI 云记分段录音合并失败：{}", e.getMessage());
                throw new ServiceException(FlashNoteErrorCode.RECORDING_MERGE_FAILED, e.getMessage());
            }
            return Recording.ofFile(storage.store(merged.toPath(), recordingName(req, "mp3")));
        } catch (ServiceException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            log.error("AI 云记录音保存失败", e);
            throw new ServiceException(FlashNoteErrorCode.RECORDING_SAVE_FAILED);
        } finally {
            files.forEach(FileUtil::del);
            FileUtil.del(merged);
        }
    }

    /**
     * 取直传凭证：只能写一个对象。首次发新对象；续期（上传超过 1 小时、或中断后续传）带上次的对象 key，只有发起人能续。
     *
     * @param purpose   用途：RECORD 网页录音（只收 wav）/ IMPORT 导入音视频
     * @param fileName  文件名（看格式）
     * @param objectKey 续期时传上次的对象 key，首次为空
     * @return 凭证
     */
    public FlashNoteImportTokenResp token(String purpose, String fileName, String objectKey) {
        boolean record = PURPOSE_RECORD.equals(purpose);
        permissionService.require(record ? FlashNotePermissionService.PERM_RECORD : FlashNotePermissionService.PERM_IMPORT,
                record ? "录音" : "导入");
        String key;
        if (StrUtil.isNotBlank(objectKey)) {
            Ticket ticket = ticketOf(objectKey);
            if (ticket == null || !ticket.purpose().equals(record ? PURPOSE_RECORD : PURPOSE_IMPORT)) {
                throw new ServiceException(FlashNoteErrorCode.UPLOAD_EXPIRED);
            }
            key = objectKey;
        } else {
            String ext = FlashNoteAudioFormat.extOf(fileName);
            boolean supported = record ? "wav".equals(ext)
                    : FlashNoteAudioFormat.AUDIO_EXTS.contains(ext) || FlashNoteAudioFormat.isVideo(ext);
            if (!supported) {
                throw new ServiceException(FlashNoteErrorCode.FILE_FORMAT_UNSUPPORTED, StrUtil.blankToDefault(ext, "-"));
            }
            storage.requireCapacity();
            key = storage.newTempKey(ext);
            RedisUtil.strSet(ticketKey(key), new Ticket(permissionService.currentUserId(),
                    record ? PURPOSE_RECORD : PURPOSE_IMPORT).encode(), TICKET_SECONDS);
        }
        FileTokenVo token = OssUtil.getObjectUploadToken(key, TOKEN_SECONDS);
        FlashNoteImportTokenResp resp = new FlashNoteImportTokenResp();
        resp.setAccessKeyId(token.getAccessKeyId());
        resp.setAccessKeySecret(token.getAccessKeySecret());
        resp.setStsToken(token.getStsToken());
        resp.setBucket(token.getBucket());
        resp.setRegion(token.getRegion());
        resp.setObjectKey(key);
        resp.setVideo(FlashNoteAudioFormat.isVideo(FlashNoteAudioFormat.extOf(key)));
        return resp;
    }

    /**
     * 提交已直传到 OSS 的对象，建云记。接口立即返回，处理在后台进行。
     *
     * <p>同一个对象重复提交（前端没收到上一次的响应又重试）返回上一次建好的云记，不会建两条。</p>
     *
     * @param req 对象 key、标题、关联业务等
     * @return 云记 id
     */
    public Long submit(FlashNoteImportReq req) {
        FlashNotePermissionService.requireOrgUser();
        String key = req.getObjectKey();
        if (StrUtil.isBlank(key)) {
            throw new ServiceException(FlashNoteErrorCode.UPLOAD_EXPIRED_OR_SUBMITTED);
        }
        String done = doneKey(key);
        RLock lock = redisson.getLock(ticketKey(key) + ":submit");
        if (!lock.tryLock()) {
            Long completed = readDoneId(done);
            if (completed != null) {
                return completed;
            }
            throw new ServiceException(FlashNoteErrorCode.SUBMITTING);
        }
        try {
            Long existing = completed(done);
            return existing != null ? existing : submitLocked(req, key, done);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /** 缓存丢失或建单后进程中止时，从同一建单事务的审计标记恢复。 */
    private Long completed(String doneKey) {
        Long cached = readDoneId(doneKey);
        return cached != null ? cached : auditService.completedUpload(doneKey);
    }

    private Long submitLocked(FlashNoteImportReq req, String key, String resolvedDoneKey) {
        Ticket ticket = ticketOf(key);
        if (ticket == null) {
            throw new ServiceException(FlashNoteErrorCode.UPLOAD_EXPIRED_OR_SUBMITTED);
        }
        boolean record = PURPOSE_RECORD.equals(ticket.purpose());
        // 先校验对应按钮权限，再碰 OSS 读取/探测/清理和消费票据
        permissionService.require(record ? FlashNotePermissionService.PERM_RECORD : FlashNotePermissionService.PERM_IMPORT,
                record ? "录音" : "导入");
        String ext = FlashNoteAudioFormat.extOf(key);
        boolean video = FlashNoteAudioFormat.isVideo(ext);
        long size = storage.size(key);
        if (size <= 0) {
            throw new ServiceException(FlashNoteErrorCode.UPLOAD_INCOMPLETE);
        }
        if (size > (video ? FlashNoteAudioFormat.MAX_IMPORT_VIDEO : FlashNoteAudioFormat.MAX_IMPORT_AUDIO)) {
            deleteQuietly(key);
            RedisUtil.delete(ticketKey(key));
            throw new ServiceException(video ? FlashNoteErrorCode.VIDEO_TOO_LARGE : FlashNoteErrorCode.AUDIO_TOO_LARGE);
        }
        // 原文件都由 ffmpeg 读取（转码或探测时长），先看文件头，播放列表类的文本格式直接拒绝
        if (isPlaylist(key)) {
            deleteQuietly(key);
            RedisUtil.delete(ticketKey(key));
            throw unsupported(video, ext);
        }
        String source = storage.newTempKey(ext);
        try {
            storage.copyPrivate(key, source, size);
            // 以服务端快照为准重新验头，原对象在复制前也可能被改写。
            if (isPlaylist(source)) {
                throw unsupported(video, ext);
            }
        } catch (RuntimeException e) {
            deleteQuietly(source);
            throw e;
        }
        if (!record) {
            req.setSource(PURPOSE_IMPORT);
        }
        if (StrUtil.isBlank(req.getTitle()) && !record && StrUtil.isNotBlank(req.getFileName())) {
            req.setTitle(StrUtil.subBefore(req.getFileName(), ".", true));
        }
        // 建单失败不删快照：事务可能其实已提交（只是响应丢了），重试会拿回这条云记，后台整理还要用它；没用上的由临时目录清理
        Long noteId = create(req, Recording.ofSource(source), video ? "导入视频" : record ? "创建 AI 云记" : "导入音频",
                resolvedDoneKey);
        deleteQuietly(key);
        try {
            RedisUtil.strSet(resolvedDoneKey, noteId, TICKET_SECONDS);
            RedisUtil.delete(ticketKey(key));
        } catch (RuntimeException e) {
            log.warn("写入直传提交完成标记失败 key={} noteId={}：{}", key, noteId, e.getMessage());
        }
        return noteId;
    }

    private static ServiceException unsupported(boolean video, String ext) {
        return video ? new ServiceException(FlashNoteErrorCode.VIDEO_UNSUPPORTED)
                : new ServiceException(FlashNoteErrorCode.FILE_FORMAT_UNSUPPORTED, ext);
    }

    /**
     * 录音的落地状态：已存成正式录音（file），或作为原文件留在临时目录等后台整理（sourceKey），二者取一。
     *
     * @param file      正式录音（已写对象、待登记）
     * @param sourceKey 临时目录里的原文件
     */
    private record Recording(SysFile file, String sourceKey) {
        static Recording ofFile(SysFile file) {
            return new Recording(file, null);
        }

        static Recording ofSource(String sourceKey) {
            return new Recording(null, sourceKey);
        }
    }

    /**
     * 建一条待处理的云记（登记录音、录音时带来的业务关联、幂等回执、审计），提交后立刻叫后台处理。
     * 原文件先由后台整理成正式录音（见 {@link FlashNotePipeline}），正式录音直接进入待提交转写。
     */
    private Long create(FlashNoteUploadReq req, Recording recording, String auditText, String doneKey) {
        Date now = new Date();
        FlashNoteConfig config = configService.getOrCreate();
        FlashNote note = new FlashNote();
        note.setOrgId(SecurityUtil.getCurrentOrgId());
        note.setTitle(StrUtil.blankToDefault(StrUtil.trim(req.getTitle()), DEFAULT_TITLE_PREFIX + DateUtil.format(now, "MM-dd HH:mm")));
        note.setSource(StrUtil.blankToDefault(req.getSource(), "GLOBAL"));
        note.setDurationSec(req.getDurationSec() == null ? 0 : req.getDurationSec());
        note.setAudioFileId(recording.file() == null ? null : recording.file().getFileId());
        note.setSourceKey(recording.sourceKey());
        note.setStatus((recording.file() == null ? FlashNoteStage.EXTRACTING : FlashNoteStage.SUBMITTING).name());
        note.setStageTime(now);
        note.setRetryCount(0);
        note.setRedoSeq(0);
        note.setAudioCleaned(Boolean.FALSE);
        note.setTextCleaned(Boolean.FALSE);
        note.setAudioExpireAt(DateUtil.offsetMonth(now, config.getAudioMonths()));
        note.setTextExpireAt(DateUtil.offsetMonth(now, config.getTranscriptMonths()));
        // 建单失败什么都不删（提交结果可能不明）：没关联上的正式录音由孤儿清理回收，临时目录里的原文件由临时目录清理
        Long noteId = transactionTemplate.execute(tx -> {
            if (doneKey != null) {
                Long existing = auditService.lockAndFindUpload(doneKey);
                if (existing != null) {
                    return existing;
                }
            }
            // 主记录先以待归档状态入库，只有自动关联成功才会填充三个 context 字段。
            flashNoteMapper.insert(note);
            if (recording.file() != null) {
                storage.relate(recording.file(), note.getNoteId());
            }
            if (StrUtil.isNotBlank(req.getContextType()) || req.getContextId() != null) {
                relationWriter.link(note.getNoteId(), req.getContextType(), req.getContextId(), true);
            }
            if (doneKey != null) {
                auditService.recordUpload(note.getNoteId(), doneKey);
            }
            return note.getNoteId();
        });
        if (!Objects.equals(noteId, note.getNoteId())) {
            // 同会话已建成；本次的录音没有被任何云记引用。
            deleteQuietly(recording.sourceKey());
            return noteId;
        }
        // 建单事务已提交：审计与异步流水线投递单独容错，避免异常冒出导致上层误删已入库音频或退票重建
        try {
            auditService.record(noteId, "CREATE", auditText + "：" + note.getTitle());
        } catch (RuntimeException e) {
            log.warn("写入 AI 云记创建审计失败 noteId={}：{}", noteId, e.getMessage());
        }
        try {
            auditService.recordLiveSession(noteId, req.getRecordingId());
        } catch (RuntimeException e) {
            log.warn("写入 AI 云记实时转写会话关联失败 noteId={}：{}", noteId, e.getMessage());
        }
        if (StrUtil.isNotBlank(req.getRecordingId())) {
            // 录音交上来了，边录边转到此为止：合并结算。失败时 jh-ai 会在 2 小时没有新分段后自动结算
            try {
                engine.closeLiveSession(FlashNoteAuditService.currentLiveSession(req.getRecordingId()));
            } catch (RuntimeException e) {
                log.warn("结束边录边转会话失败，等 jh-ai 自动结算 noteId={}：{}", noteId, e.getMessage());
            }
        }
        try {
            pipeline.kick(noteId);
        } catch (RuntimeException e) {
            log.error("投递 AI 云记后台处理流水线失败 noteId={}", noteId, e);
        }
        return noteId;
    }

    /** 正式录音的文件名：云记标题 + 格式（只用于展示，对象 key 按 MD5）。 */
    private static String recordingName(FlashNoteUploadReq req, String ext) {
        return StrUtil.blankToDefault(StrUtil.trim(req.getTitle()), "AI 云记录音") + "." + ext;
    }

    /**
     * 当前用户发起的直传票；不存在、过期或不是本人发起的返回 null。
     */
    private Ticket ticketOf(String objectKey) {
        String text = RedisUtil.strGet(ticketKey(objectKey));
        Ticket ticket = Ticket.decode(text);
        return ticket != null && ticket.userId().equals(permissionService.currentUserId()) ? ticket : null;
    }

    private boolean isPlaylist(String key) {
        try {
            return FlashNoteMediaService.looksLikePlaylist(storage.head(key, FlashNoteMediaService.HEAD_BYTES));
        } catch (IOException e) {
            throw new ServiceException(FlashNoteErrorCode.FILE_READ_FAILED);
        }
    }


    /**
     * 按当前身份隔离直传凭证。
     *
     * @param objectKey 上传对象键
     * @return 凭证缓存键
     */
    private String ticketKey(String objectKey) {
        var user = FlashNotePermissionService.requireOrgUser();
        return TICKET_PREFIX + user.getTenantId() + ":" + user.getOrgId() + ":" + user.getUserId() + ":" + objectKey;
    }

    private String doneKey(String objectKey) {
        return ticketKey(objectKey) + ":done";
    }

    /**
     * 按当前身份标识已完成的录音上传。
     *
     * @param recordingId 客户端录音会话 ID
     * @return 上传回执键
     */
    private String uploadDoneKey(String recordingId) {
        var user = FlashNotePermissionService.requireOrgUser();
        return UPLOAD_DONE_PREFIX + user.getTenantId() + ":" + user.getOrgId() + ":" + user.getUserId() + ":" + recordingId;
    }

    /**
     * 按当前身份标识正在提交的录音上传。
     *
     * @param recordingId 客户端录音会话 ID
     * @return 上传锁键
     */
    private String uploadLockKey(String recordingId) {
        var user = FlashNotePermissionService.requireOrgUser();
        return UPLOAD_LOCK_PREFIX + user.getTenantId() + ":" + user.getOrgId() + ":" + user.getUserId() + ":" + recordingId;
    }

    private static Long readDoneId(String key) {
        Object val = RedisUtil.strGet(key);
        if (val instanceof Number n) {
            return n.longValue();
        }
        if (val instanceof String s && StrUtil.isNumeric(s)) {
            return Long.valueOf(s);
        }
        return null;
    }

    private void deleteQuietly(String key) {
        try {
            storage.delete(key);
        } catch (RuntimeException e) {
            log.warn("AI 云记清理未入库的对象失败 key={}：{}", key, e.getMessage());
        }
    }

    private static void deleteLocal(Path file) {
        if (file != null) {
            try {
                Files.deleteIfExists(file);
            } catch (IOException e) {
                log.warn("清理 AI 云记本机临时文件失败 {}", file, e);
            }
        }
    }
}
