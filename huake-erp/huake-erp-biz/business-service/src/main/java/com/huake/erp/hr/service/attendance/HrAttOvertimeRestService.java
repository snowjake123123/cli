package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttOvertimeRestMapper;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeRest;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 行政考勤加班固定休息时段服务。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Service
public class HrAttOvertimeRestService extends ServiceImpl<HrAttOvertimeRestMapper, HrAttOvertimeRest> {

    /**
     * 按dateRuleId查询。
     *
     * @param dateRuleId dateRuleIdID
     * @param orgId 组织ID
     * @return 列表
     */
    public List<HrAttOvertimeRest> listByDateRuleId(Long dateRuleId, Long orgId) {
        return list(new LambdaQueryWrapper<HrAttOvertimeRest>()
                .eq(HrAttOvertimeRest::getDateRuleId, dateRuleId)
                .eq(HrAttOvertimeRest::getOrgId, orgId));
    }

    /**
     * 按dateRuleId集合批量查询（详情/列表聚合回填，避免逐条查询）。
     *
     * @param dateRuleIds dateRuleId集合
     * @param orgId       组织ID
     * @return 列表
     */
    public List<HrAttOvertimeRest> listByDateRuleIds(List<Long> dateRuleIds, Long orgId) {
        if (CollUtil.isEmpty(dateRuleIds)) {
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<HrAttOvertimeRest>()
                .in(HrAttOvertimeRest::getDateRuleId, dateRuleIds)
                .eq(HrAttOvertimeRest::getOrgId, orgId));
    }

    /**
     * 按dateRuleId删除（整体重写前调用）。
     *
     * @param dateRuleId dateRuleIdID
     * @param orgId 组织ID
     */
    public void removeByDateRuleId(Long dateRuleId, Long orgId) {
        remove(new LambdaQueryWrapper<HrAttOvertimeRest>()
                .eq(HrAttOvertimeRest::getDateRuleId, dateRuleId)
                .eq(HrAttOvertimeRest::getOrgId, orgId));
    }

    /**
     * 按dateRuleId集合批量删除（删除规则时一次IN批量逻辑删除）。
     *
     * @param dateRuleIds dateRuleId集合，可为空
     * @param orgId       组织ID
     */
    public void removeByDateRuleIds(List<Long> dateRuleIds, Long orgId) {
        if (CollUtil.isEmpty(dateRuleIds)) {
            return;
        }
        remove(new LambdaQueryWrapper<HrAttOvertimeRest>()
                .in(HrAttOvertimeRest::getDateRuleId, dateRuleIds)
                .eq(HrAttOvertimeRest::getOrgId, orgId));
    }
}
