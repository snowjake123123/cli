package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.dao.attendance.HrAttImportedHistoryMapper;
import com.huake.erp.hr.dao.attendance.HrAttPatchMapper;
import com.huake.erp.hr.dao.attendance.HrAttTravelSegmentMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttPatch;
import com.huake.erp.hr.entity.attendance.HrAttTravelSegment;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.model.base.msg.HrErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

/**
 * 原生五类申请和产假修改提交共用的钉钉历史保护。
 *
 * @author lwk
 * @since 2026-10-26
 */
@Slf4j
@Service
public class HrAttImportedHistoryGuard {
    @Resource
    private HrAttImportedHistoryMapper mapper;
    @Resource
    private HrAttPatchMapper patchMapper;
    @Resource
    private HrAttTravelSegmentMapper segmentMapper;

    /**
     * 在已持申请人提交锁的事务中检查全部实际区间。
     *
     * @param apply 当前原生申请
     */
    public void validate(HrAttApply apply) {
        if (Integer.valueOf(5).equals(apply.getApplyType())) {
            HrAttPatch patch = patchMapper.selectOne(new LambdaQueryWrapper<HrAttPatch>()
                    .eq(HrAttPatch::getOrgId, apply.getOrgId()).eq(HrAttPatch::getApplyId, apply.getId()));
            if (patch != null && patch.getTargetDate() != null) {
                LocalDate day = HrAttBusinessDate.of(patch.getTargetDate());
                validateRange(apply.getOrgId(), apply.getEmployeeId(), HrAttBusinessDate.startOfDay(day),
                        HrAttBusinessDate.startOfNextDay(day));
            }
            return;
        }
        if (Integer.valueOf(3).equals(apply.getApplyType())) {
            List<HrAttTravelSegment> segments = segmentMapper.selectList(new LambdaQueryWrapper<HrAttTravelSegment>()
                    .eq(HrAttTravelSegment::getOrgId, apply.getOrgId()).eq(HrAttTravelSegment::getApplyId, apply.getId()));
            if (!segments.isEmpty() && mapper.existsTravelHistory(apply.getOrgId(), apply.getEmployeeId(), segments)) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_DING_HISTORY);
            }
            if (!segments.isEmpty()) {
                return;
            }
        }
        validateRange(apply.getOrgId(), apply.getEmployeeId(), apply.getStartTime(), apply.getEndTime());
    }

    /**
     * 校验修改后的区间，缺失时间由原提交参数校验处理。
     *
     * @param orgId 组织ID
     * @param employeeId 当前申请人档案ID
     * @param from 开始时刻
     * @param to 结束时刻
     */
    public void validateRange(Long orgId, Long employeeId, Date from, Date to) {
        if (from != null && to != null && to.after(from) && mapper.existsHistory(orgId, employeeId, from, to)) {
            log.info("原生申请命中钉钉历史保护，orgId={}，employeeId={}", orgId, employeeId);
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_DING_HISTORY);
        }
    }
}
