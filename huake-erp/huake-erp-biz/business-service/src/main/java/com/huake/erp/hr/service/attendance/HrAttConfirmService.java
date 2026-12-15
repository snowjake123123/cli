package com.huake.erp.hr.service.attendance;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.hr.dao.attendance.HrAttConfirmMapper;
import com.huake.erp.hr.dao.attendance.HrAttShiftMapper;
import com.huake.erp.hr.entity.attendance.HrAttConfirm;
import com.huake.erp.hr.entity.attendance.HrAttConfirmCert;
import com.huake.erp.hr.entity.attendance.HrAttConfirmEmployee;
import com.huake.erp.hr.entity.attendance.HrAttConfirmSnapshot;
import com.huake.erp.hr.entity.attendance.HrAttConfirmSnapshotDay;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.enums.attendance.HrAttDayStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttScopeObjectTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttSourceEnum;
import com.huake.erp.hr.service.HrEmployeePermissionService;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmDaySourceDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmMonthDataDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmApplicationSourceDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmFactsDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmLeaveFactDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmRevisionSessionDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmTravelSegmentDto;
import com.huake.erp.hr.vo.req.HrEmployeeFilePageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmActionReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmCreateReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmDetailPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmEmployeeReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmMyPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmPageReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmSnapshotQueryReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttGroupScopeItemReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmAppDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmAppPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmCertDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmCertRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmDetailRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmEmployeeRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmEvidenceRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmOverviewRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmPageRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmRevisionRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmRevisionSummaryRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmSnapshotDayRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmSnapshotLeaveRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmSnapshotRespVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmVersionRespVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysScheduleInfoService;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.dao.SysOrganizationMapper;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysAccount;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.service.SysUserSignatureService;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.user.vo.resp.SysUserElectronicSignVo;
import org.springframework.beans.BeanUtils;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 考勤确认主流程服务。
 *
 * <p>本服务只操作确认线表。底稿汇总已有人员日结果和已通过申请，发送后快照不再覆盖，
 * 员工确认使用条件更新保证同一发送版本只能成功一次。</p>
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Service
public class HrAttConfirmService {

    private static final int SEND_STATUS_UNSENT = 1;
    private static final int SEND_STATUS_SENT = 2;
    private static final int SEND_STATUS_WITHDRAWN = 3;
    private static final int CONFIRM_STATUS_UNCONFIRMED = 1;
    private static final int CONFIRM_STATUS_CONFIRMED = 2;
    private static final int CONFIRM_TYPE_EMPLOYEE = 1;
    private static final int SNAPSHOT_SYSTEM = 1;

    @Resource
    private HrAttConfirmMapper hrAttConfirmMapper;

    @Resource
    private HrAttShiftMapper shiftMapper;

    @Resource
    private HrAttImportedDisplayService importedDisplayService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private SysDeptService sysDeptService;

    @Resource
    private HrEmployeePermissionService hrEmployeePermissionService;

    @Resource
    private HrAttConfirmRevisionService hrAttConfirmRevisionService;

    @Resource
    private HrAttConfirmContentHashService contentHashService;

    @Resource
    private HrAttConfirmMonthSourceService monthSourceService;

    @Resource
    private SysUserService sysUserService;

    @Resource
    private SysAccountService sysAccountService;

    @Resource
    private SysScheduleInfoService scheduleInfoService;

    @Resource
    private HrAttConfirmTimeService timeService;

    @Resource
    private HrAttConfirmMessageService attConfirmMessageService;

    @Resource
    private MessageSource messageSource;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private SysUserSignatureService userSignatureService;
    @Resource
    private SysOrganizationMapper organizationMapper;

    /**
     * 查询确认单列表，人员状态计数在 SQL 中实时聚合。
     */
    public BaseResult<Page<HrAttConfirmPageRespVo>> page(HrAttConfirmPageReqVo reqVo) {
        preparePageReq(reqVo);
        Page<HrAttConfirmPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(hrAttConfirmMapper.selectPage(page, reqVo));
    }

    /**
     * 按列表相同的筛选与员工档案权限统计概览。
     */
    public BaseResult<HrAttConfirmOverviewRespVo> overview(HrAttConfirmPageReqVo reqVo) {
        preparePageReq(reqVo);
        return BaseResult.ofSuccess(hrAttConfirmMapper.selectOverview(reqVo));
    }

    /**
     * 列表、概览和导出共用的组织与员工档案权限入口。
     */
    void preparePageReq(HrAttConfirmPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser.getOrgId());
        reqVo.setUserId(simpleUser.getUserId());
        applyEmployeePermission(reqVo);
    }

    /**
     * 返回当前管理人有权查看的确认人员，供逐人发送及导出复用。
     */
    public List<HrAttConfirmEmployee> visibleEmployees(Long confirmId) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return hrAttConfirmMapper.selectEmployees(confirmId, simpleUser.getOrgId(), permissionParam(simpleUser));
    }

    /**
     * 创建确认单并生成每名员工的唯一未发送底稿。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> create(HrAttConfirmCreateReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        prepareCreateReq(reqVo, simpleUser);
        if (reqVo.getCreateRequestId() != null) {
            HrAttConfirm previous = hrAttConfirmMapper.selectConfirmByRequest(reqVo.getCreateRequestId(), simpleUser.getOrgId());
            if (previous != null) {
                return BaseResult.ofSuccess(previous.getId());
            }
        }
        List<HrAttConfirmEmployee> candidates = hrAttConfirmMapper.selectCandidateEmployees(reqVo);
        if (candidates == null || candidates.isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_NO_ELIGIBLE_EMPLOYEE);
        }
        HrAttConfirm confirm = new HrAttConfirm();
        confirm.setConfirmName(reqVo.getConfirmName().trim());
        confirm.setStatMonth(reqVo.getStatMonth());
        confirm.setIncludeResignFlag(reqVo.getIncludeResignFlag() == null ? 0 : reqVo.getIncludeResignFlag());
        confirm.setCreateRequestId(reqVo.getCreateRequestId());
        confirm.setDataDeadline(toDate(YearMonth.parse(reqVo.getStatMonth()).atEndOfMonth().atTime(23, 59, 59)));
        confirm.setCreateBy(simpleUser.getUserId());
        confirm.setUpdateBy(simpleUser.getUserId());
        confirm.setOrgId(simpleUser.getOrgId());
        confirm.setTenantId(simpleUser.getTenantId());
        confirm.setId(IdWorker.getId());
        hrAttConfirmMapper.insertConfirm(confirm);
        boolean revised = reqVo.getRevisionToken() != null && !reqVo.getRevisionToken().isBlank();
        Map<Long, List<LocalDate>> attendedDates = new LinkedHashMap<>();
        for (HrAttConfirmEmployee candidate : candidates) {
            List<HrAttConfirmDaySourceDto> days = loadDaySources(
                    simpleUser.getOrgId(), candidate.getUserId(), reqVo.getStatMonth(), reqVo);
            if (revised) {
                // 修订时复用创建底稿选出的实际出勤日，避免再次读取变动中的日结果。
                attendedDates.put(candidate.getEmployeeId(), days.stream()
                        .filter(day -> !Boolean.TRUE.equals(day.getApplicationFactOnly())
                                && Integer.valueOf(1).equals(day.getActualAttendanceFlag()))
                        .map(day -> HrAttBusinessDate.of(day.getBizDate())).toList());
            }
            candidate.setId(IdWorker.getId());
            candidate.setConfirmId(confirm.getId());
            candidate.setCreateBy(simpleUser.getUserId());
            candidate.setUpdateBy(simpleUser.getUserId());
            candidate.setTenantId(simpleUser.getTenantId());
            candidate.setOrgId(simpleUser.getOrgId());
            candidate.setSignatureFlag(reqVo.getSignatureFlag() == null ? 0 : reqVo.getSignatureFlag());
            candidate.setAutoConfirmFlag(reqVo.getAutoConfirmFlag() == null ? 0 : reqVo.getAutoConfirmFlag());
            candidate.setAutoConfirmDays(reqVo.getAutoConfirmDays());
            candidate.setAutoConfirmTime(reqVo.getAutoConfirmTime());
            candidate.setScheduleFlag(reqVo.getScheduleFlag() == null ? 0 : reqVo.getScheduleFlag());
            candidate.setScheduleDays(reqVo.getScheduleDays());
            candidate.setScheduleTimeOfDay(reqVo.getScheduleTimeOfDay());
            candidate.setScheduleRemindHours(reqVo.getScheduleRemindHours());
            hrAttConfirmMapper.insertEmployee(candidate);
            HrAttConfirmSnapshot snapshot = buildSnapshot(confirm, candidate, days, simpleUser);
            hrAttConfirmMapper.insertSnapshot(snapshot);
            insertLeaveFacts(snapshot, simpleUser);
            for (HrAttConfirmDaySourceDto day : days) {
                hrAttConfirmMapper.insertSnapshotDay(buildSnapshotDay(snapshot.getId(), day, simpleUser));
            }
        }
        if (revised) {
            hrAttConfirmRevisionService.applyDuringCreate(reqVo, confirm, candidates, attendedDates);
        }
        return BaseResult.ofSuccess(confirm.getId());
    }

    /**
     * 按考勤组的对象结构解析确认范围；部门含下级，人员对象使用员工档案ID。
     */
    void prepareConfirmScope(HrAttConfirmCreateReqVo reqVo, Long orgId) {
        if (reqVo.getConfirmScope() == null || reqVo.getConfirmScope().isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        Set<Long> deptIds = new LinkedHashSet<>();
        Set<Long> employeeIds = new LinkedHashSet<>();
        for (HrAttGroupScopeItemReqVo item : reqVo.getConfirmScope()) {
            if (item == null || item.getObjectId() == null || item.getObjectId() <= 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
            }
            if (Objects.equals(item.getObjectType(), HrAttScopeObjectTypeEnum.DEPT.getCode())) {
                deptIds.add(item.getObjectId());
            } else if (Objects.equals(item.getObjectType(), HrAttScopeObjectTypeEnum.USER.getCode())) {
                employeeIds.add(item.getObjectId());
            } else {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
            }
        }
        if (!deptIds.isEmpty()) {
            for (Long deptId : deptIds) {
                SysDept dept = sysDeptService.getById(deptId);
                if (dept == null || !Objects.equals(dept.getOrgId(), orgId)) {
                    throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
                }
            }
            deptIds.addAll(sysDeptService.getDeptIdsWithSubByDeptIds(new ArrayList<>(deptIds)));
        }
        reqVo.setSelectedDeptIds(new ArrayList<>(deptIds));
        reqVo.setSelectedEmployeeIds(new ArrayList<>(employeeIds));
    }

    /**
     * 统一覆盖组织和员工档案权限，调用方提供的隐藏权限字段不可信。
     */
    void prepareCreateReq(HrAttConfirmCreateReqVo reqVo, SimpleUserInfo simpleUser) {
        validateMonth(reqVo.getStatMonth());
        prepareConfirmScope(reqVo, simpleUser.getOrgId());
        reqVo.setOrgId(simpleUser.getOrgId());
        reqVo.setTenantId(simpleUser.getTenantId());
        reqVo.setOperatorId(simpleUser.getUserId());
        reqVo.setUserId(simpleUser.getUserId());
        applyEmployeePermission(reqVo);
    }

    /**
     * 与员工档案分页保持相同的授权入口。
     */
    private void applyEmployeePermission(HrAttConfirmCreateReqVo reqVo) {
        HrEmployeeFilePageReqVo permission = new HrEmployeeFilePageReqVo();
        hrEmployeePermissionService.applyPermission(permission, SecurityUtil.getUser());
        reqVo.setHasAllPermission(permission.getHasAllPermission());
        reqVo.setPermissionDeptIds(permission.getPermissionDeptIds());
        reqVo.setPermissionEmployeeIds(permission.getPermissionEmployeeIds());
    }

    private void applyEmployeePermission(HrAttConfirmPageReqVo reqVo) {
        HrEmployeeFilePageReqVo permission = new HrEmployeeFilePageReqVo();
        hrEmployeePermissionService.applyPermission(permission, SecurityUtil.getUser());
        reqVo.setHasAllPermission(permission.getHasAllPermission());
        reqVo.setPermissionDeptIds(permission.getPermissionDeptIds());
        reqVo.setPermissionEmployeeIds(permission.getPermissionEmployeeIds());
    }

    /**
     * 查询确认单详情及人员状态。
     */
    @Transactional(readOnly = true)
    public BaseResult<HrAttConfirmDetailRespVo> detail(Long id) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttConfirm confirm = hrAttConfirmMapper.selectConfirm(id, simpleUser.getOrgId());
        if (confirm == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttConfirmPageReqVo paramVo = permissionParam(simpleUser);
        List<HrAttConfirmEmployee> employees = hrAttConfirmMapper.selectEmployees(id, simpleUser.getOrgId(), paramVo);
        if (employees == null || employees.isEmpty()) {
            throw new ServiceException(BusinessCenterErrorCode.NO_PERMISSION_TO_VIEW_THIS_DOCUMENT);
        }
        paramVo.setConfirmId(id);
        HrAttConfirmDetailRespVo result = hrAttConfirmMapper.selectDetailHeader(paramVo);
        if (result == null) {
            throw new ServiceException(BusinessCenterErrorCode.NO_PERMISSION_TO_VIEW_THIS_DOCUMENT);
        }
        // 只统计当前权限内人员的当前状态，不将历史版本、失效凭证重复计数。
        result.setConfirmCount(employees.size());
        result.setUnsentCount((int) employees.stream().filter(e -> Objects.equals(e.getSendStatus(), SEND_STATUS_UNSENT)).count());
        result.setSentCount((int) employees.stream().filter(e -> Objects.equals(e.getSendStatus(), SEND_STATUS_SENT)).count());
        result.setWithdrawnCount((int) employees.stream().filter(e -> Objects.equals(e.getSendStatus(), SEND_STATUS_WITHDRAWN)).count());
        result.setUnconfirmedCount((int) employees.stream().filter(e -> Objects.equals(e.getSendStatus(), SEND_STATUS_SENT)
                && Objects.equals(e.getConfirmStatus(), CONFIRM_STATUS_UNCONFIRMED)).count());
        result.setConfirmedCount((int) employees.stream().filter(e -> Objects.equals(e.getConfirmStatus(), CONFIRM_STATUS_CONFIRMED)).count());
        result.setEmployees(employees.stream().map(this::toEmployeeResponse).toList());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 发送版本历史使用数据库分页，每次重新校验当前员工档案权限。
     */
    public BaseResult<Page<HrAttConfirmVersionRespVo>> versions(HrAttConfirmDetailPageReqVo reqVo) {
        HrAttConfirmPageReqVo permission = prepareDetailPage(reqVo);
        Page<HrAttConfirmVersionRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        page = hrAttConfirmMapper.selectVersions(page, permission);
        for (HrAttConfirmVersionRespVo version : page.getRecords()) {
            version.setVersionNo("v" + version.getSendTimes());
            if (Objects.equals(version.getWithdrawType(), 2)) {
                version.setWithdrawReason(formalChangeReason());
            }
            version.setVersionDescription(versionDescription(version));
        }
        return BaseResult.ofSuccess(page);
    }

    /**
     * 仅使用该发送版本可追溯的撤回事实生成说明，不套用人员当前版本的原因。
     */
    private String versionDescription(HrAttConfirmVersionRespVo version) {
        boolean withdrawn = Objects.equals(version.getSendStatus(), SEND_STATUS_WITHDRAWN);
        String key;
        if (withdrawn) {
            key = Objects.equals(version.getWithdrawType(), 2) ? "auto_withdraw"
                    : Objects.equals(version.getWithdrawType(), 1) ? "manual_withdraw" : "withdrawn";
        } else {
            key = Objects.equals(version.getSendTimes(), 1) ? "first_sent" : "resent";
        }
        String description = messageSource.getMessage("hr.att.confirm.version." + key,
                null, UserLocaleContextHolder.getLocale());
        if (withdrawn && version.getWithdrawReason() != null && !version.getWithdrawReason().isBlank()) {
            return messageSource.getMessage("hr.att.confirm.version.with_reason",
                    new Object[]{description, version.getWithdrawReason()}, UserLocaleContextHolder.getLocale());
        }
        return description;
    }

    /**
     * 修订明细只展示确认线数据，分钟转换为小时，不读取或修改正式考勤。
     */
    public BaseResult<Page<HrAttConfirmRevisionRespVo>> revisions(HrAttConfirmDetailPageReqVo reqVo) {
        HrAttConfirmPageReqVo permission = prepareDetailPage(reqVo);
        Page<HrAttConfirmRevisionRespVo> page = hrAttConfirmMapper.selectRevisions(
                new Page<>(reqVo.getPageNum(), reqVo.getPageSize()), permission);
        formatRevisions(page.getRecords());
        return BaseResult.ofSuccess(page);
    }

    /**
     * 修订列表与凭证摘要共用字段名称和小时换算，避免单位不一致。
     */
    void formatRevisions(List<HrAttConfirmRevisionRespVo> items) {
        for (HrAttConfirmRevisionRespVo item : items) {
            if (Set.of("attendance_minutes", "late_minutes", "early_minutes", "leave_minutes", "out_minutes", "overtime_minutes")
                    .contains(item.getItemCode())) {
                item.setItemName(messageSource.getMessage("hr.att.confirm.revision." + item.getItemCode(),
                        null, UserLocaleContextHolder.getLocale()));
                item.setOldValue(revisionHours(item.getOldValue()));
                item.setNewValue(revisionHours(item.getNewValue()));
                item.setUnit("hour");
            }
        }
    }

    /**
     * 修订表允许原值为空，保留空值而不伪造0小时。
     */
    private String revisionHours(String minutes) {
        if (minutes == null || minutes.isBlank()) {
            return minutes;
        }
        return new BigDecimal(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP).toPlainString();
    }

    /**
     * 页签只接受确认单和分页参数，组织、人员授权由服务端重建。
     */
    private HrAttConfirmPageReqVo prepareDetailPage(HrAttConfirmDetailPageReqVo reqVo) {
        if (reqVo.getPageNum() == null || reqVo.getPageNum() < 1 || reqVo.getPageSize() == null
                || reqVo.getPageSize() < 1 || reqVo.getPageSize() > 200) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttConfirmPageReqVo permission = permissionParam(simpleUser);
        permission.setConfirmId(reqVo.getConfirmId());
        if (hrAttConfirmMapper.selectConfirm(reqVo.getConfirmId(), simpleUser.getOrgId()) == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        if (hrAttConfirmMapper.selectDetailHeader(permission) == null) {
            throw new ServiceException(BusinessCenterErrorCode.NO_PERMISSION_TO_VIEW_THIS_DOCUMENT);
        }
        return permission;
    }

    /**
     * 管理端可指定0号最新底稿或任一已发送版本，APP 不复用此入口。
     */
    @Transactional(readOnly = true)
    public BaseResult<HrAttConfirmSnapshotRespVo> adminSnapshot(HrAttConfirmSnapshotQueryReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttConfirmEmployee employee = hrAttConfirmMapper.selectEmployee(reqVo.getConfirmEmployeeId(),
                simpleUser.getOrgId(), permissionParam(simpleUser));
        if (employee == null) {
            if (hrAttConfirmMapper.selectLinkEmployee(reqVo.getConfirmEmployeeId(), simpleUser.getOrgId()) != null) {
                throw new ServiceException(BusinessCenterErrorCode.NO_PERMISSION_TO_VIEW_THIS_DOCUMENT);
            }
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttConfirmSnapshot snapshot;
        if (reqVo.getSendTimes() != null) {
            if (reqVo.getSendTimes() < 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
            }
            snapshot = hrAttConfirmMapper.selectSnapshot(employee.getId(), reqVo.getSendTimes(), simpleUser.getOrgId());
        } else if (JHLongUtil.isNotNullOrZero(employee.getCurrentSnapshotId())) {
            snapshot = hrAttConfirmMapper.selectSnapshotById(employee.getCurrentSnapshotId(), simpleUser.getOrgId());
        } else {
            snapshot = hrAttConfirmMapper.selectSnapshot(employee.getId(), 0, simpleUser.getOrgId());
        }
        if (snapshot == null || !Objects.equals(snapshot.getConfirmEmployeeId(), employee.getId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttConfirmSnapshotRespVo result = toSnapshotResponse(snapshot,
                hrAttConfirmMapper.selectSnapshotDays(snapshot.getId(), simpleUser.getOrgId()));
        result.setLeaveTypes(toLeaveResponses(hrAttConfirmMapper.selectSnapshotLeaves(snapshot.getId(), simpleUser.getOrgId())));
        HrAttConfirm confirm = hrAttConfirmMapper.selectConfirm(employee.getConfirmId(), simpleUser.getOrgId());
        result.setConfirmName(confirm == null ? null : confirm.getConfirmName());
        return BaseResult.ofSuccess(result);
    }

    /**
     * 从当前稳定人员日结果刷新指定人员尚未发送的底稿，保留历史发送快照。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> refreshDraft(HrAttConfirmEmployeeReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttConfirmEmployee employee = hrAttConfirmMapper.selectEmployeeForUpdate(reqVo.getConfirmEmployeeId(),
                simpleUser.getOrgId(), permissionParam(simpleUser));
        if (employee == null || Objects.equals(employee.getSendStatus(), SEND_STATUS_SENT)) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        HrAttConfirm confirm = hrAttConfirmMapper.selectConfirm(employee.getConfirmId(), simpleUser.getOrgId());
        List<HrAttConfirmDaySourceDto> days = loadDaySources(simpleUser.getOrgId(),
                employee.getUserId(), employee.getStatMonth(), createPermissionParam(simpleUser));
        if (confirm == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttConfirmSnapshot oldDraft = hrAttConfirmMapper.selectSnapshot(employee.getId(), 0, simpleUser.getOrgId());
        if (oldDraft != null) {
            hrAttConfirmMapper.deleteDraftLeaves(oldDraft.getId(), simpleUser.getOrgId());
            hrAttConfirmMapper.deleteDraftDays(oldDraft.getId(), simpleUser.getOrgId());
            hrAttConfirmMapper.deleteDraft(employee.getId(), simpleUser.getOrgId());
        }
        HrAttConfirmSnapshot snapshot = buildSnapshot(confirm, employee, days, simpleUser);
        hrAttConfirmMapper.insertSnapshot(snapshot);
        insertLeaveFacts(snapshot, simpleUser);
        for (HrAttConfirmDaySourceDto day : days) {
            hrAttConfirmMapper.insertSnapshotDay(buildSnapshotDay(snapshot.getId(), day, simpleUser));
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 查询员工本人已发送或已撤回的确认单，不向员工暴露未发送底稿。
     */
    public BaseResult<Page<HrAttConfirmAppPageRespVo>> appPage(Long pageNum, Long pageSize) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (pageNum == null || pageNum < 1 || pageSize == null || pageSize < 1 || pageSize > 200) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        Page<HrAttConfirmAppPageRespVo> page = new Page<>(pageNum, pageSize);
        return BaseResult.ofSuccess(hrAttConfirmMapper.selectAppPage(page, simpleUser.getOrgId(), simpleUser.getUserId()));
    }

    /**
     * 按员工端页面组装本人当前发送版本；不依赖管理端员工档案权限。
     */
    public BaseResult<HrAttConfirmAppDetailRespVo> appDetail(HrAttConfirmEmployeeReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttConfirmEmployee employee = hrAttConfirmMapper.selectAppEmployee(reqVo.getConfirmEmployeeId(),
                simpleUser.getOrgId(), simpleUser.getUserId());
        if (employee == null || !Objects.equals(employee.getUserId(), simpleUser.getUserId())
                || !Objects.equals(employee.getSendStatus(), SEND_STATUS_SENT)
                || !JHLongUtil.isNotNullOrZero(employee.getCurrentSnapshotId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttConfirmSnapshot snapshot = hrAttConfirmMapper.selectSnapshotById(employee.getCurrentSnapshotId(), simpleUser.getOrgId());
        if (snapshot == null || !Objects.equals(snapshot.getConfirmEmployeeId(), employee.getId())
                || !Objects.equals(snapshot.getConfirmId(), employee.getConfirmId())
                || !Objects.equals(snapshot.getUserId(), simpleUser.getUserId())
                || !Objects.equals(snapshot.getSendTimes(), employee.getSendTimes())
                || value(snapshot.getSendTimes()) <= 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttConfirm confirm = hrAttConfirmMapper.selectConfirm(employee.getConfirmId(), simpleUser.getOrgId());
        if (confirm == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttConfirmAppDetailRespVo result = new HrAttConfirmAppDetailRespVo();
        BeanUtils.copyProperties(toSnapshotResponse(snapshot,
                hrAttConfirmMapper.selectSnapshotDays(snapshot.getId(), simpleUser.getOrgId())), result);
        result.setLeaveTypes(toLeaveResponses(hrAttConfirmMapper.selectSnapshotLeaves(snapshot.getId(), simpleUser.getOrgId())));
        result.setConfirmId(confirm.getId());
        result.setExpectedSnapshotId(snapshot.getId());
        result.setExpectedSendTimes(snapshot.getSendTimes());
        result.setConfirmName(confirm.getConfirmName());
        result.setSendStatus(employee.getSendStatus());
        result.setSendStatusName(messageSource.getMessage("hr.att.confirm.send.status." + employee.getSendStatus(),
                null, "", UserLocaleContextHolder.getLocale()));
        result.setConfirmStatus(employee.getConfirmStatus());
        result.setConfirmStatusName(messageSource.getMessage("hr.att.confirm.confirm.status." + employee.getConfirmStatus(),
                null, "", UserLocaleContextHolder.getLocale()));
        result.setSendTime(employee.getSendTime());
        result.setConfirmTime(employee.getConfirmTime());
        result.setAutoWithdrawStatus(employee.getAutoWithdrawStatus());
        result.setCanConfirm(Objects.equals(employee.getSendStatus(), SEND_STATUS_SENT)
                && Objects.equals(employee.getConfirmStatus(), CONFIRM_STATUS_UNCONFIRMED)
                && Objects.equals(employee.getAutoWithdrawStatus(), 1));
        result.setSignatureFlag(employee.getSignatureFlag());
        result.setSignatureDescription(messageSource.getMessage("hr.att.confirm.app.signature.description",
                null, UserLocaleContextHolder.getLocale()));
        // 仅待员工点击确认时检查当前签名；已确认或撤回版本不读取最新签名冒充历史证据。
        if (result.getCanConfirm() && Objects.equals(employee.getSignatureFlag(), 1)) {
            SysUserElectronicSignVo signature = sysUserService.getElectronicSignVos(List.of(simpleUser.getUserId())).stream()
                    .filter(item -> Objects.equals(item.getUserId(), simpleUser.getUserId())
                            && JHLongUtil.isNotNullOrZero(item.getElectronicSignature())
                            && item.getElectronicSignaturePath() != null
                            && !item.getElectronicSignaturePath().isBlank())
                    .findFirst().orElse(null);
            result.setSignatureReady(signature != null);
            result.setSignaturePath(signature == null ? null : signature.getElectronicSignaturePath());
        } else if (Objects.equals(employee.getConfirmStatus(), CONFIRM_STATUS_CONFIRMED)) {
            // 已确认（含确认后撤回）只展示同一发送快照凭证的签名，不读取账号当前签名。
            HrAttConfirmCertRespVo cert = hrAttConfirmMapper.selectCert(employee.getId(), employee.getSendTimes(), simpleUser.getOrgId());
            if (cert != null && Objects.equals(cert.getSnapshotId(), snapshot.getId())) {
                result.setSignaturePath(certificateEvidence(cert, snapshot, simpleUser).getSignaturePath());
            }
        }
        return BaseResult.ofSuccess(result);
    }

    /**
     * 预览与发送共用已有事实汇总，缺失数据不阻断，不写正式考勤表。
     */
    public HrAttConfirmSnapshotRespVo previewSnapshot(HrAttConfirmCreateReqVo request,
                                                      HrAttConfirmEmployee candidate,
                                                      List<HrAttConfirmDaySourceDto> days,
                                                      HrAttConfirmRevisionSessionDto revision) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttConfirm confirm = new HrAttConfirm();
        confirm.setStatMonth(request.getStatMonth());
        HrAttConfirmSnapshot summary = buildSnapshot(confirm, candidate, days, simpleUser);
        summary.setLeaveApplyCount(summary.getLeaveApplyCount()
                + hrAttConfirmRevisionService.addedOccurrenceCount(candidate.getEmployeeId(), revision, "leave_minutes"));
        summary.setOutApplyCount(summary.getOutApplyCount()
                + hrAttConfirmRevisionService.addedOccurrenceCount(candidate.getEmployeeId(), revision, "out_minutes"));
        List<HrAttConfirmSnapshotDay> detail = days.stream()
                .map(day -> buildSnapshotDay(null, day, simpleUser)).toList();
        HrAttConfirmSnapshotRespVo response = toSnapshotResponse(summary, detail);
        // 个人预览直接重算当前修订后的平均小时，不经过整数平均分钟截断。
        response.setAverageWorkHours(summary.getActualAttendDays() == 0 ? BigDecimal.ZERO.setScale(2)
                : BigDecimal.valueOf(summary.getAttendMinutes()).divide(
                        BigDecimal.valueOf(summary.getActualAttendDays() * 60L), 2, RoundingMode.HALF_UP));
        response.setSnapshotId(null);
        response.setConfirmName(request.getConfirmName());
        String monthStart = request.getStatMonth() + "-01";
        String monthEnd = YearMonth.parse(request.getStatMonth()).plusMonths(1).atDay(1).toString();
        List<HrAttConfirmLeaveFactDto> leaveFacts = hrAttConfirmMapper.selectLeaveFacts(request.getOrgId(),
                candidate.getUserId(), monthStart, monthEnd);
        response.setLeaveTypes(toLeaveResponses(leaveFacts));
        // 预览次数补计后同步展示哈希，与最终修订底稿使用同一展示内容。
        summary.setHashVersion(2);
        response.setContentHash(contentHashService.hash(summary, detail, leaveFacts));
        return response;
    }

    /**
     * 按名称或月份查询本人已发送的待确认记录及有效凭证，隐藏撤回版本。
     */
    public BaseResult<Page<HrAttConfirmCertRespVo>> myCerts(HrAttConfirmMyPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Integer pageNum = reqVo.getPageNum();
        Integer pageSize = reqVo.getPageSize();
        if (pageNum == null || pageNum < 1 || pageSize == null || pageSize < 1 || pageSize > 200) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        Page<HrAttConfirmCertRespVo> page = new Page<>(pageNum, pageSize);
        return BaseResult.ofSuccess(hrAttConfirmMapper.selectMyCerts(page, simpleUser.getOrgId(),
                simpleUser.getUserId(), reqVo.getKeyword()));
    }

    /**
     * 管理端凭证分页与列表使用相同的员工档案权限。
     */
    public BaseResult<Page<HrAttConfirmCertRespVo>> adminCerts(HrAttConfirmPageReqVo reqVo) {
        preparePageReq(reqVo);
        Page<HrAttConfirmCertRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(hrAttConfirmMapper.selectAdminCerts(page, reqVo));
    }

    /**
     * 管理端凭证详情固定读取凭证引用的发送快照，不能切换到当前底稿。
     */
    public BaseResult<HrAttConfirmCertDetailRespVo> adminCertDetail(Long certId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttConfirmPageReqVo paramVo = permissionParam(user);
        HrAttConfirmCertRespVo cert = hrAttConfirmMapper.selectAdminCert(certId, paramVo);
        if (cert == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttConfirmSnapshot snapshot = hrAttConfirmMapper.selectSnapshotById(cert.getSnapshotId(), user.getOrgId());
        if (snapshot == null || !Objects.equals(snapshot.getConfirmEmployeeId(), cert.getConfirmEmployeeId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        // 凭证只在确认后生成，撤回不清除确认事实，重发也不改变旧凭证的版本状态和时间。
        cert.setSendStatus(Objects.equals(cert.getCertStatus(), 2) ? SEND_STATUS_WITHDRAWN : SEND_STATUS_SENT);
        cert.setConfirmStatus(CONFIRM_STATUS_CONFIRMED);
        cert.setSendTime(snapshot.getCreateTime());
        if (Objects.equals(cert.getCertStatus(), 2) && Objects.equals(cert.getInvalidReason(),
                String.valueOf(HrErrorCode.HR_ATT_CONFIRM_PREVIEW_CHANGED.getCode()))) {
            cert.setInvalidReason(formalChangeReason());
        }
        if (cert.getPlanAutoConfirmTime() == null) {
            HrAttConfirmEmployee employee = hrAttConfirmMapper.selectEmployee(cert.getConfirmEmployeeId(), user.getOrgId(), paramVo);
            // 未留存计划时间时，只允许从仍对应同一快照的人员行补充，不能套用重发后的时间。
            if (employee != null && Objects.equals(employee.getCurrentSnapshotId(), snapshot.getId())) {
                cert.setPlanAutoConfirmTime(employee.getPlanAutoConfirmTime());
            }
        }
        cert.setProfilePhoto(JHLongUtil.isNotNullOrZero(snapshot.getUserId())
                ? sysAccountService.getAvatarMapByUserIds(List.of(snapshot.getUserId())).getOrDefault(snapshot.getUserId(), "") : "");
        HrAttConfirmCertDetailRespVo result = new HrAttConfirmCertDetailRespVo();
        result.setCert(cert);
        HrAttConfirmSnapshotRespVo detail = toSnapshotResponse(snapshot, certificateDays(snapshot));
        detail.setLeaveTypes(toLeaveResponses(hrAttConfirmMapper.selectSnapshotLeaves(snapshot.getId(), user.getOrgId())));
        result.setSnapshot(detail);
        List<HrAttConfirmRevisionRespVo> revisions = hrAttConfirmMapper.selectSnapshotRevisions(snapshot.getId(), user.getOrgId());
        formatRevisions(revisions);
        HrAttConfirmRevisionSummaryRespVo revisionSummary = new HrAttConfirmRevisionSummaryRespVo();
        revisionSummary.setRevisionCount(revisions.size());
        revisionSummary.setItems(revisions);
        revisionSummary.setRevisionReasons(revisions.stream().map(HrAttConfirmRevisionRespVo::getRevisionReason)
                .filter(reason -> reason != null && !reason.isBlank()).distinct().toList());
        result.setRevisionSummary(revisionSummary);
        result.setEvidence(certificateEvidence(cert, snapshot, user));
        return BaseResult.ofSuccess(result);
    }

    /**
     * 凭证详情和PDF共用逐日展示：优先快照，旧空班次仅从未变化的原导入来源补充。
     *
     * @param snapshot 已通过凭证权限校验的发送快照
     * @return 逐日展示副本，不更新快照、哈希或正式考勤
     */
    public List<HrAttConfirmSnapshotDay> certificateDays(HrAttConfirmSnapshot snapshot) {
        List<HrAttConfirmSnapshotDay> days = hrAttConfirmMapper.selectSnapshotDays(snapshot.getId(), snapshot.getOrgId());
        if (days.stream().noneMatch(day -> Objects.equals(day.getSource(), 2)
                && (day.getShiftName() == null || day.getShiftName().isBlank()))) {
            return days;
        }
        Map<Date, String> importedShifts = new LinkedHashMap<>();
        for (HrAttConfirmSnapshotDay imported : hrAttConfirmMapper.selectImportedSnapshotShifts(snapshot.getId(), snapshot.getOrgId())) {
            // 最新成功行未提供班次时保留空，不能回退到同批更早行的班次。
            if (!importedShifts.containsKey(imported.getBizDate())) {
                importedShifts.put(imported.getBizDate(), imported.getShiftName());
            }
        }
        for (HrAttConfirmSnapshotDay day : days) {
            if (Objects.equals(day.getSource(), 2) && (day.getShiftName() == null || day.getShiftName().isBlank())) {
                day.setShiftName(importedShifts.get(day.getBizDate()));
            }
        }
        return days;
    }

    /**
     * 按确认事实生成声明，仅解析凭证留存的签名引用，禁止取员工当前签名。
     */
    public HrAttConfirmEvidenceRespVo certificateEvidence(HrAttConfirmCertRespVo cert,
                                                   HrAttConfirmSnapshot snapshot, SimpleUserInfo user) {
        boolean automatic = Objects.equals(cert.getConfirmType(), 2);
        boolean signed = !automatic && Objects.equals(cert.getSignatureFlag(), 1);
        HrAttConfirmEvidenceRespVo result = new HrAttConfirmEvidenceRespVo();
        result.setDeclaration(messageSource.getMessage("hr.att.confirm.evidence.declaration."
                + (automatic ? "automatic" : "employee"), null, UserLocaleContextHolder.getLocale()));
        result.setSignatureDescription(messageSource.getMessage("hr.att.confirm.evidence.signature."
                + (automatic ? "automatic" : signed ? "used" : "unused"), null, UserLocaleContextHolder.getLocale()));
        result.setSignatureFlag(signed ? 1 : 0);
        result.setSignatureVersion(signed ? cert.getSignatureVersion() : null);
        result.setSnapshotContentHash(snapshot.getContentHash());
        result.setSnapshotEvidenceHash(snapshot.getEvidenceHash());
        if (signed && cert.getSignaturePath() != null) {
            result.setSignaturePath(cert.getSignaturePath());
            result.setSignatureFileMd5(cert.getSignatureMd5());
            return result;
        }
        if (signed && cert.getSignatureVersion() != null && cert.getSignatureVersion().matches("[1-9][0-9]{0,18}")) {
            // 签名允许跨组织复用，归属以已鉴权发送快照的用户为准，仍核对租户及签名类型。
            Long relatedId;
            try {
                relatedId = Long.valueOf(cert.getSignatureVersion());
            } catch (NumberFormatException exception) {
                return result;
            }
            SysFileRelated file = fileRelatedSearchService.getFileRelatedIdMap(List.of(relatedId)).get(relatedId);
            SysAccount account = JHLongUtil.isNotNullOrZero(snapshot.getUserId())
                    ? sysAccountService.getAccountByUserId(snapshot.getUserId()) : null;
            if (file != null && account != null
                    && Objects.equals(file.getObjId(), account.getAccountId())
                    && Objects.equals(file.getTenantId(), user.getTenantId())
                    && Objects.equals(file.getObjType(), FileObjTypeEnum.USER_ELECTRONIC_SIGNATURE.getObjType())) {
                cert.setSignatureSavedTime(file.getCreateTime());
                result.setSignaturePath(file.getFilePath());
                result.setSignatureFileMd5(file.getMd5Code());
            }
        }
        return result;
    }

    /**
     * 预览、底稿、内容比对共用事实读取；原生班次读冻结版本，导入班次保留成功来源行原文，不读当前班次。
     *
     * @param orgId 组织ID
     * @param userId 员工关联用户ID
     * @param statMonth 统计月份
     * @param paramVo 考勤确认请求及权限条件
     * @return 正式日结果与申请统计合并后的明细
     */
    public List<HrAttConfirmDaySourceDto> loadDaySources(Long orgId, Long userId, String statMonth,
                                                         HrAttConfirmCreateReqVo paramVo) {
        List<HrAttConfirmDaySourceDto> days = hrAttConfirmMapper.selectDaySources(orgId, userId, statMonth, paramVo);
        Map<String, Integer> travelDays = travelHalfDaysByDate(orgId, userId, statMonth);
        days = monthSourceService.merge(orgId, userId, statMonth, days, travelDays);
        enrichDaySources(orgId, days, Map.of(userId, travelDays));
        return days;
    }

    /** 授权候选用户每批最多200人，一次预取六类事实，再批量补充来源班次。 */
    public HrAttConfirmMonthDataDto loadMonthData(Long orgId, List<Long> userIds, String statMonth) {
        HrAttConfirmMonthDataDto result = new HrAttConfirmMonthDataDto();
        if (userIds.isEmpty()) {
            return result;
        }
        if (userIds.size() > 200) {
            throw new IllegalArgumentException("Attendance source batch exceeds 200 users");
        }
        String from = statMonth + "-01";
        String to = YearMonth.parse(statMonth).plusMonths(1).atDay(1).toString();
        Map<Long, List<HrAttConfirmDaySourceDto>> raw = hrAttConfirmMapper.selectBatchDaySources(orgId, userIds, statMonth)
                .stream().collect(Collectors.groupingBy(HrAttConfirmDaySourceDto::getUserId));
        Map<Long, List<HrAttConfirmDaySourceDto>> leaves = hrAttConfirmMapper.selectBatchLeaveDayMinutes(orgId, userIds, from, to)
                .stream().collect(Collectors.groupingBy(HrAttConfirmDaySourceDto::getUserId));
        Map<Long, List<HrAttConfirmApplicationSourceDto>> applications = hrAttConfirmMapper.selectBatchApplicationSources(orgId, userIds, from, to)
                .stream().collect(Collectors.groupingBy(HrAttConfirmApplicationSourceDto::getUserId));
        hrAttConfirmMapper.selectBatchTravelSegments(orgId, userIds, from, to).forEach(item ->
                result.getTravels().computeIfAbsent(item.getUserId(), key -> new ArrayList<>()).add(item));
        hrAttConfirmMapper.selectBatchLeaveFacts(orgId, userIds, from, to).forEach(item ->
                result.getLeaves().computeIfAbsent(item.getUserId(), key -> new ArrayList<>()).add(item));
        hrAttConfirmMapper.selectBatchApplyFacts(orgId, userIds, from, to).forEach(item -> result.getFacts().put(item.getUserId(), item));
        Map<Long, Map<String, Integer>> travelDays = new LinkedHashMap<>();
        List<HrAttConfirmDaySourceDto> allDays = new ArrayList<>();
        for (Long userId : userIds) {
            Map<String, Integer> halves = travelHalfDaysByDate(result.getTravels().getOrDefault(userId, List.of()), statMonth);
            travelDays.put(userId, halves);
            List<HrAttConfirmDaySourceDto> days = monthSourceService.merge(orgId, userId, statMonth,
                    raw.getOrDefault(userId, List.of()), halves, leaves.getOrDefault(userId, List.of()),
                    applications.getOrDefault(userId, List.of()));
            result.getDays().put(userId, days);
            allDays.addAll(days);
        }
        result.setSourceQueryCount(6 + enrichDaySources(orgId, allDays, travelDays));
        return result;
    }

    /** 同一批人员共用来源原文和班次查询；返回实际展示查询次数。 */
    private int enrichDaySources(Long orgId, List<HrAttConfirmDaySourceDto> days,
                                  Map<Long, Map<String, Integer>> travelDaysByUser) {
        // 1. 批量读取钉钉导入原文和原生班次版本。
        Map<Long, JSONObject> importedStatistics = importedDisplayService.dailyStatistics(orgId, days.stream()
                .filter(day -> HrAttSourceEnum.DING_TALK.getCode().equals(day.getSource()))
                .map(HrAttConfirmDaySourceDto::getDayResultId)
                .filter(JHLongUtil::isNotNullOrZero).distinct().toList());
        // 展示仅需班次名称，不要求组版本及班次子表齐全；缺失名称按空值展示。
        List<Long> shiftIds = days.stream().map(HrAttConfirmDaySourceDto::getShiftVersionId)
                .filter(JHLongUtil::isNotNullOrZero).distinct().toList();
        Map<Long, HrAttShift> actualShifts = new LinkedHashMap<>();
        if (!shiftIds.isEmpty()) {
            shiftMapper.selectByVersionIds(orgId, shiftIds).forEach(shift -> actualShifts.put(shift.getShiftVersionId(), shift));
        }
        // 2. 按来源补充班次展示，申请事实行只保留申请统计。
        for (HrAttConfirmDaySourceDto day : days) {
            if (day.getPunchNodesJson() != null) {
                List<JSONObject> nodes = JSON.parseArray(day.getPunchNodesJson(), JSONObject.class);
                nodes.sort(Comparator.comparing(node -> String.valueOf(node.getString("scheduled"))
                        + node.getInteger("direction") + node.getInteger("scene") + node.getString("actual")));
                day.setPunchNodesJson(JSON.toJSONString(nodes));
            }
            day.setTravelHalfDays(travelDaysByUser.getOrDefault(day.getUserId(), Map.of())
                    .getOrDefault(HrAttConfirmExportFormat.format(day.getBizDate(), "yyyy-MM-dd"), 0));
            if (HrAttSourceEnum.DING_TALK.getCode().equals(day.getSource())
                    && JHLongUtil.isNotNullOrZero(day.getDayResultId())) {
                JSONObject imported = importedStatistics.get(day.getDayResultId());
                String shiftText = imported == null ? null : imported.getString("shiftText");
                day.setShiftName(shiftText == null || shiftText.isBlank() ? null : shiftText);
                continue;
            }
            if (!HrAttSourceEnum.NATIVE.getCode().equals(day.getSource())) {
                // 仅有申请的日行没有正式日结果，保留申请统计和空班次。
                continue;
            }
            HrAttShift actualShift = actualShifts.get(day.getShiftVersionId());
            day.setShiftName(actualShift == null ? null : actualShift.getShiftName());
            // 节假日直接保留人员日冻结名称，不依赖完整组配置或读取当前日历。
            // SQL以本地时间字符串保留跨日时间；所有有效节点均留存，禁止只取前三组打卡。
            if (day.getPunchNodesJson() == null) {
                day.setPunchNodesJson("[]");
            }
            List<String> planned = new ArrayList<>();
            for (JSONObject node : JSON.parseArray(day.getPunchNodesJson(), JSONObject.class)) {
                String shiftTime = node.getString("shiftScheduled");
                if (shiftTime != null && !planned.contains(shiftTime)) {
                    planned.add(shiftTime);
                }
            }
            planned.sort(String::compareTo);
            day.setShiftScheduledText(String.join(" / ", planned));
        }
        boolean imported = days.stream().anyMatch(day -> HrAttSourceEnum.DING_TALK.getCode().equals(day.getSource())
                && JHLongUtil.isNotNullOrZero(day.getDayResultId()));
        return (imported ? 1 : 0) + (shiftIds.isEmpty() ? 0 : 1);
    }

    /**
     * 发送单个人员确认内容。底稿复制为不可覆盖的新发送快照。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> send(HrAttConfirmActionReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttConfirmPageReqVo paramVo = permissionParam(simpleUser);
        HrAttConfirmEmployee employee = hrAttConfirmMapper.selectEmployeeForUpdate(reqVo.getConfirmEmployeeId(), simpleUser.getOrgId(), paramVo);
        if (employee == null || employee.getSendStatus() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        // 旧失败清单只能重试仍未发送的人员，不能重新下发他人后来撤回的版本。
        if (Boolean.TRUE.equals(reqVo.getRetryFailedOnly()) && !Objects.equals(employee.getSendStatus(), SEND_STATUS_UNSENT)) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_VERSION_CHANGED);
        }
        if (Objects.equals(employee.getSendStatus(), SEND_STATUS_SENT)) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_ALREADY_SENT);
        }
        HrAttConfirmSnapshot draft = hrAttConfirmMapper.selectSnapshot(employee.getId(), 0, simpleUser.getOrgId());
        if (draft == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        if (employee.getScheduleId() != null) {
            scheduleInfoService.deleteAttendanceConfirmScheduleInfo(employee.getScheduleId(), simpleUser.getOrgId());
        }
        // 人员行锁内关闭旧版本变化，旧失败不能在重发后继续锁定新快照。
        hrAttConfirmMapper.closeSnapshotChanges(employee.getId(), employee.getCurrentSnapshotId(), simpleUser.getOrgId());
        int sendTimes = employee.getSendTimes() + 1;
        timeService.resolveForSend(employee, new Date());
        HrAttConfirmSnapshot sent = copySnapshot(draft, sendTimes, simpleUser);
        sent.setPlanAutoConfirmTime(employee.getPlanAutoConfirmTime());
        // 发送快照创建时刻与人员发送时间共用同一值，防止跨秒导致凭证和结果不一致。
        sent.setCreateTime(employee.getSendTime());
        hrAttConfirmMapper.insertSnapshot(sent);
        for (HrAttConfirmLeaveFactDto fact : hrAttConfirmMapper.selectSnapshotLeaves(draft.getId(), simpleUser.getOrgId())) {
            hrAttConfirmMapper.insertSnapshotLeave(IdWorker.getId(), sent.getId(), fact,
                    simpleUser.getOrgId(), simpleUser.getTenantId());
        }
        for (HrAttConfirmSnapshotDay sourceDay : hrAttConfirmMapper.selectSnapshotDays(draft.getId(), simpleUser.getOrgId())) {
            HrAttConfirmSnapshotDay targetDay = new HrAttConfirmSnapshotDay();
            BeanUtils.copyProperties(sourceDay, targetDay);
            targetDay.setId(IdWorker.getId());
            targetDay.setSnapshotId(sent.getId());
            targetDay.setCreateTime(null);
            hrAttConfirmMapper.insertSnapshotDay(targetDay);
        }
        // 以本次发送时间计算计划时间；重试和重发不会沿用旧版本的绝对时间。
        if (hrAttConfirmMapper.updateEmployeeSend(employee.getId(), simpleUser.getOrgId(),
                simpleUser.getUserId(), sent.getId(), sendTimes, employee.getSendTime(),
                employee.getPlanAutoConfirmTime(), employee.getScheduleTime()) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        // 使用本次新快照发送提醒，确保消息成功或失败状态回写到新版本。
        employee.setCurrentSnapshotId(sent.getId());
        employee.setSendBy(simpleUser.getUserId());
        attConfirmMessageService.enqueue(employee);
        return BaseResult.ofSuccess();
    }

    /**
     * 校验页面查看的发送版本；缺少版本也拒绝，不能默认为操作最新版本。
     */
    private void requireExpectedVersion(HrAttConfirmEmployee employee, Long expectedSnapshotId, Integer expectedSendTimes) {
        if (!JHLongUtil.isNotNullOrZero(expectedSnapshotId) || expectedSendTimes == null || expectedSendTimes <= 0
                || !Objects.equals(employee.getCurrentSnapshotId(), expectedSnapshotId)
                || !Objects.equals(employee.getSendTimes(), expectedSendTimes)) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_VERSION_CHANGED);
        }
    }

    /**
     * 管理员手工撤回页面查看的发送版本，锁定人员行并执行版本条件更新。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> withdraw(HrAttConfirmActionReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttConfirmEmployee employee = hrAttConfirmMapper.selectEmployeeForUpdate(reqVo.getConfirmEmployeeId(),
                simpleUser.getOrgId(), permissionParam(simpleUser));
        if (employee == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        requireExpectedVersion(employee, reqVo.getExpectedSnapshotId(), reqVo.getExpectedSendTimes());
        if (reqVo.getReason() == null || reqVo.getReason().trim().isEmpty()) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
        if (hrAttConfirmMapper.updateEmployeeWithdraw(employee.getId(), simpleUser.getOrgId(),
                simpleUser.getUserId(), reqVo.getReason().trim(), reqVo.getExpectedSnapshotId(), reqVo.getExpectedSendTimes()) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_VERSION_CHANGED);
        }
        // 人员状态、凭证失效和审计来源始终绑定同一目标快照，不能按人员ID失效其他版本。
        hrAttConfirmMapper.invalidateCert(employee.getId(), reqVo.getExpectedSnapshotId(), simpleUser.getOrgId(),
                reqVo.getReason().trim(), simpleUser.getUserId());
        hrAttConfirmMapper.freezeInvalidSource(reqVo.getExpectedSnapshotId(), simpleUser.getOrgId(), 1,
                simpleUser.getRealName() + "（" + simpleUser.getUserId() + "）");
        hrAttConfirmMapper.closeSnapshotChanges(employee.getId(), reqVo.getExpectedSnapshotId(), simpleUser.getOrgId());
        hrAttConfirmMapper.cancelEmployeeMessages(employee.getId(), simpleUser.getOrgId());
        return BaseResult.ofSuccess();
    }

    /**
     * 管理员提醒当前已发送且未确认的可见人员。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> remind(HrAttConfirmActionReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttConfirmEmployee employee = hrAttConfirmMapper.selectEmployeeForUpdate(reqVo.getConfirmEmployeeId(),
                simpleUser.getOrgId(), permissionParam(simpleUser));
        if (employee == null || employee.getCurrentSnapshotId() == null
                || hrAttConfirmMapper.updateRemindPending(employee.getId(), simpleUser.getOrgId(),
                employee.getCurrentSnapshotId()) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        // 事务内只写待发任务，提交后分渠道投递。
        attConfirmMessageService.enqueue(employee);
        return BaseResult.ofSuccess();
    }

    /**
     * APP 员工确认本人已查看的发送版本；与重发、撤回和自动确认共用人员行锁。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> employeeConfirm(HrAttConfirmEmployeeReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        // 必须由真实登录账号确认，检查他人账号的数据权限不能用于代签。
        userSignatureService.requireSelfAccount();
        HrAttConfirmEmployee employee = hrAttConfirmMapper.selectAppEmployeeForUpdate(reqVo.getConfirmEmployeeId(),
                simpleUser.getOrgId(), simpleUser.getUserId());
        if (employee == null || !Objects.equals(employee.getUserId(), simpleUser.getUserId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        // 必须先校验页面版本，再处理同版本幂等，避免旧页面误报新版确认成功。
        requireExpectedVersion(employee, reqVo.getExpectedSnapshotId(), reqVo.getExpectedSendTimes());
        HrAttConfirmSnapshot snapshot = hrAttConfirmMapper.selectSnapshotById(reqVo.getExpectedSnapshotId(), simpleUser.getOrgId());
        if (snapshot == null || !Objects.equals(snapshot.getConfirmEmployeeId(), employee.getId())
                || !Objects.equals(snapshot.getConfirmId(), employee.getConfirmId())
                || !Objects.equals(snapshot.getUserId(), simpleUser.getUserId())
                || !Objects.equals(snapshot.getSendTimes(), reqVo.getExpectedSendTimes())) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_VERSION_CHANGED);
        }
        if (Objects.equals(employee.getSendStatus(), SEND_STATUS_SENT)
                && Objects.equals(employee.getConfirmStatus(), CONFIRM_STATUS_CONFIRMED)
                && Objects.equals(employee.getAutoWithdrawStatus(), 1)) {
            HrAttConfirmCertRespVo cert = hrAttConfirmMapper.selectCert(employee.getId(), snapshot.getSendTimes(), simpleUser.getOrgId());
            if (cert != null && Objects.equals(cert.getSnapshotId(), snapshot.getId()) && Objects.equals(cert.getCertStatus(), 1)) {
                return BaseResult.ofSuccess();
            }
        }
        if (!Objects.equals(employee.getSendStatus(), SEND_STATUS_SENT)
                || !Objects.equals(employee.getConfirmStatus(), CONFIRM_STATUS_UNCONFIRMED)
                || !Objects.equals(employee.getAutoWithdrawStatus(), 1)) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_VERSION_CHANGED);
        }
        String signatureVersion = null;
        if (Objects.equals(employee.getSignatureFlag(), 1)) {
            SysUserElectronicSignVo signature = sysUserService.getElectronicSignVos(List.of(simpleUser.getUserId()))
                    .stream().filter(item -> Objects.equals(item.getUserId(), simpleUser.getUserId()))
                    .findFirst().orElse(null);
            if (signature == null || signature.getElectronicSignature() == null
                    || signature.getElectronicSignaturePath() == null
                    || signature.getElectronicSignaturePath().isBlank()) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_SIGNATURE_MISSING);
            }
            signatureVersion = signature.getElectronicSignature().toString();
        }
        if (hrAttConfirmMapper.updateEmployeeConfirm(employee.getId(), simpleUser.getOrgId(),
                simpleUser.getUserId(), CONFIRM_TYPE_EMPLOYEE, snapshot.getId(), snapshot.getSendTimes()) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_VERSION_CHANGED);
        }
        HrAttConfirmCert cert = new HrAttConfirmCert();
        cert.setId(IdWorker.getId());
        cert.setConfirmId(employee.getConfirmId());
        cert.setConfirmEmployeeId(employee.getId());
        cert.setSnapshotId(snapshot.getId());
        cert.setUserId(employee.getUserId());
        cert.setEmployeeId(employee.getEmployeeId());
        cert.setEmployeeNo(employee.getEmployeeNo());
        cert.setEmployeeName(employee.getEmployeeName());
        cert.setDeptId(employee.getDeptId());
        cert.setDeptName(employee.getDeptName());
        cert.setStatMonth(employee.getStatMonth());
        cert.setSendTimes(snapshot.getSendTimes());
        cert.setConfirmType(CONFIRM_TYPE_EMPLOYEE);
        cert.setSignatureFlag(employee.getSignatureFlag() == null ? 0 : employee.getSignatureFlag());
        cert.setSignatureVersion(signatureVersion);
        if (signatureVersion != null) {
            SysFileRelated signatureFile = fileRelatedSearchService.getFileRelatedIdMap(List.of(Long.valueOf(signatureVersion)))
                    .get(Long.valueOf(signatureVersion));
            if (signatureFile == null || !Objects.equals(signatureFile.getTenantId(), simpleUser.getTenantId())
                    || !Objects.equals(signatureFile.getObjType(), FileObjTypeEnum.USER_ELECTRONIC_SIGNATURE.getObjType())) {
                throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_SIGNATURE_MISSING);
            }
            userSignatureService.requireOwnedSignature(signatureFile);
            cert.setSignaturePath(signatureFile.getFilePath());
            cert.setSignatureMd5(signatureFile.getMd5Code());
            cert.setSignatureSavedTime(signatureFile.getCreateTime());
            // 独立保留凭证关联，员工更换签名删除账号旧关联后，文件清理任务也不能删掉历史图片。
            userSignatureService.retainCertificateSignature(cert.getId(), signatureFile);
        }
        // 提前点击确认也固化该发送版本的计划时间，撤回和重发后仍可追溯。
        cert.setPlanAutoConfirmTime(employee.getPlanAutoConfirmTime());
        cert.setOrgId(simpleUser.getOrgId());
        cert.setTenantId(simpleUser.getTenantId());
        cert.setCreateBy(simpleUser.getUserId());
        cert.setUpdateBy(simpleUser.getUserId());
        assignCertNumber(cert);
        if (hrAttConfirmMapper.insertCert(cert) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_VERSION_CHANGED);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 自动确认独立事务：锁当前发送版本并以条件更新防止重复生成凭证。
     */
    @Transactional(rollbackFor = Exception.class)
    public void autoConfirm(Long confirmEmployeeId, Long orgId) {
        HrAttConfirmEmployee employee = hrAttConfirmMapper.selectAutoEmployeeForUpdate(confirmEmployeeId, orgId);
        if (employee == null || !Objects.equals(employee.getSendStatus(), SEND_STATUS_SENT)
                || !Objects.equals(employee.getConfirmStatus(), CONFIRM_STATUS_UNCONFIRMED)
                || !Objects.equals(employee.getAutoWithdrawStatus(), 1)
                || !Objects.equals(employee.getAutoConfirmFlag(), 1)) {
            return;
        }
        HrAttConfirmSnapshot snapshot = hrAttConfirmMapper.selectSnapshotById(employee.getCurrentSnapshotId(), orgId);
        if (snapshot == null || !Objects.equals(snapshot.getConfirmEmployeeId(), employee.getId())
                || !Objects.equals(snapshot.getSendTimes(), employee.getSendTimes())) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        if (hrAttConfirmMapper.updateAutoConfirm(employee.getId(), orgId,
                employee.getSendTimes(), snapshot.getId()) != 1) {
            return;
        }
        HrAttConfirmCert cert = new HrAttConfirmCert();
        cert.setId(IdWorker.getId());
        cert.setConfirmId(employee.getConfirmId());
        cert.setConfirmEmployeeId(employee.getId());
        cert.setSnapshotId(snapshot.getId());
        cert.setUserId(employee.getUserId());
        cert.setEmployeeId(employee.getEmployeeId());
        cert.setEmployeeNo(employee.getEmployeeNo());
        cert.setEmployeeName(employee.getEmployeeName());
        cert.setDeptId(employee.getDeptId());
        cert.setDeptName(employee.getDeptName());
        cert.setStatMonth(employee.getStatMonth());
        cert.setSendTimes(snapshot.getSendTimes());
        cert.setConfirmType(2);
        cert.setSignatureFlag(0);
        cert.setPlanAutoConfirmTime(employee.getPlanAutoConfirmTime());
        cert.setOrgId(employee.getOrgId());
        cert.setTenantId(employee.getTenantId());
        assignCertNumber(cert);
        if (hrAttConfirmMapper.insertCert(cert) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_VERSION_CHANGED);
        }
    }

    /**
     * 基于当前正式日结果构建数值与打卡证据摘要，供自动撤回判定，不持久化。
     */
    public HrAttConfirmSnapshot currentSystemSnapshot(HrAttConfirmEmployee employee, Integer hashVersion) {
        SimpleUserInfo user = systemUser(employee);
        HrAttConfirm confirm = hrAttConfirmMapper.selectConfirm(employee.getConfirmId(), employee.getOrgId());
        List<HrAttConfirmDaySourceDto> days = loadDaySources(employee.getOrgId(),
                employee.getUserId(), employee.getStatMonth(), new HrAttConfirmCreateReqVo());
        if (confirm == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        return buildSnapshot(confirm, employee, days, user, hashVersion);
    }

    /**
     * 自动撤回事务内刷新系统底稿，不继承旧版人工修订。
     */
    public void refreshSystemDraft(HrAttConfirmEmployee employee) {
        SimpleUserInfo user = systemUser(employee);
        HrAttConfirm confirm = hrAttConfirmMapper.selectConfirm(employee.getConfirmId(), employee.getOrgId());
        List<HrAttConfirmDaySourceDto> days = loadDaySources(employee.getOrgId(),
                employee.getUserId(), employee.getStatMonth(), new HrAttConfirmCreateReqVo());
        if (confirm == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttConfirmSnapshot draft = hrAttConfirmMapper.selectSnapshot(employee.getId(), 0, employee.getOrgId());
        if (draft != null) {
            hrAttConfirmMapper.deleteDraftLeaves(draft.getId(), employee.getOrgId());
            hrAttConfirmMapper.deleteDraftDays(draft.getId(), employee.getOrgId());
            hrAttConfirmMapper.deleteDraft(employee.getId(), employee.getOrgId());
        }
        HrAttConfirmSnapshot next = buildSnapshot(confirm, employee, days, user);
        hrAttConfirmMapper.insertSnapshot(next);
        insertLeaveFacts(next, user);
        for (HrAttConfirmDaySourceDto day : days) {
            hrAttConfirmMapper.insertSnapshotDay(buildSnapshotDay(next.getId(), day, user));
        }
    }

    private SimpleUserInfo systemUser(HrAttConfirmEmployee employee) {
        SimpleUserInfo user = new SimpleUserInfo();
        user.setOrgId(employee.getOrgId());
        user.setTenantId(employee.getTenantId());
        return user;
    }

    /** 缺失日结果不阻断底稿生成；申请事实不冒充出勤资格，空集合按0汇总。 */
    private HrAttConfirmSnapshot buildSnapshot(HrAttConfirm confirm, HrAttConfirmEmployee employee,
                                               List<HrAttConfirmDaySourceDto> days, SimpleUserInfo user) {
        return buildSnapshot(confirm, employee, days, user, 2);
    }

    /** 按发送快照协议计算对照值，旧凭证不与v2摘要直接比较。 */
    private HrAttConfirmSnapshot buildSnapshot(HrAttConfirm confirm, HrAttConfirmEmployee employee,
                                               List<HrAttConfirmDaySourceDto> days, SimpleUserInfo user, Integer hashVersion) {
        HrAttConfirmSnapshot snapshot = new HrAttConfirmSnapshot();
        snapshot.setHashVersion(hashVersion == null ? 1 : hashVersion);
        snapshot.setId(IdWorker.getId());
        snapshot.setConfirmId(confirm.getId());
        snapshot.setConfirmEmployeeId(employee.getId());
        snapshot.setUserId(employee.getUserId());
        snapshot.setEmployeeId(employee.getEmployeeId());
        snapshot.setEmployeeNo(employee.getEmployeeNo());
        snapshot.setEmployeeName(employee.getEmployeeName());
        snapshot.setDeptId(employee.getDeptId());
        snapshot.setDeptName(employee.getDeptName());
        snapshot.setStatMonth(employee.getStatMonth());
        snapshot.setSendTimes(0);
        snapshot.setSnapshotType(SNAPSHOT_SYSTEM);
        snapshot.setExportEvidenceVersion(1);
        // 组织沿用MyBatis-Plus逻辑删除能力，避免手写条件与系统有效值不一致。
        SysOrganization organization = organizationMapper.selectById(user.getOrgId());
        snapshot.setOrgName(organization == null ? null : organization.getOrgName());
        snapshot.setConfirmName(confirm.getConfirmName());
        snapshot.setDataDeadline(confirm.getDataDeadline());
        int need = 0, actual = 0, attend = 0, rest = 0, punch = 0, normal = 0, abnormal = 0, fullLeave = 0, noNeed = 0;
        int late = 0, severeLate = 0, absentLate = 0, early = 0, missing = 0, out = 0, overtime = 0;
        Date updateTime = null;
        for (HrAttConfirmDaySourceDto day : days) {
            out += value(day.getOutMinutes());
            overtime += value(day.getOvertimeMinutes());
            if (day.getUpdateTime() != null && (updateTime == null || day.getUpdateTime().after(updateTime))) {
                updateTime = day.getUpdateTime();
            }
            if (Boolean.TRUE.equals(day.getApplicationFactOnly())) {
                continue;
            }
            // 使用日结果固化的应出勤标记，人员换组不会改变已算日期的归属。
            if (Objects.equals(day.getDueFlag(), 1)) {
                need++;
            }
            // 日状态6表示休息/节假日无需打卡，不计入正常或异常日数；原申请优先级不变。
            if (Objects.equals(day.getDayStatus(), HrAttDayStatusEnum.LEAVE.getCode())
                    || Objects.equals(day.getDayStatus(), HrAttDayStatusEnum.OUT.getCode())
                    || Objects.equals(day.getDayStatus(), HrAttDayStatusEnum.TRAVEL.getCode())) {
                fullLeave++;
            } else if (Objects.equals(day.getDayStatus(), HrAttDayStatusEnum.NORMAL.getCode())) {
                normal++;
            } else if (Objects.equals(day.getDayStatus(), HrAttDayStatusEnum.ABNORMAL.getCode())) {
                abnormal++;
            }
            // 与本人月统计一致：非应出勤的休息日、节假日均计入休息天数。
            boolean restDay = Objects.equals(day.getDueFlag(), 0)
                    && (Objects.equals(day.getDateType(), 2) || Objects.equals(day.getDateType(), 3));
            if (restDay) {
                rest++;
            }
            if (Objects.equals(day.getDueFlag(), 0) && !restDay) {
                noNeed++;
            }
            if (Objects.equals(day.getActualAttendanceFlag(), 1)) {
                actual++;
                attend += value(day.getAttendanceMinutes());
            }
            if (Objects.equals(day.getPunchFlag(), 1)) {
                punch++;
            }
            late += value(day.getLateCount());
            severeLate += value(day.getSevereLateCount());
            absentLate += value(day.getAbsentLateCount());
            early += value(day.getEarlyLeaveCount());
            missing += value(day.getMissingCount());
        }
        snapshot.setNeedAttendDays(need);
        snapshot.setActualAttendDays(actual);
        snapshot.setAvgWorkMinutes(actual == 0 ? 0 : (int) Math.round((double) attend / actual));
        snapshot.setAttendMinutes(attend);
        snapshot.setRestDays(rest);
        snapshot.setPunchDays(punch);
        snapshot.setNormalDays(normal);
        snapshot.setAbnormalDays(abnormal);
        snapshot.setFullLeaveDays(fullLeave);
        snapshot.setNoNeedDays(noNeed);
        snapshot.setLateCount(late);
        snapshot.setSevereLateCount(severeLate);
        snapshot.setAbsentLateCount(absentLate);
        snapshot.setEarlyLeaveCount(early);
        snapshot.setMissingCount(missing);
        String monthStart = employee.getStatMonth() + "-01";
        String monthEnd = YearMonth.parse(employee.getStatMonth()).plusMonths(1).atDay(1).toString();
        HrAttConfirmFactsDto facts = hrAttConfirmMapper.selectApplyFacts(user.getOrgId(), employee.getUserId(), monthStart, monthEnd);
        snapshot.setFieldPunchCount(hrAttConfirmMapper.selectFieldPunchCount(user.getOrgId(), employee.getUserId(), employee.getStatMonth()));
        snapshot.setPatchCount(facts == null ? 0 : value(facts.getPatchCount()));
        snapshot.setOutMinutes(out);
        snapshot.setTravelHalfDays(travelHalfDays(user.getOrgId(), employee.getUserId(), monthStart));
        snapshot.setOvertimeMinutes(overtime);
        snapshot.setLeaveApplyCount(facts == null ? 0 : value(facts.getLeaveApplyCount()));
        snapshot.setOutApplyCount(facts == null ? 0 : value(facts.getOutApplyCount()));
        snapshot.setTravelApplyCount(facts == null ? 0 : value(facts.getTravelApplyCount()));
        snapshot.setOvertimeApplyCount(facts == null ? 0 : value(facts.getOvertimeApplyCount()));
        snapshot.setDataTime(updateTime == null ? new Date() : updateTime);
        List<HrAttConfirmSnapshotDay> daySnapshots = days.stream()
                .map(day -> buildSnapshotDay(null, day, user)).toList();
        snapshot.setEvidenceHash(contentHashService.evidenceHash(daySnapshots));
        snapshot.setExportEvidenceHash(contentHashService.exportEvidenceHash(daySnapshots));
        snapshot.setContentHash(contentHashService.hash(snapshot, daySnapshots, hrAttConfirmMapper.selectLeaveFacts(
                user.getOrgId(), employee.getUserId(), monthStart, monthEnd)));
        snapshot.setSourceContentHash(snapshot.getContentHash());
        snapshot.setCreateBy(user.getUserId());
        snapshot.setUpdateBy(user.getUserId());
        snapshot.setOrgId(user.getOrgId());
        snapshot.setTenantId(user.getTenantId());
        return snapshot;
    }

    private HrAttConfirmSnapshotDay buildSnapshotDay(Long snapshotId, HrAttConfirmDaySourceDto day, SimpleUserInfo user) {
        HrAttConfirmSnapshotDay result = new HrAttConfirmSnapshotDay();
        result.setId(IdWorker.getId());
        result.setSnapshotId(snapshotId);
        result.setBizDate(day.getBizDate());
        result.setDateType(day.getDateType());
        result.setDayStatus(day.getDayStatus());
        result.setDayExceptionType(day.getDayExceptionType());
        result.setNodeCount(value(day.getNodeCount()));
        result.setLateCount(value(day.getLateCount()));
        result.setSevereLateCount(value(day.getSevereLateCount()));
        result.setAbsentLateCount(value(day.getAbsentLateCount()));
        result.setEarlyLeaveCount(value(day.getEarlyLeaveCount()));
        result.setMissingCount(value(day.getMissingCount()));
        result.setAttendanceMinutes(value(day.getAttendanceMinutes()));
        result.setLateMinutes(value(day.getLateMinutes()));
        result.setEarlyMinutes(value(day.getEarlyMinutes()));
        result.setLeaveMinutes(value(day.getLeaveMinutes()));
        result.setOutMinutes(value(day.getOutMinutes()));
        result.setTravelMinutes(value(day.getTravelMinutes()));
        result.setOvertimeMinutes(value(day.getOvertimeMinutes()));
        result.setSource(day.getSource());
        result.setPunchNodesJson(day.getPunchNodesJson());
        result.setShiftScheduledText(day.getShiftScheduledText());
        result.setHolidayName(day.getHolidayName());
        result.setTravelHalfDays(day.getTravelHalfDays());
        result.setShiftName(day.getShiftName());
        result.setOn1ActualTime(day.getOn1ActualTime());
        result.setOff1ActualTime(day.getOff1ActualTime());
        result.setOn2ActualTime(day.getOn2ActualTime());
        result.setOff2ActualTime(day.getOff2ActualTime());
        result.setOn3ActualTime(day.getOn3ActualTime());
        result.setOff3ActualTime(day.getOff3ActualTime());

        result.setOrgId(user.getOrgId());
        result.setTenantId(user.getTenantId());
        return result;
    }

    private HrAttConfirmSnapshot copySnapshot(HrAttConfirmSnapshot source, int sendTimes, SimpleUserInfo user) {
        HrAttConfirmSnapshot target = new HrAttConfirmSnapshot();
        BeanUtils.copyProperties(source, target);
        target.setId(IdWorker.getId());
        target.setSendTimes(sendTimes);
        target.setCreateBy(user.getUserId());
        target.setUpdateBy(user.getUserId());
        target.setCreateTime(null);
        target.setUpdateTime(null);
        return target;
    }

    private HrAttConfirmEmployeeRespVo toEmployeeResponse(HrAttConfirmEmployee employee) {
        HrAttConfirmEmployeeRespVo result = new HrAttConfirmEmployeeRespVo();
        result.setId(employee.getId());
        result.setUserId(employee.getUserId());
        result.setEmployeeNo(employee.getEmployeeNo());
        result.setEmployeeName(employee.getEmployeeName());
        result.setDeptId(employee.getDeptId());
        result.setDeptName(employee.getDeptName());
        result.setSendStatus(employee.getSendStatus());
        result.setConfirmStatus(employee.getConfirmStatus());
        result.setSendTimes(employee.getSendTimes());
        result.setCurrentSnapshotId(employee.getCurrentSnapshotId());
        result.setExpectedSnapshotId(employee.getCurrentSnapshotId());
        result.setExpectedSendTimes(employee.getSendTimes());
        result.setAutoWithdrawStatus(employee.getAutoWithdrawStatus());
        result.setAutoWithdrawLocked(Objects.equals(employee.getAutoWithdrawStatus(), 2)
                || Objects.equals(employee.getAutoWithdrawStatus(), 4));
        result.setSendTime(employee.getSendTime());
        // 双状态独立：已确认后撤回保留确认事实，尚未确认版本不展示上次确认时间。
        if (Objects.equals(employee.getConfirmStatus(), CONFIRM_STATUS_CONFIRMED)) {
            result.setConfirmType(employee.getConfirmType());
            result.setConfirmTime(employee.getConfirmTime());
        }
        if (Objects.equals(employee.getSendStatus(), SEND_STATUS_WITHDRAWN)) {
            result.setWithdrawType(employee.getWithdrawType());
            result.setWithdrawReason(Objects.equals(employee.getWithdrawType(), 2)
                    ? formalChangeReason() : employee.getWithdrawReason());
            result.setWithdrawTime(employee.getWithdrawTime());
        }
        result.setSignatureFlag(employee.getSignatureFlag());
        result.setAutoConfirmFlag(employee.getAutoConfirmFlag());
        result.setAutoConfirmDays(employee.getAutoConfirmDays());
        result.setAutoConfirmTime(employee.getAutoConfirmTime());
        result.setPlanAutoConfirmTime(employee.getPlanAutoConfirmTime());
        result.setScheduleFlag(employee.getScheduleFlag());
        result.setScheduleDays(employee.getScheduleDays());
        result.setScheduleTimeOfDay(employee.getScheduleTimeOfDay());
        result.setScheduleTime(employee.getScheduleTime());
        result.setScheduleRemindHours(employee.getScheduleRemindHours());
        result.setScheduleRemindTime(timeService.scheduleRemindTime(employee));
        result.setSendFailReason(employee.getSendFailReason());
        result.setSendRetryCount(employee.getSendRetryCount());
        result.setScheduleSyncStatus(employee.getScheduleSyncStatus());
        result.setScheduleFailReason(employee.getScheduleFailReason());
        result.setMessageSyncStatus(employee.getMessageSyncStatus());
        result.setMessageFailReason(employee.getMessageFailReason());
        return result;
    }

    /**
     * 系统撤回原因与预览版本变化错误分开表达，随当前语言显示。
     */
    private String formalChangeReason() {
        return messageSource.getMessage("hr.att.confirm.withdraw.formal_change", null, UserLocaleContextHolder.getLocale());
    }

    private HrAttConfirmSnapshotRespVo toSnapshotResponse(HrAttConfirmSnapshot snapshot,
                                                          List<HrAttConfirmSnapshotDay> days) {
        HrAttConfirmSnapshotRespVo result = new HrAttConfirmSnapshotRespVo();
        BeanUtils.copyProperties(snapshot, result);
        result.setSnapshotId(snapshot.getId());
        result.setAverageWorkHours(snapshot.getAvgWorkMinutes() == null ? null
                : BigDecimal.valueOf(snapshot.getAvgWorkMinutes()).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP));
        result.setAttendanceHours(hours(snapshot.getAttendMinutes()));
        result.setOutHours(hours(snapshot.getOutMinutes()));
        result.setOvertimeHours(hours(snapshot.getOvertimeMinutes()));
        result.setLeaveHours(snapshotLeaveHours(days));
        // 时长读取当前版本明细；人工修订补足的次数已在预览或底稿汇总阶段同步。
        result.setLateHours(hours(days.stream().mapToInt(day -> value(day.getLateMinutes())).sum()));
        result.setEarlyHours(hours(days.stream().mapToInt(day -> value(day.getEarlyMinutes())).sum()));
        result.setTravelDays(BigDecimal.valueOf(value(snapshot.getTravelHalfDays())).divide(BigDecimal.valueOf(2)));
        result.setDays(days.stream().map(day -> {
            HrAttConfirmSnapshotDayRespVo item = new HrAttConfirmSnapshotDayRespVo();
            BeanUtils.copyProperties(day, item);
            if (day.getBizDate() != null) {
                LocalDate date = Instant.ofEpochMilli(day.getBizDate().getTime())
                        .atZone(ZoneId.of("Asia/Shanghai")).toLocalDate();
                item.setWeekDay(date.getDayOfWeek().getValue());
                item.setWeekDayName(date.format(DateTimeFormatter.ofPattern("EEE", UserLocaleContextHolder.getLocale())));
            }
            item.setSourceName(day.getSource() == null ? null : messageSource.getMessage(
                    "hr.att.confirm.day.source." + day.getSource(), null, "", UserLocaleContextHolder.getLocale()));
            item.setDayStatusName(day.getDayStatus() == null ? null : messageSource.getMessage(
                    "hr.att.confirm.day.status." + day.getDayStatus(), null, "", UserLocaleContextHolder.getLocale()));
            item.setDayResultName(Objects.equals(day.getDayStatus(), HrAttDayStatusEnum.ABNORMAL.getCode())
                    && day.getDayExceptionType() != null ? messageSource.getMessage(
                    "hr.att.confirm.day.exception." + day.getDayExceptionType(), null, item.getDayStatusName(),
                    UserLocaleContextHolder.getLocale()) : item.getDayStatusName());
            item.setAttendanceHours(hours(day.getAttendanceMinutes()));
            item.setLateHours(hours(day.getLateMinutes()));
            item.setEarlyHours(hours(day.getEarlyMinutes()));
            item.setLeaveHours(hours(day.getLeaveMinutes()));
            item.setOutHours(hours(day.getOutMinutes()));
            item.setTravelHours(hours(day.getTravelMinutes()));
            item.setOvertimeHours(hours(day.getOvertimeMinutes()));
            return item;
        }).toList());
        return result;
    }

    /**
     * 汇总确认快照逐日明细中已计入修订的请假时长，供详情和凭证共用。
     */
    BigDecimal snapshotLeaveHours(List<HrAttConfirmSnapshotDay> days) {
        return hours(days.stream().mapToInt(day -> value(day.getLeaveMinutes())).sum());
    }

    private BigDecimal hours(Integer minutes) {
        return BigDecimal.valueOf(value(minutes)).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    private List<HrAttConfirmSnapshotLeaveRespVo> toLeaveResponses(List<HrAttConfirmLeaveFactDto> facts) {
        return facts.stream().map(fact -> {
            HrAttConfirmSnapshotLeaveRespVo result = new HrAttConfirmSnapshotLeaveRespVo();
            result.setLeaveTypeId(fact.getLeaveTypeId());
            result.setLeaveTypeName(fact.getLeaveTypeName());
            result.setApplyCount(fact.getApplyCount());
            result.setLeaveHours(hours(fact.getLeaveMinutes()));
            result.setUnitHours(hours(fact.getUnitMinutes()));
            return result;
        }).toList();
    }

    private HrAttConfirmPageReqVo permissionParam(SimpleUserInfo simpleUser) {
        HrAttConfirmPageReqVo paramVo = new HrAttConfirmPageReqVo();
        paramVo.setUserId(simpleUser.getUserId());
        paramVo.setOrgId(simpleUser.getOrgId());
        applyEmployeePermission(paramVo);
        return paramVo;
    }

    private HrAttConfirmCreateReqVo createPermissionParam(SimpleUserInfo simpleUser) {
        HrAttConfirmCreateReqVo paramVo = new HrAttConfirmCreateReqVo();
        paramVo.setUserId(simpleUser.getUserId());
        paramVo.setOrgId(simpleUser.getOrgId());
        applyEmployeePermission(paramVo);
        return paramVo;
    }

    private int value(Integer value) {
        return value == null ? 0 : value;
    }

    /**
     * 将有效出差行程展开为业务月内去重的半日集合。
     */
    private int travelHalfDays(Long orgId, Long userId, String monthStart) {
        return travelHalfDaysByDate(orgId, userId, monthStart.substring(0, 7)).values().stream()
                .mapToInt(Integer::intValue).sum();
    }

    /**
     * 有效出差行程按业务日展开并去重半日，供月摘要及只读底稿统一使用。
     */
    public Map<String, Integer> travelHalfDaysByDate(Long orgId, Long userId, String statMonth) {
        String monthStart = statMonth + "-01";
        String monthEnd = YearMonth.parse(statMonth).plusMonths(1).atDay(1).toString();
        return travelHalfDaysByDate(hrAttConfirmMapper.selectTravelSegments(orgId, userId, monthStart, monthEnd), statMonth);
    }

    /** 使用已预取行程展开半日，不在每名员工处理中再次查询。 */
    private Map<String, Integer> travelHalfDaysByDate(List<HrAttConfirmTravelSegmentDto> segments, String statMonth) {
        LocalDate first = YearMonth.parse(statMonth).atDay(1);
        LocalDate last = YearMonth.parse(statMonth).atEndOfMonth();
        Set<String> halves = new LinkedHashSet<>();
        for (HrAttConfirmTravelSegmentDto segment : segments) {
            LocalDate start = Instant.ofEpochMilli(segment.getStartDate().getTime()).atZone(ZoneId.of("Asia/Shanghai")).toLocalDate();
            LocalDate end = Instant.ofEpochMilli(segment.getEndDate().getTime()).atZone(ZoneId.of("Asia/Shanghai")).toLocalDate();
            for (LocalDate date = start.isBefore(first) ? first : start; !date.isAfter(end) && !date.isAfter(last); date = date.plusDays(1)) {
                for (int half = 1; half <= 2; half++) {
                    if ((date.isAfter(start) || half >= segment.getStartHalf())
                            && (date.isBefore(end) || half <= segment.getEndHalf())) {
                        halves.add(date + ":" + half);
                    }
                }
            }
        }
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String half : halves) {
            result.merge(half.substring(0, 10), 1, Integer::sum);
        }
        return result;
    }

    /**
     * 分项假期快照跟随底稿创建，发送时仅复制，不重新读取正式申请。
     */
    private void insertLeaveFacts(HrAttConfirmSnapshot snapshot, SimpleUserInfo user) {
        String monthStart = snapshot.getStatMonth() + "-01";
        String monthEnd = YearMonth.parse(snapshot.getStatMonth()).plusMonths(1).atDay(1).toString();
        for (HrAttConfirmLeaveFactDto fact : hrAttConfirmMapper.selectLeaveFacts(user.getOrgId(), snapshot.getUserId(), monthStart, monthEnd)) {
            hrAttConfirmMapper.insertSnapshotLeave(IdWorker.getId(), snapshot.getId(), fact, user.getOrgId(), user.getTenantId());
        }
    }

    private void validateMonth(String statMonth) {
        try {
            YearMonth month = YearMonth.parse(statMonth);
            YearMonth current = YearMonth.now(ZoneId.of("Asia/Shanghai"));
            if (month.isAfter(current)) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
            }
        } catch (Exception e) {
            if (e instanceof ServiceException) {
                throw (ServiceException) e;
            }
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_PARAM_INVALID);
        }
    }

    private Date toDate(java.time.LocalDateTime value) {
        return Date.from(value.atZone(ZoneId.of("Asia/Shanghai")).toInstant());
    }

    /**
     * 手工与自动确认生成凭证时，统一按当前组织的系统编码配置取号并持久化。
     */
    private void assignCertNumber(HrAttConfirmCert cert) {
        GeneratorCodeParamVo number = new GeneratorCodeParamVo(SysRuleBillCodeEnum.HR_ATT_CONFIRM_CERT,
                BizSourceBillTypeEnum.HR_ATT_CONFIRM_CERT, cert.getId(), null, cert.getOrgId(), cert.getTenantId());
        cert.setCertNo(codeRuleBillService.getCodeAndValidRepeat(number));
    }

}
