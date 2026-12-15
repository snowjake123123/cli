package com.huake.erp.flashnote.service.voice;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.flashnote.dao.FlashNoteVoiceprintMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteVoiceprint;
import com.huake.erp.flashnote.service.FlashNotePermissionService;
import com.huake.erp.flashnote.service.asr.AsrSegment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 给转写结果定说话人：谁说的哪句、叫什么名字。
 *
 * <p>分人用转写服务商的结果（豆包、百炼都会分出「发言人N」）；服务商没分时整条按一个人处理。
 * 每个发言人的声纹由 jh-ai 的 CAM++ 模型提取（{@link VoiceprintExtractor}），再到本组织的声纹库里认名字，
 * 认名字的规则只有 {@link #matchNames} 一处。本组织还没人登记声纹时不提取；提取或比对出错（jh-ai 不可用、录音读不了、
 * 库里有坏数据）时不认名字，说话人显示为「发言人N」，逐字稿照常保存，可以在详情里手工改名。</p>
 *
 * @author kian
 * @since 2026-11-20
 */
@Slf4j
@Component
public class SpeakerResolver {
    private static final String DEFAULT_SPEAKER = "发言人1";

    @Resource
    private VoiceprintExtractor extractor;
    @Resource
    private FlashNoteVoiceprintMapper voiceprintMapper;

    /**
     * 一个说话人。
     *
     * @param key         编号（「发言人N」）
     * @param displayName 显示名（认出来是姓名，否则同编号）
     * @param userId      内部员工 ID
     * @param speakerType 内部、外部或未知
     * @param known       是否从声纹库认出来的
     */
    public record Speaker(String key, String displayName, Long userId, String speakerType, boolean known) {
    }

    /**
     * 结果。
     *
     * @param keys     每句话的说话人编号（与入参的句子一一对应）
     * @param speakers 出现过的说话人，按首次出现的顺序
     */
    public record Result(List<String> keys, List<Speaker> speakers) {
    }

    /**
     * 定说话人。
     *
     * @param note     云记
     * @param segments 转写出来的句子
     * @return 每句的说话人，以及说话人列表
     */
    public Result resolve(FlashNote note, List<AsrSegment> segments) {
        FlashNotePermissionService.requireNoteOrg(note);
        Map<String, List<int[]>> ranges = rangesBySpeaker(segments);
        List<String> keys = segments.stream().map(SpeakerResolver::keyOf).toList();
        Map<String, FlashNoteVoiceprint> names = recognize(note, ranges);
        List<Speaker> speakers = ranges.keySet().stream().map(key -> {
            FlashNoteVoiceprint match = names.get(key);
            if (match == null) {
                return new Speaker(key, key, null, "UNKNOWN", false);
            }
            String type = StrUtil.blankToDefault(match.getSpeakerType(),
                    match.getUserId() == null ? PersonResolver.EXTERNAL : PersonResolver.INTERNAL);
            return new Speaker(key, match.getUserName(), match.getUserId(), type, true);
        }).toList();
        log.info("AI 云记说话人 noteId={} 说话人={} 认出={}", note.getNoteId(), speakers.size(), names.size());
        return new Result(keys, speakers);
    }

    /**
     * 每个发言人说的各句的起止时间，按首次出现的顺序。
     *
     * @param segments 转写出来的句子
     * @return 发言人编号 → 起止时间（毫秒）
     */
    static Map<String, List<int[]>> rangesBySpeaker(List<AsrSegment> segments) {
        Map<String, List<int[]>> ranges = new LinkedHashMap<>();
        for (AsrSegment segment : segments) {
            List<int[]> list = ranges.computeIfAbsent(keyOf(segment), k -> new ArrayList<>());
            // 起止时间都有、且结束晚于开始才算有效（落库后缺的结束时间是 0）；无效的句子不取样
            if (segment.getStartMs() != null && segment.getEndMs() != null && segment.getEndMs() > segment.getStartMs()) {
                list.add(new int[]{segment.getStartMs(), segment.getEndMs()});
            }
        }
        // 转写只给了全文、没有任何有效时间，且只有一个人：整段录音就是他说的。多人都没时间时没法分开，不取样
        if (ranges.size() == 1 && ranges.values().iterator().next().isEmpty()) {
            ranges.values().iterator().next().add(new int[]{0, Integer.MAX_VALUE});
            return ranges;
        }
        // 两人同时说话时，转写会给两人都标上同一段时间：扣掉别人也在说的部分，只用这个人单独说话的声音
        Map<String, List<int[]>> exclusive = new LinkedHashMap<>();
        ranges.forEach((key, own) -> {
            List<int[]> others = ranges.entrySet().stream().filter(e -> !e.getKey().equals(key))
                    .flatMap(e -> e.getValue().stream()).sorted(Comparator.comparingInt(r -> r[0])).toList();
            List<int[]> alone = new ArrayList<>();
            own.forEach(range -> alone.addAll(minus(range, others)));
            exclusive.put(key, alone);
        });
        return exclusive;
    }

    /**
     * 从一段时间里扣掉其他时间段（已按开始时间排好）。
     */
    static List<int[]> minus(int[] range, List<int[]> others) {
        List<int[]> pieces = new ArrayList<>();
        int cursor = range[0];
        for (int[] other : others) {
            if (other[0] >= range[1]) {
                break;
            }
            if (other[1] <= cursor) {
                continue;
            }
            if (other[0] > cursor) {
                pieces.add(new int[]{cursor, other[0]});
            }
            cursor = Math.max(cursor, other[1]);
            if (cursor >= range[1]) {
                return pieces;
            }
        }
        pieces.add(new int[]{cursor, range[1]});
        return pieces;
    }

    /**
     * 拿各发言人的声纹去声纹库认名字：只和同一模型版本的声纹比；第一名够像、并且比第二名高出一截才认；
     * 一个姓名只给最像的那一个发言人，其余保持编号。
     *
     * @param orgId       组织 id（按组织隔离声纹库）
     * @param voiceprints 发言人编号 → 声纹
     * @return 编号 → 声纹库里的人（没认出来的不在里面）
     */
    Map<String, FlashNoteVoiceprint> matchNames(Long orgId, Map<String, Voiceprint> voiceprints) {
        Map<String, FlashNoteVoiceprint> result = new LinkedHashMap<>();
        var user = FlashNotePermissionService.currentUser();
        if (voiceprints.isEmpty() || user == null || !user.getOrgId().equals(orgId)) {
            return result;
        }
        // 滚动发布时同一场会议的几个人可能由新旧两版模型提取，每人只和自己那一版的声纹比
        Set<String> models = new HashSet<>();
        voiceprints.values().forEach(v -> models.add(v.model()));
        List<FlashNoteVoiceprint> people = new ArrayList<>();
        List<float[]> library = new ArrayList<>();
        Set<String> templates = new HashSet<>();
        for (FlashNoteVoiceprint vp : voiceprintMapper.selectList(new LambdaQueryWrapper<FlashNoteVoiceprint>()
                .eq(FlashNoteVoiceprint::getTenantId, user.getTenantId()).eq(FlashNoteVoiceprint::getOrgId, orgId)
                .in(FlashNoteVoiceprint::getModelVersion, models)
                .orderByDesc(FlashNoteVoiceprint::getCreateTime, FlashNoteVoiceprint::getId))) {
            float[] vector = Voiceprint.parse(vp.getFeature());
            if (vector == null || StrUtil.isBlank(vp.getUserName())) {
                continue;
            }
            // 同一个人同一版本只取最新的一条
            if (templates.add(vp.getModelVersion() + "|" + identityOf(vp))) {
                people.add(vp);
                library.add(vector);
            }
        }
        record Candidate(String key, FlashNoteVoiceprint person, double score) {
        }
        List<Candidate> candidates = new ArrayList<>();
        voiceprints.forEach((key, own) -> {
            double best = 0D;
            double second = 0D;
            int bestIndex = -1;
            for (int i = 0; i < library.size(); i++) {
                if (!own.model().equals(people.get(i).getModelVersion())) {
                    continue;
                }
                double score = own.similarity(library.get(i));
                if (score > best) {
                    second = best;
                    best = score;
                    bestIndex = i;
                } else if (score > second) {
                    second = score;
                }
            }
            if (bestIndex >= 0 && best >= own.accept() && best - second >= own.margin()) {
                candidates.add(new Candidate(key, people.get(bestIndex), best));
            }
        });
        candidates.sort(Comparator.comparingDouble(Candidate::score).reversed());
        // 一个人只认给最像的那个发言人，不论他在库里有几个版本的声纹
        Set<String> taken = new HashSet<>();
        for (Candidate candidate : candidates) {
            if (taken.add(identityOf(candidate.person()))) {
                result.put(candidate.key(), candidate.person());
            }
        }
        return result;
    }

    /**
     * 认名字：本组织没人登记过声纹就不提取；出错时不认名字，逐字稿照常保存。
     */
    private Map<String, FlashNoteVoiceprint> recognize(FlashNote note, Map<String, List<int[]>> ranges) {
        try {
            if (!voiceprintMapper.exists(new LambdaQueryWrapper<FlashNoteVoiceprint>()
                    .eq(FlashNoteVoiceprint::getTenantId, note.getTenantId()).eq(FlashNoteVoiceprint::getOrgId, note.getOrgId())
                    .ne(FlashNoteVoiceprint::getModelVersion, ""))) {
                return Map.of();
            }
            return matchNames(note.getOrgId(), extractor.ofSpeakers(note, ranges));
        } catch (IOException | RuntimeException e) {
            // 认人是锦上添花：jh-ai 不可用、录音读不了、库里有坏数据都只影响姓名，不能让整条转写失败
            log.warn("AI 云记认说话人失败，不认姓名 noteId={}", note.getNoteId(), e);
            return Map.of();
        }
    }

    /**
     * 声纹库里「这个人是谁」：内部员工按账号，外部人员按姓名（不区分大小写、首尾空白），前缀区分两类，数字姓名不会撞账号。
     */
    private static String identityOf(FlashNoteVoiceprint vp) {
        return vp.getUserId() != null ? "user:" + vp.getUserId() : "name:" + vp.getUserName().trim().toLowerCase(Locale.ROOT);
    }

    private static String keyOf(AsrSegment segment) {
        return StrUtil.blankToDefault(segment.getSpeakerKey(), DEFAULT_SPEAKER);
    }

}
