package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttConfirmMapper;
import com.huake.erp.hr.entity.attendance.HrAttConfirm;
import com.huake.erp.hr.entity.attendance.HrAttConfirmEmployee;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmDaySourceDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmMonthDataDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmPreviewSessionDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmRevisionSessionDto;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmActionReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmCreateReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmCreateSendReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmPreviewEmployeeReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmPreviewIdReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmCreateSendRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmPreviewEmployeeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmPreviewRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmSendItemRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmSnapshotRespVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 考勤确认预览及一次提交发送流程。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Service
@Slf4j
public class HrAttConfirmFlowService {
    @Resource
    private HrAttConfirmService confirmService;
    @Resource
    private HrAttConfirmMapper confirmMapper;
    @Resource
    private HrAttConfirmRevisionService revisionService;
    @Resource
    private HrAttConfirmTimeService timeService;
    @Resource
    private HrAttConfirmPreviewSessionService previewSessionService;
    @Resource
    private MessageSource messageSource;

    /**
     * 生成完整人员摘要供前端分页，会话保存完整范围与版本，提交时重新复核。
     */
    public BaseResult<HrAttConfirmPreviewRespVo> preview(HrAttConfirmCreateReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        confirmService.prepareCreateReq(reqVo, user);
        // 无记录员工仍先参与选人权限校验，之后才按月内有效事实自动排除。
        Set<Long> visibleIds = new HashSet<>(confirmMapper.selectScopeEmployeeIds(reqVo));
        if (reqVo.getSelectedEmployeeIds().stream().anyMatch(id -> !visibleIds.contains(id))) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_SCOPE_CHANGED);
        }
        HrAttConfirmPreviewRespVo result = evaluate(reqVo, confirmMapper.selectCandidateEmployees(reqVo));
        String previewId = IdWorker.getIdStr();
        HrAttConfirmPreviewSessionDto session = new HrAttConfirmPreviewSessionDto();
        session.setTenantId(user.getTenantId());
        session.setOrgId(user.getOrgId());
        session.setOperatorId(user.getUserId());
        session.setDataVersion(result.getDataVersion());
        session.setRequest(reqVo);
        previewSessionService.create(previewId, session);
        result.setPreviewId(previewId);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 读取同一预览会话的完整当前摘要，导入修订叠加展示，前端自行分页。
     */
    public BaseResult<HrAttConfirmPreviewRespVo> previewData(HrAttConfirmPreviewIdReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        previewSessionService.requireEditable(reqVo.getPreviewId());
        HrAttConfirmPreviewSessionDto session = loadSession(reqVo.getPreviewId(), simpleUser);
        HrAttConfirmCreateReqVo request = session.getRequest();
        confirmService.prepareCreateReq(request, simpleUser);
        List<HrAttConfirmEmployee> candidates = confirmMapper.selectCandidateEmployees(request);
        HrAttConfirmRevisionSessionDto revision = revisionService.currentRevision(reqVo.getPreviewId(),
                session.getDataVersion(), session.getRevisionToken());
        HrAttConfirmPreviewRespVo result = evaluate(request, candidates, revision);
        if (!Objects.equals(result.getDataVersion(), session.getDataVersion())
                || !Objects.equals(session.getRevisionToken(), loadSession(reqVo.getPreviewId(), simpleUser).getRevisionToken())) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_PREVIEW_CHANGED);
        }
        result.setPreviewId(reqVo.getPreviewId());
        result.setRevisionToken(session.getRevisionToken());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 导入激活前装配修订后的完整摘要；装配或版本复核失败不替换原修订。
     */
    HrAttConfirmPreviewRespVo previewRevision(String previewId, HrAttConfirmRevisionSessionDto revision) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        previewSessionService.requireEditable(previewId);
        HrAttConfirmPreviewSessionDto session = loadSession(previewId, simpleUser);
        HrAttConfirmCreateReqVo request = session.getRequest();
        confirmService.prepareCreateReq(request, simpleUser);
        HrAttConfirmPreviewRespVo result = evaluate(request, confirmMapper.selectCandidateEmployees(request), revision);
        if (!Objects.equals(result.getDataVersion(), session.getDataVersion())) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_PREVIEW_CHANGED);
        }
        result.setPreviewId(previewId);
        return result;
    }

    /**
     * 恢复系统数据并清除当前修订资格，返回完整系统底稿供前端刷新。
     */
    public BaseResult<HrAttConfirmPreviewRespVo> restorePreview(HrAttConfirmPreviewIdReqVo reqVo) {
        Long lockValue = previewSessionService.lock(reqVo.getPreviewId());
        try {
            HrAttConfirmPreviewRespVo restored = previewRevision(reqVo.getPreviewId(), null);
            previewSessionService.setRevision(reqVo.getPreviewId(), null);
            return BaseResult.ofSuccess(restored);
        } finally {
            previewSessionService.unlock(reqVo.getPreviewId(), lockValue);
        }
    }

    /**
     * 最终提交：先以独立事务创建底稿，再逐人独立事务发送，失败人员保留供重试。
     */
    public BaseResult<HrAttConfirmCreateSendRespVo> createSend(HrAttConfirmCreateSendReqVo reqVo) {
        if (!Boolean.TRUE.equals(reqVo.getScopeChecked()) || !Boolean.TRUE.equals(reqVo.getSnapshotChecked())) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_CHECK_REQUIRED);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long lockValue = previewSessionService.lock(reqVo.getPreviewId());
        try {
            return submitLocked(reqVo, user);
        } finally {
            previewSessionService.unlock(reqVo.getPreviewId(), lockValue);
        }
    }

    private BaseResult<HrAttConfirmCreateSendRespVo> submitLocked(HrAttConfirmCreateSendReqVo reqVo, SimpleUserInfo user) {
        timeService.validateAndNormalize(reqVo);
        HrAttConfirm existing = confirmMapper.selectConfirmByRequest(reqVo.getPreviewId(), user.getOrgId());
        if (existing != null) {
            if (!Objects.equals(existing.getCreateBy(), user.getUserId())) {
                throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
            }
            for (HrAttConfirmEmployee employee : confirmService.visibleEmployees(existing.getId())) {
                if (!timeService.sameSettings(employee, reqVo)) {
                    throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_PREVIEW_CHANGED);
                }
            }
            return sendPending(existing.getId(), user);
        }
        HrAttConfirmPreviewSessionDto session = loadSession(reqVo.getPreviewId(), user);
        timeService.validateBeforeCreate(reqVo);
        HrAttConfirmCreateReqVo create = session.getRequest();
        confirmService.prepareCreateReq(create, user);
        List<HrAttConfirmEmployee> candidates = confirmMapper.selectCandidateEmployees(create);
        HrAttConfirmPreviewRespVo fresh = evaluate(create, candidates);
        if (!Objects.equals(fresh.getDataVersion(), session.getDataVersion())
                || !Objects.equals(fresh.getDataVersion(), reqVo.getDataVersion())) {
            log.warn("考勤确认预览版本不一致，previewId={}，orgId={}，sessionVersion={}，submittedVersion={}，currentVersion={}",
                    reqVo.getPreviewId(), user.getOrgId(), session.getDataVersion(), reqVo.getDataVersion(), fresh.getDataVersion());
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_PREVIEW_CHANGED);
        }
        create.setCreateRequestId(reqVo.getPreviewId());
        // 必须明确提交当前修订，禁止漏传令牌而悄悄发送系统值，或恢复后提交旧令牌。
        String submittedToken = reqVo.getRevisionToken() == null || reqVo.getRevisionToken().isBlank()
                ? null : reqVo.getRevisionToken();
        if (!Objects.equals(session.getRevisionToken(), submittedToken)) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_REVISION_INVALID);
        }
        create.setRevisionToken(submittedToken);
        if (reqVo.getRevisionToken() != null && !reqVo.getRevisionToken().isBlank()) {
            revisionService.requireRevision(reqVo.getRevisionToken(), reqVo.getPreviewId(), reqVo.getDataVersion());
        }
        create.setDataVersion(reqVo.getDataVersion());
        create.setSignatureFlag(reqVo.getSignatureFlag());
        create.setAutoConfirmFlag(reqVo.getAutoConfirmFlag());
        create.setAutoConfirmDays(reqVo.getAutoConfirmDays());
        create.setAutoConfirmTime(reqVo.getAutoConfirmTime());
        create.setScheduleFlag(reqVo.getScheduleFlag());
        create.setScheduleDays(reqVo.getScheduleDays());
        create.setScheduleTimeOfDay(reqVo.getScheduleTimeOfDay());
        create.setScheduleRemindHours(reqVo.getScheduleRemindHours());
        Long confirmId = confirmService.create(create).getData();
        HrAttConfirm confirm = confirmMapper.selectConfirm(confirmId, user.getOrgId());
        if (confirm == null || !Objects.equals(confirm.getCreateBy(), user.getUserId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        return sendPending(confirmId, user);
    }

    private BaseResult<HrAttConfirmCreateSendRespVo> sendPending(Long confirmId, SimpleUserInfo user) {
        List<HrAttConfirmEmployee> employees = confirmService.visibleEmployees(confirmId);
        HrAttConfirmCreateSendRespVo result = new HrAttConfirmCreateSendRespVo();
        result.setConfirmId(confirmId);
        List<HrAttConfirmSendItemRespVo> items = new ArrayList<>();
        int success = 0;
        int failed = 0;
        for (HrAttConfirmEmployee employee : employees) {
            HrAttConfirmSendItemRespVo item = new HrAttConfirmSendItemRespVo();
            item.setConfirmEmployeeId(employee.getId());
            item.setEmployeeId(employee.getEmployeeId());
            item.setEmployeeName(employee.getEmployeeName());
            if (Objects.equals(employee.getSendStatus(), 2)) {
                item.setSuccess(true);
                success++;
            } else {
                try {
                    HrAttConfirmActionReqVo action = new HrAttConfirmActionReqVo();
                    action.setConfirmEmployeeId(employee.getId());
                    confirmService.send(action);
                    item.setSuccess(true);
                    success++;
                } catch (ServiceException exception) {
                    item.setSuccess(false);
                    item.setErrorCode(exception.getResultCode().getCode());
                    // 逐人异常已被汇总捕获，需在此翻译原因，不能仅依赖顶层错误信封。
                    item.setErrorMessage(messageSource.getMessage(String.valueOf(item.getErrorCode()),
                            exception.getArgs(), exception.getResultCode().getMessage(), UserLocaleContextHolder.getLocale()));
                    confirmMapper.updateSendFailure(employee.getId(), user.getOrgId(), String.valueOf(item.getErrorCode()));
                    failed++;
                } catch (RuntimeException exception) {
                    item.setSuccess(false);
                    item.setErrorCode(HrErrorCode.HR_ATT_CONFIRM_SEND_FAILED.getCode());
                    item.setErrorMessage(messageSource.getMessage(String.valueOf(item.getErrorCode()), null,
                            HrErrorCode.HR_ATT_CONFIRM_SEND_FAILED.getMessage(), UserLocaleContextHolder.getLocale()));
                    confirmMapper.updateSendFailure(employee.getId(), user.getOrgId(), String.valueOf(item.getErrorCode()));
                    failed++;
                }
            }
            items.add(item);
        }
        result.setSuccessCount(success);
        result.setFailedCount(failed);
        result.setEmployees(items);
        return BaseResult.ofSuccess(result);
    }

    /**
     * 校验会话所属身份与有效期。
     */
    public HrAttConfirmPreviewSessionDto loadSession(String previewId, SimpleUserInfo user) {
        return previewSessionService.load(previewId, user);
    }

    /**
     * 下载和导入前再次检查权限、人员与正式考勤版本。
     */
    public HrAttConfirmCreateReqVo requireCurrentPreview(String previewId) {
        previewSessionService.requireEditable(previewId);
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttConfirmPreviewSessionDto session = loadSession(previewId, user);
        HrAttConfirmCreateReqVo request = session.getRequest();
        confirmService.prepareCreateReq(request, user);
        HrAttConfirmPreviewRespVo fresh = evaluate(request, confirmMapper.selectCandidateEmployees(request));
        if (!Objects.equals(fresh.getDataVersion(), session.getDataVersion())) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_PREVIEW_CHANGED);
        }
        return request;
    }

    /**
     * 创建前单人只读预览，允许部分统计，始终按当前权限与数据版本复核。
     */
    public BaseResult<HrAttConfirmSnapshotRespVo> previewEmployee(HrAttConfirmPreviewEmployeeReqVo reqVo) {
        // 只读查看复用摘要的会话、权限及版本校验，不要求整份预览已具备发送资格。
        HrAttConfirmPreviewIdReqVo previewRequest = new HrAttConfirmPreviewIdReqVo();
        previewRequest.setPreviewId(reqVo.getPreviewId());
        HrAttConfirmPreviewRespVo preview = previewData(previewRequest).getData();
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttConfirmPreviewSessionDto session = loadSession(reqVo.getPreviewId(), simpleUser);
        if (!Objects.equals(preview.getDataVersion(), session.getDataVersion())
                || !Objects.equals(preview.getRevisionToken(), session.getRevisionToken())) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_PREVIEW_CHANGED);
        }
        HrAttConfirmCreateReqVo request = session.getRequest();
        confirmService.prepareCreateReq(request, simpleUser);
        HrAttConfirmEmployee candidate = confirmMapper.selectCandidateEmployees(request).stream()
                .filter(item -> Objects.equals(item.getEmployeeId(), reqVo.getEmployeeId()))
                .findFirst().orElse(null);
        if (candidate == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        List<HrAttConfirmDaySourceDto> days = confirmService.loadDaySources(request.getOrgId(),
                candidate.getUserId(), request.getStatMonth(), request);
        HrAttConfirmRevisionSessionDto revision = revisionService.currentRevision(reqVo.getPreviewId(),
                session.getDataVersion(), reqVo.getRevisionToken());
        HrAttConfirmSnapshotRespVo response = confirmService.previewSnapshot(request, candidate,
                revisionService.revisedDays(candidate.getEmployeeId(), days, revision), revision);
        // 导入或恢复可能切换当前修订，禁止把两个修订版本的统计与明细拼成一次响应。
        if (!Objects.equals(session.getRevisionToken(), loadSession(reqVo.getPreviewId(), simpleUser).getRevisionToken())) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_PREVIEW_CHANGED);
        }
        return BaseResult.ofSuccess(response);
    }

    /**
     * 最终提交及文件操作始终校验全部人员，前端分页不影响后端范围。
     */
    private HrAttConfirmPreviewRespVo evaluate(HrAttConfirmCreateReqVo reqVo, List<HrAttConfirmEmployee> candidates) {
        return evaluate(reqVo, candidates, null);
    }

    /**
     * 正式版本只散列原始事实；人员展示使用修订副本，保持导入前后版本身份稳定。
     */
    private HrAttConfirmPreviewRespVo evaluate(HrAttConfirmCreateReqVo reqVo,
                                               List<HrAttConfirmEmployee> candidates,
                                               HrAttConfirmRevisionSessionDto revision) {
        // 全员无记录时预览成功返回空列表；创建阶段阻止生成空确认单。
        if (candidates == null) {
            candidates = List.of();
        }
        MessageDigest versionDigest = newVersionDigest();
        long started = System.nanoTime();
        int queryCount = 0;
        List<HrAttConfirmPreviewEmployeeRespVo> rows = new ArrayList<>();
        for (int offset = 0; offset < candidates.size(); offset += 200) {
            List<HrAttConfirmEmployee> batch = candidates.subList(offset, Math.min(candidates.size(), offset + 200));
            HrAttConfirmMonthDataDto data = confirmService.loadMonthData(reqVo.getOrgId(),
                    batch.stream().map(HrAttConfirmEmployee::getUserId).distinct().toList(), reqVo.getStatMonth());
            queryCount += data.getSourceQueryCount();
            for (HrAttConfirmEmployee candidate : batch) {
                List<HrAttConfirmDaySourceDto> days = data.getDays().getOrDefault(candidate.getUserId(), List.of());
                // 每人释放文本缓存；按原顺序增量更新摘要，保持与旧的整串哈希字节一致。
                StringBuilder version = new StringBuilder();
                HrAttConfirmPreviewEmployeeRespVo row = new HrAttConfirmPreviewEmployeeRespVo();
                row.setEmployeeId(candidate.getEmployeeId());
                row.setUserId(candidate.getUserId());
                row.setEmployeeNo(candidate.getEmployeeNo());
                row.setEmployeeName(candidate.getEmployeeName());
                row.setDeptName(candidate.getDeptName());
                // 缺失日结果不阻断确认；仅汇总已有依据，不推算未知出勤资格。
                int actualDays = 0;
                long attendanceMinutes = 0;
                long leaveMinutes = 0;
                long overtimeMinutes = 0;
                int needDays = 0;
                for (HrAttConfirmDaySourceDto day : revisionService.revisedDays(candidate.getEmployeeId(), days, revision)) {
                    leaveMinutes += day.getLeaveMinutes() == null ? 0 : day.getLeaveMinutes();
                    overtimeMinutes += day.getOvertimeMinutes() == null ? 0 : day.getOvertimeMinutes();
                    if (Boolean.TRUE.equals(day.getApplicationFactOnly())) {
                        continue;
                    }
                    if (Objects.equals(day.getDueFlag(), 1)) {
                        needDays++;
                    }
                    if (Objects.equals(day.getActualAttendanceFlag(), 1)) {
                        actualDays++;
                        attendanceMinutes += day.getAttendanceMinutes() == null ? 0 : day.getAttendanceMinutes();
                    }
                }
                row.setNeedAttendDays(needDays);
                row.setActualAttendDays(actualDays);
                row.setAverageWorkHours(hours(actualDays == 0 ? 0 : Math.round((double) attendanceMinutes / actualDays)));
                row.setLeaveHours(hours(leaveMinutes));
                row.setOvertimeHours(hours(overtimeMinutes));
                rows.add(row);
                version.append(candidate.getEmployeeId()).append(':').append(candidate.getUserId()).append(':')
                        .append(candidate.getDeptId()).append(':').append(row.getNeedAttendDays()).append(';');
                if (CollUtil.isNotEmpty(days)) {
                    for (HrAttConfirmDaySourceDto day : days) {
                        version.append(day.getBizDate()).append(',').append(day.getDayStatus()).append(',')
                                .append(day.getDayExceptionType()).append(',').append(day.getAttendanceMinutes()).append(',')
                                .append(day.getLateMinutes()).append(',').append(day.getEarlyMinutes()).append(',')
                                .append(day.getDateType()).append(',').append(day.getNodeCount()).append(',')
                                .append(day.getDueFlag()).append(',').append(day.getPunchFlag()).append(',')
                                .append(day.getLateCount()).append(',').append(day.getSevereLateCount()).append(',')
                                .append(day.getAbsentLateCount()).append(',').append(day.getEarlyLeaveCount()).append(',')
                                .append(day.getMissingCount()).append(',').append(day.getSource()).append(',')
                                .append(day.getActualAttendanceFlag()).append(',')
                                .append(day.getApplicationFactOnly()).append(',')
                                .append(day.getDeptId()).append(',').append(day.getDeptName()).append(',')
                                .append(day.getLeaveMinutes()).append(',').append(day.getOutMinutes()).append(',')
                                .append(day.getTravelMinutes()).append(',').append(day.getOvertimeMinutes()).append(',')
                                .append(JSON.toJSONString(day.getShiftName())).append(',')
                                .append(day.getOn1ActualTime() == null ? null : day.getOn1ActualTime().getTime()).append(',')
                                .append(day.getOff1ActualTime() == null ? null : day.getOff1ActualTime().getTime()).append(',')
                                .append(day.getOn2ActualTime() == null ? null : day.getOn2ActualTime().getTime()).append(',')
                                .append(day.getOff2ActualTime() == null ? null : day.getOff2ActualTime().getTime()).append(',')
                                .append(day.getOn3ActualTime() == null ? null : day.getOn3ActualTime().getTime()).append(',')
                                .append(day.getOff3ActualTime() == null ? null : day.getOff3ActualTime().getTime()).append(';');
                    }
                }
                version.append(JSON.toJSONString(data.getFacts().get(candidate.getUserId())))
                        .append(JSON.toJSONString(data.getLeaves().getOrDefault(candidate.getUserId(), List.of())))
                        .append(JSON.toJSONString(data.getTravels().getOrDefault(candidate.getUserId(), List.of())))
                        .append(data.getFacts().get(candidate.getUserId()) == null ? 0
                                : data.getFacts().get(candidate.getUserId()).getFieldPunchCount());
                versionDigest.update(version.toString().getBytes(StandardCharsets.UTF_8));
            }
        }
        log.info("考勤确认预览批量事实读取，orgId={}，employees={}，sourceMapperCalls={}，elapsedMs={}",
                reqVo.getOrgId(), candidates.size(), queryCount, (System.nanoTime() - started) / 1_000_000);
        HrAttConfirmPreviewRespVo result = new HrAttConfirmPreviewRespVo();
        result.setEmployeeCount(candidates.size());
        result.setEmployees(rows);
        result.setDataVersion(HexFormat.of().formatHex(versionDigest.digest()));
        return result;
    }

    private BigDecimal hours(long minutes) {
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    /** 增量摘要避免持有全员整月事实字符串。 */
    private MessageDigest newVersionDigest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
