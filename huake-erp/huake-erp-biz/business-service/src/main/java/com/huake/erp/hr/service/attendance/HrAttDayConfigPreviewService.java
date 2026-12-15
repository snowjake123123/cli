package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttGroupScopeMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupVersionMapper;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttGroupScopeItem;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.model.HrAttGroupSnapshot;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.resp.attendance.HrAttActiveUserVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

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
 * 按目标日期选择唯一组版本，再匹配保存时固定成员；不依赖日结果或到期激活。
 *
 * @author lwk
 * @since 2026-10-19
 */
@Slf4j
@Service
public class HrAttDayConfigPreviewService {
    @Resource
    private HrAttGroupVersionMapper versionMapper;
    @Resource
    private HrAttGroupScopeMapper scopeMapper;
    @Resource
    private HrAttGroupSnapshotCache snapshotCache;

    /** 按员工查当天适用的固定归属，只装载命中的组快照。 */
    HrAttPunchDayContext resolveOne(Long orgId, Long userId, LocalDate day) {
        List<Long> userIds = List.of(userId);
        HrAttActiveUserVo employee = scopeMapper.selectAttendanceEmployees(orgId, userIds, day).stream()
                .collect(Collectors.toMap(HrAttActiveUserVo::getUserId, Function.identity())).get(userId);
        List<HrAttGroupVersion> versions = employee == null ? List.of()
                : versionMapper.selectApplicableForUser(orgId, userId, day);
        if (versions.size() > 1) {
            throw scopeConflict(userId, versions.stream().map(HrAttGroupVersion::getId).toList());
        }
        HrAttActiveUserVo identity = employee == null
                ? scopeMapper.selectEmployeeIdentities(orgId, userIds).stream().reduce((first, last) -> last).orElse(null)
                : employee;
        HrAttDayResult row = previewRow(orgId, userId, day, identity);
        Map<Long, HrAttGroupVersion> identities = Map.of();
        if (!versions.isEmpty()) {
            HrAttGroupVersion version = versions.get(0);
            row.setTargetGroupVersionId(version.getId());
            row.setTenantId(version.getTenantId());
            identities = Map.of(version.getId(), version);
        }
        HrAttPunchDayContext context = snapshotCache.resolveBatch(List.of(row), identities).get(userId);
        context.setPersonnelEligible(employee != null);
        return context;
    }

    /**
     * 批量只读解析日期归属，今日/未来/消息复核共用同一选版规则。
     *
     * @param orgId   可信组织ID
     * @param userIds 用户集合
     * @param day     目标业务日
     * @return 用户到独立上下文
     */
    public Map<Long, HrAttPunchDayContext> resolve(Long orgId, Collection<Long> userIds, LocalDate day) {
        return resolve(orgId, userIds, day, day, false);
    }

    /**
     * 批量计算共享预载；单人归属冲突只跳过其模板，由员工锁内严格装载独立报错。
     *
     * @param orgId   可信组织ID
     * @param userIds 用户集合
     * @param day     目标业务日
     * @return 可安全预载的用户上下文，冲突用户不进入映射
     */
    public Map<Long, HrAttPunchDayContext> resolveForBatch(Long orgId, Collection<Long> userIds, LocalDate day) {
        return resolve(orgId, userIds, day, day, true);
    }

    /**
     * 缺少历史人员日结果时，按当前有效成员范围和配置解析用于申请的临时上下文。
     *
     * @param orgId       组织ID
     * @param userIds     用户集合
     * @param businessDay 目标业务日期
     * @return 当前考勤组配置在目标日期的解析结果
     */
    public Map<Long, HrAttPunchDayContext> resolveWithCurrentConfiguration(Long orgId,
                                                                            Collection<Long> userIds,
                                                                            LocalDate businessDay) {
        return resolve(orgId, userIds, HrAttBusinessDate.of(new Date()), businessDay, false);
    }

    private Map<Long, HrAttPunchDayContext> resolve(Long orgId, Collection<Long> userIds,
                                                    LocalDate configurationDay, LocalDate businessDay,
                                                    boolean skipConflictUsers) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        List<HrAttGroupVersion> versions = versionMapper.selectApplicableForOrg(orgId, configurationDay);
        Map<Long, HrAttGroupVersion> identities = versions.stream().collect(Collectors.toMap(HrAttGroupVersion::getId, Function.identity()));
        Map<Long, HrAttGroupSnapshot> snapshots = snapshotCache.loadVersions(orgId, identities.values());
        Set<Long> requestedUsers = new HashSet<>(userIds);
        Map<Long, List<HrAttGroupScopeItem>> members = snapshots.values().stream().flatMap(value -> value.getScopeItems().stream())
                .filter(item -> requestedUsers.contains(item.getUserId())).collect(Collectors.groupingBy(HrAttGroupScopeItem::getUserId));
        Map<Long, HrAttActiveUserVo> employees = scopeMapper.selectAttendanceEmployees(orgId, userIds, configurationDay).stream()
                .collect(Collectors.toMap(HrAttActiveUserVo::getUserId, Function.identity()));
        // 资格失效不代表基础资料消失；仅对未命中人员批量补资料，归属仍由有效资格决定。
        Map<Long, HrAttActiveUserVo> identitiesByUser = new HashMap<>(employees);
        List<Long> missingUsers = userIds.stream().filter(id -> !employees.containsKey(id)).distinct().toList();
        if (!missingUsers.isEmpty()) {
            scopeMapper.selectEmployeeIdentities(orgId, missingUsers)
                    .forEach(employee -> identitiesByUser.put(employee.getUserId(), employee));
        }
        List<HrAttDayResult> rows = new ArrayList<>();
        for (Long userId : userIds) {
            Long winner;
            try {
                winner = employees.containsKey(userId)
                        ? chooseFixed(members.getOrDefault(userId, List.of())) : null;
            } catch (ServiceException exception) {
                if (!skipConflictUsers) {
                    throw exception;
                }
                // 只隔离批量预载冲突，后续单人计算仍按严格规则重新校验并计入失败
                log.warn("员工归属冲突，跳过批量预载模板，orgId={}，day={}，userId={}", orgId, businessDay, userId);
                continue;
            }
            HrAttDayResult row = previewRow(orgId, userId, businessDay, identitiesByUser.get(userId));
            if (winner != null) {
                row.setTargetGroupVersionId(winner);
                row.setTenantId(identities.get(winner).getTenantId());
            } else if (!versions.isEmpty()) {
                row.setTenantId(versions.get(0).getTenantId());
            }
            rows.add(row);
        }
        // 不同用户可能没有归属，但版本加载仍以同一可信组织的租户隔离；无组全批不读配置。
        Map<Long, HrAttPunchDayContext> result = snapshotCache.resolveBatch(rows, identities);
        result.forEach((userId, context) -> context.setPersonnelEligible(employees.containsKey(userId)));
        log.debug("日期配置解析完成，orgId={}, day={}, users={}, versions={}", orgId, businessDay, result.size(), versions.size());
        return result;
    }

    private HrAttDayResult previewRow(Long orgId, Long userId, LocalDate day, HrAttActiveUserVo identity) {
        HrAttDayResult row = identity == null ? new HrAttDayResult() : BeanUtil.copyProperties(identity, HrAttDayResult.class);
        row.setId(null);
        row.setOrgId(orgId);
        row.setUserId(userId);
        row.setAttendanceDate(HrAttBusinessDate.startOfDay(day));
        return row;
    }


    /**
     * 从该日固定成员中读取唯一归属；两种用途不能成为跨组择优的理由。
     *
     * @param userId 用户ID
     * @param snapshots 该日各组唯一适用版本
     * @return 唯一组版本ID；未归组时为空
     * @throws ServiceException 存在多个实际归属时提示规则变化
     */
    public Long chooseFixed(Long userId, Collection<HrAttGroupSnapshot> snapshots) {
        return chooseFixed(snapshots.stream().flatMap(snapshot -> snapshot.getScopeItems().stream())
                .filter(item -> Objects.equals(item.getUserId(), userId)).toList());
    }

    private Long chooseFixed(List<HrAttGroupScopeItem> members) {
        List<Long> groups = members.stream().map(HrAttGroupScopeItem::getGroupVersionId).distinct().toList();
        if (groups.size() > 1) {
            throw scopeConflict(members.get(0).getUserId(), groups);
        }
        return groups.isEmpty() ? null : groups.get(0);
    }

    private ServiceException scopeConflict(Long userId, List<Long> versions) {
        log.error("员工同业务日存在多个实际考勤归属，userId={}，groupVersionIds={}", userId, versions);
        return new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
    }

    /**
     * 员工锁内轻量复核批量模板，版本或资格变化时交给完整解析。
     *
     * @param orgId    组织ID
     * @param userId   用户ID
     * @param day      业务日期
     * @param template 批量模板
     * @return 是否仍匹配权威日期归属
     */
    public boolean matches(Long orgId, Long userId, LocalDate day, HrAttPunchDayContext template) {
        if (template == null || template.getOwner() == null || !Objects.equals(template.getOwner().getUserId(), userId)
                || !Objects.equals(HrAttBusinessDate.of(template.getBusinessDate()), day)) {
            return false;
        }
        List<HrAttGroupVersion> candidates = versionMapper.selectApplicableForUser(orgId, userId, day);
        if (candidates.isEmpty()) {
            return template.getGroupVersionId() == null;
        }
        if (candidates.size() != 1) {
            return false;
        }
        HrAttGroupVersion selected = candidates.get(0);
        boolean exempt = Integer.valueOf(2).equals(selected.getUserScopeUsage());
        return Objects.equals(selected.getId(), template.getGroupVersionId())
                && Objects.equals(selected.getGroupVersionNo(), template.getGroupVersionNo())
                && Objects.equals(template.getOwner().getNeedPunch(), !exempt);
    }

    /**
     * 批量模板复用相同日期选版。
     *
     * @param orgId   组织ID
     * @param userIds 用户集合
     * @param day     业务日期
     * @return 只读上下文
     */
    public Map<Long, HrAttPunchDayContext> preload(Long orgId, Collection<Long> userIds, LocalDate day) {
        return resolve(orgId, userIds, day);
    }
}
