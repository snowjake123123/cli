package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttDayResultMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupVersionMapper;
import com.huake.erp.hr.dao.attendance.HrAttHolidayDateMapper;
import com.huake.erp.hr.entity.attendance.HrAttDayResult;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.entity.attendance.HrAttHolidayDate;
import com.huake.erp.hr.entity.attendance.HrAttShiftRuleSnapshot;
import com.huake.erp.hr.enums.attendance.HrAttHolidayDateKindEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.model.HrAttGroupSnapshot;
import com.huake.erp.hr.vo.dto.attendance.HrAttDayRuleVo;
import com.huake.erp.model.base.msg.HrErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 业务日期规则统一读取组版本明细与该日公共日历，班次仅从明确版本解析。
 *
 * @author lwk
 * @since 2026-09-23
 */
@Slf4j
@Service
public class HrAttDayRuleService {
    @Resource
    private HrAttGroupVersionMapper versionMapper;
    @Resource
    private HrAttGroupVersionStore store;
    @Resource
    private HrAttHolidayDateMapper holidayMapper;
    @Resource
    private HrAttGroupMapper groupMapper;
    @Resource
    private HrAttDayResultMapper resultMapper;
    @Resource
    private HrAttDayConfigPreviewService previewService;
    @Resource
    private HrAttGroupSnapshotCache snapshotCache;

    /**
     * 解析组在指定业务日期的适用规则。
     *
     * @param group 稳定组身份
     * @param orgId 组织ID
     * @param date  业务日期
     * @return 日期规则
     */
    public HrAttDayRuleVo resolve(HrAttGroup group, Long orgId, Date date) {
        return resolveBatch(group, orgId, List.of(date)).get(HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(date)));
    }

    /**
     * 跨日选择各日适用版本，一次读取组版本、关系明细及目标日历。
     *
     * @param group 稳定组身份
     * @param orgId 组织ID
     * @param dates 业务日期集合
     * @return 业务日零点到规则
     */
    public Map<Date, HrAttDayRuleVo> resolveBatch(HrAttGroup group, Long orgId, Collection<Date> dates) {
        if (group == null || dates.isEmpty()) {
            return Map.of();
        }
        List<HrAttGroupVersion> versions = versionMapper.selectList(new LambdaQueryWrapper<HrAttGroupVersion>()
                .eq(HrAttGroupVersion::getOrgId, orgId).eq(HrAttGroupVersion::getGroupId, group.getId())
                .eq(HrAttGroupVersion::getDeleteFlag, 0).eq(HrAttGroupVersion::getCancelFlag, 0)
                .le(HrAttGroupVersion::getEffectiveBusinessDate, dates.stream().map(HrAttBusinessDate::of).max(Comparator.naturalOrder()).orElseThrow()));
        var snapshots = store.load(orgId, versions.stream().map(HrAttGroupVersion::getId).toList());
        List<HrAttHolidayDate> holidays = holidayMapper.selectEffectiveDates(orgId, dates.stream().map(HrAttBusinessDate::of).distinct().toList());
        Map<Date, HrAttDayRuleVo> result = new LinkedHashMap<>();
        for (Date date : dates) {
            Date day = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(date));
            HrAttGroupVersion version = versions.stream().filter(row -> !row.getEffectiveBusinessDate().isAfter(HrAttBusinessDate.of(day)))
                    .max(Comparator.comparing(HrAttGroupVersion::getEffectiveBusinessDate).thenComparing(HrAttGroupVersion::getGroupVersionNo)).orElse(null);
            if (version == null) {
                continue;
            }
            var snapshot = snapshots.get(version.getId());
            snapshot.setHolidays(holidays);
            HrAttDayRuleVo rule = HrAttGroupSnapshotResolver.resolve(snapshot, day);
            rule.setGroupAssigned(true);
            result.put(day, rule);
        }
        return result;
    }

    /**
     * 申请按每个业务日读取真实归属；历史使用冻结日依据，未来不依赖日结果。
     *
     * @param orgId  组织ID
     * @param userId 申请人员用户ID
     * @param dates  申请业务日期集合
     * @return 业务日零点到日期规则
     */
    public Map<Date, HrAttDayRuleVo> resolveUserBatch(Long orgId, Long userId, Collection<Date> dates) {
        return resolveUserBatch(orgId, userId, dates, false, false);
    }

    /**
     * 日历批量预览今日及未来排班；未归组日期留空，不伪造工作日或休息日。
     *
     * @param orgId 当前组织
     * @param userId 登录用户
     * @param dates 今日及未来日期
     * @return 有明确排班依据的日期规则
     */
    public Map<Date, HrAttDayRuleVo> previewUserBatch(Long orgId, Long userId, Collection<Date> dates) {
        return resolveUserBatch(orgId, userId, dates, true, false);
    }

    /**
     * 解析申请区间内的组规则；未归组按组织日历兜底，历史缺行按当前组配置兜底。
     *
     * @param orgId 可信组织ID
     * @param userId 申请人员用户ID
     * @param dates 申请涉及的业务日期
     * @return 各业务日期的规则
     */
    public Map<Date, HrAttDayRuleVo> resolveApplicationUserBatch(Long orgId, Long userId,
                                                                  Collection<Date> dates) {
        return resolveUserBatch(orgId, userId, dates, true, true);
    }

    /**
     * 批量读取冻结依据和适用版本；申请专用入口额外支持无组日历兜底与历史缺行回退。
     *
     * @param orgId 组织ID
     * @param userId 用户ID
     * @param dates 业务日期
     * @param allowUnassigned 是否允许未归组日期
     * @param allowCurrentFallback 是否允许缺历史结果时按当前组配置兜底
     * @return 日期规则映射
     */
    private Map<Date, HrAttDayRuleVo> resolveUserBatch(Long orgId, Long userId, Collection<Date> dates,
                                                       boolean allowUnassigned, boolean allowCurrentFallback) {
        if (dates.isEmpty()) {
            return Map.of();
        }
        // 1. 批量读取人员日、适用版本元数据与固定明细，禁止逐日期查最新主档。
        List<LocalDate> days = dates.stream().map(HrAttBusinessDate::of).distinct().sorted().toList();
        LocalDate today = HrAttBusinessDate.of(new Date());
        Map<LocalDate, HrAttDayResult> frozen = resultMapper.selectUserDates(orgId, userId, days).stream()
                .collect(Collectors.toMap(row -> HrAttBusinessDate.of(row.getAttendanceDate()), Function.identity()));
        List<HrAttGroupVersion> all = versionMapper.selectList(new LambdaQueryWrapper<HrAttGroupVersion>()
                .eq(HrAttGroupVersion::getOrgId, orgId).eq(HrAttGroupVersion::getDeleteFlag, 0)
                .le(HrAttGroupVersion::getEffectiveBusinessDate, days.get(days.size() - 1)));
        List<HrAttGroupVersion> currentVersions = allowCurrentFallback
                ? versionMapper.selectApplicableForOrg(orgId, today).stream()
                .collect(Collectors.toMap(HrAttGroupVersion::getGroupId, Function.identity(),
                        (left, right) -> Comparator.comparing(HrAttGroupVersion::getEffectiveBusinessDate)
                                .thenComparing(HrAttGroupVersion::getGroupVersionNo).compare(left, right) >= 0
                                ? left : right))
                .values().stream().toList() : List.of();
        Set<Long> alive = groupMapper.selectList(new LambdaQueryWrapper<HrAttGroup>()
                .eq(HrAttGroup::getOrgId, orgId)).stream().map(HrAttGroup::getId).collect(Collectors.toSet());
        Map<LocalDate, List<HrAttGroupVersion>> byDate = new LinkedHashMap<>();
        Set<Long> ids = new HashSet<>();
        currentVersions.forEach(row -> ids.add(row.getId()));
        for (LocalDate day : days) {
            if (day.isBefore(today)) {
                HrAttDayResult row = frozen.get(day);
                if (row == null && !allowCurrentFallback) {
                    throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
                }
                if (row != null && row.getGroupVersionId() != null) {
                    ids.add(row.getGroupVersionId());
                }
                continue;
            }
            Map<Long, HrAttGroupVersion> selected = new HashMap<>();
            all.stream().filter(row -> alive.contains(row.getGroupId()) && Integer.valueOf(0).equals(row.getCancelFlag())
                    && !row.getEffectiveBusinessDate().isAfter(day)).forEach(row -> selected.merge(row.getGroupId(), row,
                    (left, right) -> Comparator.comparing(HrAttGroupVersion::getEffectiveBusinessDate)
                            .thenComparing(HrAttGroupVersion::getGroupVersionNo).compare(left, right) >= 0 ? left : right));
            byDate.put(day, new ArrayList<>(selected.values()));
            selected.values().forEach(row -> ids.add(row.getId()));
        }
        Map<Long, HrAttGroupVersion> identities = all.stream().filter(row -> ids.contains(row.getId()))
                .collect(Collectors.toMap(HrAttGroupVersion::getId, Function.identity()));
        currentVersions.forEach(row -> identities.put(row.getId(), row));
        Map<Long, HrAttGroupSnapshot> snapshots = snapshotCache.loadVersions(orgId, identities.values());
        List<HrAttGroupSnapshot> currentSnapshots = currentVersions.stream().map(row -> snapshots.get(row.getId()))
                .filter(Objects::nonNull).toList();
        Map<Long, HrAttShiftRuleSnapshot> actual = store.loadShifts(orgId, frozen.values().stream()
                .map(HrAttDayResult::getShiftVersionId).filter(Objects::nonNull).distinct().toList());
        List<HrAttHolidayDate> holidays = holidayMapper.selectEffectiveDates(orgId, days);
        // 2. 每天仅做内存选版和日期规则计算；历史直接使用冻结班次与日期类型。
        Map<Date, HrAttDayRuleVo> result = new LinkedHashMap<>();
        for (LocalDate day : days) {
            HrAttDayRuleVo rule;
            if (day.isBefore(today)) {
                HrAttDayResult row = frozen.get(day);
                if (row == null) {
                    Long id = previewService.chooseFixed(userId, currentSnapshots);
                    if (id == null) {
                        rule = organizationCalendarRule(day, holidays);
                    } else {
                        HrAttGroupSnapshot snapshot = BeanUtil.copyProperties(snapshots.get(id), HrAttGroupSnapshot.class);
                        snapshot.setHolidays(holidays);
                        rule = HrAttGroupSnapshotResolver.resolve(snapshot, HrAttBusinessDate.startOfDay(day));
                        rule.setGroupAssigned(true);
                    }
                } else if (row.getGroupVersionId() == null) {
                    rule = row.getDateType() == null ? organizationCalendarRule(day, holidays) : new HrAttDayRuleVo();
                    if (row.getDateType() != null) {
                        rule.setDateType(row.getDateType());
                        rule.setGroupAssigned(false);
                    }
                } else {
                    rule = new HrAttDayRuleVo();
                    rule.setDateType(row.getDateType());
                    rule.setGroupAssigned(true);
                    HrAttShiftRuleSnapshot shift = row.getShiftVersionId() == null ? null : actual.get(row.getShiftVersionId());
                    rule.setShift(shift == null ? null : shift.getShift());
                }
            } else {
                List<HrAttGroupSnapshot> candidates = byDate.get(day).stream().map(row -> snapshots.get(row.getId())).toList();
                Long id = previewService.chooseFixed(userId, candidates);
                if (id == null) {
                    if (allowUnassigned && allowCurrentFallback) {
                        rule = organizationCalendarRule(day, holidays);
                    } else if (allowUnassigned) {
                        continue;
                    } else {
                        throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_NO_GROUP);
                    }
                } else {
                    HrAttGroupSnapshot snapshot = BeanUtil.copyProperties(snapshots.get(id), HrAttGroupSnapshot.class);
                    snapshot.setHolidays(holidays);
                    rule = HrAttGroupSnapshotResolver.resolve(snapshot, HrAttBusinessDate.startOfDay(day));
                    rule.setGroupAssigned(true);
                }
            }
            result.put(HrAttBusinessDate.startOfDay(day), rule);
        }
        return result;
    }

    /**
     * 按组织节假日和自然周规则解析无考勤组日期。
     *
     * @param day      业务日期
     * @param holidays 组织生效节假日
     * @return 无班次的日期规则
     */
    private HrAttDayRuleVo organizationCalendarRule(LocalDate day, List<HrAttHolidayDate> holidays) {
        HrAttHolidayDate holiday = holidays.stream()
                .filter(item -> HrAttBusinessDate.isSameDay(item.getHolidayDate(),
                        HrAttBusinessDate.startOfDay(day)))
                .reduce((left, right) -> right).orElse(null);
        HrAttDayRuleVo rule = new HrAttDayRuleVo();
        rule.setGroupAssigned(false);
        if (holiday != null) {
            rule.setDateType(HrAttHolidayDateKindEnum.fromValue(holiday.getDateKind()).toDateType());
        } else {
            rule.setDateType(day.getDayOfWeek().getValue() <= DayOfWeek.FRIDAY.getValue() ? 1 : 2);
        }
        return rule;
    }

    /**
     * 批量解析多个明确组版本的同日规则。
     *
     * @param groups 已选定版本的内存组视图
     * @param orgId  组织ID
     * @param date   业务日期
     * @return 稳定组ID到规则
     */
    public Map<Long, HrAttDayRuleVo> resolveGroups(List<HrAttGroup> groups, Long orgId, Date date) {
        var snapshots = store.load(orgId, groups.stream().map(HrAttGroup::getGroupVersionId).filter(Objects::nonNull).distinct().toList());
        List<HrAttHolidayDate> holidays = holidayMapper.selectEffectiveDates(orgId, List.of(HrAttBusinessDate.of(date)));
        Map<Long, HrAttDayRuleVo> result = new LinkedHashMap<>();
        snapshots.values().forEach(snapshot -> {
            snapshot.setHolidays(holidays);
            result.put(snapshot.getGroup().getId(), HrAttGroupSnapshotResolver.resolve(snapshot, date));
        });
        return result;
    }
}
