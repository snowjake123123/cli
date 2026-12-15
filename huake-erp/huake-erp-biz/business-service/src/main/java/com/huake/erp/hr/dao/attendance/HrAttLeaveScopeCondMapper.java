package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttLeaveScopeCond;
import org.apache.ibatis.annotations.Mapper;

/**
 * 行政考勤假期适用人员条件明细 Mapper。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Mapper
public interface HrAttLeaveScopeCondMapper extends BaseMapper<HrAttLeaveScopeCond> {
}
