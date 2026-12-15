package com.huake.erp.flashnote.service.voice;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.flashnote.dao.FlashNoteSpeakerMapper;
import com.huake.erp.flashnote.dao.FlashNoteVoiceprintMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteSpeaker;
import com.huake.erp.flashnote.entity.FlashNoteVoiceprint;
import com.huake.erp.flashnote.service.FlashNoteAudioFormat;
import com.huake.erp.flashnote.service.FlashNoteAuditService;
import com.huake.erp.flashnote.service.FlashNotePermissionService;
import com.huake.erp.flashnote.service.FlashNoteTranscriptService;
import com.huake.erp.flashnote.service.asr.AsrSegment;
import com.huake.erp.flashnote.service.media.FlashNoteMediaException;
import com.huake.erp.flashnote.vo.resp.FlashNoteVoiceprintResp;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Semaphore;
import java.util.function.Supplier;
import javax.annotation.Resource;

/**
 * 声纹库：登记、合并、查询、删除。
 *
 * <p>声纹按人归属：内部员工按 user_id 一人一条；没有账号的外部人员（user_id 为空）按姓名一条。
 * 登记只有三个入口，都要显式操作：朗读登记自己的、有「声纹库管理」权限的人朗读登记别人的、
 * 有「声纹库管理」权限的人把某条云记里的说话人登记进来。给说话人改名不会顺带写声纹库。
 * 声纹向量由 jh-ai 的 CAM++ 模型提取（{@link VoiceprintExtractor}），连同模型版本存库，只在服务端用，不随接口返回。
 * 解码、调 jh-ai 都在事务外做，只有加锁入库那一小段在事务里，不长时间占着数据库连接。</p>
 *
 * @author kian
 * @since 2026-11-20
 */
@Slf4j
@Service
public class VoiceprintService {
    private static final double MAX_WEIGHT = 0.65D;
    private static final double MIN_WEIGHT = 0.25D;
    /** 同时在处理的朗读登记数：上传的录音（最大 20 MB）读进内存前先占名额，满了直接报繁忙 */
    private static final int MAX_ENROLLING = 2;

    private final Semaphore enrolling = new Semaphore(MAX_ENROLLING);

    @Resource
    private FlashNoteVoiceprintMapper voiceprintMapper;
    @Resource
    private FlashNoteSpeakerMapper speakerMapper;
    @Resource
    private FlashNotePermissionService permissionService;
    @Resource
    private FlashNoteTranscriptService transcriptService;
    @Resource
    private FlashNoteAuditService auditService;
    @Resource
    private VoiceprintPhraseVerifier phraseVerifier;
    @Resource
    private VoiceprintPeopleService peopleService;
    @Resource
    private VoiceprintExtractor extractor;
    @Resource
    private PersonResolver personResolver;
    @Resource
    private PlatformTransactionManager transactionManager;

    /**
     * 声纹库列表。
     *
     * @param keyword 姓名关键字（可空）
     * @return 声纹
     */
    public List<FlashNoteVoiceprintResp> list(String keyword) {
        LambdaQueryWrapper<FlashNoteVoiceprint> wrapper = manageable();
        wrapper.like(StrUtil.isNotBlank(keyword), FlashNoteVoiceprint::getUserName, keyword);
        wrapper.orderByDesc(FlashNoteVoiceprint::getUpdateTime);
        return voiceprintMapper.selectList(wrapper).stream().map(VoiceprintService::toResp).toList();
    }

    /**
     * 当前登录人自己的声纹。
     *
     * @return 声纹，没登记过返回 null
     */
    public FlashNoteVoiceprintResp mine() {
        Long orgId = requireOrgId();
        FlashNoteVoiceprint mine = ofUser(permissionService.currentUserId(), orgId);
        return mine == null ? null : toResp(mine);
    }

    /**
     * 朗读登记自己的声纹，姓名取账号姓名，部门取所在部门（多个部门时不记）。
     *
     * @param file        朗读录音
     * @param phraseToken 朗读文本的 token
     * @return 声纹
     */
    public FlashNoteVoiceprintResp registerMine(MultipartFile file, String phraseToken) {
        return register(file, null, null, phraseToken);
    }

    /**
     * 朗读登记声纹：默认当前用户，也可以替数据权限范围内的同事登记（声纹库管理）。
     *
     * @param file        朗读录音
     * @param userId      替谁登记（空为自己）
     * @param deptId      记在哪个部门（这个人只有一个部门时可空）
     * @param phraseToken 朗读文本的 token
     * @return 声纹
     */
    public FlashNoteVoiceprintResp register(MultipartFile file, Long userId, Long deptId, String phraseToken) {
        Long orgId = requireOrgId();
        phraseVerifier.peek(phraseToken);
        VoiceprintPeopleService.Chosen person = chooseNamed(userId, deptId);
        Voiceprint voiceprint = read(file, phraseToken);
        return inTransaction(() -> {
            lockLibrary(orgId);
            // 提取和朗读校验要几秒到几十秒，期间这个人可能被停用或调出管理范围：入库前按此刻的数据再选一次
            VoiceprintPeopleService.Chosen current = chooseNamed(person.userId(), deptId);
            return toResp(save(orgId, current.userId(), current.realName(), current.deptName(), PersonResolver.INTERNAL,
                    voiceprint, null, null));
        });
    }

    /**
     * 把某条云记里已经区分出来的说话人登记进声纹库（声纹库管理），登记给调用方确认过的这个人。
     * 声纹现场从这条云记的录音里提取（只取这个人说的分句），录音已清理时不能登记。
     *
     * <p>调用方传它看到的绑定（账号，或外部人员姓名）。提取前和入库时各核对一次：这个说话人此刻绑定的必须就是这个人，
     * 期间被别人改名、改绑或重新转写都整次回滚，不把声音登记给别人。</p>
     *
     * @param noteId     云记 ID（按当前用户校验修改权限）
     * @param speakerKey 说话人编号
     * @param userId     内部员工（外部人员为空）
     * @param userName   外部人员姓名（选了 userId 时不填）
     * @return 声纹
     */
    public FlashNoteVoiceprintResp registerFromSpeaker(Long noteId, String speakerKey, Long userId, String userName) {
        FlashNote note = permissionService.loadEditable(noteId);
        PersonResolver.Person person = personResolver.resolve(note.getOrgId(), userId, userName);
        FlashNoteSpeaker speaker = speakerOf(note, speakerKey);
        requireBoundTo(speaker, person);
        if (person.userId() != null) {
            chooseNamed(person.userId(), null);
        }
        List<AsrSegment> segments = transcriptService.list(note.getNoteId()).stream()
                .map(t -> new AsrSegment(t.getSpeakerKey(), t.getStartMs(), t.getEndMs(), null)).toList();
        Voiceprint voiceprint = speakerVoiceprint(note, speakerKey,
                SpeakerResolver.rangesBySpeaker(segments).getOrDefault(speakerKey, List.of()));
        return inTransaction(() -> {
            // 提取要几秒钟，期间云记可能被删、发言人可能被改绑或因重新转写被替换：锁住这一行再核对，变了就让用户刷新重来，
            // 不把声音登记给别人
            permissionService.loadEditable(noteId);
            lockLibrary(note.getOrgId());
            FlashNoteSpeaker current = speakerMapper.selectOne(new LambdaQueryWrapper<FlashNoteSpeaker>()
                    .eq(FlashNoteSpeaker::getId, speaker.getId()).last("for update"));
            if (current == null || !speakerKey.equals(current.getSpeakerKey())) {
                throw new ServiceException(FlashNoteErrorCode.SPEAKER_CHANGED);
            }
            requireBoundTo(current, person);
            // 内部员工按此刻的账号姓名入库（入库前复核过：在用、在管理范围内、有姓名）
            String name = person.userId() == null ? person.name() : chooseNamed(person.userId(), null).realName();
            FlashNoteVoiceprint saved = save(note.getOrgId(), person.userId(), name, null, person.type(), voiceprint,
                    note.getNoteId(), speakerKey);
            int updated = speakerMapper.update(null, new LambdaUpdateWrapper<FlashNoteSpeaker>()
                    .eq(FlashNoteSpeaker::getId, current.getId())
                    .set(FlashNoteSpeaker::getBindStatus, Boolean.TRUE)
                    .set(FlashNoteSpeaker::getBindTime, new Date()).set(FlashNoteSpeaker::getBindBy, permissionService.currentUserId()));
            if (updated != 1) {
                throw new ServiceException(FlashNoteErrorCode.SPEAKER_CHANGED);
            }
            auditService.record(note.getNoteId(), "VOICEPRINT", "登记声纹：" + name);
            return toResp(saved);
        });
    }

    /**
     * 能替这个人登记：账号在用、在登记人的管理范围内、有姓名（没姓名的声纹认出来也没法显示，等于白登记）。
     */
    private VoiceprintPeopleService.Chosen chooseNamed(Long userId, Long deptId) {
        VoiceprintPeopleService.Chosen chosen = peopleService.choose(userId, deptId);
        if (StrUtil.isBlank(chosen.realName())) {
            throw new ServiceException(FlashNoteErrorCode.ACCOUNT_NAME_MISSING);
        }
        return chosen;
    }

    /** 说话人此刻绑定的必须就是调用方确认的这个人（账号、姓名、内外部都一致，规则同改名时的 {@link PersonResolver}） */
    private static void requireBoundTo(FlashNoteSpeaker speaker, PersonResolver.Person person) {
        if (!Objects.equals(speaker.getUserId(), person.userId()) || !Objects.equals(speaker.getDisplayName(), person.name())
                || !Objects.equals(speaker.getSpeakerType(), person.type())) {
            throw new ServiceException(FlashNoteErrorCode.SPEAKER_CHANGED);
        }
    }

    private FlashNoteSpeaker speakerOf(FlashNote note, String speakerKey) {
        FlashNoteSpeaker speaker = speakerMapper.selectOne(new LambdaQueryWrapper<FlashNoteSpeaker>()
                .eq(FlashNoteSpeaker::getNoteId, note.getNoteId()).eq(FlashNoteSpeaker::getSpeakerKey, speakerKey).last("limit 1"));
        if (speaker == null) {
            throw new ServiceException(FlashNoteErrorCode.SPEAKER_NOT_FOUND);
        }
        return speaker;
    }

    /**
     * 删除声纹（声纹库管理）。
     *
     * @param id 声纹 id
     */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void delete(Long id) {
        if (id == null) {
            return;
        }
        lockLibrary(requireOrgId());
        FlashNoteVoiceprint item = voiceprintMapper.selectOne(manageable().eq(FlashNoteVoiceprint::getId, id));
        if (item == null) {
            throw new ServiceException(FlashNoteErrorCode.VOICEPRINT_PERSON_OUT_OF_SCOPE);
        }
        erase(item);
        if (permissionService.currentUserId().equals(item.getUserId())) {
            eraseOwnLibrary(item.getOrgId(), item.getUserId());
        }
    }

    /** 删除本人所有声纹（含历史重复的），已逻辑删除的旧记录也擦掉向量。 */
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public void deleteMine() {
        Long orgId = requireOrgId();
        Long me = permissionService.currentUserId();
        lockLibrary(orgId);
        eraseOwnLibrary(orgId, me);
    }

    private void eraseOwnLibrary(Long orgId, Long me) {
        voiceprintMapper.selectList(library(orgId).eq(FlashNoteVoiceprint::getUserId, me)).forEach(this::erase);
        var user = FlashNotePermissionService.requireOrgUser();
        voiceprintMapper.clearDeletedFeatures(user.getTenantId(), orgId, me);
    }

    private void erase(FlashNoteVoiceprint item) {
        voiceprintMapper.update(null, new LambdaUpdateWrapper<FlashNoteVoiceprint>()
                .eq(FlashNoteVoiceprint::getId, item.getId()).set(FlashNoteVoiceprint::getFeature, "[]"));
        voiceprintMapper.deleteById(item.getId());
        auditService.write(item.getSourceNoteId() == null ? 0L : item.getSourceNoteId(), "VOICEPRINT_DELETE",
                "删除声纹：" + item.getUserName() + "（" + item.getId() + "）");
    }

    /** 外部人员以登记人的数据权限为准。 */
    private LambdaQueryWrapper<FlashNoteVoiceprint> manageable() {
        var scope = permissionService.scope();
        var query = library(scope.orgId());
        if (!scope.all()) {
            query.and(w -> w.in(FlashNoteVoiceprint::getUserId, scope.creators()).or()
                    .isNull(FlashNoteVoiceprint::getUserId).in(FlashNoteVoiceprint::getCreateBy, scope.creators()));
        }
        return query;
    }

    private void lockLibrary(Long orgId) {
        if (voiceprintMapper.lockLibrary(orgId, FlashNotePermissionService.requireOrgUser().getTenantId()) == null) {
            throw new ServiceException(FlashNoteErrorCode.VOICEPRINT_PERSON_OUT_OF_SCOPE);
        }
    }

    /**
     * 朗读录音：先提声纹（不扣积分，同时校验 5–60 秒），再用同一段录音做朗读文字校验（要扣转写积分）。
     */
    private Voiceprint read(MultipartFile file, String phraseToken) {
        if (file == null || file.isEmpty()) {
            throw new ServiceException(FlashNoteErrorCode.SAMPLE_REQUIRED);
        }
        String ext = FlashNoteAudioFormat.requireAudio(file.getOriginalFilename(), file.getSize(),
                FlashNoteAudioFormat.MAX_VOICEPRINT, FlashNoteAudioFormat.ASR_EXTS);
        if (!enrolling.tryAcquire()) {
            throw new ServiceException(FlashNoteErrorCode.VOICEPRINT_FAILED, "声纹处理繁忙，请稍后重试");
        }
        try {
            byte[] audio;
            try {
                audio = file.getBytes();
            } catch (IOException e) {
                throw new ServiceException(FlashNoteErrorCode.FILE_READ_FAILED);
            }
            VoiceprintExtractor.Sample sample = extract(() -> extractor.ofSample(audio, ext));
            // 朗读校验转写的是整段录音，按整段时长申报；声纹合并按实际用上的秒数（voiceprint.seconds）
            phraseVerifier.verify(phraseToken, audio, ext, sample.seconds());
            return sample.voiceprint();
        } finally {
            enrolling.release();
        }
    }

    /**
     * 现场从云记录音里提取一个发言人的声纹。
     */
    private Voiceprint speakerVoiceprint(FlashNote note, String speakerKey, List<int[]> ranges) {
        Voiceprint voiceprint = extract(() -> extractor.ofSpeakers(note, Map.of(speakerKey, ranges)).get(speakerKey));
        if (voiceprint == null) {
            throw new ServiceException(FlashNoteErrorCode.SPEAKER_NO_VOICEPRINT);
        }
        return voiceprint;
    }

    /**
     * 调提取，把失败换成用户看得懂的原因：解码失败给归纳过的原因，jh-ai 判定音频不合格是「没有清晰的人声」，其余是服务问题。
     */
    private <T> T extract(IoSupplier<T> extraction) {
        try {
            return extraction.get();
        } catch (FlashNoteMediaException e) {
            log.warn("声纹登记的录音解码失败：{}", e.getMessage());
            throw new ServiceException(FlashNoteErrorCode.VOICEPRINT_FAILED, e.getMessage());
        } catch (IOException e) {
            throw new ServiceException(FlashNoteErrorCode.FILE_READ_FAILED);
        } catch (JhAiException e) {
            if (VoiceprintExtractor.JH_AI_BAD_AUDIO.equals(e.getCode())) {
                throw new ServiceException(FlashNoteErrorCode.NO_CLEAR_VOICE);
            }
            throw new ServiceException(FlashNoteErrorCode.VOICEPRINT_FAILED, e.getMessage());
        }
    }

    private <T> T inTransaction(Supplier<T> work) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        return template.execute(status -> work.get());
    }

    @FunctionalInterface
    private interface IoSupplier<T> {
        /**
         * 执行一次会读写文件的提取。
         *
         * @return 提取结果
         * @throws IOException 读写失败
         */
        T get() throws IOException;
    }

    /**
     * 入库：同一个人已有同版本声纹就按取样时长加权合并（校准），否则新建或替换。来源（朗读或哪条云记的哪个说话人）
     * 记最近这一次的。
     */
    private FlashNoteVoiceprint save(Long orgId, Long userId, String userName, String deptName, String speakerType, Voiceprint voiceprint,
                                     Long noteId, String speakerKey) {
        // 按实际送去提取的语音时长计，不按这个人说了多久
        int sampleSec = (int) Math.round(voiceprint.seconds());
        FlashNoteVoiceprint exists = userId != null ? ofUser(userId, orgId) : ofExternalName(userName, orgId);
        if (exists == null) {
            FlashNoteVoiceprint item = new FlashNoteVoiceprint();
            item.setOrgId(orgId);
            item.setUserId(userId);
            item.setUserName(userName);
            item.setDeptName(deptName);
            item.setSpeakerType(speakerType);
            item.setFeature(voiceprint.json());
            item.setModelVersion(voiceprint.model());
            item.setSampleSec(sampleSec > 0 ? sampleSec : null);
            item.setSourceNoteId(noteId);
            item.setSourceSpeakerKey(speakerKey);
            voiceprintMapper.insert(item);
            return item;
        }
        if (userId == null && !voiceprintMapper.exists(manageable().eq(FlashNoteVoiceprint::getId, exists.getId()))) {
            throw new ServiceException(FlashNoteErrorCode.VOICEPRINT_PERSON_OUT_OF_SCOPE);
        }
        float[] old = voiceprint.model().equals(exists.getModelVersion()) ? Voiceprint.parse(exists.getFeature()) : null;
        int oldSec = exists.getSampleSec() == null ? 0 : exists.getSampleSec();
        if (old != null && old.length == voiceprint.vector().length) {
            // 录得越久的样本权重越大，同时限制单次权重，避免一次嘈杂录音把已经稳定的声纹带偏
            double weight = sampleSec > 0 ? Math.min(MAX_WEIGHT, Math.max(MIN_WEIGHT, sampleSec * 1.0D / Math.max(1, oldSec + sampleSec)))
                    : MIN_WEIGHT;
            exists.setFeature(voiceprint.blendInto(old, weight).json());
        } else {
            // 没有可合并的同版本声纹（已擦除或换了模型）：直接用这次的，时长从头算
            exists.setFeature(voiceprint.json());
            oldSec = 0;
        }
        exists.setModelVersion(voiceprint.model());
        exists.setSampleSec(oldSec + Math.max(0, sampleSec));
        exists.setSourceNoteId(noteId);
        exists.setSourceSpeakerKey(speakerKey);
        exists.setUserName(userName);
        if (StrUtil.isNotBlank(deptName)) {
            exists.setDeptName(deptName);
        }
        voiceprintMapper.update(exists, library(orgId).eq(FlashNoteVoiceprint::getId, exists.getId()));
        return exists;
    }

    private FlashNoteVoiceprint ofUser(Long userId, Long orgId) {
        if (userId == null) {
            return null;
        }
        return voiceprintMapper.selectOne(library(orgId)
                .eq(FlashNoteVoiceprint::getUserId, userId)
                .orderByDesc(FlashNoteVoiceprint::getCreateTime).last("limit 1"));
    }

    private FlashNoteVoiceprint ofExternalName(String userName, Long orgId) {
        return voiceprintMapper.selectOne(library(orgId)
                .isNull(FlashNoteVoiceprint::getUserId)
                .eq(FlashNoteVoiceprint::getUserName, userName).orderByDesc(FlashNoteVoiceprint::getCreateTime).last("limit 1"));
    }

    private static LambdaQueryWrapper<FlashNoteVoiceprint> library(Long orgId) {
        return new LambdaQueryWrapper<FlashNoteVoiceprint>().eq(FlashNoteVoiceprint::getOrgId, orgId)
                .eq(FlashNoteVoiceprint::getTenantId, FlashNotePermissionService.requireOrgUser().getTenantId());
    }

    /** 声纹查询和写入均需要组织身份。 */
    private static Long requireOrgId() {
        return FlashNotePermissionService.requireOrgUser().getOrgId();
    }

    private static FlashNoteVoiceprintResp toResp(FlashNoteVoiceprint item) {
        FlashNoteVoiceprintResp resp = new FlashNoteVoiceprintResp();
        resp.setId(item.getId());
        resp.setUserId(item.getUserId());
        resp.setUserName(item.getUserName());
        resp.setDeptName(item.getDeptName());
        resp.setSampleSec(item.getSampleSec());
        resp.setSourceNoteId(item.getSourceNoteId());
        resp.setCreateTime(item.getCreateTime() == null ? null : DateUtil.formatDateTime(item.getCreateTime()));
        resp.setUpdateTime(item.getUpdateTime() == null ? null : DateUtil.formatDateTime(item.getUpdateTime()));
        // 声纹行只有登记时合并（save）才会更新，删除是擦掉向量后逻辑删除：更新时间晚于登记时间就是校准过
        resp.setCalibrated(item.getCreateTime() != null && item.getUpdateTime() != null && item.getUpdateTime().after(item.getCreateTime()));
        return resp;
    }
}
