package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttLeaveGrantRuleMapper;
import com.huake.erp.hr.entity.attendance.HrAttLeaveGrantRule;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 行政考勤假期发放规则服务。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Service
public class HrAttLeaveGrantRuleService extends ServiceImpl<HrAttLeaveGrantRuleMapper, HrAttLeaveGrantRule> {

    /**
     * 按leaveTypeId查询。
     *
     * @param leaveTypeId leaveTypeIdID
     * @param orgId 组织ID
     * @return 列表
     */
    public List<HrAttLeaveGrantRule> listByLeaveTypeId(Long leaveTypeId, Long orgId) {
        return list(new LambdaQueryWrapper<HrAttLeaveGrantRule>()
                .eq(HrAttLeaveGrantRule::getLeaveTypeId, leaveTypeId)
                .eq(HrAttLeaveGrantRule::getOrgId, orgId));
    }

    /**
     * 按leaveTypeId删除（整体重写前调用）。
     *
     * @param leaveTypeId leaveTypeIdID
     * @param orgId 组织ID
     */
    public void removeByLeaveTypeId(Long leaveTypeId, Long orgId) {
        remove(new LambdaQueryWrapper<HrAttLeaveGrantRule>()
                .eq(HrAttLeaveGrantRule::getLeaveTypeId, leaveTypeId)
                .eq(HrAttLeaveGrantRule::getOrgId, orgId));
    }
}
