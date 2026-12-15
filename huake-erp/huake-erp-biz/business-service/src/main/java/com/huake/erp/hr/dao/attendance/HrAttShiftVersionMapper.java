package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttShiftVersion;
import org.apache.ibatis.annotations.Mapper;

/**
 * 不可变班次版本持久化。
 *
 * @author lwk
 * @since 2026-10-19
 */
@Mapper
public interface HrAttShiftVersionMapper extends BaseMapper<HrAttShiftVersion> {
}
