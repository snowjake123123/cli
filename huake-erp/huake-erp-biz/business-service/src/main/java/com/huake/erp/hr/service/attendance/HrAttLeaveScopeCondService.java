package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttLeaveScopeCondMapper;
import com.huake.erp.hr.entity.attendance.HrAttLeaveScopeCond;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 行政考勤假期适用人员条件明细服务。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Service
public class HrAttLeaveScopeCondService extends ServiceImpl<HrAttLeaveScopeCondMapper, HrAttLeaveScopeCond> {

    /**
     * 按leaveTypeId查询。
     *
     * @param leaveTypeId leaveTypeIdID
     * @param orgId 组织ID
     * @return 列表
     */
    public List<HrAttLeaveScopeCond> listByLeaveTypeId(Long leaveTypeId, Long orgId) {
        return list(new LambdaQueryWrapper<HrAttLeaveScopeCond>()
                .eq(HrAttLeaveScopeCond::getLeaveTypeId, leaveTypeId)
                .eq(HrAttLeaveScopeCond::getOrgId, orgId));
    }

    /**
     * 按leaveTypeId删除（整体重写前调用）。
     *
     * @param leaveTypeId leaveTypeIdID
     * @param orgId 组织ID
     */
    public void removeByLeaveTypeId(Long leaveTypeId, Long orgId) {
        remove(new LambdaQueryWrapper<HrAttLeaveScopeCond>()
                .eq(HrAttLeaveScopeCond::getLeaveTypeId, leaveTypeId)
                .eq(HrAttLeaveScopeCond::getOrgId, orgId));
    }
}
