package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttShiftSegmentMapper;
import com.huake.erp.hr.entity.attendance.HrAttShiftSegment;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 行政考勤班次时段服务。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Service
public class HrAttShiftSegmentService extends ServiceImpl<HrAttShiftSegmentMapper, HrAttShiftSegment> {

    /**
     * 按班次ID集合查询时段。
     *
     * @param shiftIds 班次ID集合
     * @param orgId    组织ID
     * @return 时段列表
     */
    public List<HrAttShiftSegment> listByShiftIds(List<Long> shiftIds, Long orgId) {
        if (shiftIds == null || shiftIds.isEmpty()) {
            return List.of();
        }
        return baseMapper.listByShiftIds(shiftIds, orgId);
    }


}
