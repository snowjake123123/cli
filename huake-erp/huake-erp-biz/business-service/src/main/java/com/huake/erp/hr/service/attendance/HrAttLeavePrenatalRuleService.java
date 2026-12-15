package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttLeavePrenatalRuleMapper;
import com.huake.erp.hr.entity.attendance.HrAttLeavePrenatalRule;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 行政考勤产检假月份规则服务。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Service
public class HrAttLeavePrenatalRuleService extends ServiceImpl<HrAttLeavePrenatalRuleMapper, HrAttLeavePrenatalRule> {

    /**
     * 按leaveTypeId查询。
     *
     * @param leaveTypeId leaveTypeIdID
     * @param orgId 组织ID
     * @return 列表
     */
    public List<HrAttLeavePrenatalRule> listByLeaveTypeId(Long leaveTypeId, Long orgId) {
        return list(new LambdaQueryWrapper<HrAttLeavePrenatalRule>()
                .eq(HrAttLeavePrenatalRule::getLeaveTypeId, leaveTypeId)
                .eq(HrAttLeavePrenatalRule::getOrgId, orgId)
                .orderByAsc(HrAttLeavePrenatalRule::getFromMonth));
    }

    /**
     * 按leaveTypeId删除（整体重写前调用）。
     *
     * @param leaveTypeId leaveTypeIdID
     * @param orgId 组织ID
     */
    public void removeByLeaveTypeId(Long leaveTypeId, Long orgId) {
        remove(new LambdaQueryWrapper<HrAttLeavePrenatalRule>()
                .eq(HrAttLeavePrenatalRule::getLeaveTypeId, leaveTypeId)
                .eq(HrAttLeavePrenatalRule::getOrgId, orgId));
    }
}
