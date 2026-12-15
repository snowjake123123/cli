package com.huake.erp.flashnote.service.jhai;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.ai.JhAiCaller;
import com.huake.erp.common.ai.JhAiClient;
import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.flashnote.service.FlashNotePermissionService;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.service.FlashNoteStorage;
import com.huake.erp.flashnote.service.asr.AsrSegment;
import com.huake.erp.flashnote.service.voice.Voiceprint;
import com.huake.erp.flashnote.service.summary.SummaryTypes;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * AI 云记的全部 AI 能力都经 jh-ai（模型、密钥、计费在 AI 平台；企业不能自配 Key，没有直连模型的引擎）。
 * <ul>
 *   <li>分段转写：场景 flashnote.asr.segment（短音频，单段 ≤ 5 分钟），录音中每段同步返回文字；</li>
 *   <li>整段转写：场景 flashnote.asr.file（录音文件识别，任意时长、带说话人分离）；</li>
 *   <li>纪要：场景 flashnote.summary，变量 transcript、title、participants，输出 JSON（topic、summary、keyPoints、todos）；</li>
 *   <li>智能顾问：场景 flashnote.advisor，变量 note、knowledge，输出 JSON（nextSteps、plans、risks、followUps）。</li>
 * </ul>
 * 整段转写、纪要、智能顾问都提交 jh-ai 异步任务再查结果：模型可能跑好几分钟，同步等会超时，
 * 而 jh-ai 不会因为调用方断开就停下，照样扣积分。
 *
 * @author ai
 * @since 2026-11-15
 */
@Slf4j
@Component
public class JhAiFlashNoteEngine {

    /**
     * 引擎标识（写进纪要的 engine 字段）
     */
    public static final String ENGINE = "jh-ai";

    /**
     * 场景 Key 名称（jh.ai.keys 里的键）
     */
    private static final String SCENE_SEGMENT = "flashnote-asr-segment";
    private static final String SCENE_FILE = "flashnote-asr-file";
    private static final String SCENE_SUMMARY = "flashnote-summary";
    private static final String SCENE_ADVISOR = "flashnote-advisor";
    private static final String SCENE_VOICEPRINT = "flashnote-voiceprint";
    /**
     * 边录边转开会话时先冻结几分钟的积分：快用完时 jh-ai 自动追加，录完按总时长一次结算。
     */
    private static final int LIVE_FREEZE_MINUTES = 10;
    /**
     * 异步任务成功的状态
     */
    private static final String TASK_SUCCEEDED = "SUCCEEDED";

    @Resource
    private JhAiClient jhAiClient;
    @Resource
    private FlashNoteStorage storage;

    /**
     * 转写一小段录音（声纹登记的朗读录音）：单独计费。
     *
     * @param audio       音频字节
     * @param ext         扩展名
     * @param durationSec 该段时长（秒）
     * @param requestId   幂等键：同一段重传用同一个，不重复扣积分
     * @param segmentNo   段号，从 1 开始
     * @return 转写分句；该段没有语音时为空列表
     */
    public List<AsrSegment> transcribeChunk(byte[] audio, String ext, Integer durationSec, String requestId, int segmentNo) {
        return transcribe(audio, ext, durationSec, requestId, segmentNo, null, 0);
    }

    /**
     * 边录边转的一段：挂在这次录音的 jh-ai 录音会话上，每段只累加时长，录完按总时长一次结算（不按段向上取整，
     * 分段切得再短也不多扣）。同一会话重复开返回已有会话，所以每段都确保一下，不依赖第一段一定成功。
     *
     * @param audio       音频字节
     * @param ext         扩展名
     * @param durationSec 该段时长（秒）
     * @param liveSession 录音会话（见 FlashNoteAuditService#currentLiveSession）
     * @param seq         段序号，从 0 开始；同一段重传用同一个，接着查原来的识别任务、不重复计费
     * @param reservePoints 付完本段后要留给录完后整理（整段转写、纪要）的积分，留不够时 jh-ai 拒绝本段（积分不足）
     * @return 转写分句；该段没有语音时为空列表
     */
    public List<AsrSegment> transcribeLiveChunk(byte[] audio, String ext, Integer durationSec, String liveSession, int seq,
                                                long reservePoints) {
        return transcribe(audio, ext, durationSec, liveSession + "-" + seq, seq + 1, liveSession, reservePoints);
    }

    /**
     * 结束边录边转的录音会话并合并结算；没有开过会话（没用边录边转）时忽略。
     *
     * @param liveSession 录音会话
     */
    public void closeLiveSession(String liveSession) {
        var user = FlashNotePermissionService.requireOrgUser();
        JhAiCaller caller = new JhAiCaller(user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName(),
                liveSession + "-close", liveSession);
        try {
            jhAiClient.closeSession(SCENE_SEGMENT, caller);
        } catch (JhAiException e) {
            if (!e.sessionInvalid()) {
                throw e;
            }
        }
    }

    /**
     * 上传 OSS 临时对象 → jh-ai 转写 → 删除临时对象。
     */
    private List<AsrSegment> transcribe(byte[] audio, String ext, Integer durationSec, String requestId, int segmentNo,
                                        String liveSession, long reservePoints) {
        var user = FlashNotePermissionService.requireOrgUser();
        String key = storage.newTempKey(ext);
        storage.upload(new ByteArrayInputStream(audio), key);
        try {
            JhAiCaller caller = new JhAiCaller(user.getTenantId(), user.getOrgId(), user.getUserId(),
                    user.getRealName(), requestId, liveSession);
            if (liveSession != null) {
                jhAiClient.openSession(SCENE_SEGMENT, caller.withRequestId(liveSession + "-open"), LIVE_FREEZE_MINUTES);
            }
            JSONObject body = audioBody(storage.fetchUrl(key), durationSec, ext);
            JSONObject audioExtra = body.getJSONObject("audio");
            audioExtra.put("segmentNo", segmentNo);
            if (liveSession != null) {
                audioExtra.put("reservePoints", reservePoints);
            }
            return segments(jhAiClient.chat(SCENE_SEGMENT, caller, body));
        } finally {
            try {
                storage.delete(key);
            } catch (RuntimeException e) {
                log.warn("清理分段临时录音失败 key={}：{}", key, e.getMessage());
            }
        }
    }

    /**
     * 提取一条云记里某个发言人的声纹（不扣积分）。
     *
     * @param note 云记
     * @param wav  这个发言人的语音片段拼成的 WAV（16 kHz 单声道）
     * @return 声纹
     */
    public Voiceprint speakerVoiceprint(FlashNote note, byte[] wav) {
        return Voiceprint.of(jhAiClient.speakerEmbedding(SCENE_VOICEPRINT, caller(note, null), wav));
    }

    /**
     * 提取当前用户上传的朗读录音的声纹（不扣积分）。
     *
     * @param wav 朗读录音（16 kHz 单声道 WAV）
     * @return 声纹
     */
    public Voiceprint sampleVoiceprint(byte[] wav) {
        var user = FlashNotePermissionService.requireOrgUser();
        return Voiceprint.of(jhAiClient.speakerEmbedding(SCENE_VOICEPRINT,
                JhAiCaller.of(user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName(), null), wav));
    }

    /**
     * 提交整段录音的转写任务（录音已在 OSS）。同一次处理里重复提交返回同一任务，不重复扣积分；用户点重试会换新任务。
     *
     * @param note AI 云记（已有正式录音）
     * @return jh-ai 任务 ID
     */
    public String submitFileTask(FlashNote note) {
        FlashNoteStorage.Audio audio = storage.audio(note);
        if (audio == null) {
            throw new ServiceException(FlashNoteErrorCode.AUDIO_CLEANED);
        }
        JhAiCaller caller = caller(note, requestId(note, "file"));
        JSONObject body = audioBody(storage.fetchUrl(audio.key()), note.getDurationSec(), audio.ext());
        // 后台重试（提交超时、转写任务暂时失败后重提）都保持原幂等键：jh-ai 接着查供应商原任务，不重复转写、不重复扣费；
        // 只有用户手动重试时才递增 redo_seq 换新幂等键
        return jhAiClient.submitTask(SCENE_FILE, caller, body);
    }

    /**
     * 调用 AI 的幂等键：后台自动重试（含转写任务暂时失败后重提）用同一个（不重复扣积分），用户点重试/重新生成时 redo_seq 加一，换新任务。
     *
     * @param note 云记
     * @param step 哪一步（file 转写 / sum 纪要）
     * @return 幂等键
     */
    public static String requestId(FlashNote note, String step) {
        return "fn-" + note.getNoteId() + "-" + step + "-" + (note.getRedoSeq() == null ? 0 : note.getRedoSeq());
    }

    /**
     * 查转写任务
     *
     * @param note 任务所属云记
     * @return 任务状态；成功时带分句
     */
    public FileTask fetchFileTask(FlashNote note) {
        JSONObject task = jhAiClient.getTask(SCENE_FILE, caller(note, null), note.getAsrTaskId());
        String status = taskStatus(task);
        JSONObject result = task.getJSONObject("result");
        List<AsrSegment> list = TASK_SUCCEEDED.equals(status) && result != null ? segments(result) : Collections.emptyList();
        JSONObject error = task.getJSONObject("error");
        return new FileTask(status, list, error == null ? null : error.getString("code"), error == null ? null : error.getString("message"));
    }

    /**
     * 尝试取消进行中的整段转写任务（删除云记时调用）。
     *
     * @param taskId jh-ai 任务 ID
     * @param note   云记
     */
    public void cancelFileTask(String taskId, FlashNote note) {
        if (StrUtil.isBlank(taskId)) {
            return;
        }
        jhAiClient.cancelTask(SCENE_FILE, caller(note, null), taskId);
    }

    /**
     * jh-ai 异步任务的状态：整段转写和文字任务（纪要、智能顾问）共用一套判断
     */
    public interface TaskState {
        /**
         * 任务状态
         *
         * @return PENDING / RUNNING / SUCCEEDED / FAILED / CANCELLED
         */
        String status();

        /**
         * 失败时的错误码
         *
         * @return 错误码
         */
        String errorCode();

        /**
         * 失败原因（可直接展示）
         *
         * @return 原因
         */
        String errorMsg();

        /**
         * 是否已结束（成功、失败或取消）
         *
         * @return 是否结束
         */
        default boolean finished() {
            return !"PENDING".equals(status()) && !"RUNNING".equals(status());
        }

        /**
         * 是否成功
         *
         * @return 是否成功
         */
        default boolean succeeded() {
            return TASK_SUCCEEDED.equals(status());
        }

        /**
         * 是否 AI 平台暂时故障导致的失败（供应商超时、断连、内部错误），按原幂等键重新提交多半就好
         *
         * @return 是否
         */
        default boolean transientFailure() {
            return "FAILED".equals(status())
                    && (JhAiException.UNAVAILABLE.equals(errorCode()) || JhAiException.SYSTEM_ERROR.equals(errorCode()));
        }

        /**
         * 失败转成异常（错误码沿用 jh-ai 的，调用方据此区分重试还是直接失败）
         *
         * @param fallback 没有原因时的提示
         * @return 异常
         */
        default JhAiException failure(String fallback) {
            return new JhAiException(StrUtil.blankToDefault(errorCode(), JhAiException.UNAVAILABLE), StrUtil.blankToDefault(errorMsg(), fallback));
        }
    }

    /**
     * 整段转写任务
     *
     * @param status    任务状态
     * @param segments  成功时的分句
     * @param errorCode 失败时的错误码
     * @param errorMsg  失败原因（可直接展示）
     */
    public record FileTask(String status, List<AsrSegment> segments, String errorCode, String errorMsg) implements TaskState {
    }

    /**
     * 文字任务（纪要、智能顾问）
     *
     * @param status    任务状态
     * @param content   成功时模型的输出
     * @param errorCode 失败时的错误码
     * @param errorMsg  失败原因（可直接展示）
     */
    public record ChatTask(String status, String content, String errorCode, String errorMsg) implements TaskState {
    }

    /**
     * 提交生成纪要的任务。同一幂等键重复提交拿到同一个任务，不重复扣积分；积分记在云记创建人名下。
     *
     * @param note         AI 云记
     * @param transcript   逐字稿（或分段纪要的合并文本）
     * @param participants 参会人（顿号分隔，可空）
     * @param requestId    幂等键：同一次生成重试用同一个；用户点「重新生成」换新的
     * @return jh-ai 任务号
     */
    public String submitSummary(FlashNote note, String transcript, String participants, String requestId) {
        return jhAiClient.submitTask(SCENE_SUMMARY, caller(note, requestId), summaryBody(note.getTitle(), transcript, participants));
    }

    /**
     * 查纪要任务
     *
     * @param note   AI 云记
     * @param taskId jh-ai 任务号
     * @return 任务状态；成功时带模型输出
     */
    public ChatTask fetchSummaryTask(FlashNote note, String taskId) {
        return chatTask(SCENE_SUMMARY, note, taskId);
    }

    /**
     * 纪要任务的输出转成纪要草稿
     *
     * @param content 模型输出（非空）
     * @return 纪要草稿
     */
    public static SummaryTypes.Draft summaryDraft(String content) {
        if (!SummaryTypes.looksLikeJson(content)) {
            // 提示词被改成非 JSON 输出时，整段作为摘要保存
            SummaryTypes.Draft draft = SummaryTypes.parseDraft("{}", ENGINE);
            draft.setSummary(content);
            return draft;
        }
        return SummaryTypes.parseDraft(content, ENGINE);
    }

    /**
     * 提交智能顾问任务：提示词在 AI 平台，业务只传本条 AI 云记和历史经验的文字；积分记在点「生成」的人名下，每次点击都是新任务
     *
     * @param note      AI 云记
     * @param user      点「生成」的人
     * @param noteText  本条 AI 云记（标题、板块、纪要、待办、全文节选）
     * @param knowledge 相关历史 AI 云记经验（没有时传说明文字）
     * @return jh-ai 任务号
     * @throws JhAiException jh-ai 拒绝（未开通、积分不足等）
     */
    public String submitAdvice(FlashNote note, SimpleUserInfo user, String noteText, String knowledge) {
        FlashNotePermissionService.requireNoteOrg(note);
        JhAiCaller caller = callerOf(user).withRequestId("fn-" + note.getNoteId() + "-adv-" + IdUtil.fastSimpleUUID().substring(0, 8));
        JSONObject body = JSONObject.of("model", "flashnote.advisor",
                "variables", JSONObject.of("note", noteText, "knowledge", knowledge));
        return jhAiClient.submitTask(SCENE_ADVISOR, caller, body);
    }

    /**
     * 查智能顾问任务
     *
     * @param note   AI 云记
     * @param taskId jh-ai 任务号
     * @return 任务状态；成功时带模型输出（JSON 文本）
     */
    public ChatTask fetchAdviceTask(FlashNote note, String taskId) {
        return chatTask(SCENE_ADVISOR, note, taskId);
    }

    private ChatTask chatTask(String scene, FlashNote note, String taskId) {
        JSONObject task = jhAiClient.getTask(scene, caller(note, null), taskId);
        JSONObject result = task.getJSONObject("result");
        JSONObject error = task.getJSONObject("error");
        return new ChatTask(taskStatus(task), result == null ? "" : StrUtil.trim(JhAiClient.content(result)),
                error == null ? null : error.getString("code"), error == null ? null : error.getString("message"));
    }

    private static String taskStatus(JSONObject task) {
        return StrUtil.blankToDefault(task.getString("status"), "PENDING");
    }

    /**
     * 企业剩余积分
     *
     * @param user 当前用户
     * @return 可用积分
     */
    public long balance(SimpleUserInfo user) {
        return jhAiClient.balance(SCENE_FILE, callerOf(user));
    }

    /**
     * 这条云记一共扣了多少积分：转写、纪要、智能顾问的幂等键都以「fn-云记ID-」开头（见 {@link #requestId}、{@link #submitAdvice}）
     *
     * @param note 云记
     * @return 已扣积分
     */
    public long pointsUsed(FlashNote note) {
        return jhAiClient.chargedPoints(SCENE_FILE, caller(note, null), "fn-" + note.getNoteId() + "-");
    }

    /**
     * 边录边转已扣积分：录音会话的结算，加上会话之前按段计费的调用（幂等键以会话号开头）。
     *
     * @param note        云记
     * @param liveSession 录音会话
     * @return 已扣积分
     */
    public long livePointsUsed(FlashNote note, String liveSession) {
        if (StrUtil.isBlank(liveSession)) {
            return 0L;
        }
        return jhAiClient.chargedPoints(SCENE_SEGMENT, caller(note, null), liveSession);
    }

    /**
     * 录完后整段转写这么长的录音预计花多少积分
     *
     * @param user        当前用户
     * @param durationSec 录音时长（秒）
     * @return 预计积分
     */
    public long estimateFile(SimpleUserInfo user, int durationSec) {
        return jhAiClient.estimate(SCENE_FILE, callerOf(user), audioBody(null, durationSec, "mp3"));
    }

    /**
     * 边录边转这么长的录音预计花多少积分
     *
     * @param user        当前用户
     * @param durationSec 录音时长（秒）
     * @return 预计积分
     */
    public long estimateLive(SimpleUserInfo user, int durationSec) {
        return jhAiClient.estimate(SCENE_SEGMENT, callerOf(user), audioBody(null, durationSec, "wav"));
    }

    /**
     * 对这么多字的逐字稿生成一次纪要预计花多少积分
     *
     * @param user  当前用户
     * @param chars 逐字稿字数
     * @return 预计积分
     */
    public long estimateSummary(SimpleUserInfo user, int chars) {
        return jhAiClient.estimate(SCENE_SUMMARY, callerOf(user), summaryBody(null, StrUtil.repeat('字', chars), null));
    }

    /**
     * 核对调用身份并构建当前业务账号的 AI 调用参数。
     *
     * @param user 请求中的用户信息
     * @return 通过组织与用户一致性校验的调用身份
     */
    private static JhAiCaller callerOf(SimpleUserInfo user) {
        var actor = FlashNotePermissionService.requireOrgUser();
        if (user == null || !actor.getTenantId().equals(user.getTenantId()) || !actor.getOrgId().equals(user.getOrgId())
                || !actor.getUserId().equals(user.getUserId())) {
            throw new ServiceException(FlashNoteErrorCode.NO_PERMISSION, "AI 云记");
        }
        return JhAiCaller.of(user.getTenantId(), user.getOrgId(), actor.getUserId(), actor.getRealName(), null);
    }

    private static JSONObject summaryBody(String title, String transcript, String participants) {
        return JSONObject.of("model", "flashnote.summary", "variables", JSONObject.of(
                "transcript", transcript,
                "title", StrUtil.blankToDefault(title, "未命名沟通"),
                "participants", StrUtil.blankToDefault(participants, "未填写")));
    }

    private static JhAiCaller caller(FlashNote note, String requestId) {
        FlashNotePermissionService.requireNoteOrg(note);
        return JhAiCaller.of(note.getTenantId(), note.getOrgId(), note.getCreateBy(), note.getCreateName(), requestId);
    }

    /**
     * 语音转写的请求体：音频地址放在 input_audio 里（OpenAI 格式），时长、分段号放扩展字段 audio。
     * 不传识别语言：会议里常夹英文术语，限定中文会把它们转成同音字；语言由 jh-ai 场景参数决定，没配时中英混合识别。
     */
    private static JSONObject audioBody(String url, Integer durationSec, String format) {
        JSONObject inputAudio = JSONObject.of("type", "input_audio", "input_audio", JSONObject.of("data", url, "format", format));
        JSONObject audio = new JSONObject();
        audio.put("durationSeconds", BigDecimal.valueOf(durationSec == null ? 0 : durationSec));
        return JSONObject.of("messages", JSONArray.of(JSONObject.of("role", "user", "content", JSONArray.of(inputAudio))),
                "audio", audio);
    }

    private static List<AsrSegment> segments(JSONObject completion) {
        List<AsrSegment> list = new ArrayList<>();
        JSONObject jh = completion.getJSONObject("jh");
        JSONObject transcript = jh == null ? null : jh.getJSONObject("transcript");
        JSONArray sentences = transcript == null ? null : transcript.getJSONArray("sentences");
        if (sentences != null) {
            for (int i = 0; i < sentences.size(); i++) {
                JSONObject s = sentences.getJSONObject(i);
                if (StrUtil.isBlank(s.getString("text"))) {
                    continue;
                }
                list.add(new AsrSegment(speakerLabel(s.getString("speaker")), s.getInteger("beginMs"), s.getInteger("endMs"),
                        s.getString("text")));
            }
        } else if (StrUtil.isNotBlank(JhAiClient.content(completion))) {
            list.add(new AsrSegment(null, 0, null, JhAiClient.content(completion)));
        }
        return list;
    }

    /**
     * 说话人编号从 0 开始，显示为「发言人N」（N 从 1 开始）；模型没有分离说话人时为 null，整条按一个发言人处理
     */
    private static String speakerLabel(String speaker) {
        if (StrUtil.isBlank(speaker)) {
            return null;
        }
        return StrUtil.isNumeric(speaker) ? "发言人" + (Integer.parseInt(speaker) + 1) : speaker;
    }
}
