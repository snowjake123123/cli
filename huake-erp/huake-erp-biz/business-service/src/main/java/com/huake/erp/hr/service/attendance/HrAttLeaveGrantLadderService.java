package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttLeaveGrantLadderMapper;
import com.huake.erp.hr.entity.attendance.HrAttLeaveGrantLadder;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 行政考勤假期发放数量阶梯服务。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Service
public class HrAttLeaveGrantLadderService extends ServiceImpl<HrAttLeaveGrantLadderMapper, HrAttLeaveGrantLadder> {

    /**
     * 按ruleId查询。
     *
     * @param ruleId ruleIdID
     * @param orgId 组织ID
     * @return 列表
     */
    public List<HrAttLeaveGrantLadder> listByRuleId(Long ruleId, Long orgId) {
        return list(new LambdaQueryWrapper<HrAttLeaveGrantLadder>()
                .eq(HrAttLeaveGrantLadder::getRuleId, ruleId)
                .eq(HrAttLeaveGrantLadder::getOrgId, orgId));
    }

    /**
     * 按ruleId删除（整体重写前调用）。
     *
     * @param ruleId ruleIdID
     * @param orgId 组织ID
     */
    public void removeByRuleId(Long ruleId, Long orgId) {
        remove(new LambdaQueryWrapper<HrAttLeaveGrantLadder>()
                .eq(HrAttLeaveGrantLadder::getRuleId, ruleId)
                .eq(HrAttLeaveGrantLadder::getOrgId, orgId));
    }
}
