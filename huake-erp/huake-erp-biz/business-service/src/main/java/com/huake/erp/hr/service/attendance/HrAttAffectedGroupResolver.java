package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.hr.dao.attendance.HrAttGroupMapper;
import com.huake.erp.hr.entity.attendance.HrAttGroup;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 按当前及未来适用版本筛选配置变更影响的稳定组，不在历史明细中寻找实时引用。
 *
 * @author lwk
 * @since 2026-10-14
 */
@Component
@Slf4j
public class HrAttAffectedGroupResolver {

    @Resource
    private HrAttGroupMapper groupMapper;
    @Resource
    private HrAttGroupVersionService versionService;


    /**
     * 查找公共日历变化影响的当前及未来稳定组，包含关闭自动排休的组。
     *
     * <p>所有组均保存并校验原始公共日历性质，关闭自动排休只影响日期规则计算，
     * 不能跳过日结果中日历依据的刷新。</p>
     *
     * @param orgId 组织ID
     * @return 需要刷新日历依据的去重组ID
     */
    public Set<Long> groupsUsingCalendar(Long orgId) {
        if (!JHLongUtil.isNotNullOrZero(orgId)) {
            return Set.of();
        }
        return versionService.liveVersions(orgId, HrAttBusinessDate.of(new Date())).stream()
                .map(row -> row.getGroupId()).collect(Collectors.toSet());
    }

    /**
     * 过滤出仍然存在且未删除的物理组行。
     *
     * <p>删除与抢人场景下，候选集合里可能混入已经下线的行。
     * 一次 {@code IN} 查询批量判定，不逐行回查。</p>
     *
     * @param orgId  组织ID
     * @param rowIds 候选物理组行ID
     * @return 仍存活且未删除的物理组行ID
     */
    public Set<Long> filterAliveRows(Long orgId, Collection<Long> rowIds) {
        Set<Long> rows = new LinkedHashSet<>();
        List<Long> ids = normalize(rowIds);
        if (orgId == null || ids.isEmpty()) {
            return rows;
        }
        groupMapper.selectList(new LambdaQueryWrapper<HrAttGroup>()
                        .eq(HrAttGroup::getOrgId, orgId)
                        .eq(HrAttGroup::getDeleteFlag, 0)
                        .in(HrAttGroup::getId, ids))
                .forEach(row -> rows.add(row.getId()));
        return rows;
    }

    private List<Long> normalize(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return ids.stream().filter(Objects::nonNull).distinct().toList();
    }

    private void addIfPresent(Set<Long> target, Long value) {
        if (value != null) {
            target.add(value);
        }
    }
}
