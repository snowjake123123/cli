package com.huake.erp.hr.service.attendance;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttConfirmMapper;
import com.huake.erp.hr.entity.attendance.HrAttConfirm;
import com.huake.erp.hr.entity.attendance.HrAttConfirmEmployee;
import com.huake.erp.hr.entity.attendance.HrAttConfirmSnapshot;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmDaySourceDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmPreviewSessionDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmRevisionItemDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmRevisionSessionDto;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmCreateReqVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TimeZone;

/**
 * 将预览通过的修订写入未发送底稿，调用方负责创建事务。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Service
public class HrAttConfirmRevisionService {
    private static final String REVISION_PREFIX = "hr:att:confirm:revision:";
    private static final Set<String> ALLOWED_FIELDS = Set.of("attendance_minutes", "late_minutes", "early_minutes",
            "leave_minutes", "out_minutes", "overtime_minutes");

    @Resource
    private HrAttConfirmMapper confirmMapper;

    @Resource
    private HrAttConfirmContentHashService contentHashService;

    @Resource
    private HrAttConfirmPreviewSessionService previewSessionService;

    /**
     * 完整摘要及单人预览默认读取当前修订，显式传入旧令牌必须阻断。
     */
    public HrAttConfirmRevisionSessionDto currentRevision(String previewId, String dataVersion, String requestedToken) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttConfirmPreviewSessionDto preview = previewSessionService.load(previewId, simpleUser);
        String currentToken = preview.getRevisionToken();
        if (requestedToken != null && !requestedToken.isBlank() && !Objects.equals(requestedToken, currentToken)) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_REVISION_INVALID);
        }
        return currentToken == null ? null : requireRevision(currentToken, previewId, dataVersion);
    }

    /**
     * 按预览身份和数据版本校验修订令牌。
     */
    public HrAttConfirmRevisionSessionDto requireRevision(String token, String previewId, String dataVersion) {
        String raw = RedisUtil.strGet(REVISION_PREFIX + token);
        if (raw == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_REVISION_INVALID);
        }
        HrAttConfirmRevisionSessionDto revision = JSON.parseObject(raw, HrAttConfirmRevisionSessionDto.class);
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttConfirmPreviewSessionDto preview = previewSessionService.load(previewId, user);
        if (!Objects.equals(preview.getRevisionToken(), token)
                || !Objects.equals(revision.getPreviewId(), previewId)
                || !Objects.equals(revision.getDataVersion(), dataVersion)
                || !Objects.equals(revision.getTenantId(), user.getTenantId())
                || !Objects.equals(revision.getOrgId(), user.getOrgId())
                || !Objects.equals(revision.getOperatorId(), user.getUserId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_REVISION_INVALID);
        }
        return revision;
    }

    /**
     * 在事实副本上叠加当前人员修订，用于预览；正式事实及版本哈希不受影响。
     */
    public List<HrAttConfirmDaySourceDto> revisedDays(Long employeeId, List<HrAttConfirmDaySourceDto> days,
                                                      HrAttConfirmRevisionSessionDto revision) {
        if (revision == null) {
            return days;
        }
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
        dateFormat.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
        List<HrAttConfirmDaySourceDto> result = new ArrayList<>();
        Map<String, HrAttConfirmDaySourceDto> byDate = new HashMap<>();
        for (HrAttConfirmDaySourceDto source : days) {
            HrAttConfirmDaySourceDto copy = new HrAttConfirmDaySourceDto();
            BeanUtils.copyProperties(source, copy);
            result.add(copy);
            byDate.put(dateFormat.format(source.getBizDate()), copy);
        }
        for (HrAttConfirmRevisionItemDto item : revision.getItems()) {
            if (!Objects.equals(item.getEmployeeId(), employeeId)) {
                continue;
            }
            HrAttConfirmDaySourceDto day = byDate.get(dateFormat.format(item.getBizDate()));
            if (day == null || !ALLOWED_FIELDS.contains(item.getItemCode())) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_REVISION_INVALID);
            }
            if (Boolean.TRUE.equals(day.getApplicationFactOnly())
                    && Set.of("attendance_minutes", "late_minutes", "early_minutes").contains(item.getItemCode())) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_REVISION_INVALID);
            }
            switch (item.getItemCode()) {
                case "attendance_minutes" -> day.setAttendanceMinutes(item.getNewValue());
                case "late_minutes" -> {
                    // 仅补缺失次数，不由修订时长推断严重/旷工迟到等级。
                    if (item.getNewValue() > 0 && zero(day.getLateCount()) + zero(day.getSevereLateCount())
                            + zero(day.getAbsentLateCount()) == 0) {
                        day.setLateCount(1);
                    }
                    day.setLateMinutes(item.getNewValue());
                }
                case "early_minutes" -> {
                    if (item.getNewValue() > 0 && zero(day.getEarlyLeaveCount()) == 0) {
                        day.setEarlyLeaveCount(1);
                    }
                    day.setEarlyMinutes(item.getNewValue());
                }
                case "leave_minutes" -> day.setLeaveMinutes(item.getNewValue());
                case "out_minutes" -> day.setOutMinutes(item.getNewValue());
                case "overtime_minutes" -> day.setOvertimeMinutes(item.getNewValue());
                default -> throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_REVISION_INVALID);
            }
        }
        return result;
    }

    /**
     * 原来没有业务时长的日期新增修订时长时补计一次，重复导入始终以系统基线计算。
     */
    int addedOccurrenceCount(Long employeeId, HrAttConfirmRevisionSessionDto revision, String field) {
        if (revision == null || revision.getItems() == null) {
            return 0;
        }
        return Math.toIntExact(revision.getItems().stream()
                .filter(item -> Objects.equals(item.getEmployeeId(), employeeId) && Objects.equals(item.getItemCode(), field))
                .filter(item -> zero(item.getOldValue()) == 0 && zero(item.getNewValue()) > 0)
                .map(HrAttConfirmRevisionItemDto::getBizDate).distinct().count());
    }

    /** 空分钟或次数按0参与修订增量判断，不改变正式数据。 */
    private int zero(Integer value) {
        return value == null ? 0 : value;
    }

    /**
     * 创建事务内落库并修改唯一未发送底稿，失败则整个创建回滚。
     */
    public void applyDuringCreate(HrAttConfirmCreateReqVo request, HrAttConfirm confirm,
                                  List<HrAttConfirmEmployee> employees, Map<Long, List<LocalDate>> attendedDates) {
        HrAttConfirmRevisionSessionDto revision = requireRevision(request.getRevisionToken(),
                request.getCreateRequestId(), request.getDataVersion());
        if (revision.getItems() == null || revision.getItems().isEmpty()) {
            return;
        }
        Map<Long, HrAttConfirmEmployee> byEmployee = new HashMap<>();
        for (HrAttConfirmEmployee employee : employees) {
            byEmployee.put(employee.getEmployeeId(), employee);
        }
        Long revisionId = IdWorker.getId();
        confirmMapper.insertRevision(revisionId, confirm.getId(), request.getRevisionToken(), revision.getFileName(),
                revision.getFileSize(), revision.getItems().size(), request.getOperatorId(), request.getOrgId(), request.getTenantId());
        Set<Long> changedSnapshots = new HashSet<>();
        for (HrAttConfirmRevisionItemDto item : revision.getItems()) {
            HrAttConfirmEmployee employee = byEmployee.get(item.getEmployeeId());
            if (employee == null || !ALLOWED_FIELDS.contains(item.getItemCode()) || item.getReason() == null
                    || item.getReason().isBlank() || item.getNewValue() == null || item.getNewValue() < 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_REVISION_INVALID);
            }
            HrAttConfirmSnapshot draft = confirmMapper.selectSnapshot(employee.getId(), 0, request.getOrgId());
            if (draft == null || confirmMapper.updateDraftDayField(draft.getId(), item, request.getOrgId()) != 1) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_REVISION_INVALID);
            }
            confirmMapper.insertRevisionItem(IdWorker.getId(), revisionId, employee.getId(), employee.getUserId(),
                    employee.getEmployeeId(), item, request.getOrgId(), request.getTenantId());
            changedSnapshots.add(draft.getId());
        }
        for (Long snapshotId : changedSnapshots) {
            HrAttConfirmSnapshot draft = confirmMapper.selectSnapshotById(snapshotId, request.getOrgId());
            if (draft == null || confirmMapper.updateRevisedDraftSummary(snapshotId, revisionId, request.getOrgId(),
                    addedOccurrenceCount(draft.getEmployeeId(), revision, "leave_minutes"),
                    addedOccurrenceCount(draft.getEmployeeId(), revision, "out_minutes"),
                    attendedDates.getOrDefault(draft.getEmployeeId(), List.of())) != 1) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_REVISION_INVALID);
            }
            HrAttConfirmSnapshot revised = confirmMapper.selectSnapshotById(snapshotId, request.getOrgId());
            if (revised == null || confirmMapper.updateDraftContentHash(snapshotId,
                    contentHashService.hash(revised,
                            confirmMapper.selectSnapshotDays(snapshotId, request.getOrgId()),
                            confirmMapper.selectSnapshotLeaves(snapshotId, request.getOrgId())),
                    request.getOrgId()) != 1) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_REVISION_INVALID);
            }
        }
    }
}
