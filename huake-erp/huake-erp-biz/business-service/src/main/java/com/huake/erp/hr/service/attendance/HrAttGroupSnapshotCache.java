package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.util.ReflectUtil;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttHolidayDateMapper;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.entity.attendance.HrAttGroupWorkday;
import com.huake.erp.hr.entity.attendance.HrAttHolidayDate;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.entity.attendance.HrAttShiftLateArrival;
import com.huake.erp.hr.entity.attendance.HrAttShiftRest;
import com.huake.erp.hr.entity.attendance.HrAttShiftRuleSnapshot;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.model.HrAttGroupSnapshot;
import com.huake.erp.hr.vo.dto.attendance.HrAttDayRuleVo;
import com.huake.erp.hr.vo.dto.attendance.HrAttPunchDayContext;
import com.huake.erp.hr.vo.resp.attendance.HrAttScopeOwnerVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 不可变关系型组版本缓存；公共日历按业务日期读取，不缓存人员日结果。
 *
 * @author lwk
 * @since 2026-10-15
 */
@Slf4j
@Service
public class HrAttGroupSnapshotCache {
    private final Cache<String, HrAttGroupSnapshot> snapshots = CacheBuilder.newBuilder()
            .maximumWeight(32L * 1024 * 1024)
            .weigher((String key, HrAttGroupSnapshot snapshot) -> weight(snapshot)).expireAfterAccess(15, TimeUnit.MINUTES).build();
    @Resource
    private HrAttGroupVersionStore store;
    @Resource
    private HrAttHolidayDateMapper holidayMapper;

    /**
     * 装配单个人员日配置。
     *
     * @param row      人员日
     * @param identity 明确选定的版本，无组为空
     * @return 独立上下文
     */
    public HrAttPunchDayContext resolve(HrAttDayResult row, HrAttGroupVersion identity) {
        return resolveBatch(List.of(row), identity == null ? Map.of() : Map.of(identity.getId(), identity)).get(row.getUserId());
    }

    /**
     * 按目标版本装配运行上下文。
     *
     * @param rows       同组织人员日
     * @param identities 版本ID索引
     * @return 用户ID到独立上下文
     */
    public Map<Long, HrAttPunchDayContext> resolveBatch(List<HrAttDayResult> rows, Map<Long, HrAttGroupVersion> identities) {
        return resolveRows(rows, identities, false, false);
    }

    /**
     * 按已计算版本和日期依据装配统计/导出，不用当前配置拼接旧结果。
     *
     * @param rows       同组织人员日
     * @param identities 版本ID索引
     * @return 日结果ID到独立上下文
     */
    public Map<Long, HrAttPunchDayContext> resolveCalculated(List<HrAttDayResult> rows,
                                                             Map<Long, HrAttGroupVersion> identities) {
        return resolveRows(rows, identities, true, true);
    }

    private Map<Long, HrAttPunchDayContext> resolveRows(List<HrAttDayResult> rows,
                                                        Map<Long, HrAttGroupVersion> identities, boolean calculated, boolean byRow) {
        if (rows.isEmpty()) {
            return Map.of();
        }
        Long orgId = rows.get(0).getOrgId();
        Map<Long, HrAttGroupSnapshot> loaded = loadSnapshots(rows.get(0), identities.values());
        List<LocalDate> dates = rows.stream().map(row -> HrAttBusinessDate.of(row.getAttendanceDate())).distinct().toList();
        List<HrAttHolidayDate> holidays = holidayMapper.selectEffectiveDates(orgId, dates);
        // 历史或已计算上下文只读冻结的日期类型和实际班次，不读取今日的日期规则。
        List<Long> extraShifts = rows.stream().filter(row -> calculated || HrAttBusinessDate.of(row.getAttendanceDate()).isBefore(today()))
                .map(HrAttDayResult::getShiftVersionId).filter(Objects::nonNull).distinct().toList();
        Map<Long, HrAttShiftRuleSnapshot> frozen = store.loadShifts(orgId, extraShifts);
        Map<Long, HrAttPunchDayContext> result = new HashMap<>();
        for (HrAttDayResult row : rows) {
            if (!Objects.equals(orgId, row.getOrgId()) || !Objects.equals(rows.get(0).getTenantId(), row.getTenantId())) {
                throw changed();
            }
            Long id = calculated ? row.getGroupVersionId() : row.getTargetGroupVersionId();
            HrAttGroupVersion version = id == null ? null : identities.get(id);
            if (id != null && version == null) {
                throw changed();
            }
            HrAttGroupSnapshot snapshot = id == null ? null : loaded.get(id);
            HrAttPunchDayContext context = context(row, version, snapshot, holidays);
            if ((calculated || HrAttBusinessDate.of(row.getAttendanceDate()).isBefore(today())) && row.getDateType() != null) {
                HrAttDayRuleVo rule = new HrAttDayRuleVo();
                rule.setDateType(row.getDateType());
                context.setCalendarDateKind(row.getCalendarDateKind());
                context.setCalendarHolidayName(row.getCalendarHolidayName());
                HrAttShiftRuleSnapshot shift = row.getShiftVersionId() == null ? null : frozen.get(row.getShiftVersionId());
                if (row.getShiftVersionId() != null && shift == null) {
                    throw changed();
                }
                context.setShiftSnapshot(shift == null ? null : copyShift(shift));
                rule.setShift(context.getShiftSnapshot() == null ? null : context.getShiftSnapshot().getShift());
                context.setDayRule(rule);
            }
            result.put(byRow ? row.getId() : row.getUserId(), context);
        }
        return result;
    }

    /**
     * 配置解析共享版本缓存，不为每个员工重复装载六类组明细。
     *
     * @param orgId      组织ID
     * @param identities 已选定的版本
     * @return 不对外修改的配置聚合
     */
    public Map<Long, HrAttGroupSnapshot> loadVersions(Long orgId, Collection<HrAttGroupVersion> identities) {
        if (identities.isEmpty()) {
            return Map.of();
        }
        HrAttDayResult owner = new HrAttDayResult();
        owner.setOrgId(orgId);
        owner.setTenantId(identities.iterator().next().getTenantId());
        return loadSnapshots(owner, identities);
    }

    private Map<Long, HrAttGroupSnapshot> loadSnapshots(HrAttDayResult row, Collection<HrAttGroupVersion> identities) {
        Map<Long, HrAttGroupSnapshot> loaded = new HashMap<>();
        List<Long> missing = identities.stream().filter(version -> {
            if (!Objects.equals(version.getOrgId(), row.getOrgId()) || !Objects.equals(version.getTenantId(), row.getTenantId())) {
                throw changed();
            }
            HrAttGroupSnapshot hit = snapshots.getIfPresent(key(version));
            if (hit != null) {
                loaded.put(version.getId(), hit);
            }
            return hit == null;
        }).map(HrAttGroupVersion::getId).toList();
        Map<Long, HrAttGroupSnapshot> fresh = store.load(row.getOrgId(), missing);
        loaded.putAll(fresh);
        for (HrAttGroupVersion version : identities) {
            HrAttGroupSnapshot snapshot = loaded.get(version.getId());
            if (snapshot == null) {
                throw changed();
            }
            if (fresh.containsKey(version.getId())) {
                publishAfterCommit(key(version), snapshot);
            }
        }
        // 名称属于稳定主档，不把缓存中旧名称作为跨版本名称来源。
        Map<Long, HrAttGroup> names = store.names(row.getOrgId(), identities.stream().map(HrAttGroupVersion::getGroupId).distinct().toList());
        loaded.replaceAll((id, snapshot) -> {
            HrAttGroupSnapshot view = BeanUtil.copyProperties(snapshot, HrAttGroupSnapshot.class);
            HrAttGroup group = copy(snapshot.getGroup(), HrAttGroup.class);
            HrAttGroup name = names.get(group.getId());
            if (name != null) {
                group.setGroupName(name.getGroupName());
                group.setVersionNo(name.getVersionNo());
            }
            view.setGroup(group);
            return view;
        });
        return loaded;
    }

    private void publishAfterCommit(String key, HrAttGroupSnapshot snapshot) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    snapshots.put(key, snapshot);
                }
            });
        } else {
            snapshots.put(key, snapshot);
        }
    }

    private HrAttPunchDayContext context(HrAttDayResult row, HrAttGroupVersion version, HrAttGroupSnapshot source,
                                         List<HrAttHolidayDate> holidays) {
        HrAttPunchDayContext context = new HrAttPunchDayContext();
        context.setBusinessDate(row.getAttendanceDate());
        context.setDayResult(row.getId() == null ? null : row);
        HrAttScopeOwnerVo owner = BeanUtil.copyProperties(row, HrAttScopeOwnerVo.class);
        owner.setGroupId(version == null ? null : version.getGroupId());
        owner.setNeedPunch(source != null && source.getScopeItems().stream().anyMatch(item ->
                Objects.equals(item.getUserId(), row.getUserId()) && Integer.valueOf(1).equals(item.getScopeUsage()))
                && source.getScopeItems().stream().noneMatch(item ->
                Objects.equals(item.getUserId(), row.getUserId()) && Integer.valueOf(2).equals(item.getScopeUsage())));
        context.setOwner(owner);
        if (source == null) {
            return context;
        }
        HrAttGroupSnapshot snapshot = BeanUtil.copyProperties(source, HrAttGroupSnapshot.class);
        List<HrAttHolidayDate> actualHolidays = holidays;
        if (row.getId() != null && HrAttBusinessDate.of(row.getAttendanceDate()).isBefore(today())) {
            HrAttHolidayDate frozen = new HrAttHolidayDate();
            frozen.setHolidayDate(row.getAttendanceDate());
            frozen.setDateKind(row.getCalendarDateKind());
            frozen.setHolidayName(row.getCalendarHolidayName());
            actualHolidays = row.getCalendarDateKind() == null ? List.of() : List.of(frozen);
        }
        snapshot.setHolidays(actualHolidays);
        context.setCalendarHolidayName(actualHolidays.stream()
                .filter(value -> HrAttBusinessDate.isSameDay(value.getHolidayDate(), row.getAttendanceDate()))
                .reduce((left, right) -> right).map(HrAttHolidayDate::getHolidayName).orElse(null));
        context.setCalendarDateKind(actualHolidays.stream()
                .filter(value -> HrAttBusinessDate.isSameDay(value.getHolidayDate(), row.getAttendanceDate()))
                .reduce((left, right) -> right).map(HrAttHolidayDate::getDateKind).orElse(null));
        context.setGroup(copy(source.getGroup(), HrAttGroup.class));
        context.setGroupVersionId(version.getId());
        context.setGroupVersionNo(version.getGroupVersionNo());
        context.setWorkdays(source.getWorkdays().stream().map(value -> copy(value, HrAttGroupWorkday.class)).toList());
        context.setShifts(source.getShifts().stream().map(this::copyShift).toList());
        HrAttDayRuleVo rule = HrAttGroupSnapshotResolver.resolve(snapshot, row.getAttendanceDate());
        if (rule != null && rule.getShift() != null) {
            Long id = rule.getShift().getShiftVersionId();
            HrAttShiftRuleSnapshot shift = context.getShifts().stream()
                    .filter(value -> Objects.equals(value.getShift().getShiftVersionId(), id)).findFirst().orElseThrow(this::changed);
            rule.setShift(shift.getShift());
            context.setShiftSnapshot(shift);
        }
        context.setDayRule(rule);
        return context;
    }

    private HrAttShiftRuleSnapshot copyShift(HrAttShiftRuleSnapshot source) {
        HrAttShiftRuleSnapshot shift = new HrAttShiftRuleSnapshot();
        shift.setShift(copy(source.getShift(), HrAttShift.class));
        shift.setSegments(source.getSegments().stream().map(value -> copy(value, HrAttShiftSegment.class)).toList());
        shift.setRests(source.getRests().stream().map(value -> copy(value, HrAttShiftRest.class)).toList());
        shift.setLateArrivals(source.getLateArrivals().stream().map(value -> copy(value, HrAttShiftLateArrival.class)).toList());
        return shift;
    }

    private <T> T copy(T source, Class<T> type) {
        if (source == null) {
            return null;
        }
        T target = ReflectUtil.newInstance(type);
        BeanUtil.copyProperties(source, target, CopyOptions.create()
                .setFieldValueEditor((name, value) -> value instanceof Date date ? date.clone() : value));
        return target;
    }


    private static int weight(HrAttGroupSnapshot snapshot) {
        // 估算对象/引用开销控制容量，不把关系型聚合重新序列化成JSON计算权重。
        long bytes = 2048L + snapshot.getScopeItems().size() * 512L + snapshot.getScopes().size() * 384L
                + snapshot.getSpecialDates().size() * 256L + snapshot.getWorkdays().size() * 192L
                + snapshot.getPlaces().size() * 1024L + snapshot.getWifis().size() * 512L
                + snapshot.getShifts().stream().mapToLong(shift -> 1024L + shift.getSegments().size() * 384L
                + shift.getRests().size() * 256L + shift.getLateArrivals().size() * 192L).sum();
        return (int) Math.min(Integer.MAX_VALUE, bytes);
    }

    private String key(HrAttGroupVersion version) {
        return version.getTenantId() + ":" + version.getOrgId() + ":" + version.getId() + ":" + version.getGroupVersionNo();
    }

    private LocalDate today() {
        return HrAttBusinessDate.of(new Date());
    }

    private ServiceException changed() {
        return new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
    }
}
