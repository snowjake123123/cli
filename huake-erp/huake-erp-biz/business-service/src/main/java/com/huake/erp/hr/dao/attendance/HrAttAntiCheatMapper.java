package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttAntiCheat;
import org.apache.ibatis.annotations.Mapper;

/**
 * 行政考勤防作弊配置 Mapper。
 *
 * @author lwk
 * @since 2026-09-07
 */
@Mapper
public interface HrAttAntiCheatMapper extends BaseMapper<HrAttAntiCheat> {
}
