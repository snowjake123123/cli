package com.huake.erp.flashnote.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.dao.FlashNoteTranscriptMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteSpeaker;
import com.huake.erp.flashnote.entity.FlashNoteSummary;
import com.huake.erp.flashnote.entity.FlashNoteTranscript;
import com.huake.erp.flashnote.service.relation.FlashNoteRelationService;
import com.huake.erp.flashnote.service.relation.FlashNoteRelationType;
import com.huake.erp.flashnote.vo.req.FlashNotePageReq;
import com.huake.erp.flashnote.vo.resp.FlashNoteCardResp;
import com.huake.erp.flashnote.vo.resp.FlashNoteDetailResp;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import javax.annotation.Resource;

/**
 * AI 云记的查询：列表、详情、概览、业务对象下的云记。
 *
 * <p>云记入口按云记权限查询，业务对象入口先核对对象权限，再决定每条卡片的内容；
 * 列表的纪要、关联按一页的云记 id 批量查，不逐条查。</p>
 *
 * @author kian
 * @since 2026-11-20
 */
@Service
public class FlashNoteQueryService {
    private static final int MAX_PAGE_SIZE = 100;
    private static final int BY_OBJECT_LIMIT = 200;
    private static final long DAY_MILLIS = 24 * 3600 * 1000L;
    private static final String STATUS_PENDING = "PENDING";
    /**
     * 概览返回的计数项，与概览查询的列别名一致
     */
    private static final List<String> OVERVIEW_KEYS = List.of("total", "unlinked", "processing", "failed", "audioCleaned", "textCleaned");
    /**
     * 归档状态筛选：待归档
     */
    private static final String RELATE_STATE_UNLINKED = "UNLINKED";
    /**
     * 归档状态筛选：已归档
     */
    private static final String RELATE_STATE_LINKED = "LINKED";
    /**
     * 关键字除了标题、记录人，还匹配纪要的主题、摘要（都并在主查询里，先按可见范围过滤再分页）
     */
    private static final String KEYWORD_CREATOR = "COALESCE((SELECT NULLIF(TRIM(u.real_name), '') FROM sys_user u "
            + "WHERE u.user_id = fn_note.create_by AND u.tenant_id = fn_note.tenant_id AND u.delete_flag = 0), "
            + "fn_note.create_name) LIKE CONCAT('%', {0}, '%')";
    private static final String KEYWORD_SUMMARY = "EXISTS (SELECT 1 FROM fn_note_summary s WHERE s.note_id = fn_note.note_id "
            + "AND s.delete_flag = 0 AND (s.topic LIKE CONCAT('%', {0}, '%') OR s.summary LIKE CONCAT('%', {0}, '%')))";

    @Resource
    private SysUserService userService;
    @Resource
    private FlashNoteRelationService relationService;
    @Resource
    private FlashNoteTranscriptMapper transcriptMapper;
    @Resource
    private FlashNotePointsService pointsService;
    @Resource
    private FlashNoteMapper flashNoteMapper;
    @Resource
    private FlashNotePermissionService permissionService;
    @Resource
    private FlashNoteSummaryService summaryService;
    @Resource
    private FlashNoteLinkService linkService;
    @Resource
    private FlashNoteTranscriptService transcriptService;
    @Resource
    private FlashNoteStorage storage;
    @Resource
    private FlashNoteAuditService auditService;

    /**
     * 列表。
     *
     * @param req 筛选条件
     * @return 一页卡片
     */
    public IPage<FlashNoteCardResp> page(FlashNotePageReq req) {
        int pageNum = req.getPageNum() == null || req.getPageNum() < 1 ? 1 : req.getPageNum();
        int pageSize = req.getPageSize() == null || req.getPageSize() < 1 ? 10 : Math.min(req.getPageSize(), MAX_PAGE_SIZE);
        LambdaQueryWrapper<FlashNote> wrapper = new LambdaQueryWrapper<>();
        FlashNotePermissionService.Scope scope = permissionService.scope();
        if (Boolean.TRUE.equals(req.getEditableOnly())) {
            permissionService.applyEditable(wrapper, scope);
        } else {
            permissionService.applyVisible(wrapper, scope);
        }
        applyFilter(wrapper, req);
        wrapper.orderByDesc(FlashNote::getCreateTime);
        Page<FlashNote> result = flashNoteMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        Page<FlashNoteCardResp> out = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        out.setRecords(toCards(result.getRecords(), scope, null, false));
        return out;
    }

    /**
     * 某个业务对象下的云记（业务详情里的「关联 AI 云记」「AI 纪要」）。
     *
     * @param objectType 业务
     * @param objectId   对象
     * @return 卡片，新的在前
     */
    public List<FlashNoteCardResp> byObject(String objectType, Long objectId) {
        FlashNotePermissionService.requireOrgUser();
        String type = relationService.resolveVisible(objectType, objectId).getObjectType();
        LambdaQueryWrapper<FlashNote> wrapper = new LambdaQueryWrapper<FlashNote>()
                .apply("EXISTS (SELECT 1 FROM fn_note_relation r WHERE r.note_id = fn_note.note_id AND r.delete_flag = 0 "
                        + "AND r.tenant_id = fn_note.tenant_id AND r.object_type = {0} AND r.object_id = {1})", type, objectId);
        FlashNotePermissionService.Scope scope = permissionService.scope();
        wrapper.eq(FlashNote::getTenantId, scope.tenantId()).eq(FlashNote::getOrgId, scope.orgId())
                .orderByDesc(FlashNote::getCreateTime, FlashNote::getNoteId).last("limit " + BY_OBJECT_LIMIT);
        List<FlashNote> notes = flashNoteMapper.selectList(wrapper);
        Set<Long> visible = Collections.emptySet();
        if (!notes.isEmpty() && permissionService.has(FlashNotePermissionService.PERM_VIEW)) {
            LambdaQueryWrapper<FlashNote> own = new LambdaQueryWrapper<FlashNote>().select(FlashNote::getNoteId)
                    .in(FlashNote::getNoteId, notes.stream().map(FlashNote::getNoteId).toList());
            permissionService.applyVisible(own, scope);
            visible = flashNoteMapper.selectList(own).stream().map(FlashNote::getNoteId).collect(Collectors.toSet());
        }
        return toCards(notes, scope, visible, FlashNoteRelationType.MEETING.name().equals(type));
    }

    /**
     * 按关键词、关联业务和记录人统计云记。
     *
     * @param keyword 搜索关键词
     * @param contextType 关联业务类型
     * @param onlyMine 是否只看本人记录
     * @return 各状态计数
     */
    public Map<String, Object> overview(String keyword, String contextType, Boolean onlyMine) {
        FlashNotePageReq filters = new FlashNotePageReq();
        filters.setKeyword(keyword);
        filters.setContextType(contextType);
        filters.setOnlyMine(onlyMine);
        return overview(filters);
    }

    /**
     * 在列表的筛选范围内统计各状态数量。
     *
     * @param filters 云记筛选条件
     * @return 各状态计数
     */
    public Map<String, Object> overview(FlashNotePageReq filters) {
        QueryWrapper<FlashNote> query = new QueryWrapper<FlashNote>().select("COUNT(*) AS total",
                "IFNULL(SUM(NOT " + FlashNoteLinkService.EXISTS_SQL + "), 0) AS unlinked",
                "IFNULL(SUM(status IN ('EXTRACTING','SUBMITTING','TRANSCRIBING','TRANSCRIBED')), 0) AS processing",
                "IFNULL(SUM(status = 'FAILED'), 0) AS failed",
                "IFNULL(SUM(audio_cleaned), 0) AS audioCleaned", "IFNULL(SUM(text_cleaned), 0) AS textCleaned");
        LambdaQueryWrapper<FlashNote> wrapper = query.lambda();
        permissionService.applyVisible(wrapper, permissionService.scope());
        applyFilter(wrapper, filters);
        List<Map<String, Object>> rows = flashNoteMapper.selectMaps(wrapper);
        Map<String, Object> row = rows.isEmpty() || rows.get(0) == null ? Map.of() : rows.get(0);
        // SUM 在 MySQL 里是定点小数，原样返回前端会显示成 0.0000000，统一转成整数
        Map<String, Object> result = new LinkedHashMap<>();
        for (String key : OVERVIEW_KEYS) {
            Object value = row.get(key);
            result.put(key, value instanceof Number number ? number.longValue() : 0L);
        }
        return result;
    }

    /**
     * 处理进度（详情页轮询用）。
     *
     * @param noteId 云记
     * @return status / statusName / failReason
     */
    public Map<String, Object> status(Long noteId) {
        FlashNote note = permissionService.loadViewable(noteId);
        Map<String, Object> map = MapUtil.newHashMap(3);
        map.put("status", note.getStatus());
        map.put("statusName", FlashNoteStage.labelOf(note.getStatus()));
        map.put("failReason", note.getFailReason());
        return map;
    }

    /**
     * 详情（记「查看」审计，同一人同一条每天一次）。
     *
     * @param noteId 云记
     * @return 详情
     */
    public FlashNoteDetailResp detail(Long noteId) {
        FlashNoteDetailResp resp = refreshed(noteId);
        auditService.recordView(noteId);
        return resp;
    }

    /**
     * 操作之后返回最新详情（不记「查看」审计）。
     *
     * @param noteId 云记
     * @return 详情
     */
    public FlashNoteDetailResp refreshed(Long noteId) {
        FlashNotePermissionService.Scope scope = permissionService.scope();
        return buildDetail(permissionService.loadViewable(noteId, scope), scope);
    }

    /**
     * 以本次鉴权范围生成详情，复用逐字稿判定可重试动作。
     *
     * @param note 可查看的云记
     * @param scope 当前账号的数据范围
     * @return 云记详情
     */
    private FlashNoteDetailResp buildDetail(FlashNote note, FlashNotePermissionService.Scope scope) {
        Long noteId = note.getNoteId();
        FlashNoteDetailResp resp = new FlashNoteDetailResp();
        FlashNoteDetailResp.Note info = new FlashNoteDetailResp.Note();
        info.setNoteId(noteId);
        info.setTitle(note.getTitle());
        info.setStatus(note.getStatus());
        info.setStatusName(FlashNoteStage.labelOf(note.getStatus()));
        info.setFailReason(note.getFailReason());
        info.setDurationSec(note.getDurationSec());
        info.setCreateName(creatorNames(List.of(note), scope).getOrDefault(note.getCreateBy(), note.getCreateName()));
        info.setCreateTime(formatTime(note.getCreateTime()));
        info.setAudioCleaned(note.getAudioCleaned());
        info.setTextCleaned(note.getTextCleaned());
        info.setPointsUsed(pointsService.used(note));
        info.setEditable(permissionService.canEdit(note, scope));
        info.setOwner(!scope.switched() && note.getCreateBy() != null && note.getCreateBy().equals(scope.me()));
        resp.setNote(info);

        FlashNoteSummary summary = summaryService.get(noteId);
        if (summary != null) {
            resp.setTopic(summary.getTopic());
            resp.setSummary(summary.getSummary());
        }
        resp.setKeyPoints(FlashNoteSummaryService.keyPoints(summary));
        resp.setTodos(FlashNoteSummaryService.todos(summary));

        FlashNoteStorage.Audio audio = storage.audio(note);
        resp.setAudioAvailable(audio != null);
        resp.setAudioUrl(audio == null ? null : storage.playUrl(audio.key()));

        List<FlashNoteSpeaker> speakers = transcriptService.speakers(noteId);
        Map<String, String> names = MapUtil.newHashMap(speakers.size());
        speakers.forEach(s -> names.put(s.getSpeakerKey(), StrUtil.blankToDefault(s.getDisplayName(), s.getSpeakerKey())));
        resp.setSpeakers(speakers.stream().map(s -> {
            FlashNoteDetailResp.Speaker item = new FlashNoteDetailResp.Speaker();
            item.setSpeakerKey(s.getSpeakerKey());
            item.setDisplayName(names.get(s.getSpeakerKey()));
            item.setSpeakerType(s.getSpeakerType());
            item.setUserId(s.getUserId());
            return item;
        }).toList());

        boolean textAvailable = !Boolean.TRUE.equals(note.getTextCleaned());
        resp.setTextAvailable(textAvailable);
        List<FlashNoteTranscript> transcripts = textAvailable ? transcriptService.list(noteId) : Collections.emptyList();
        FlashNoteStage retry = info.getEditable() ? FlashNoteService.retryStage(note, !transcripts.isEmpty(), audio != null) : null;
        info.setRetryable(retry != null);
        info.setRetryAction(FlashNoteService.retryAction(retry));
        resp.setTranscripts(transcripts.stream().map(t -> {
            FlashNoteDetailResp.Segment segment = new FlashNoteDetailResp.Segment();
            segment.setSeq(t.getSeq());
            segment.setSpeakerKey(t.getSpeakerKey());
            segment.setSpeakerDisplay(names.getOrDefault(t.getSpeakerKey(), t.getSpeakerKey()));
            segment.setStartMs(t.getStartMs());
            segment.setEndMs(t.getEndMs());
            segment.setContent(t.getContent());
            return segment;
        }).toList());
        resp.setRelations(linkService.byNotes(List.of(note)).get(noteId).relations());
        return resp;
    }

    /**
     * 对列表和概览应用相同的业务筛选。
     *
     * @param wrapper 查询条件
     * @param req 客户端筛选项
     */
    private void applyFilter(LambdaQueryWrapper<FlashNote> wrapper, FlashNotePageReq req) {
        if (STATUS_PENDING.equals(req.getStatus())) {
            wrapper.in(FlashNote::getStatus, FlashNoteStage.PENDING);
        } else if (StrUtil.isNotBlank(req.getStatus())) {
            wrapper.eq(FlashNote::getStatus, req.getStatus());
        } else if (Boolean.TRUE.equals(req.getExcludeFailed())) {
            wrapper.ne(FlashNote::getStatus, FlashNoteStage.FAILED.name());
        }
        if (StrUtil.isNotBlank(req.getContextType())) {
            wrapper.and(w -> w.eq(FlashNote::getContextType, req.getContextType()).or()
                    .apply("EXISTS (SELECT 1 FROM fn_note_relation r WHERE r.note_id = fn_note.note_id "
                            + "AND r.delete_flag = 0 AND r.object_type = {0})", req.getContextType()));
        }
        if (Boolean.TRUE.equals(req.getOnlyMine())) {
            wrapper.eq(FlashNote::getCreateBy, permissionService.currentUserId());
        }
        if (StrUtil.isNotBlank(req.getBeginDate())) {
            wrapper.ge(FlashNote::getCreateTime, DateUtil.beginOfDay(DateUtil.parse(req.getBeginDate())));
        }
        if (StrUtil.isNotBlank(req.getEndDate())) {
            wrapper.le(FlashNote::getCreateTime, DateUtil.endOfDay(DateUtil.parse(req.getEndDate())));
        }
        if (RELATE_STATE_UNLINKED.equalsIgnoreCase(req.getRelateState())) {
            wrapper.apply("NOT " + FlashNoteLinkService.EXISTS_SQL);
        } else if (RELATE_STATE_LINKED.equalsIgnoreCase(req.getRelateState())) {
            wrapper.apply(FlashNoteLinkService.EXISTS_SQL);
        }
        if (StrUtil.isNotBlank(req.getKeyword())) {
            String keyword = req.getKeyword().trim();
            wrapper.and(w -> w.like(FlashNote::getTitle, keyword).or().apply(KEYWORD_CREATOR, keyword)
                    .or().apply(KEYWORD_SUMMARY, keyword));
        }
    }

    /**
     * 批量查询纪要、关联和重试素材后生成卡片。
     *
     * @param notes 当前页的云记
     * @param scope 当前账号的数据范围
     * @param visible 可查看详情的云记 ID，空引用表示整页可见
     * @param meeting 是否从会议详情进入
     * @return 按原始顺序排列的卡片
     */
    private List<FlashNoteCardResp> toCards(List<FlashNote> notes, FlashNotePermissionService.Scope scope,
                                            Set<Long> visible, boolean meeting) {
        if (notes.isEmpty()) {
            return List.of();
        }
        Map<Long, String> names = creatorNames(notes, scope);
        List<Long> noteIds = notes.stream().map(FlashNote::getNoteId).toList();
        Map<Long, FlashNoteSummary> summaries = summaryService.byNotes(visible == null || meeting ? noteIds : visible);
        Map<Long, FlashNoteLinks> relations = linkService.byNotes(notes);
        Set<Long> withAudio = storage.withAudio(notes);
        Set<Long> editableIds = notes.stream().filter(n -> (visible == null || visible.contains(n.getNoteId()))
                && permissionService.canEdit(n, scope)).map(FlashNote::getNoteId).collect(Collectors.toSet());
        Set<Long> transcripts = editableIds.isEmpty() ? Set.of() : transcriptMapper.selectList(
                new LambdaQueryWrapper<FlashNoteTranscript>().select(FlashNoteTranscript::getNoteId)
                        .in(FlashNoteTranscript::getNoteId, editableIds).groupBy(FlashNoteTranscript::getNoteId))
                .stream().map(FlashNoteTranscript::getNoteId).collect(Collectors.toSet());
        return notes.stream().map(note -> {
            FlashNoteCardResp card = new FlashNoteCardResp();
            card.setNoteId(note.getNoteId());
            card.setTitle(note.getTitle());
            card.setStatus(note.getStatus());
            card.setStatusName(FlashNoteStage.labelOf(note.getStatus()));
            boolean viewable = visible == null || visible.contains(note.getNoteId());
            card.setViewable(viewable);
            card.setEditable(editableIds.contains(note.getNoteId()));
            FlashNoteStage retry = card.getEditable()
                    ? FlashNoteService.retryStage(note, transcripts.contains(note.getNoteId()), withAudio.contains(note.getNoteId())) : null;
            card.setRetryable(retry != null);
            card.setRetryAction(FlashNoteService.retryAction(retry));
            card.setOwner(card.getEditable() && scope.me().equals(note.getCreateBy()));
            card.setDurationSec(note.getDurationSec());
            FlashNoteLinks links = relations.get(note.getNoteId());
            card.setContextType(links.contextType());
            card.setContextTypeName(StrUtil.isBlank(links.contextType()) ? null : FlashNoteRelationType.labelOf(links.contextType()));
            card.setContextName(links.contextName());
            card.setRelationCount(links.relations().size());
            card.setCreateName(names.getOrDefault(note.getCreateBy(), note.getCreateName()));
            card.setCreateTime(formatTime(note.getCreateTime()));
            if (!viewable && !meeting) {
                return card;
            }
            if (viewable) {
                card.setFailReason(note.getFailReason());
                card.setAudioCleaned(note.getAudioCleaned());
                card.setTextCleaned(note.getTextCleaned());
                card.setAudioAvailable(withAudio.contains(note.getNoteId()));
                Date expire = note.getAudioExpireAt();
                card.setAudioRemainDays(expire == null ? -1L : Math.max(0L, (expire.getTime() - System.currentTimeMillis()) / DAY_MILLIS));
                card.setAudioExpireDate(expire == null ? null : DateUtil.formatDate(expire));
            }
            FlashNoteSummary summary = summaries.get(note.getNoteId());
            if (summary != null) {
                card.setTopic(summary.getTopic());
                card.setSummary(summary.getSummary());
            }
            card.setKeyPoints(FlashNoteSummaryService.keyPoints(summary));
            card.setTodos(FlashNoteSummaryService.todos(summary));
            card.setTodoCount(card.getTodos().size());
            return card;
        }).toList();
    }

    /** 记录人改名立即生效，账号不存在时由调用方回退到历史快照。 */
    private Map<Long, String> creatorNames(List<FlashNote> notes, FlashNotePermissionService.Scope scope) {
        List<Long> ids = notes.stream().map(FlashNote::getCreateBy).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> names = MapUtil.newHashMap(ids.size());
        if (!ids.isEmpty()) {
            userService.list(new LambdaQueryWrapper<SysUser>().select(SysUser::getUserId, SysUser::getRealName)
                    .eq(SysUser::getTenantId, scope.tenantId()).in(SysUser::getUserId, ids))
                    .stream().filter(u -> StrUtil.isNotBlank(u.getRealName())).forEach(u -> names.put(u.getUserId(), u.getRealName()));
        }
        return names;
    }

    private static String formatTime(Date time) {
        return time == null ? null : DateUtil.formatDateTime(time);
    }
}
