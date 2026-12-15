package com.huake.erp.flashnote.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.huake.erp.co.dao.CoConferenceMgtMapper;
import com.huake.erp.co.entity.CoConferenceBaseInfo;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteSummary;
import com.huake.erp.flashnote.entity.FlashNoteTranscript;
import com.huake.erp.flashnote.service.relation.FlashNoteRelationType;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Resource;

/**
 * AI 云记纪要回写会议：录音关联到会议后，把纪要里的主题、议程、地点等信息补回会议数据
 *
 * @author shanjixuqiu
 */
@Slf4j
@Component
public class FlashNoteMeetingWriter {

    /**
     * 地点提取：地点/会议地点/会议室/会议室号/地址 后面紧跟的内容
     */
    private static final Pattern PLACE_PATTERN = Pattern.compile(
            "(?:会议地点|会议室号|会议室|地点|地址)[：:是为]?\\s*([^，。；,;！!？?\\n]{2,24})");

    /**
     * 议程最多回写的条数，避免超长文本塞满会议议程
     */
    private static final int MAX_AGENDA_POINTS = 8;

    /**
     * 旧版导入的来源编码
     */
    private static final String LEGACY_IMPORT_SOURCE = "3";

    @Resource
    private CoConferenceMgtMapper conferenceMapper;
    @Resource
    private SysUserQueryService userQueryService;
    @Resource
    private FlashNoteAuditService auditService;

    /**
     * 回写会议信息，仅在字段为空时填充，已有内容不覆盖
     *
     * @param note       AI 云记
     * @param summary    纪要
     * @param transcripts 转写段落
     * @return 实际回写的字段中文名（逗号分隔），没有可回写内容时返回 null
     */
    public String writeBack(FlashNote note, FlashNoteSummary summary, List<FlashNoteTranscript> transcripts) {
        if (note == null || note.getContextId() == null) {
            return null;
        }
        if (!FlashNoteRelationType.MEETING.name().equalsIgnoreCase(note.getContextType())) {
            return null;
        }
        var user = FlashNotePermissionService.requireOrgUser();
        if (!user.getTenantId().equals(note.getTenantId()) || !user.getOrgId().equals(note.getOrgId())) {
            return null;
        }
        CoConferenceBaseInfo conference = conferenceMapper.selectById(note.getContextId());
        if (conference == null) {
            log.warn("AI 云记回写会议跳过：会议不存在 noteId={} conferenceId={}", note.getNoteId(), note.getContextId());
            return null;
        }
        if (!user.getTenantId().equals(conference.getTenantId()) || !user.getOrgId().equals(conference.getOrgId())
                || !userQueryService.selectUsersImmediateLeadersManager(Arrays.asList(conference.getModeratorId(), conference.getCreateBy()), user.getOrgId())
                        .contains(user.getUserId())) {
            return null;
        }
        LambdaUpdateWrapper<CoConferenceBaseInfo> update = new LambdaUpdateWrapper<CoConferenceBaseInfo>()
                .eq(CoConferenceBaseInfo::getId, conference.getId()).eq(CoConferenceBaseInfo::getTenantId, user.getTenantId())
                .eq(CoConferenceBaseInfo::getOrgId, user.getOrgId()).eq(CoConferenceBaseInfo::getCreateBy, conference.getCreateBy())
                .apply("EXISTS (SELECT 1 FROM fn_note_relation r WHERE r.note_id = {0} AND r.object_type = 'MEETING' "
                        + "AND r.object_id = {1} AND r.tenant_id = {2} AND r.delete_flag = 0)",
                        note.getNoteId(), conference.getId(), user.getTenantId());
        expect(update, CoConferenceBaseInfo::getModeratorId, conference.getModeratorId());
        List<String> changed = new ArrayList<>();
        fillTheme(conference, note, summary, update, changed);
        fillAgenda(conference, summary, update, changed);
        fillPlace(conference, transcripts, update, changed);
        if (!FlashNoteIngestService.PURPOSE_IMPORT.equalsIgnoreCase(note.getSource()) && !LEGACY_IMPORT_SOURCE.equals(note.getSource())
                && auditService.isRecording(note.getNoteId())) {
            fillTime(conference, note, update, changed);
        }
        if (changed.isEmpty()) {
            return null;
        }
        return conferenceMapper.update(null, update) == 1 ? String.join("、", changed) : null;
    }

    /** 乐观条件防止并发编辑的会议内容或权限依据被覆盖。 */
    private static void expect(LambdaUpdateWrapper<CoConferenceBaseInfo> update, SFunction<CoConferenceBaseInfo, ?> column, Object value) {
        if (value == null) {
            update.isNull(column);
        } else {
            update.eq(column, value);
        }
    }

    private void fillTheme(CoConferenceBaseInfo conference, FlashNote note, FlashNoteSummary summary,
                           LambdaUpdateWrapper<CoConferenceBaseInfo> update, List<String> changed) {
        if (StrUtil.isNotBlank(conference.getConferenceTheme())) {
            return;
        }
        String topic = summary == null ? null : summary.getTopic();
        if (StrUtil.isBlank(topic)) {
            topic = note.getTitle();
        }
        if (StrUtil.isBlank(topic)) {
            return;
        }
        expect(update, CoConferenceBaseInfo::getConferenceTheme, conference.getConferenceTheme());
        update.set(CoConferenceBaseInfo::getConferenceTheme, StrUtil.subPre(topic, 200));
        changed.add("会议主题");
    }

    private void fillAgenda(CoConferenceBaseInfo conference, FlashNoteSummary summary, LambdaUpdateWrapper<CoConferenceBaseInfo> update, List<String> changed) {
        if (StrUtil.isNotBlank(conference.getConferenceAgenda())) {
            return;
        }
        String agenda = buildAgenda(summary);
        if (StrUtil.isBlank(agenda)) {
            return;
        }
        expect(update, CoConferenceBaseInfo::getConferenceAgenda, conference.getConferenceAgenda());
        update.set(CoConferenceBaseInfo::getConferenceAgenda, agenda);
        changed.add("会议议程");
    }

    private String buildAgenda(FlashNoteSummary summary) {
        if (summary == null) {
            return null;
        }
        List<String> points = new ArrayList<>();
        if (StrUtil.isNotBlank(summary.getKeyPoints())) {
            try {
                JSONArray array = JSON.parseArray(summary.getKeyPoints());
                for (int i = 0; i < array.size(); i++) {
                    String item = array.getString(i);
                    if (StrUtil.isNotBlank(item)) {
                        points.add(item.trim());
                    }
                }
            } catch (Exception e) {
                log.debug("AI 云记纪要要点解析失败 noteId={}：{}", summary.getNoteId(), e.getMessage());
            }
        }
        if (points.isEmpty() && StrUtil.isNotBlank(summary.getSummary())) {
            points.add(StrUtil.subPre(summary.getSummary().trim(), 260));
        }
        if (points.isEmpty()) {
            return null;
        }
        StringBuilder builder = new StringBuilder("根据 AI 云记录音自动整理：\n");
        int limit = Math.min(points.size(), MAX_AGENDA_POINTS);
        for (int i = 0; i < limit; i++) {
            builder.append(i + 1).append(". ").append(points.get(i)).append('\n');
        }
        return builder.toString().trim();
    }

    private void fillPlace(CoConferenceBaseInfo conference, List<FlashNoteTranscript> transcripts,
                           LambdaUpdateWrapper<CoConferenceBaseInfo> update, List<String> changed) {
        if (StrUtil.isNotBlank(conference.getConferencePlaceName()) || transcripts == null) {
            return;
        }
        String place = extractPlace(transcripts);
        if (StrUtil.isBlank(place)) {
            return;
        }
        expect(update, CoConferenceBaseInfo::getConferencePlaceName, conference.getConferencePlaceName());
        update.set(CoConferenceBaseInfo::getConferencePlaceName, StrUtil.subPre(place, 128));
        changed.add("会议地点");
    }

    private String extractPlace(List<FlashNoteTranscript> transcripts) {
        for (FlashNoteTranscript transcript : transcripts) {
            String content = transcript == null ? null : transcript.getContent();
            if (StrUtil.isBlank(content)) {
                continue;
            }
            Matcher matcher = PLACE_PATTERN.matcher(content);
            if (matcher.find()) {
                String place = matcher.group(1).trim();
                if (StrUtil.isNotBlank(place)) {
                    return place;
                }
            }
        }
        return null;
    }

    private void fillTime(CoConferenceBaseInfo conference, FlashNote note, LambdaUpdateWrapper<CoConferenceBaseInfo> update, List<String> changed) {
        Date createTime = note.getCreateTime();
        if (createTime == null) {
            return;
        }
        if (conference.getMeetingStartTime() == null) {
            expect(update, CoConferenceBaseInfo::getMeetingStartTime, conference.getMeetingStartTime());
            update.set(CoConferenceBaseInfo::getMeetingStartTime, createTime);
            changed.add("实际开始时间");
        }
        int duration = note.getDurationSec() == null ? 0 : note.getDurationSec();
        if (conference.getMeetingEndTime() == null && duration > 0) {
            expect(update, CoConferenceBaseInfo::getMeetingEndTime, conference.getMeetingEndTime());
            update.set(CoConferenceBaseInfo::getMeetingEndTime, DateUtil.offsetSecond(createTime, duration));
            changed.add("实际结束时间");
        }
    }
}
