package com.huake.erp.hr.service.attendance;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttGroupMapper;
import com.huake.erp.hr.dao.attendance.HrAttGroupVersionMapper;
import com.huake.erp.hr.dao.attendance.HrAttShiftMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.entity.attendance.HrAttGroupVersion;
import com.huake.erp.hr.entity.attendance.HrAttShift;
import com.huake.erp.hr.entity.attendance.HrAttWifi;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.model.HrAttGroupSnapshot;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 不可变考勤组版本保存及共享内容传播；未来版本直接可选，不存在到期激活状态。
 *
 * @author lwk
 * @since 2026-10-14
 */
@Slf4j
@Service
public class HrAttGroupVersionService extends ServiceImpl<HrAttGroupVersionMapper, HrAttGroupVersion> {
    @Resource
    private HrAttGroupMapper groupMapper;
    @Resource
    private HrAttShiftMapper shiftMapper;
    @Resource
    private HrAttGroupVersionStore store;
    @Resource
    private HrAttConfigRecalcService configRecalcService;

    /**
     * 先锁稳定组织行，再按稳定ID锁管理主档，保护首组创建和跨组范围协调。
     *
     * @param orgId 组织ID
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void lockOrganization(Long orgId) {
        // 空组织也必须有锁，不能让并发创建的首批考勤组分别固定同一个员工。
        if (baseMapper.lockOrganization(orgId) == null) {
            throw new ServiceException(HrErrorCode.HR_SELECTED_BILL_NOT_EXIST);
        }
        // ponytail: 配置按组织串行；同时核对事务快照，拒绝人事长事务在等锁后沿用旧归属。
        Map<Long, Integer> locked = baseMapper.lockGroups(orgId).stream()
                .collect(Collectors.toMap(HrAttGroup::getId, HrAttGroup::getVersionNo));
        Map<Long, Integer> visible = groupMapper.selectList(new LambdaQueryWrapper<HrAttGroup>()
                        .eq(HrAttGroup::getOrgId, orgId)).stream()
                .collect(Collectors.toMap(HrAttGroup::getId, HrAttGroup::getVersionNo));
        if (!locked.equals(visible)) {
            throw new ServiceException(HrErrorCode.HR_ATT_VERSION_CONFLICT);
        }
    }

    /**
     * 保存完整组级字段；调用方随后插入六类明细并调用complete。
     *
     * @param group           已完成主档CAS的内存视图
     * @param operator        操作人
     * @param day             生效业务日
     * @param replaceSameDate 是否替换该生效日期的未来安排；立即保存只取消此后日期
     * @return 新增不可变版本
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public HrAttGroupVersion append(HrAttGroup group, SimpleUserInfo operator, LocalDate day, boolean replaceSameDate) {
        // 1. 管理员保存替代原未来安排，不覆盖已经保存的内容。
        baseMapper.update(null, new LambdaUpdateWrapper<HrAttGroupVersion>()
                .eq(HrAttGroupVersion::getOrgId, operator.getOrgId()).eq(HrAttGroupVersion::getGroupId, group.getId())
                .eq(HrAttGroupVersion::getCancelFlag, 0)
                .ge(HrAttGroupVersion::getEffectiveBusinessDate, replaceSameDate ? day : day.plusDays(1))
                .set(HrAttGroupVersion::getCancelFlag, 1));
        HrAttGroupVersion version = BeanUtil.copyProperties(group, HrAttGroupVersion.class);
        version.setId(null);
        version.setGroupId(group.getId());
        version.setEffectiveBusinessDate(day);
        Map<Long, Long> max = maxNumbers(operator.getOrgId(), List.of(group.getId()));
        version.setGroupVersionNo(Math.addExact(max.getOrDefault(group.getId(), 0L), 1));
        fillVersion(version, operator);
        baseMapper.insert(version);
        group.setGroupVersionId(version.getId());
        group.setGroupVersionNo(version.getGroupVersionNo());
        return version;
    }

    /**
     * 在唯一人员归属协调完成后汇总新版本人数，并在原事务登记配置重算。
     *
     * @param version  新管理版本
     * @param operator 操作人
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void complete(HrAttGroupVersion version, SimpleUserInfo operator) {
        // 1. 归属协调完成后，汇总新版本的固定成员人数。
        HrAttGroupSnapshot winner = decode(version);
        // 新版本尚未提交，汇总与同事务创建的固定明细一致；已提交版本不再改内容。
        baseMapper.update(null, new LambdaUpdateWrapper<HrAttGroupVersion>()
                .eq(HrAttGroupVersion::getId, version.getId()).eq(HrAttGroupVersion::getOrgId, operator.getOrgId())
                .set(HrAttGroupVersion::getNeedPunchCount, winner.getScopeItems().stream()
                        .filter(row -> Integer.valueOf(1).equals(row.getScopeUsage())).count())
                .set(HrAttGroupVersion::getNoPunchCount, winner.getScopeItems().stream()
                        .filter(row -> Integer.valueOf(2).equals(row.getScopeUsage())).count()));
        // 2. 跨组迁移和回落已在完整明细保存后统一协调；此处仅登记本组的新配置。
        List<HrAttGroupVersion> changed = List.of(version);
        LocalDate nowDay = today();
        LocalDate effectiveDay = version.getEffectiveBusinessDate();
        if (!effectiveDay.isAfter(nowDay)) {
            configRecalcService.publish(operator, effectiveDay, changed.stream()
                    .filter(row -> !row.getEffectiveBusinessDate().isAfter(effectiveDay)).toList(), "考勤组配置生效");
            // 保存跨越午夜时，同时适配新自然日已生成的旧计划；不把原生效日改成消费/提交日。
            if (effectiveDay.isBefore(nowDay)) {
                configRecalcService.publish(operator, nowDay, changed.stream()
                        .filter(row -> !row.getEffectiveBusinessDate().isAfter(nowDay)).toList(), "考勤组跨日保存适配");
            }
        }
        // 连带组已由人员协调登记，此处适配本组次日预生成结果。
        configRecalcService.publish(operator, nowDay.plusDays(1), changed.stream()
                .filter(row -> !row.getEffectiveBusinessDate().isAfter(nowDay.plusDays(1))).toList(), "考勤组次日预生成适配");
        log.info("考勤组版本保存完成，groupId={}, versionId={}, effectiveDay={}",
                version.getGroupId(), version.getId(), version.getEffectiveBusinessDate());
    }

    /**
     * 当前及未来的真实引用版本；同一生效日只保留最后一次未取消配置。
     *
     * @param orgId 组织ID
     * @param day   起始业务日
     * @return 当前适用版本与之后排定的版本
     */
    public List<HrAttGroupVersion> liveVersions(Long orgId, LocalDate day) {
        List<HrAttGroupVersion> current = baseMapper.selectApplicableForOrg(orgId, day);
        Set<Long> alive = groupMapper.selectList(new LambdaQueryWrapper<HrAttGroup>()
                .eq(HrAttGroup::getOrgId, orgId)).stream().map(HrAttGroup::getId).collect(Collectors.toSet());
        if (alive.isEmpty()) {
            return List.of();
        }
        List<HrAttGroupVersion> future = baseMapper.selectList(new LambdaQueryWrapper<HrAttGroupVersion>()
                .eq(HrAttGroupVersion::getOrgId, orgId).eq(HrAttGroupVersion::getCancelFlag, 0)
                .eq(HrAttGroupVersion::getDeleteFlag, 0).gt(HrAttGroupVersion::getEffectiveBusinessDate, day)
                .in(HrAttGroupVersion::getGroupId, alive));
        Map<String, HrAttGroupVersion> byDate = new HashMap<>();
        future.forEach(row -> byDate.merge(row.getGroupId() + ":" + row.getEffectiveBusinessDate(), row,
                (left, right) -> left.getGroupVersionNo() > right.getGroupVersionNo() ? left : right));
        List<HrAttGroupVersion> result = new ArrayList<>(current);
        result.addAll(byDate.values());
        return result.stream().sorted(Comparator.comparing(HrAttGroupVersion::getGroupId)
                .thenComparing(HrAttGroupVersion::getEffectiveBusinessDate)).toList();
    }

    /**
     * 共享班次更新仅替换实际引用，当前与未来分别生成新版本，历史不动。
     *
     * @param groups   实时引用稳定组集合
     * @param operator 操作人
     * @param shiftId  稳定班次ID；为空为公共日历变化，不创建组版本
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public void refreshShared(Collection<Long> groups, SimpleUserInfo operator, Long shiftId) {
        LocalDate actionDay = today();
        lockOrganization(operator.getOrgId());
        List<HrAttGroupVersion> live = liveVersions(operator.getOrgId(), actionDay).stream()
                .filter(row -> groups.contains(row.getGroupId())).toList();
        if (shiftId == null) {
            publishRuleDays(operator, actionDay, live, "公共日历变更");
            return;
        }
        HrAttShift shift = shiftMapper.selectLatest(shiftId);
        if (shift == null || !Objects.equals(shift.getOrgId(), operator.getOrgId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        Map<Long, HrAttGroupSnapshot> snapshots = store.load(operator.getOrgId(), live.stream().map(HrAttGroupVersion::getId).toList());
        Map<Long, Long> max = maxNumbers(operator.getOrgId(), new ArrayList<>(groups));
        Map<HrAttGroupVersion, HrAttGroupSnapshot> changes = new LinkedHashMap<>();
        for (HrAttGroupVersion old : live) {
            HrAttGroupSnapshot snapshot = snapshots.get(old.getId());
            boolean referenced = snapshot.getWorkdays().stream().anyMatch(row -> Objects.equals(row.getShiftId(), shiftId))
                    || snapshot.getSpecialDates().stream().anyMatch(row -> Objects.equals(row.getShiftId(), shiftId)
                    && !HrAttBusinessDate.of(row.getSpecialDate()).isBefore(actionDay));
            if (!referenced) {
                continue;
            }
            snapshot.getWorkdays().stream().filter(row -> Objects.equals(row.getShiftId(), shiftId))
                    .forEach(row -> row.setShiftVersionId(shift.getShiftVersionId()));
            snapshot.getSpecialDates().stream().filter(row -> Objects.equals(row.getShiftId(), shiftId)
                            && !HrAttBusinessDate.of(row.getSpecialDate()).isBefore(actionDay))
                    .forEach(row -> row.setShiftVersionId(shift.getShiftVersionId()));
            if (Objects.equals(snapshot.getGroup().getQuickShiftId(), shiftId)) {
                snapshot.getGroup().setQuickShiftVersionId(shift.getShiftVersionId());
            }
            HrAttGroupVersion replacement = prepareReplacement(snapshot, old,
                    old.getEffectiveBusinessDate().isAfter(actionDay) ? old.getEffectiveBusinessDate() : actionDay, operator, max);
            changes.put(replacement, snapshot);
        }
        persistReplacements(changes, operator);
        publishRuleDays(operator, actionDay, new ArrayList<>(changes.keySet()), "共享班次修改");
    }


    /**
     * 共享Wi-Fi重新采集后复制真实引用的当前和未来组版本。
     *
     * @param wifi            最新共享Wi-Fi
     * @param operator        操作人
     * @param editedVersionId 本事务正在替换的具体组版本；其他当前/未来版本仍需传播
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void refreshWifi(HrAttWifi wifi, SimpleUserInfo operator, Long editedVersionId) {
        LocalDate actionDay = today();
        lockOrganization(operator.getOrgId());
        List<HrAttGroupVersion> live = liveVersions(operator.getOrgId(), actionDay).stream()
                .filter(row -> !Objects.equals(row.getId(), editedVersionId)).toList();
        Map<Long, HrAttGroupSnapshot> snapshots = store.load(operator.getOrgId(), live.stream().map(HrAttGroupVersion::getId).toList());
        Map<Long, Long> max = maxNumbers(operator.getOrgId(), live.stream().map(HrAttGroupVersion::getGroupId).distinct().toList());
        Map<HrAttGroupVersion, HrAttGroupSnapshot> changes = new LinkedHashMap<>();
        for (HrAttGroupVersion old : live) {
            HrAttGroupSnapshot snapshot = snapshots.get(old.getId());
            if (snapshot.getWifis().stream().noneMatch(row -> Objects.equals(row.getWifiId(), wifi.getId()))) {
                continue;
            }
            snapshot.getWifis().stream().filter(row -> Objects.equals(row.getWifiId(), wifi.getId())).forEach(row -> {
                row.setSsid(wifi.getSsid());
                row.setBssid(wifi.getBssid());
            });
            HrAttGroupVersion replacement = prepareReplacement(snapshot, old,
                    old.getEffectiveBusinessDate().isAfter(actionDay) ? old.getEffectiveBusinessDate() : actionDay, operator, max);
            changes.put(replacement, snapshot);
        }
        persistReplacements(changes, operator);
        publishRuleDays(operator, actionDay, new ArrayList<>(changes.keySet()), "共享Wi-Fi修改");
    }

    private void publishRuleDays(SimpleUserInfo operator, LocalDate actionDay,
                                 List<HrAttGroupVersion> versions, String reason) {
        configRecalcService.publishRules(operator, actionDay, versions.stream()
                .filter(row -> !row.getEffectiveBusinessDate().isAfter(actionDay)).toList(), reason);
        LocalDate nowDay = today();
        if (actionDay.isBefore(nowDay)) {
            configRecalcService.publishRules(operator, nowDay, versions.stream()
                    .filter(row -> !row.getEffectiveBusinessDate().isAfter(nowDay)).toList(), reason);
        }
        // 次日版本可能引用另一共享班次/日历，不能仅沿用当日版本集合。
        if (!actionDay.equals(nowDay.plusDays(1))) {
            configRecalcService.publishRules(operator, nowDay.plusDays(1), versions.stream()
                    .filter(row -> !row.getEffectiveBusinessDate().isAfter(nowDay.plusDays(1))).toList(), reason);
        }
    }

    /**
     * 人员异动复用版本、范围明细、人数和Outbox的完整保存链路。
     *
     * @param operator 操作人及可信组织
     * @param changes 原适用版本到调整后独立组聚合
     * @param day 本次实际人员变化的业务日，不能因跨午夜保存而重取日期
     */
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public void replacePersonnel(SimpleUserInfo operator, Map<HrAttGroupVersion, HrAttGroupSnapshot> changes, LocalDate day) {
        if (changes.isEmpty()) {
            return;
        }
        Map<Long, Long> max = maxNumbers(operator.getOrgId(), changes.keySet().stream()
                .map(HrAttGroupVersion::getGroupId).distinct().toList());
        Map<HrAttGroupVersion, HrAttGroupSnapshot> replacements = new LinkedHashMap<>();
        changes.forEach((old, snapshot) -> replacements.put(prepareReplacement(snapshot, old,
                old.getEffectiveBusinessDate().isAfter(day) ? old.getEffectiveBusinessDate() : day, operator, max), snapshot));
        persistReplacements(replacements, operator);
        publishRuleDays(operator, day, new ArrayList<>(replacements.keySet()), "人员考勤归属变更");
        log.info("人员考勤归属版本保存完成，orgId={}，versions={}", operator.getOrgId(), replacements.size());
    }

    private HrAttGroupVersion prepareReplacement(HrAttGroupSnapshot snapshot, HrAttGroupVersion old, LocalDate day,
                                                 SimpleUserInfo operator, Map<Long, Long> max) {
        HrAttGroupVersion version = BeanUtil.copyProperties(snapshot.getGroup(), HrAttGroupVersion.class);
        // 六类明细要在批量版本插入前关联新版本ID，预生成父版本雪花主键。
        version.setId(IdWorker.getId());
        version.setGroupId(old.getGroupId());
        version.setEffectiveBusinessDate(day);
        version.setGroupVersionNo(max.merge(old.getGroupId(), 1L, Long::sum));
        version.setNeedPunchCount((int) snapshot.getScopeItems().stream()
                .filter(row -> Integer.valueOf(1).equals(row.getScopeUsage())).count());
        version.setNoPunchCount((int) snapshot.getScopeItems().stream()
                .filter(row -> Integer.valueOf(2).equals(row.getScopeUsage())).count());
        fillVersion(version, operator);
        return version;
    }

    private void persistReplacements(Map<HrAttGroupVersion, HrAttGroupSnapshot> changes, SimpleUserInfo operator) {
        if (changes.isEmpty()) {
            return;
        }
        List<Long> canceled = changes.values().stream().map(HrAttGroupSnapshot::getGroup)
                .filter(group -> HrAttBusinessDate.of(group.getEffectiveTime()).isAfter(today()))
                .map(HrAttGroup::getGroupVersionId).distinct().toList();
        if (!canceled.isEmpty()) {
            baseMapper.update(null, new LambdaUpdateWrapper<HrAttGroupVersion>().eq(HrAttGroupVersion::getOrgId, operator.getOrgId())
                    .in(HrAttGroupVersion::getId, canceled).set(HrAttGroupVersion::getCancelFlag, 1));
        }
        baseMapper.insert(new ArrayList<>(changes.keySet()));
        store.copyDetailsBatch(changes, operator);
        List<Long> groups = changes.keySet().stream().map(HrAttGroupVersion::getGroupId).distinct().toList();
        groupMapper.update(null, new LambdaUpdateWrapper<HrAttGroup>().eq(HrAttGroup::getOrgId, operator.getOrgId())
                .in(HrAttGroup::getId, groups).setSql("version_no = version_no + 1")
                .set(HrAttGroup::getUpdateBy, operator.getUserId()).set(HrAttGroup::getUpdateTime, new Date()));
    }

    private void fillVersion(HrAttGroupVersion version, SimpleUserInfo operator) {
        version.setCancelFlag(0);
        version.setDeleteFlag(0);
        version.setOrgId(operator.getOrgId());
        version.setTenantId(operator.getTenantId());
        version.setCreateBy(operator.getUserId());
        version.setUpdateBy(operator.getUserId());
        version.setCreateTime(new Date());
        version.setUpdateTime(new Date());
    }

    private Map<Long, Long> maxNumbers(Long orgId, List<Long> ids) {
        return ids.isEmpty() ? new HashMap<>() : baseMapper.selectMaxVersionNoByGroups(orgId, ids).stream()
                .collect(Collectors.toMap(HrAttGroupVersion::getGroupId, HrAttGroupVersion::getGroupVersionNo));
    }

    private LocalDate today() {
        return HrAttBusinessDate.of(new Date());
    }

    /**
     * 按日期批量选择适用组版本。
     *
     * @param orgId    组织ID
     * @param groupIds 稳定组ID
     * @param date     业务日
     * @return 按稳定组ID索引
     */
    public Map<Long, HrAttGroupVersion> applicableVersions(Long orgId, Collection<Long> groupIds, Date date) {
        return groupIds.isEmpty() ? Map.of() : baseMapper.selectApplicable(orgId, new ArrayList<>(groupIds),
                HrAttBusinessDate.of(date)).stream().collect(Collectors.toMap(HrAttGroupVersion::getGroupId, Function.identity()));
    }

    /**
     * 装配关系型完整版本，不解析大JSON。
     *
     * @param version 组版本
     * @return 完整内存聚合
     */
    public HrAttGroupSnapshot decode(HrAttGroupVersion version) {
        return store.load(version.getOrgId(), List.of(version.getId())).get(version.getId());
    }
}
