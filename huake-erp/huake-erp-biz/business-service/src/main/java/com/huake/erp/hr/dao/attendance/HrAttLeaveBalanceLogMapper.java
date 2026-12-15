package com.huake.erp.hr.dao.attendance;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.hr.entity.attendance.HrAttLeaveBalanceLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 行政考勤假期余额流水 Mapper。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Mapper
public interface HrAttLeaveBalanceLogMapper extends BaseMapper<HrAttLeaveBalanceLog> {

    /**
     * 汇总指定批次的全部流水变动数量（对账用）。
     *
     * @param orgId     组织ID
     * @param balanceId 余额批次ID
     * @return 流水变动合计（分钟），无流水返回 null
     */
    Integer selectSumChangeMinutes(@Param("orgId") Long orgId, @Param("balanceId") Long balanceId);
}
