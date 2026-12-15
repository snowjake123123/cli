package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttCheatRecordMapper;
import com.huake.erp.hr.entity.attendance.HrAttCheatRecord;
import org.springframework.stereotype.Service;

/**
 * 行政考勤疑似作弊记录服务。
 *
 * @author lwk
 * @since 2026-09-20
 */
@Service
public class HrAttCheatRecordService extends ServiceImpl<HrAttCheatRecordMapper, HrAttCheatRecord> {
}
