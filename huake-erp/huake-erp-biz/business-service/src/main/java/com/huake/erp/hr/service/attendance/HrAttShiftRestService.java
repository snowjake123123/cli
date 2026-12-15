package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttShiftRestMapper;
import com.huake.erp.hr.entity.attendance.HrAttShiftRest;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 行政考勤班次休息时段服务。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Service
public class HrAttShiftRestService extends ServiceImpl<HrAttShiftRestMapper, HrAttShiftRest> {

    /**
     * 按班次ID集合查询休息时段。
     *
     * @param shiftIds 班次ID集合
     * @param orgId    组织ID
     * @return 休息时段列表
     */
    public List<HrAttShiftRest> listByShiftIds(List<Long> shiftIds, Long orgId) {
        if (shiftIds == null || shiftIds.isEmpty()) {
            return List.of();
        }
        return baseMapper.listByShiftIds(shiftIds, orgId);
    }


}
