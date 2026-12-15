package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttShiftLateArrivalMapper;
import com.huake.erp.hr.entity.attendance.HrAttShiftLateArrival;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 行政考勤班次晚走次日晚到规则服务。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Service
public class HrAttShiftLateArrivalService
        extends ServiceImpl<HrAttShiftLateArrivalMapper, HrAttShiftLateArrival> {

    /**
     * 按班次ID集合查询规则。
     *
     * @param shiftIds 班次ID集合
     * @param orgId    组织ID
     * @return 规则列表
     */
    public List<HrAttShiftLateArrival> listByShiftIds(List<Long> shiftIds, Long orgId) {
        if (shiftIds == null || shiftIds.isEmpty()) {
            return List.of();
        }
        return baseMapper.listByShiftIds(shiftIds, orgId);
    }


}
