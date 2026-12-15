package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttOvertimeRest;
import org.apache.ibatis.annotations.Mapper;

/**
 * 行政考勤加班固定休息时段 Mapper。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Mapper
public interface HrAttOvertimeRestMapper extends BaseMapper<HrAttOvertimeRest> {
}
