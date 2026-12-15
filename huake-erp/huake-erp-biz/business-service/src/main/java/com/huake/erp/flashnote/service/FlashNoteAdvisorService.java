package com.huake.erp.flashnote.service;

import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONException;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.flashnote.dao.FlashNoteAdvisorMapper;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteAdvisor;
import com.huake.erp.flashnote.entity.FlashNoteSummary;
import com.huake.erp.flashnote.service.jhai.JhAiFlashNoteEngine;
import com.huake.erp.flashnote.service.relation.FlashNoteRelationType;
import com.huake.erp.flashnote.vo.resp.FlashNoteDetailResp;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import javax.annotation.Resource;

/**
 * 智能顾问：基于本条云记的纪要、待办、全文节选，结合当前用户能看到的历史云记，生成下一步建议、可选方案、风险和跟进清单。
 * 结果每条云记存一份，再次打开直接展示；点「重新生成」才重新调用 AI。积分记在点生成的人名下。
 * 生成走 jh-ai 异步任务（模型可能跑好几分钟），任务号记在建议行上，查询时顺带取结果。
 *
 * @author kian
 * @since 2026-11-20
 */
@Slf4j
@Service
public class FlashNoteAdvisorService {
    private static final int CANDIDATES = 80;
    private static final int TOP = 5;
    private static final int KNOWLEDGE_MAX = 4000;
    private static final int TEXT_MAX = 6000;
    /** 候选云记的创建人天然可读；当前云记的其余参与者须在候选云记里有有效参与记录，避免把私密纪要写入共享建议。 */
    private static final String COMMON_READERS = "NOT EXISTS (SELECT 1 FROM fn_note_participant reader "
            + "WHERE reader.note_id = {0} AND reader.tenant_id = fn_note.tenant_id AND reader.delete_flag = 0 AND reader.user_id != fn_note.create_by "
            + "AND NOT EXISTS (SELECT 1 FROM fn_note_participant shared WHERE shared.note_id = fn_note.note_id "
            + "AND shared.tenant_id = reader.tenant_id AND shared.user_id = reader.user_id AND shared.delete_flag = 0))";
    /** 外层表 fn_note 只能在子查询的 WHERE 里引用：MySQL 8.0.13 不认 JOIN ... ON 里的外层列。 */
    private static final String SHARED_NOTE = "EXISTS (SELECT 1 FROM fn_note_participant p JOIN sys_user u ON u.user_id = p.user_id "
            + "WHERE p.note_id = fn_note.note_id AND p.tenant_id = fn_note.tenant_id AND p.user_id != fn_note.create_by AND p.delete_flag = 0 "
            + "AND u.tenant_id = fn_note.tenant_id AND u.org_id = fn_note.org_id AND u.delete_flag = 0)";
    private static final List<String> RESULT_KEYS = List.of("nextSteps", "plans", "risks", "followUps");
    /** 建议结果的条目数：四类建议，保存时再加 references、noteId、sharedHistory */
    private static final int RESULT_SIZE = RESULT_KEYS.size() + 3;
    /** 生成请求最多等多久：要比 APP、网页的请求超时（120 秒）短，留出余量 */
    private static final long WAIT_MILLIS = 90_000L;
    private static final long POLL_MILLIS = 2_000L;
    /** 生成任务最长等多久（jh-ai 文字对话最长 30 分钟），超过算失败 */
    private static final long TASK_TIMEOUT_MILLIS = 35 * 60 * 1000L;
    /** 生成中时返回给界面的标记 */
    private static final String GENERATING = "generating";
    /** 建议结果里标记「按共同可见历史生成」的字段 */
    private static final String SHARED_HISTORY = "sharedHistory";
    /** 下线期间读取接口返回给界面的标记字段 */
    private static final String UNAVAILABLE = "unavailable";
    /** 下线期间读取接口返回给界面的提示文案字段 */
    private static final String UNAVAILABLE_MESSAGE = "unavailableMessage";

    @Resource
    private FlashNoteMapper flashNoteMapper;
    @Resource
    private FlashNoteAdvisorMapper advisorMapper;
    @Resource
    private FlashNoteAdvisorWriter advisorWriter;
    @Resource
    private FlashNotePermissionService permissionService;
    @Resource
    private FlashNoteSummaryService summaryService;
    @Resource
    private FlashNoteTranscriptService transcriptService;
    @Resource
    private JhAiFlashNoteEngine engine;
    @Resource
    private MessageSource messageSource;
    /**
     * 智能顾问是否因系统升级暂时下线：默认 true（先拦截）。下线期间读取接口返回不可用标记、生成接口直接拦下并提示，
     * 不再提交 AI 任务，也就不会消耗积分。升级完成后把配置 {@code flash-note.advisor.upgrading} 改成 false 即可恢复，不用发版。
     */
    @Value("${flash-note.advisor.upgrading:true}")
    private boolean upgrading;

    /**
     * 智能顾问的当前状态，不提交新的生成：有生成中的任务先查一次（完成了就保存）。
     * <p>功能升级下线期间不查库，直接返回 {@code {unavailable: true, unavailableMessage: 提示文案}}。</p>
     *
     * @param noteId 云记
     * @return 建议（含 generatedAt；纪要在它之后重新生成过时 stale 为 true；上次生成失败时带 error 原因）；
     *         生成中为 {generating: true}；没生成过返回 null；升级下线期间为不可用标记
     */
    public Map<String, Object> stored(Long noteId) {
        if (upgrading) {
            return unavailable();
        }
        FlashNote note = permissionService.loadViewable(noteId);
        return view(note, refresh(note));
    }

    /**
     * 生成建议：提交 AI 任务（每次都消耗积分，是否生成由用户在界面上确认），完成后覆盖已保存的；已有任务在生成时不再提交。
     * 最多等 {@link #WAIT_MILLIS}：等到了直接返回建议，等不到返回 {generating: true}，界面再轮询 {@link #stored}。
     * 旧版 APP 不轮询，多数情况仍在这次请求里拿到结果。
     *
     * @param noteId 云记
     * @return 同 {@link #stored}
     * @throws ServiceException 这次生成失败（积分不足、AI 繁忙、格式不对等）；功能升级下线期间固定抛出不可用提示
     */
    public Map<String, Object> generate(Long noteId) {
        if (upgrading) {
            throw new ServiceException(FlashNoteErrorCode.ADVISOR_UPGRADING);
        }
        FlashNote note = permissionService.loadViewable(noteId);
        FlashNoteAdvisor row = latest(noteId);
        if (row == null || row.getTaskId() == null) {
            submit(note);
        }
        long deadline = System.currentTimeMillis() + WAIT_MILLIS;
        row = refresh(note);
        while (row.getTaskId() != null && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(POLL_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            row = refresh(note);
        }
        if (row.getTaskId() == null && row.getTaskError() != null) {
            throw new ServiceException(FlashNoteErrorCode.AI_REJECTED, row.getTaskError());
        }
        return view(note, row);
    }

    /**
     * 功能升级下线期间，读取接口返回给界面的内容：不查库、不提交任务、不扣积分，只带上升级提示。
     * 前端识别 {@code unavailable} 即可把「生成建议」按钮置灰并展示 {@code unavailableMessage}。
     *
     * @return 不可用标记 + 当前语言的提示文案
     */
    private Map<String, Object> unavailable() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put(UNAVAILABLE, true);
        result.put(UNAVAILABLE_MESSAGE, upgradingMessage());
        return result;
    }

    /**
     * 取当前语言的升级提示文案；资源缺失时回退到错误码里写的中文。
     */
    private String upgradingMessage() {
        Locale locale = LocaleContextHolder.getLocale();
        return messageSource.getMessage(String.valueOf(FlashNoteErrorCode.ADVISOR_UPGRADING.getCode()),
                null, FlashNoteErrorCode.ADVISOR_UPGRADING.getMessage(), locale);
    }

    /**
     * 选历史经验、拼本条云记的文字，提交生成任务并记下任务号。
     */
    private void submit(FlashNote note) {
        FlashNoteSummary summary = summaryService.get(note.getNoteId());
        if (summary == null) {
            throw new ServiceException(FlashNoteErrorCode.SUMMARY_NOT_READY);
        }
        List<FlashNote> knowledge = knowledge(note, summary);
        Map<Long, FlashNoteSummary> knowledgeSummaries = summaryService.byNotes(knowledge.stream().map(FlashNote::getNoteId).toList());
        List<Map<String, Object>> references = new ArrayList<>();
        StringBuilder knowledgeText = new StringBuilder();
        for (FlashNote ref : knowledge) {
            FlashNoteSummary refSummary = knowledgeSummaries.get(ref.getNoteId());
            references.add(Map.of("noteId", ref.getNoteId(), "title", StrUtil.nullToEmpty(ref.getTitle()),
                    "topic", StrUtil.blankToDefault(refSummary == null ? null : refSummary.getTopic(), StrUtil.nullToEmpty(ref.getTitle()))));
            knowledgeText.append("【历史 AI 云记】").append(StrUtil.blankToDefault(ref.getTitle(), "未命名")).append('\n')
                    .append(digest(refSummary)).append('\n');
        }
        String taskId;
        try {
            taskId = engine.submitAdvice(note, SecurityUtil.getSimpleUser(), noteText(note, summary),
                    knowledgeText.length() == 0 ? "暂无历史 AI 云记经验，本次仅基于当前内容给建议。"
                            : StrUtil.subPre(knowledgeText.toString(), KNOWLEDGE_MAX));
        } catch (JhAiException e) {
            // 未开通、积分不足、AI 繁忙等：原样提示
            throw new ServiceException(FlashNoteErrorCode.AI_REJECTED, e.getMessage());
        }
        log.info("AI 云记已提交智能顾问任务 noteId={} taskId={}", note.getNoteId(), taskId);
        advisorWriter.start(note.getNoteId(), taskId, JSON.toJSONString(references));
    }

    /**
     * 有生成中的任务就查一次：完成了保存结果，失败或超时记下原因。
     *
     * @return 最新的建议行
     */
    private FlashNoteAdvisor refresh(FlashNote note) {
        FlashNoteAdvisor row = latest(note.getNoteId());
        if (row == null || row.getTaskId() == null) {
            return row;
        }
        JhAiFlashNoteEngine.ChatTask task;
        try {
            task = engine.fetchAdviceTask(note, row.getTaskId());
        } catch (JhAiException e) {
            log.warn("智能顾问任务暂时查不到，稍后再查 noteId={} taskId={}：{}", note.getNoteId(), row.getTaskId(), e.getMessage());
            return row;
        }
        if (!task.finished()) {
            if (System.currentTimeMillis() - row.getTaskTime().getTime() <= TASK_TIMEOUT_MILLIS) {
                return row;
            }
            advisorWriter.fail(row, "生成超时，请重新生成");
        } else if (!task.succeeded()) {
            String reason = task.failure("生成失败，请重新生成").getMessage();
            log.info("智能顾问任务失败 noteId={} taskId={} code={}：{}", note.getNoteId(), row.getTaskId(), task.errorCode(), reason);
            advisorWriter.fail(row, reason);
        } else if (task.content().isEmpty()) {
            advisorWriter.fail(row, "AI 没有返回建议，请重新生成");
        } else {
            try {
                advisorWriter.finish(row, resultJson(row, task.content()));
            } catch (JSONException e) {
                advisorWriter.fail(row, FlashNoteErrorCode.ADVICE_FORMAT_INVALID.getMessage());
            }
        }
        return latest(note.getNoteId());
    }

    private FlashNoteAdvisor latest(Long noteId) {
        return advisorMapper.selectOne(new LambdaQueryWrapper<FlashNoteAdvisor>().eq(FlashNoteAdvisor::getNoteId, noteId)
                .orderByDesc(FlashNoteAdvisor::getGeneratedAt, FlashNoteAdvisor::getId).last("limit 1"));
    }

    /**
     * 返回给界面的样子，见 {@link #stored}。
     */
    private Map<String, Object> view(FlashNote note, FlashNoteAdvisor row) {
        if (row == null) {
            return null;
        }
        if (row.getTaskId() != null) {
            return Map.of(GENERATING, true);
        }
        Map<String, Object> map = result(note, row);
        if (row.getTaskError() != null) {
            map = map == null ? new HashMap<>(2) : map;
            map.put("error", row.getTaskError());
        }
        return map;
    }

    /**
     * 已保存的建议；建议正文也可能含历史内容，引用失权或来自旧策略时整份隐藏。
     */
    private Map<String, Object> result(FlashNote note, FlashNoteAdvisor row) {
        if (StrUtil.isBlank(row.getResultJson())) {
            return null;
        }
        Map<String, Object> map = new HashMap<>(JSON.parseObject(row.getResultJson()));
        if (!Boolean.TRUE.equals(map.remove(SHARED_HISTORY))) {
            return null;
        }
        JSONObject saved = new JSONObject(map);
        List<Long> references = saved.getJSONArray("references") == null ? List.of()
                : saved.getJSONArray("references").toList(JSONObject.class).stream().map(ref -> ref.getLong("noteId")).distinct().toList();
        if (!references.isEmpty() && !readableHistory(note, references)) {
            return null;
        }
        map.put("generatedAt", LocalDateTime.ofInstant(row.getGeneratedAt().toInstant(), ZoneId.systemDefault()));
        map.put("stale", note.getSummarizedAt() != null && row.getGeneratedAt().before(note.getSummarizedAt()));
        return map;
    }

    /**
     * 模型输出 + 提交时选定的历史引用，存成建议结果。
     */
    private static String resultJson(FlashNoteAdvisor row, String content) {
        Map<String, Object> result = parse(content);
        result.put("references", StrUtil.isBlank(row.getTaskRefs()) ? List.of() : JSON.parseArray(row.getTaskRefs()));
        result.put("noteId", row.getNoteId());
        result.put(SHARED_HISTORY, true);
        return JSON.toJSONString(result);
    }

    /**
     * 从共同可见的历史纪要中按关键词命中数选取，未命中时仅使用当前云记。
     */
    List<FlashNote> knowledge(FlashNote note, FlashNoteSummary summary) {
        LambdaQueryWrapper<FlashNote> wrapper = historyScope(note);
        if (wrapper == null) {
            return List.of();
        }
        wrapper.ne(FlashNote::getNoteId, note.getNoteId())
                .orderByDesc(FlashNote::getCreateTime).last("limit " + CANDIDATES);
        List<FlashNote> candidates = flashNoteMapper.selectList(wrapper);
        Map<Long, FlashNoteSummary> summaries = summaryService.byNotes(candidates.stream().map(FlashNote::getNoteId).toList());
        Set<String> keywords = keywords(StrUtil.nullToEmpty(note.getTitle()) + StrUtil.nullToEmpty(summary.getTopic()));
        Map<Long, Integer> scores = MapUtil.newHashMap(candidates.size());
        for (FlashNote candidate : candidates) {
            FlashNoteSummary s = summaries.get(candidate.getNoteId());
            String text = StrUtil.nullToEmpty(candidate.getTitle()) + (s == null ? ""
                    : StrUtil.nullToEmpty(s.getTopic()) + StrUtil.nullToEmpty(s.getSummary()) + StrUtil.nullToEmpty(s.getKeyPoints()));
            int score = (int) keywords.stream().filter(text::contains).count();
            scores.put(candidate.getNoteId(), score);
        }
        return candidates.stream().filter(c -> scores.get(c.getNoteId()) > 0)
                .sorted(Comparator.comparingInt((FlashNote c) -> scores.get(c.getNoteId())).reversed()).limit(TOP).toList();
    }

    private boolean readableHistory(FlashNote note, List<Long> references) {
        LambdaQueryWrapper<FlashNote> allowed = historyScope(note);
        return allowed != null && flashNoteMapper.selectCount(allowed.in(FlashNote::getNoteId, references)) == references.size();
    }

    /** 同一创建人使两条云记的数据权限相同，再校验共享范围及业务对象。 */
    private LambdaQueryWrapper<FlashNote> historyScope(FlashNote note) {
        if (note.getOrgId() == null || note.getCreateBy() == null) {
            return null;
        }
        LambdaQueryWrapper<FlashNote> wrapper = new LambdaQueryWrapper<FlashNote>().eq(FlashNote::getOrgId, note.getOrgId());
        wrapper.eq(FlashNote::getStatus, FlashNoteStage.SUMMARIZED.name());
        permissionService.applyVisible(wrapper, permissionService.scope());
        boolean sharedNote = shared(note);
        if (sharedNote) {
            wrapper.eq(FlashNote::getCreateBy, note.getCreateBy()).apply(SHARED_NOTE).apply(COMMON_READERS, note.getNoteId());
        } else if (!note.getCreateBy().equals(permissionService.currentUserId())) {
            // 他人生成或读取时同时限制到创建人可读的历史，不能把操作人私有内容带给创建人。
            wrapper.and(w -> w.eq(FlashNote::getCreateBy, note.getCreateBy()).or()
                    .apply("EXISTS (SELECT 1 FROM fn_note_participant p WHERE p.note_id = fn_note.note_id "
                            + "AND p.user_id = {0} AND p.delete_flag = 0)", note.getCreateBy()));
        }
        if (sharedNote && StrUtil.isNotBlank(note.getContextType()) && note.getContextId() != null) {
            wrapper.eq(FlashNote::getContextType, note.getContextType()).eq(FlashNote::getContextId, note.getContextId());
        }
        return wrapper;
    }

    /** 有其他显式参与者时使用共同可读的历史范围。 */
    private boolean shared(FlashNote note) {
        return flashNoteMapper.exists(new LambdaQueryWrapper<FlashNote>().eq(FlashNote::getNoteId, note.getNoteId())
                .eq(FlashNote::getTenantId, note.getTenantId()).eq(FlashNote::getOrgId, note.getOrgId()).apply(SHARED_NOTE));
    }

    /**
     * 中文二字片段作为相关性匹配的关键词。
     */
    private static Set<String> keywords(String text) {
        Set<String> keys = new HashSet<>();
        for (int i = 0; i < text.length() - 1; i++) {
            if (isChinese(text.charAt(i)) && isChinese(text.charAt(i + 1))) {
                keys.add(text.substring(i, i + 2));
            }
        }
        return keys;
    }

    private static boolean isChinese(char c) {
        return c >= 0x4e00 && c <= 0x9fa5;
    }

    /**
     * 「本条云记」的文字（提示词在 AI 平台场景 flashnote.advisor）。
     */
    private String noteText(FlashNote note, FlashNoteSummary summary) {
        return "标题：" + StrUtil.blankToDefault(note.getTitle(), "未命名") + '\n'
                + "业务：" + FlashNoteRelationType.of(note.getContextType()).map(FlashNoteRelationType::getLabel).orElse("未关联") + '\n'
                + digest(summary)
                + "全文（节选）：\n" + StrUtil.subPre(transcriptService.text(note.getNoteId()), TEXT_MAX);
    }

    private static String digest(FlashNoteSummary summary) {
        if (summary == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("主题：").append(StrUtil.nullToEmpty(summary.getTopic())).append('\n');
        sb.append("摘要：").append(StrUtil.nullToEmpty(summary.getSummary())).append('\n');
        List<String> points = FlashNoteSummaryService.keyPoints(summary);
        if (!points.isEmpty()) {
            sb.append("要点：").append(String.join("；", points)).append('\n');
        }
        for (FlashNoteDetailResp.TodoItem todo : FlashNoteSummaryService.todos(summary)) {
            sb.append("待办：").append(todo.getContent());
            if (StrUtil.isNotBlank(todo.getOwner())) {
                sb.append("（负责人：").append(todo.getOwner()).append("）");
            }
            if (StrUtil.isNotBlank(todo.getDeadline())) {
                sb.append("（时间：").append(todo.getDeadline()).append("）");
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    private static Map<String, Object> parse(String content) {
        String text = content.replace("```json", "").replace("```", "").trim();
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        JSONObject json = JSON.parseObject(start >= 0 && end > start ? text.substring(start, end + 1) : text);
        Map<String, Object> result = MapUtil.newHashMap(RESULT_SIZE);
        for (String key : RESULT_KEYS) {
            result.put(key, json.getJSONArray(key) == null ? new ArrayList<>() : json.getJSONArray(key));
        }
        return result;
    }
}
