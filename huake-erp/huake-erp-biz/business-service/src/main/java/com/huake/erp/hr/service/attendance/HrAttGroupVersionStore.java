package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttGroupMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupPlaceMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupScopeItemMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupScopeMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupSpecialDateMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupVersionMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupWifiMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupWorkdayMapper;
import com.huake.erp.hr.dao.attendance.HrAttShiftLateArrivalMapper;
import com.huake.erp.hr.dao.attendance.HrAttShiftMapper;
import com.huake.erp.hr.dao.attendance.HrAttShiftRestMapper;
import com.huake.erp.hr.dao.attendance.HrAttShiftSegmentMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.entity.attendance.HrAttGroupPlace;
import com.huake.erp.hr.entity.attendance.HrAttGroupScope;
import com.huake.erp.hr.entity.attendance.HrAttGroupScopeItem;
import com.huake.erp.hr.entity.attendance.HrAttGroupSpecialDate;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.entity.attendance.HrAttGroupWifi;
import com.huake.erp.hr.entity.attendance.HrAttGroupWorkday;
import com.huake.erp.hr.entity.attendance.HrAttShiftRuleSnapshot;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.model.HrAttGroupSnapshot;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 关系型组版本聚合装载与完整明细复制；不保存JSON副本，不读取最新班次替换历史引用。
 *
 * @author lwk
 * @since 2026-10-19
 */
@Slf4j
@Service
public class HrAttGroupVersionStore {
    @Resource
    private HrAttGroupMapper groupMapper;
    @Resource
    private HrAttGroupVersionMapper groupVersionMapper;
    @Resource
    private HrAttGroupWorkdayMapper groupWorkdayMapper;
    @Resource
    private HrAttGroupSpecialDateMapper groupSpecialDateMapper;
    @Resource
    private HrAttGroupScopeMapper groupScopeMapper;
    @Resource
    private HrAttGroupScopeItemMapper groupScopeItemMapper;
    @Resource
    private HrAttGroupPlaceMapper groupPlaceMapper;
    @Resource
    private HrAttGroupWifiMapper groupWifiMapper;
    @Resource
    private HrAttShiftMapper shiftMapper;
    @Resource
    private HrAttShiftSegmentMapper shiftSegmentMapper;
    @Resource
    private HrAttShiftRestMapper shiftRestMapper;
    @Resource
    private HrAttShiftLateArrivalMapper shiftLateArrivalMapper;

    /**
     * 一次批量装载版本与所有引用明细，循环中只组装内存关系。
     *
     * @param orgId 组织ID
     * @param ids   组版本ID
     * @return 按组版本ID索引的独立聚合
     */
    public Map<Long, HrAttGroupSnapshot> load(Long orgId, Collection<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        // 版本仅持久化负责人ID，复用批量身份查询关联当前姓名，避免删列后仍读取旧列。
        List<HrAttGroupVersion> versions = groupVersionMapper.selectIdentities(orgId, new ArrayList<>(ids));
        if (versions.size() != ids.stream().distinct().count()) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        Map<Long, HrAttGroup> roots = groupMapper.selectIdentities(orgId, versions.stream().map(HrAttGroupVersion::getGroupId)
                .distinct().toList()).stream().collect(Collectors.toMap(HrAttGroup::getId, Function.identity()));
        Map<Long, HrAttGroupSnapshot> result = new LinkedHashMap<>();
        for (HrAttGroupVersion version : versions) {
            HrAttGroup group = BeanUtil.copyProperties(version, HrAttGroup.class);
            group.setId(version.getGroupId());
            group.setGroupVersionId(version.getId());
            group.setGroupVersionNo(version.getGroupVersionNo());
            group.setEffectiveTime(HrAttBusinessDate.startOfDay(version.getEffectiveBusinessDate()));
            HrAttGroup root = roots.get(version.getGroupId());
            if (root != null) {
                group.setGroupName(root.getGroupName());
                group.setVersionNo(root.getVersionNo());
            }
            HrAttGroupSnapshot snapshot = new HrAttGroupSnapshot();
            snapshot.setGroup(group);
            result.put(version.getId(), snapshot);
        }
        // 1. 六类明细均按显式版本读取，不通过最新管理主档反推。
        groupWorkdayMapper.selectList(new LambdaQueryWrapper<HrAttGroupWorkday>()
                .eq(HrAttGroupWorkday::getOrgId, orgId).in(HrAttGroupWorkday::getGroupVersionId, ids)).forEach(row -> {
            HrAttGroupSnapshot snapshot = result.get(row.getGroupVersionId());
            if (snapshot != null) {
                row.setGroupId(snapshot.getGroup().getId());
                snapshot.getWorkdays().add(row);
            }
        });
        groupSpecialDateMapper.selectList(new LambdaQueryWrapper<HrAttGroupSpecialDate>()
                .eq(HrAttGroupSpecialDate::getOrgId, orgId).in(HrAttGroupSpecialDate::getGroupVersionId, ids)).forEach(row -> {
            HrAttGroupSnapshot snapshot = result.get(row.getGroupVersionId());
            if (snapshot != null) {
                row.setGroupId(snapshot.getGroup().getId());
                snapshot.getSpecialDates().add(row);
            }
        });
        groupScopeMapper.selectList(new LambdaQueryWrapper<HrAttGroupScope>()
                .eq(HrAttGroupScope::getOrgId, orgId).in(HrAttGroupScope::getGroupVersionId, ids)).forEach(row -> {
            HrAttGroupSnapshot snapshot = result.get(row.getGroupVersionId());
            if (snapshot != null) {
                row.setGroupId(snapshot.getGroup().getId());
                snapshot.getScopes().add(row);
            }
        });
        groupScopeItemMapper.selectList(new LambdaQueryWrapper<HrAttGroupScopeItem>()
                .eq(HrAttGroupScopeItem::getOrgId, orgId).in(HrAttGroupScopeItem::getGroupVersionId, ids)).forEach(row -> {
            HrAttGroupSnapshot snapshot = result.get(row.getGroupVersionId());
            if (snapshot != null) {
                row.setGroupId(snapshot.getGroup().getId());
                snapshot.getScopeItems().add(row);
            }
        });
        groupPlaceMapper.selectList(new LambdaQueryWrapper<HrAttGroupPlace>()
                .eq(HrAttGroupPlace::getOrgId, orgId).in(HrAttGroupPlace::getGroupVersionId, ids)).forEach(row -> {
            HrAttGroupSnapshot snapshot = result.get(row.getGroupVersionId());
            if (snapshot != null) {
                row.setGroupId(snapshot.getGroup().getId());
                snapshot.getPlaces().add(row);
            }
        });
        groupWifiMapper.selectList(new LambdaQueryWrapper<HrAttGroupWifi>()
                .eq(HrAttGroupWifi::getOrgId, orgId).in(HrAttGroupWifi::getGroupVersionId, ids)).forEach(row -> {
            HrAttGroupSnapshot snapshot = result.get(row.getGroupVersionId());
            if (snapshot != null) {
                row.setGroupId(snapshot.getGroup().getId());
                snapshot.getWifis().add(row);
            }
        });
        // 2. 先收集明确班次版本，再批量读取三类同版本子表。
        List<Long> shifts = result.values().stream().flatMap(snapshot -> {
            List<Long> references = new ArrayList<>();
            snapshot.getWorkdays().forEach(row -> references.add(row.getShiftVersionId()));
            snapshot.getSpecialDates().forEach(row -> references.add(row.getShiftVersionId()));
            references.add(snapshot.getGroup().getQuickShiftVersionId());
            return references.stream();
        }).filter(Objects::nonNull).distinct().toList();
        Map<Long, HrAttShiftRuleSnapshot> rules = loadShifts(orgId, shifts);
        for (HrAttGroupSnapshot snapshot : result.values()) {
            List<Long> references = new ArrayList<>();
            snapshot.getWorkdays().forEach(row -> {
                references.add(row.getShiftVersionId());
                HrAttShiftRuleSnapshot rule = row.getShiftVersionId() == null ? null : rules.get(row.getShiftVersionId());
                row.setShiftId(rule == null ? null : rule.getShift().getId());
            });
            snapshot.getSpecialDates().forEach(row -> {
                references.add(row.getShiftVersionId());
                HrAttShiftRuleSnapshot rule = row.getShiftVersionId() == null ? null : rules.get(row.getShiftVersionId());
                row.setShiftId(rule == null ? null : rule.getShift().getId());
            });
            Long quick = snapshot.getGroup().getQuickShiftVersionId();
            references.add(quick);
            snapshot.getGroup().setQuickShiftId(quick == null || !rules.containsKey(quick) ? null : rules.get(quick).getShift().getId());
            snapshot.setShifts(references.stream().filter(Objects::nonNull).distinct().map(rules::get)
                    .filter(Objects::nonNull).collect(Collectors.toCollection(ArrayList::new)));
        }
        log.debug("关系型组版本装载完成，orgId={}, versions={}, shifts={}", orgId, result.size(), rules.size());
        return result;
    }

    /**
     * 显式装载不可变班次版本及同版本全部子表。
     *
     * @param orgId 组织ID
     * @param ids   班次版本ID集合
     * @return 按班次版本ID索引
     */
    public Map<Long, HrAttShiftRuleSnapshot> loadShifts(Long orgId, List<Long> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, HrAttShiftRuleSnapshot> result = new HashMap<>();
        shiftMapper.selectByVersionIds(orgId, ids).forEach(shift -> {
            HrAttShiftRuleSnapshot rule = new HrAttShiftRuleSnapshot();
            rule.setShift(shift);
            rule.setSegments(new ArrayList<>());
            rule.setRests(new ArrayList<>());
            rule.setLateArrivals(new ArrayList<>());
            result.put(shift.getShiftVersionId(), rule);
        });
        if (result.size() != ids.size()) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        shiftSegmentMapper.listByVersionIds(ids, orgId).forEach(row -> result.get(row.getShiftVersionId()).getSegments().add(row));
        shiftRestMapper.listByVersionIds(ids, orgId).forEach(row -> result.get(row.getShiftVersionId()).getRests().add(row));
        shiftLateArrivalMapper.listByVersionIds(ids, orgId).forEach(row -> result.get(row.getShiftVersionId()).getLateArrivals().add(row));
        return result;
    }


    /**
     * 批量读取主档统一名称，含已删除身份的历史展示。
     *
     * @param orgId 组织ID
     * @param ids   稳定组ID集合
     * @return 身份名称
     */
    public Map<Long, HrAttGroup> names(Long orgId, List<Long> ids) {
        return ids.isEmpty() ? Map.of() : groupMapper.selectIdentities(orgId, ids).stream()
                .collect(Collectors.toMap(HrAttGroup::getId, Function.identity()));
    }

    /**
     * 为已经插入的新组版本复制完整明细，重映射声明主键；不修改来源记录。
     *
     * @param snapshot 独立聚合，可以在调用前做规则替换或人员裁剪
     * @param target   新组版本
     * @param operator 操作人
     */
    public void copyDetails(HrAttGroupSnapshot snapshot, HrAttGroupVersion target, SimpleUserInfo operator) {
        copyDetailsBatch(Map.of(target, snapshot), operator);
    }

    /**
     * 将替代版本的六类明细统一批量写入，循环仅重映射内存关联。
     *
     * @param changes  新版本到独立来源聚合
     * @param operator 操作人
     */
    public void copyDetailsBatch(Map<HrAttGroupVersion, HrAttGroupSnapshot> changes, SimpleUserInfo operator) {
        Date now = new Date();
        List<HrAttGroupWorkday> allWorkday = new ArrayList<>();
        List<HrAttGroupSpecialDate> allSpecialDate = new ArrayList<>();
        List<HrAttGroupScope> allScope = new ArrayList<>();
        List<HrAttGroupScopeItem> allScopeItem = new ArrayList<>();
        List<HrAttGroupPlace> allPlace = new ArrayList<>();
        List<HrAttGroupWifi> allWifi = new ArrayList<>();
        changes.forEach((target, snapshot) -> {
            Map<Long, Long> scopes = new HashMap<>();
            snapshot.getScopes().forEach(row -> {
                Long old = row.getId();
                // 批量明细插入前要关联新声明，因此预生成声明雪花ID。
                row.setId(IdWorker.getId());
                scopes.put(old, row.getId());
            });
            snapshot.getScopeItems().forEach(row -> row.setGroupScopeId(scopes.get(row.getGroupScopeId())));
            snapshot.getWorkdays().forEach(row -> {
                row.setId(null);
                row.setGroupVersionId(target.getId());
                row.setOrgId(target.getOrgId());
                row.setTenantId(target.getTenantId());
                row.setCreateBy(operator.getUserId());
                row.setCreateTime(now);
            });
            allWorkday.addAll(snapshot.getWorkdays());
            snapshot.getSpecialDates().forEach(row -> {
                row.setId(null);
                row.setGroupVersionId(target.getId());
                row.setOrgId(target.getOrgId());
                row.setTenantId(target.getTenantId());
                row.setCreateBy(operator.getUserId());
                row.setCreateTime(now);
            });
            allSpecialDate.addAll(snapshot.getSpecialDates());
            snapshot.getScopes().forEach(row -> {

                row.setGroupVersionId(target.getId());
                row.setOrgId(target.getOrgId());
                row.setTenantId(target.getTenantId());
                row.setCreateBy(operator.getUserId());
                row.setCreateTime(now);
            });
            allScope.addAll(snapshot.getScopes());
            snapshot.getScopeItems().forEach(row -> {
                row.setId(null);
                row.setGroupVersionId(target.getId());
                row.setOrgId(target.getOrgId());
                row.setTenantId(target.getTenantId());
                row.setCreateBy(operator.getUserId());
                row.setCreateTime(now);
            });
            allScopeItem.addAll(snapshot.getScopeItems());
            snapshot.getPlaces().forEach(row -> {
                row.setId(null);
                row.setGroupVersionId(target.getId());
                row.setOrgId(target.getOrgId());
                row.setTenantId(target.getTenantId());
                row.setCreateBy(operator.getUserId());
                row.setCreateTime(now);
            });
            allPlace.addAll(snapshot.getPlaces());
            snapshot.getWifis().forEach(row -> {
                row.setId(null);
                row.setGroupVersionId(target.getId());
                row.setOrgId(target.getOrgId());
                row.setTenantId(target.getTenantId());
                row.setCreateBy(operator.getUserId());
                row.setCreateTime(now);
            });
            allWifi.addAll(snapshot.getWifis());
        });
        if (!allWorkday.isEmpty()) {
            groupWorkdayMapper.insert(allWorkday);
        }
        if (!allSpecialDate.isEmpty()) {
            groupSpecialDateMapper.insert(allSpecialDate);
        }
        if (!allScope.isEmpty()) {
            groupScopeMapper.insert(allScope);
        }
        if (!allScopeItem.isEmpty()) {
            groupScopeItemMapper.insert(allScopeItem);
        }
        if (!allPlace.isEmpty()) {
            groupPlaceMapper.insert(allPlace);
        }
        if (!allWifi.isEmpty()) {
            groupWifiMapper.insert(allWifi);
        }
    }
}
