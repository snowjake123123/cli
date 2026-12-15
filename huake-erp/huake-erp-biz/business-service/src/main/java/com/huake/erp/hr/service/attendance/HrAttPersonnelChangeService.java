package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.hr.dao.HrEmployeeFileMapper;
import com.huake.erp.hr.dao.HrEmployeeJobHistoryMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupScopeMapper;
import com.huake.erp.hr.entity.HrEmployeeFileBase;
import com.huake.erp.hr.entity.HrEmployeeJobHistory;
import com.huake.erp.hr.entity.attendance.HrAttGroupScope;
import com.huake.erp.hr.entity.attendance.HrAttGroupScopeItem;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.enums.attendance.HrAttScopeObjectTypeEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.HrAttGroupSnapshotCopier;
import com.huake.erp.hr.service.attendance.internal.model.HrAttGroupSnapshot;
import com.huake.erp.hr.vo.resp.attendance.HrAttActiveUserVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.event.UserAttendanceRefreshEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 人事实际变化后的考勤范围协调，复用现有版本与Outbox保存流程。
 *
 * @author lwk
 * @since 2026-10-28
 */
@Slf4j
@Service
public class HrAttPersonnelChangeService {
    @Resource
    private HrAttGroupVersionService versions;
    @Resource
    private HrAttGroupVersionStore store;
    @Resource
    private HrAttGroupScopeMapper scopes;
    @Resource
    private HrEmployeeFileMapper employees;
    @Resource
    private HrEmployeeJobHistoryMapper histories;
    @Resource
    private HrAttGroupScopeService scopeService;
    @Resource
    private HrAttScopeFallbackService fallback;

    /**
     * 在用户新增或启用的原事务内先锁定组织，再按员工档案关联刷新归属。
     *
     * @param event 用户写入前的加锁请求或写入成功后的归组请求
     */
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void onUserAttendanceRefresh(UserAttendanceRefreshEvent event) {
        if (event.beforeWrite()) {
            lock(event.tenantId(), event.orgId());
            return;
        }
        if (event.userIds().isEmpty()) {
            return;
        }
        // 以实际绑定的员工档案为准，跨组织新增时也只查询目标租户和组织。
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        List<Long> employeeIds;
        try {
            HuakeSecurityContextHolder.setContext(systemUser(event.tenantId(), event.orgId()));
            employeeIds = employees.selectList(new LambdaQueryWrapper<HrEmployeeFileBase>()
                            .select(HrEmployeeFileBase::getId)
                            .eq(HrEmployeeFileBase::getTenantId, event.tenantId())
                            .eq(HrEmployeeFileBase::getOrgId, event.orgId())
                            .in(HrEmployeeFileBase::getUserId, event.userIds())
                            .last("FOR SHARE"))
                    .stream().map(HrEmployeeFileBase::getId).toList();
        } finally {
            restore(previous);
        }
        if (!employeeIds.isEmpty()) {
            refresh(event.tenantId(), event.orgId(), employeeIds);
        }
        log.debug("用户变更考勤归属核对完成，orgId={}，users={}，employees={}",
                event.orgId(), event.userIds().size(), employeeIds.size());
    }

    /**
     * 任务按组织批量协调今日入职及已过离职日的成员，复用完整范围及目标登记流程。
     *
     * @param tenantId    租户ID
     * @param orgId       组织ID
     * @param employeeIds 分片发现的员工ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void cleanup(Long tenantId, Long orgId, Collection<Long> employeeIds) {
        lock(tenantId, orgId);
        refresh(tenantId, orgId, employeeIds);
    }

    /**
     * 人事写入前获取既有组织组锁，统一源事务与组保存的锁顺序。
     *
     * @param tenantId 租户ID
     * @param orgId    组织ID
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void lock(Long tenantId, Long orgId) {
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        try {
            HuakeSecurityContextHolder.setContext(systemUser(tenantId, orgId));
            versions.lockOrganization(orgId);
        } finally {
            restore(previous);
        }
    }

    /**
     * 批量协调实际变更员工在当前与未来组版本中的加入、移出与回落。
     *
     * @param tenantId    租户ID
     * @param orgId       组织ID
     * @param employeeIds 已实际变化的员工档案ID
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void refresh(Long tenantId, Long orgId, Collection<Long> employeeIds) {
        refresh(tenantId, orgId, employeeIds, false);
    }

    /**
     * 在入离职日期或任职状态变化时允许同归属重新应用免卡规则。
     *
     * @param tenantId     租户ID
     * @param orgId        组织ID
     * @param employeeIds  变更员工集合
     * @param forceRebuild 归属相同也需要重新计算人员规则
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void refresh(Long tenantId, Long orgId, Collection<Long> employeeIds, boolean forceRebuild) {
        refresh(tenantId, orgId, employeeIds, forceRebuild ? employeeIds : Set.of());
    }

    /**
     * 批量协调人员归属，并仅对指定人员的任职规则变化强制重建。
     *
     * @param tenantId                租户ID
     * @param orgId                   组织ID
     * @param employeeIds             需要核对归属的员工档案ID
     * @param forceRebuildEmployeeIds 入职日期或任职状态实际变化的员工档案ID
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void refresh(Long tenantId, Long orgId, Collection<Long> employeeIds,
                        Collection<Long> forceRebuildEmployeeIds) {
        if (employeeIds == null || employeeIds.isEmpty()) {
            return;
        }
        Set<Long> forcedEmployees = forceRebuildEmployeeIds == null ? Set.of()
                : forceRebuildEmployeeIds.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        log.info("人员考勤归属协调开始，orgId={}，employees={}，forceRebuildEmployees={}",
                orgId, employeeIds.size(), forcedEmployees.size());
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        try {
            HuakeSecurityContextHolder.setContext(systemUser(tenantId, orgId));
            SimpleUserInfo operator = new SimpleUserInfo();
            operator.setTenantId(tenantId);
            operator.setOrgId(orgId);
            operator.setUserId(previous == null ? -1L : previous.getUserId());
            reconcile(operator, employeeIds, forcedEmployees);
        } finally {
            restore(previous);
        }
    }

    /**
     * 组保存或删除时固定唯一实际归属；同步裁剪空范围声明，历史版本保持原样。
     *
     * @param operator 操作人及可信组织
     * @param previous 变更前本组当前及未来版本聚合
     * @param saved    新保存版本；删除时为空
     * @param day      本次生效日期，次日保存不得改变当天成员
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void refreshGroups(SimpleUserInfo operator, List<HrAttGroupSnapshot> previous,
                              HrAttGroupVersion saved, LocalDate day) {
        log.debug("组范围唯一归属协调开始，orgId={}，effectiveDay={}，previousVersions={}",
                operator.getOrgId(), day, previous.size());
        // 1. 批量装载当前及未来计划，在各日期切点仅作内存协调。
        List<HrAttGroupVersion> live = versions.liveVersions(operator.getOrgId(), day);
        Map<Long, HrAttGroupSnapshot> snapshots = store.load(operator.getOrgId(),
                live.stream().map(HrAttGroupVersion::getId).toList());
        HrAttGroupSnapshot preferred = saved == null ? null : snapshots.get(saved.getId());
        Set<LocalDate> changeDays = new LinkedHashSet<>();
        changeDays.add(day);
        live.stream().map(HrAttGroupVersion::getEffectiveBusinessDate).filter(date -> date.isAfter(day)).forEach(changeDays::add);
        previous.stream().map(snapshot -> HrAttBusinessDate.of(snapshot.getGroup().getEffectiveTime()))
                .filter(date -> date.isAfter(day)).forEach(changeDays::add);
        Map<Long, HrAttActiveUserVo> staff = scopeService.listAllEmployees(operator.getOrgId()).stream()
                .collect(Collectors.toMap(HrAttActiveUserVo::getUserId, Function.identity(), (first, ignored) -> first));
        Map<Long, Set<Long>> ancestors = scopeService.loadDeptAncestors(operator.getOrgId());
        Map<HrAttGroupVersion, HrAttGroupSnapshot> changes = new LinkedHashMap<>();
        Set<Long> affected = new LinkedHashSet<>();
        for (LocalDate date : changeDays.stream().sorted().toList()) {
            List<HrAttGroupVersion> applicable = applicableVersions(live, date);
            List<HrAttGroupSnapshot> selected = applicable.stream().map(version -> snapshots.get(version.getId())).toList();
            HrAttGroupSnapshot before = previous.stream()
                    .filter(snapshot -> !HrAttBusinessDate.of(snapshot.getGroup().getEffectiveTime()).isAfter(date))
                    .max(Comparator.comparing((HrAttGroupSnapshot snapshot) -> snapshot.getGroup().getEffectiveTime())
                            .thenComparing(snapshot -> snapshot.getGroup().getGroupVersionNo())).orElse(null);
            if (before != null) {
                before.getScopeItems().stream().map(HrAttGroupScopeItem::getUserId).forEach(affected::add);
            }
            // 已迁出人员在之后的计划切点仍须检查，防止回落组与另一组未来配置重新形成双归属。
            Map<Long, HrAttGroupScopeItem> winners = resolveGroupMembers(selected, affected, preferred, staff, ancestors);
            for (HrAttGroupVersion old : applicable) {
                HrAttGroupSnapshot source = snapshots.get(old.getId());
                // 显式深拷贝：JSON 往返会按 @JsonFormat 把 HH:mm 字段写成 "04:00" 再解析成脏值。
                HrAttGroupSnapshot copy = HrAttGroupSnapshotCopier.copy(source);
                copy.getScopeItems().removeIf(item -> winners.containsKey(item.getUserId()));
                winners.values().stream().filter(Objects::nonNull)
                        .filter(item -> Objects.equals(item.getGroupVersionId(), old.getId()))
                        .map(item -> BeanUtil.copyProperties(item, HrAttGroupScopeItem.class)).forEach(copy.getScopeItems()::add);
                if (!membershipKeys(copy).equals(membershipKeys(source))) {
                    scopeService.synchronizeMemberScopes(copy);
                    // 同一原版本可能跨越多个归属切点，各切点分别追加版本，不回写原始历史明细。
                    HrAttGroupVersion target = BeanUtil.copyProperties(old, HrAttGroupVersion.class);
                    target.setEffectiveBusinessDate(date);
                    changes.put(target, copy);
                    snapshots.put(old.getId(), copy);
                }
            }
        }
        // 2. 全部日期的唯一成员先落账，再由既有版本链路登记人员日目标及Outbox。
        versions.replacePersonnel(operator, changes, day);
        log.info("组范围唯一归属协调完成，orgId={}，groupId={}，effectiveDay={}，versions={}",
                operator.getOrgId(), saved == null ? null : saved.getGroupId(), day, changes.size());
    }

    /**
     * 新保存组的两类成员优先迁入；移出成员保留其他既有归属，无归属时才按范围声明回落。
     */
    private Map<Long, HrAttGroupScopeItem> resolveGroupMembers(List<HrAttGroupSnapshot> selected,
                                                               Set<Long> affected, HrAttGroupSnapshot preferred,
                                                               Map<Long, HrAttActiveUserVo> staff,
                                                               Map<Long, Set<Long>> ancestors) {
        Map<Long, HrAttGroupScopeItem> result = new LinkedHashMap<>();
        affected.forEach(userId -> result.put(userId, null));
        if (preferred != null) {
            preferred.getScopeItems().forEach(item -> result.put(item.getUserId(), item));
        }
        Long changedGroup = preferred == null ? null : preferred.getGroup().getId();
        List<HrAttGroupSnapshot> others = selected.stream()
                .filter(snapshot -> !Objects.equals(snapshot.getGroup().getId(), changedGroup)).toList();
        Map<Long, List<HrAttGroupScopeItem>> fixed = others.stream().flatMap(snapshot -> snapshot.getScopeItems().stream())
                .collect(Collectors.groupingBy(HrAttGroupScopeItem::getUserId));
        List<HrAttGroupScope> declarations = others.stream().flatMap(snapshot -> snapshot.getScopes().stream()).toList();
        result.replaceAll((userId, explicit) -> {
            if (explicit != null) {
                return explicit;
            }
            List<HrAttGroupScopeItem> existing = fixed.getOrDefault(userId, List.of());
            if (existing.size() == 1) {
                return existing.get(0);
            }
            // 无唯一归属时按全部适用部门/全部声明回落，不限定曾经归属的组。
            HrAttActiveUserVo employee = staff.get(userId);
            HrAttGroupScope winner = fallback.pickWinnerGroup(declarations, employee, ancestors);
            if (winner == null) {
                return null;
            }
            HrAttGroupScopeItem item = new HrAttGroupScopeItem();
            item.setGroupScopeId(winner.getId());
            item.setGroupVersionId(winner.getGroupVersionId());
            item.setScopeUsage(winner.getScopeUsage());
            item.setObjectType(winner.getObjectType());
            item.setUserId(userId);
            item.setEmployeeId(employee.getEmployeeId());
            item.setDeptId(employee.getDeptId());
            return item;
        });
        return result;
    }

    /**
     * 按日期选择每个稳定组的唯一适用版本，供归属切点和人员异动共用。
     */
    private List<HrAttGroupVersion> applicableVersions(List<HrAttGroupVersion> live, LocalDate day) {
        Map<Long, HrAttGroupVersion> selected = new LinkedHashMap<>();
        Comparator<HrAttGroupVersion> order = Comparator.comparing(HrAttGroupVersion::getEffectiveBusinessDate)
                .thenComparing(HrAttGroupVersion::getGroupVersionNo);
        live.stream().filter(version -> !version.getEffectiveBusinessDate().isAfter(day))
                .forEach(version -> selected.merge(version.getGroupId(), version,
                        (left, right) -> order.compare(left, right) >= 0 ? left : right));
        return new ArrayList<>(selected.values());
    }

    private void reconcile(SimpleUserInfo operator, Collection<Long> employeeIds, Set<Long> forceRebuildEmployeeIds) {
        LocalDate today = HrAttBusinessDate.of(new Date());
        List<HrAttGroupVersion> live = versions.liveVersions(operator.getOrgId(), today);
        if (live.isEmpty()) {
            return;
        }
        // 1. 一次装载受影响人员、资格、日期及全部相关配置；循环中只作内存匹配。
        Map<Long, HrAttGroupSnapshot> snapshots = store.load(operator.getOrgId(), live.stream().map(HrAttGroupVersion::getId).toList());
        Set<Long> changedEmployees = new HashSet<>(employeeIds);
        Set<Long> userIds = new LinkedHashSet<>(employees.selectList(new LambdaQueryWrapper<HrEmployeeFileBase>()
                        .eq(HrEmployeeFileBase::getOrgId, operator.getOrgId()).in(HrEmployeeFileBase::getId, employeeIds))
                .stream().map(HrEmployeeFileBase::getUserId).filter(Objects::nonNull).toList());
        // 解除或更换账号后仍要清理原用户的归属，不能只读取修改后的档案userId。
        snapshots.values().stream().flatMap(snapshot -> snapshot.getScopeItems().stream())
                .filter(item -> changedEmployees.contains(item.getEmployeeId())).map(HrAttGroupScopeItem::getUserId)
                .filter(Objects::nonNull).forEach(userIds::add);
        List<Long> users = List.copyOf(userIds);
        if (users.isEmpty()) {
            return;
        }
        Map<Long, HrAttActiveUserVo> staff = scopes.selectAttendanceEmployees(operator.getOrgId(), users, today).stream()
                .collect(Collectors.toMap(HrAttActiveUserVo::getUserId, Function.identity()));
        Set<Long> forceRebuildUsers = new HashSet<>();
        staff.forEach((userId, employee) -> {
            if (forceRebuildEmployeeIds.contains(employee.getEmployeeId())) {
                forceRebuildUsers.add(userId);
            }
        });
        snapshots.values().stream().flatMap(snapshot -> snapshot.getScopeItems().stream())
                .filter(item -> forceRebuildEmployeeIds.contains(item.getEmployeeId()))
                .map(HrAttGroupScopeItem::getUserId).filter(Objects::nonNull).forEach(forceRebuildUsers::add);
        Map<Long, HrEmployeeJobHistory> dates = histories.selectAttendanceDates(operator.getTenantId(), operator.getOrgId(),
                        employeeIds.stream().distinct().toList(), today).stream()
                .collect(Collectors.toMap(HrEmployeeJobHistory::getEmployeeId, Function.identity(), (first, ignored) -> first));
        Map<Long, Set<Long>> ancestors = scopeService.loadDeptAncestors(operator.getOrgId());
        Map<HrAttGroupVersion, HrAttGroupSnapshot> changes = new LinkedHashMap<>();
        Set<Long> affected = new HashSet<>(users);
        Set<LocalDate> changeDays = live.stream().map(HrAttGroupVersion::getEffectiveBusinessDate)
                .filter(date -> date.isAfter(today)).collect(Collectors.toCollection(LinkedHashSet::new));
        changeDays.add(today);
        for (LocalDate day : changeDays.stream().sorted().toList()) {
            List<HrAttGroupVersion> applicable = applicableVersions(live, day);
            List<HrAttGroupSnapshot> selected = applicable.stream().map(version -> snapshots.get(version.getId())).toList();
            Map<Long, HrAttGroupScope> winners = resolveWinners(day, selected, staff, dates, ancestors);
            for (HrAttGroupVersion old : applicable) {
                HrAttGroupSnapshot previousSnapshot = snapshots.get(old.getId());
                boolean hadMember = previousSnapshot.getScopeItems().stream()
                        .anyMatch(item -> affected.contains(item.getUserId()));
                boolean hasMember = winners.values().stream().anyMatch(scope -> Objects.equals(scope.getGroupVersionId(), old.getId()));
                if (!hadMember && !hasMember) {
                    continue;
                }
                // 显式深拷贝：JSON 往返会按 @JsonFormat 把 HH:mm 字段写成 "04:00" 再解析成脏值。
                HrAttGroupSnapshot copy = HrAttGroupSnapshotCopier.copy(previousSnapshot);
                boolean changed = copy.getScopeItems().removeIf(item -> affected.contains(item.getUserId()));
                for (Long userId : users) {
                    HrAttActiveUserVo employee = staff.get(userId);
                    HrAttGroupScope winner = winners.get(userId);
                    if (winner != null && Objects.equals(winner.getGroupVersionId(), old.getId())) {
                        HrAttGroupScopeItem item = new HrAttGroupScopeItem();
                        item.setGroupScopeId(winner.getId());
                        item.setGroupVersionId(old.getId());
                        item.setScopeUsage(winner.getScopeUsage());
                        item.setObjectType(winner.getObjectType());
                        item.setUserId(userId);
                        item.setEmployeeId(employee.getEmployeeId());
                        item.setDeptId(employee.getDeptId());
                        copy.getScopeItems().add(item);
                        changed = true;
                    }
                }
                boolean forceRebuild = previousSnapshot.getScopeItems().stream()
                        .anyMatch(item -> forceRebuildUsers.contains(item.getUserId()))
                        || winners.entrySet().stream().anyMatch(entry -> forceRebuildUsers.contains(entry.getKey())
                        && Objects.equals(entry.getValue().getGroupVersionId(), old.getId()));
                if (!forceRebuild && membershipKeys(copy).equals(membershipKeys(previousSnapshot))) {
                    changed = false;
                }
                if (changed) {
                    scopeService.synchronizeMemberScopes(copy);
                    HrAttGroupVersion target = BeanUtil.copyProperties(old, HrAttGroupVersion.class);
                    target.setEffectiveBusinessDate(day);
                    changes.put(target, copy);
                    snapshots.put(old.getId(), copy);
                }
            }
        }
        // 2. 版本、完整明细、人数、人员日目标及Outbox在原人事事务内一起保存。
        versions.replacePersonnel(operator, changes, today);
        log.info("人员考勤范围协调完成，orgId={}，employees={}，versions={}",
                operator.getOrgId(), employeeIds.size(), changes.size());
    }

    /**
     * 人事变化时保留仍有效的唯一直接指定归属；失去归属后只按部门或全部范围回落。
     */
    private Map<Long, HrAttGroupScope> resolveWinners(LocalDate day, List<HrAttGroupSnapshot> selected,
                                                      Map<Long, HrAttActiveUserVo> staff,
                                                      Map<Long, HrEmployeeJobHistory> dates,
                                                      Map<Long, Set<Long>> ancestors) {
        List<HrAttGroupScope> candidates = selected.stream().flatMap(snapshot -> snapshot.getScopes().stream()).toList();
        Map<Long, List<HrAttGroupScopeItem>> members = selected.stream().flatMap(snapshot -> snapshot.getScopeItems().stream())
                .collect(Collectors.groupingBy(HrAttGroupScopeItem::getUserId));
        Map<Long, HrAttGroupScope> result = new LinkedHashMap<>();
        staff.forEach((userId, employee) -> {
            HrEmployeeJobHistory history = dates.get(employee.getEmployeeId());
            if (history != null && history.getLeaveDate() != null
                    && HrAttBusinessDate.of(history.getLeaveDate()).isBefore(day)) {
                return;
            }
            List<HrAttGroupScopeItem> existing = members.getOrDefault(userId, List.of());
            HrAttGroupScope direct = existing.size() == 1 ? candidates.stream()
                    .filter(scope -> Objects.equals(scope.getId(), existing.get(0).getGroupScopeId()))
                    .filter(scope -> HrAttScopeObjectTypeEnum.USER.getCode().equals(scope.getObjectType()))
                    .filter(scope -> scopeService.matchDeclareLevel(scope, employee, ancestors) != null)
                    .findFirst().orElse(null) : null;
            HrAttGroupScope winner = direct != null ? direct : fallback.pickWinnerGroup(candidates, employee, ancestors);
            if (winner != null) {
                result.put(userId, winner);
            }
        });
        return result;
    }

    private Set<String> membershipKeys(HrAttGroupSnapshot snapshot) {
        return snapshot.getScopeItems().stream().map(item -> item.getUserId() + ":" + item.getEmployeeId()
                        + ":" + item.getDeptId() + ":" + item.getScopeUsage() + ":" + item.getGroupScopeId())
                .collect(Collectors.toSet());
    }

    private SecurityUserInfo systemUser(Long tenantId, Long orgId) {
        SecurityUserInfo user = new SecurityUserInfo();
        user.setTenantId(tenantId);
        user.setOrgId(orgId);
        user.setUserId(-1L);
        user.setRealName("系统");
        return user;
    }

    private void restore(SecurityUserInfo previous) {
        if (previous == null) {
            HuakeSecurityContextHolder.clearContext();
        } else {
            HuakeSecurityContextHolder.setContext(previous);
        }
    }
}
