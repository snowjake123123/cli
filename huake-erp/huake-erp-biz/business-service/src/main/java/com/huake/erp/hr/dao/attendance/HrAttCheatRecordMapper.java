package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttCheatRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 行政考勤疑似作弊记录 Mapper。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Mapper
public interface HrAttCheatRecordMapper extends BaseMapper<HrAttCheatRecord> {
}
