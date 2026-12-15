package com.huake.erp.flashnote.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.dao.FlashNoteParticipantMapper;
import com.huake.erp.flashnote.dao.FlashNoteSummaryMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteParticipant;
import com.huake.erp.flashnote.entity.FlashNoteSummary;
import com.huake.erp.flashnote.service.jhai.JhAiFlashNoteEngine;
import com.huake.erp.flashnote.service.summary.SummaryTypes;
import com.huake.erp.flashnote.vo.resp.FlashNoteDetailResp;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * AI 云记的纪要：生成（jh-ai 异步任务）、保存（每条云记一份）、读取。
 *
 * @author kian
 * @since 2026-11-20
 */
@Slf4j
@Service
public class FlashNoteSummaryService {
    /**
     * 逐字稿超过这个长度就分段生成再合并：一次塞给模型太长容易超时或超出上下文
     */
    public static final int PART_CHARS = 20000;
    private static final int TOPIC_MAX = 200;

    @Resource
    private FlashNoteMapper flashNoteMapper;
    @Resource
    private FlashNoteSummaryMapper summaryMapper;
    @Resource
    private FlashNoteParticipantMapper participantMapper;
    @Resource
    private FlashNoteTranscriptService transcriptService;
    @Resource
    private JhAiFlashNoteEngine engine;

    /**
     * 推进纪要生成（后台流水线每轮调一次）：还没提交的 jh-ai 任务先提交，已提交的查结果；全部完成时返回纪要（未保存）。
     * 逐字稿较长时各段同时提交，都完成后再提交一个合并任务。
     *
     * <p>任务号记在云记上（summary_tasks）。调用 AI 的幂等键由云记和它的纪要序号决定：后台重试拿到的还是同一个任务，
     * 不重复扣积分；用户点「重新生成」时序号加一、任务号清空，才会真的重新生成。</p>
     *
     * @param note 云记（创建人的身份用于记积分）
     * @return 纪要；还有任务没完成时返回 null
     * @throws JhAiException 有任务失败。AI 平台暂时故障时已清掉它的任务号，下次重试按原幂等键重新提交
     */
    public FlashNoteSummary advance(FlashNote note) {
        FlashNotePermissionService.requireNoteOrg(note);
        String transcript = transcriptService.text(note.getNoteId());
        String participants = participantMapper.selectList(FlashNotePermissionService.<FlashNoteParticipant>scopedChildren()
                        .eq(FlashNoteParticipant::getNoteId, note.getNoteId())).stream()
                .map(FlashNoteParticipant::getUserName).filter(StrUtil::isNotBlank).collect(Collectors.joining("、"));
        Map<String, String> tasks = StrUtil.isBlank(note.getSummaryTasks()) ? new LinkedHashMap<>()
                : new LinkedHashMap<>(JSON.parseObject(note.getSummaryTasks(), new TypeReference<Map<String, String>>() { }));
        String requestId = JhAiFlashNoteEngine.requestId(note, "sum");
        List<String> parts = split(transcript);
        SummaryTypes.Draft draft;
        if (parts.size() == 1) {
            draft = draft(note, tasks, requestId, transcript, participants);
        } else {
            List<SummaryTypes.Draft> drafts = new ArrayList<>();
            for (int i = 0; i < parts.size(); i++) {
                drafts.add(draft(note, tasks, requestId + "-p" + i, parts.get(i), participants));
            }
            draft = drafts.contains(null) ? null : draft(note, tasks, requestId + "-all", merged(drafts), participants);
        }
        if (draft == null) {
            return null;
        }
        FlashNoteSummary summary = new FlashNoteSummary();
        summary.setNoteId(note.getNoteId());
        summary.setTopic(StrUtil.subPre(StrUtil.blankToDefault(draft.getTopic(), note.getTitle()), TOPIC_MAX));
        summary.setSummary(draft.getSummary());
        summary.setKeyPoints(JSON.toJSONString(CollUtil.emptyIfNull(draft.getKeyPoints())));
        summary.setTodos(JSON.toJSONString(CollUtil.emptyIfNull(draft.getTodos())));
        summary.setEngine(draft.getEngine());
        return summary;
    }

    /**
     * 一次纪要调用：没提交就提交，提交了就查。
     *
     * @return 完成时的纪要草稿，没完成返回 null
     */
    private SummaryTypes.Draft draft(FlashNote note, Map<String, String> tasks, String requestId, String text, String participants) {
        String taskId = tasks.get(requestId);
        if (taskId == null) {
            taskId = engine.submitSummary(note, text, participants, requestId);
            log.info("AI 云记已提交纪要任务 noteId={} requestId={} taskId={}", note.getNoteId(), requestId, taskId);
            tasks.put(requestId, taskId);
            saveTasks(note, tasks);
            return null;
        }
        JhAiFlashNoteEngine.ChatTask task = engine.fetchSummaryTask(note, taskId);
        if (!task.finished()) {
            return null;
        }
        if (task.transientFailure()) {
            // 交给流水线按「暂不可用」退避重试：清掉任务号，下次按原幂等键重新提交，jh-ai 重跑失败的任务，不重复扣积分
            tasks.remove(requestId);
            saveTasks(note, tasks);
            throw new JhAiException(JhAiException.UNAVAILABLE, StrUtil.blankToDefault(task.errorMsg(), "AI 服务暂不可用"));
        }
        if (!task.succeeded()) {
            throw task.failure("生成纪要失败，请重新生成");
        }
        if (task.content().isEmpty()) {
            // 空结果已按幂等键缓存在 jh-ai，原样重提还是空：直接失败，用户点重新生成会换新任务
            throw new JhAiException(JhAiException.SYSTEM_ERROR, "AI 没有返回纪要，请重新生成");
        }
        return JhAiFlashNoteEngine.summaryDraft(task.content());
    }

    private void saveTasks(FlashNote note, Map<String, String> tasks) {
        String json = tasks.isEmpty() ? null : JSON.toJSONString(tasks);
        if (flashNoteMapper.summaryTasks(note, json) == 1) {
            note.setSummaryTasks(json);
        }
    }

    private static String merged(List<SummaryTypes.Draft> drafts) {
        StringBuilder merged = new StringBuilder("下面是一次较长沟通按时间顺序分段整理的纪要，请合并成一份完整纪要。\n");
        for (int i = 0; i < drafts.size(); i++) {
            SummaryTypes.Draft part = drafts.get(i);
            merged.append("\n【第 ").append(i + 1).append(" 段】\n摘要：").append(StrUtil.nullToEmpty(part.getSummary())).append('\n');
            if (CollUtil.isNotEmpty(part.getKeyPoints())) {
                merged.append("要点：").append(String.join("；", part.getKeyPoints())).append('\n');
            }
            if (CollUtil.isNotEmpty(part.getTodos())) {
                merged.append("待办：").append(JSON.toJSONString(part.getTodos())).append('\n');
            }
        }
        return merged.toString();
    }

    /** 完成阶段和纪要替换在同一事务内，过期线程不能写入正文。 */
    @Transactional(rollbackFor = Exception.class)
    public boolean store(FlashNote note, FlashNoteSummary summary, String title) {
        if (flashNoteMapper.summarized(note, title) != 1) {
            return false;
        }
        FlashNoteSummary existing = get(note.getNoteId());
        if (existing == null) {
            summaryMapper.insert(summary);
        } else {
            summary.setId(existing.getId());
            summaryMapper.updateById(summary);
        }
        return true;
    }

    /**
     * 一条云记的纪要。
     *
     * @param noteId 云记
     * @return 纪要，没有返回 null
     */
    public FlashNoteSummary get(Long noteId) {
        return summaryMapper.selectOne(FlashNotePermissionService.<FlashNoteSummary>scopedChildren().eq(FlashNoteSummary::getNoteId, noteId)
                .last("limit 1"));
    }

    /**
     * 一批云记的纪要（列表用，一次查出）。
     *
     * @param noteIds 云记
     * @return 云记 id → 纪要
     */
    public Map<Long, FlashNoteSummary> byNotes(Collection<Long> noteIds) {
        if (CollUtil.isEmpty(noteIds)) {
            return Collections.emptyMap();
        }
        return summaryMapper.selectList(FlashNotePermissionService.<FlashNoteSummary>scopedChildren().in(FlashNoteSummary::getNoteId, noteIds))
                .stream().collect(Collectors.toMap(FlashNoteSummary::getNoteId, s -> s, (a, b) -> a));
    }

    /**
     * 解析纪要里的要点。
     *
     * @param summary 纪要（可空）
     * @return 要点
     */
    public static List<String> keyPoints(FlashNoteSummary summary) {
        if (summary == null || StrUtil.isBlank(summary.getKeyPoints())) {
            return new ArrayList<>();
        }
        return JSON.parseArray(summary.getKeyPoints(), String.class);
    }

    /**
     * 解析纪要里的待办。
     *
     * @param summary 纪要（可空）
     * @return 待办
     */
    public static List<FlashNoteDetailResp.TodoItem> todos(FlashNoteSummary summary) {
        if (summary == null || StrUtil.isBlank(summary.getTodos())) {
            return new ArrayList<>();
        }
        return JSON.parseArray(summary.getTodos(), FlashNoteDetailResp.TodoItem.class);
    }

    /**
     * 按行把逐字稿切成不超过 {@link #PART_CHARS} 的几段。
     */
    static List<String> split(String transcript) {
        if (transcript.length() <= PART_CHARS) {
            return List.of(transcript);
        }
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String line : transcript.split(StrUtil.LF)) {
            if (current.length() > 0 && current.length() + line.length() > PART_CHARS) {
                parts.add(current.toString());
                current.setLength(0);
            }
            current.append(line).append('\n');
        }
        if (current.length() > 0) {
            parts.add(current.toString());
        }
        return parts;
    }
}
