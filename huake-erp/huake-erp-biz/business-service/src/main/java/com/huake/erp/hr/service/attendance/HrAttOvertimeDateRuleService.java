package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttOvertimeDateRuleMapper;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeDateRule;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 行政考勤加班日期类型规则服务。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Service
public class HrAttOvertimeDateRuleService extends ServiceImpl<HrAttOvertimeDateRuleMapper, HrAttOvertimeDateRule> {

    /**
     * 按ruleId查询。
     *
     * @param ruleId ruleIdID
     * @param orgId 组织ID
     * @return 列表
     */
    public List<HrAttOvertimeDateRule> listByRuleId(Long ruleId, Long orgId) {
        return list(new LambdaQueryWrapper<HrAttOvertimeDateRule>()
                .eq(HrAttOvertimeDateRule::getRuleId, ruleId)
                .eq(HrAttOvertimeDateRule::getOrgId, orgId));
    }

    /**
     * 按ruleId删除（整体重写前调用）。
     *
     * @param ruleId ruleIdID
     * @param orgId 组织ID
     */
    public void removeByRuleId(Long ruleId, Long orgId) {
        remove(new LambdaQueryWrapper<HrAttOvertimeDateRule>()
                .eq(HrAttOvertimeDateRule::getRuleId, ruleId)
                .eq(HrAttOvertimeDateRule::getOrgId, orgId));
    }

    /**
     * 按规则ID集合批量查询（列表页聚合回填用）。
     *
     * @param ruleIds 规则ID列表
     * @param orgId   组织ID
     * @return 列表
     */
    public List<HrAttOvertimeDateRule> listByRuleIdList(List<Long> ruleIds, Long orgId) {
        if (ruleIds == null || ruleIds.isEmpty()) {
            return List.of();
        }
        return list(new LambdaQueryWrapper<HrAttOvertimeDateRule>()
                .in(HrAttOvertimeDateRule::getRuleId, ruleIds)
                .eq(HrAttOvertimeDateRule::getOrgId, orgId));
    }
}
