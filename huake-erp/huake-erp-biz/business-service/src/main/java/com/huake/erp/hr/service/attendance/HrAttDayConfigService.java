package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import com.huake.erp.hr.service.attendance.internal.HrAttImportDateGuard;
import com.huake.erp.hr.service.attendance.internal.HrAttDayChangeLocks;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttApplyMapper;
import com.huake.erp.hr.dao.attendance.HrAttDayResultMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupVersionMapper;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 人员日按日期选版与历史依据装载；只有真实计算事务初始化或更新日目标。
 *
 * @author lwk
 * @since 2026-10-15
 */
@Slf4j
@Service
public class HrAttDayConfigService {

    @Resource
    private HrAttDayResultMapper resultMapper;
    @Resource
    private HrAttApplyMapper applyMapper;
    @Resource
    private HrAttGroupVersionMapper versionMapper;
    @Resource
    private HrAttDayConfigPreviewService previewService;
    @Resource
    private HrAttGroupSnapshotCache snapshotCache;
    @Resource
    private HrAttGroupVersionStore versionStore;

    /**
     * 历史按已计算冻结版本装载；今日/未来按日期解析，写入仍要求已持久化目标。
     *
     * @param orgId  可信组织ID
     * @param userId 用户ID
     * @param date   业务日期
     * @param locked 是否在既有员工两锁和事务内保护到提交
     * @return 唯一业务日配置
     */
    public HrAttPunchDayContext load(Long orgId, Long userId, Date date, boolean locked) {
        return load(orgId, userId, date, locked, null);
    }

    /**
     * 为申请计算装载业务日配置；缺少人员日结果时按当前有效考勤组配置兜底。
     */
    public HrAttPunchDayContext loadForApplication(Long orgId, Long userId, Date date) {
        return loadForApplication(orgId, userId, date, false);
    }

    /**
     * 本人历史详情的展示兜底，不依赖历史人员日结果且不写入数据。
     */
    public HrAttPunchDayContext loadCurrentForDisplay(Long orgId, Long userId, Date date) {
        return previewService.resolveWithCurrentConfiguration(orgId, List.of(userId), HrAttBusinessDate.of(date))
                .get(userId);
    }

    /**
     * 补卡等需要在业务日锁内校验的申请配置；目标日结果缺失时仍按当前配置兜底。
     */
    public HrAttPunchDayContext loadForApplication(Long orgId, Long userId, Date date, boolean locked) {
        LocalDate day = HrAttBusinessDate.of(date);
        if (!day.isBefore(HrAttBusinessDate.of(new Date()))) {
            if (!locked) {
                return load(orgId, userId, date, false);
            }
            HrAttDayResult row = resultMapper.selectDay(orgId, userId, day, locked);
            return row == null ? previewService.resolve(orgId, List.of(userId), day).get(userId)
                    : load(orgId, userId, date, locked);
        }
        HrAttDayResult row = resultMapper.selectDay(orgId, userId, day, locked);
        if (row != null) {
            return load(orgId, userId, date, locked);
        }
        return previewService.resolveWithCurrentConfiguration(orgId, List.of(userId), day).get(userId);
    }

    /**
     * 在员工锁内复核批量预载的同一份快照，不逐员工重复反序列化组和班次。
     *
     * @param orgId    组织ID
     * @param userId   用户ID
     * @param date     业务日期
     * @param locked   是否保护到提交
     * @param template 批量只读模板，可空
     * @return 已核对的人员日配置
     */
    public HrAttPunchDayContext load(Long orgId, Long userId, Date date, boolean locked, HrAttPunchDayContext template) {
        LocalDate day = HrAttBusinessDate.of(date);
        HrAttDayResult row = resultMapper.selectDay(orgId, userId, day, locked);
        return loadFromResult(orgId, userId, day, row, locked, template);
    }

    /** 只读节点查询复用同次读取的人员日行。 */
    HrAttPunchDayContext loadReadonlyFromResult(HrAttDayResult row) {
        return loadFromResult(row.getOrgId(), row.getUserId(), HrAttBusinessDate.of(row.getAttendanceDate()),
                row, false, null);
    }

    private HrAttPunchDayContext loadFromResult(Long orgId, Long userId, LocalDate day, HrAttDayResult row,
                                                boolean locked, HrAttPunchDayContext template) {
        if (!day.isBefore(HrAttBusinessDate.of(new Date()))) {
            // 1. 今日和未来按日期实时选版，日结果只提供已计算结果，不决定运行归属。
            boolean reuse = template != null && template.getDayResult() != null && row != null
                    && Objects.equals(row.getVersion(), template.getDayResult().getVersion())
                    && Objects.equals(row.getTargetGroupVersionId(), template.getGroupVersionId())
                    && Objects.equals(row.getTenantId(), template.getDayResult().getTenantId())
                    && previewService.matches(orgId, userId, day, template);
            HrAttPunchDayContext context = reuse ? BeanUtil.copyProperties(template, HrAttPunchDayContext.class)
                    : previewService.resolveOne(orgId, userId, day);
            if (locked && (row == null || !Objects.equals(row.getTargetGroupVersionId(), context.getGroupVersionId()))) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
            }
            context.setDayResult(row);
            return context;
        }
        // 2. 历史只读人员日明确冻结的版本及日期依据，不反查当前人员范围。
        if (row == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        HrAttGroupVersion version = readVersion(row.getGroupVersionId(), orgId, locked);
        return snapshotCache.resolveCalculated(List.of(row), version == null ? Map.of() : Map.of(version.getId(), version))
                .get(row.getId());
    }

    /**
     * 批量预载业务日配置；今日/未来按日期解析并绑定已存在日结果，历史不回退当前范围。
     *
     * @param orgId   组织ID
     * @param userIds 人员ID集合
     * @param date    业务日期
     * @return 用户到只读模板的映射；归属冲突用户不进入映射，动态事实仍在员工锁内读取
     */
    public Map<Long, HrAttPunchDayContext> loadBatch(Long orgId, Collection<Long> userIds, Date date) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        LocalDate day = HrAttBusinessDate.of(date);
        List<HrAttDayResult> rows = resultMapper.selectDays(orgId, day, userIds);
        if (!day.isBefore(HrAttBusinessDate.of(new Date()))) {
            Map<Long, HrAttPunchDayContext> contexts = previewService.resolveForBatch(orgId, userIds, day);
            rows.forEach(row -> {
                HrAttPunchDayContext context = contexts.get(row.getUserId());
                if (context != null) {
                    context.setDayResult(row);
                }
            });
            return contexts;
        }
        List<Long> ids = rows.stream().map(HrAttDayResult::getGroupVersionId).filter(Objects::nonNull).distinct().toList();
        Map<Long, HrAttGroupVersion> identities = ids.isEmpty() ? Map.of()
                : versionMapper.selectIdentities(orgId, ids).stream()
                .collect(Collectors.toMap(HrAttGroupVersion::getId, Function.identity()));
        Map<Long, HrAttPunchDayContext> calculated = snapshotCache.resolveCalculated(rows, identities);
        return rows.stream().collect(Collectors.toMap(HrAttDayResult::getUserId, row -> calculated.get(row.getId())));
    }

    /**
     * 已持员工两锁的计算事务初始化今日/次日或推进目标；不补历史或更远未来。
     *
     * @param operator 目标员工的可信租户、组织及用户信息
     * @param date     待计算业务日
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void initializeForCalculation(SimpleUserInfo operator, Date date) {
        LocalDate day = HrAttBusinessDate.of(date);
        LocalDate today = HrAttBusinessDate.of(new Date());
        if (day.isBefore(today) || day.isAfter(today.plusDays(1))) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        HrAttPunchDayContext context = previewService.resolve(operator.getOrgId(), List.of(operator.getUserId()), day)
                .get(operator.getUserId());
        HrAttDayResult old = resultMapper.selectDay(operator.getOrgId(), operator.getUserId(), day, true);
        if (old != null && (!Integer.valueOf(1).equals(old.getSource())
                || Objects.equals(old.getTargetGroupVersionId(), context.getGroupVersionId()))) {
            return;
        }
        Map<Long, Long> targets = new HashMap<>();
        targets.put(operator.getUserId(), context.getGroupVersionId());
        register(operator, day, targets, Map.of(operator.getUserId(), context));
    }


    /**
     * 配置消息按消息业务日复核真实归属，不将消费自然日或旧日结果当作权威配置。
     *
     * @param orgId  组织ID
     * @param userId 用户ID
     * @param date   消息业务日
     * @return 行锁保护的配置上下文
     */
    public HrAttPunchDayContext loadApplicable(Long orgId, Long userId, Date date) {
        LocalDate day = HrAttBusinessDate.of(date);
        if (!day.isBefore(HrAttBusinessDate.of(new Date()))) {
            return load(orgId, userId, date, true);
        }
        HrAttDayResult row = resultMapper.selectDay(orgId, userId, day, true);
        if (row == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        HrAttGroupVersion identity = row.getTargetGroupVersionId() == null ? null
                : versionMapper.selectApplicableIdentity(orgId, row.getTargetGroupVersionId(), day);
        if (row.getTargetGroupVersionId() != null && identity == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        // 配置重建使用新组规则，但公共日历性质仍来自当天已冻结的依据。
        HrAttDayResult basis = BeanUtil.copyProperties(row, HrAttDayResult.class);
        basis.setDateType(null);
        basis.setShiftVersionId(null);
        HrAttPunchDayContext context = snapshotCache.resolve(basis, identity);
        context.setDayResult(row);
        return context;
    }

    /**
     * 读取已计算结果的冻结版本，补建历史结果后仍沿用该依据，不重新按日期选版。
     *
     * @param id 已冻结的组版本ID，未归组时为空
     * @param orgId 可信组织ID
     * @param locked 是否保护版本到提交
     * @return 明确绑定的版本，未归组时为空
     */
    private HrAttGroupVersion readVersion(Long id, Long orgId, boolean locked) {
        if (id == null) {
            return null;
        }
        HrAttGroupVersion version = versionMapper.selectIdentity(orgId, id, locked);
        if (version == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        return version;
    }

    /**
     * 配置生效事务中批量登记目标，旧结果继续可展示，导入来源不被覆盖。
     *
     * @param operator  服务端操作人
     * @param day       生效业务日
     * @param targets   用户到目标快照ID，值可空
     * @param contexts 本次批量解析的归属、人员资料及业务日资格
     * @return 实际登记的原生用户ID
     */
    @Transactional(rollbackFor = Exception.class)
    public List<Long> register(SimpleUserInfo operator, LocalDate day, Map<Long, Long> targets,
                               Map<Long, HrAttPunchDayContext> contexts) {
        log.info("登记人员日目标开始，orgId={}, day={}, users={}", operator.getOrgId(), day, targets.size());
        // 1. 批量读取旧记录，导入来源按原隔离规则跳过。
        if (targets.isEmpty()) {
            return List.of();
        }
        // 与外部历史导入互斥；事务完成后释放，防止跨员工的组织日期检查失效。
        List<String> importDates = HrAttImportDateGuard.acquire(operator.getTenantId(), operator.getOrgId(), day, day);
        HrAttDayChangeLocks.release(importDates);
        Map<Long, HrAttDayResult> existing = resultMapper.selectDays(operator.getOrgId(), day, targets.keySet())
                .stream().collect(Collectors.toMap(HrAttDayResult::getUserId, Function.identity()));
        List<HrAttDayResult> inserts = new ArrayList<>();
        List<HrAttDayResult> updates = new ArrayList<>();
        for (Long userId : targets.keySet().stream().sorted().toList()) {
            HrAttDayResult old = existing.get(userId);
            if (old != null && !Integer.valueOf(1).equals(old.getSource())) {
                continue;
            }
            HrAttPunchDayContext context = contexts.get(userId);
            if (context == null) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
            }
            // 无资格或免打卡且没有原生结果时不建空行；已有结果仍登记目标，供消费端清理为免打卡。
            if (old == null && (!Boolean.TRUE.equals(context.getPersonnelEligible())
                    || HrAttPunchNeedResolver.isNoAttendance(context))) {
                log.info("跳过无考勤资格或免打卡人员日初始化，orgId={}, day={}, userId={}", operator.getOrgId(), day, userId);
                continue;
            }
            HrAttDayResult row = old == null ? newRow(operator, day, userId, context.getOwner())
                    : new HrAttDayResult();
            row.setUserId(userId);
            row.setTargetGroupVersionId(targets.get(userId));
            (old == null ? inserts : updates).add(row);
        }
        // 2. 初始化缺失行并批量更新目标，现有统计结果保持不变。
        // 必须使用当前会话的批量SQL，避免另开批处理会话后仍读到初始化前的空缓存。
        if (!inserts.isEmpty() && resultMapper.insertInitialRows(inserts) != inserts.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
        if (!updates.isEmpty() && resultMapper.updateTargets(operator.getOrgId(), day, updates) != updates.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_VERSION_CONFLICT);
        }
        List<Long> users = new ArrayList<>();
        inserts.forEach(row -> users.add(row.getUserId()));
        updates.forEach(row -> users.add(row.getUserId()));
        log.info("登记人员日目标完成，orgId={}, day={}, users={}", operator.getOrgId(), day, users.size());
        return users;
    }

    private HrAttDayResult newRow(SimpleUserInfo operator, LocalDate day, Long userId, HrAttScopeOwnerVo employee) {
        if (employee == null || employee.getEmployeeName() == null) {
            log.warn("初始化人员日缺少员工姓名，orgId={}, day={}, userId={}", operator.getOrgId(), day, userId);
            throw new ServiceException(HrErrorCode.HR_EMPLOYEE_INFO_NOT_FOUND);
        }
        HrAttDayResult row = BeanUtil.copyProperties(employee, HrAttDayResult.class);
        row.setUserId(userId);
        row.setAttendanceDate(HrAttBusinessDate.startOfDay(day));
        row.setOrgId(operator.getOrgId());
        row.setTenantId(operator.getTenantId());
        row.setVersion(0);
        row.setSource(1);
        row.setDayStatus(null);
        row.setCreateBy(operator.getUserId());
        row.setUpdateBy(operator.getUserId());
        row.setCreateTime(new Date());
        row.setUpdateTime(new Date());
        return row;
    }

    /**
     * 按业务日适用版本初始化缺失行，保留已存在目标，由员工计算锁内复核推进。
     *
     * @param operator 组织系统身份
     * @param day      今日或次日业务日期
     * @return 初始化行数
     */
    @Transactional(rollbackFor = Exception.class)
    public int initialize(SimpleUserInfo operator, LocalDate day) {
        // 按业务日期选择完整版本，初始化只写缺失或目标真正变化的原生行。
        List<HrAttDayResult> existing = resultMapper.selectPreviousTargets(operator.getOrgId(), day);
        Set<Long> users = new HashSet<>();
        existing.forEach(row -> users.add(row.getUserId()));
        users.addAll(previewMembers(operator.getOrgId(), day));
        users.addAll(applyMapper.selectApprovedApplicantIdsByDay(operator.getOrgId(), day));
        if (users.isEmpty()) {
            return 0;
        }
        Map<Long, HrAttPunchDayContext> contexts = previewService.resolve(operator.getOrgId(), users, day);
        Map<Long, HrAttDayResult> current = resultMapper.selectDays(operator.getOrgId(), day, users).stream()
                .collect(Collectors.toMap(HrAttDayResult::getUserId, Function.identity()));
        Map<Long, Long> targets = new HashMap<>();
        contexts.forEach((id, context) -> {
            HrAttDayResult old = current.get(id);
            if (old == null) {
                targets.put(id, context.getGroupVersionId());
            }
        });
        return register(operator, day, targets, contexts).size();
    }

    private List<Long> previewMembers(Long orgId, LocalDate day) {
        List<HrAttGroupVersion> versions = versionMapper.selectApplicableForOrg(orgId, day);
        return versionStore.load(orgId, versions.stream().map(HrAttGroupVersion::getId).toList()).values().stream()
                .flatMap(snapshot -> snapshot.getScopeItems().stream()).map(item -> item.getUserId()).distinct().toList();
    }
}
