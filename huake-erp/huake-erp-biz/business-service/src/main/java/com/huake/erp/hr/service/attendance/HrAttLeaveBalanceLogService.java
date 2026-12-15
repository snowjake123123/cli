package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.hr.dao.attendance.HrAttLeaveBalanceLogMapper;
import com.huake.erp.hr.entity.attendance.HrAttLeaveBalanceLog;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 行政考勤假期余额流水服务（append-only，不提供删除）。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Slf4j
@Service
public class HrAttLeaveBalanceLogService extends ServiceImpl<HrAttLeaveBalanceLogMapper, HrAttLeaveBalanceLog> {

    /**
     * 汇总指定批次的全部流水变动数量（对账恒等式：Σ流水 == 批次剩余，PRD 3.4.13.2）。
     *
     * @param orgId     组织ID
     * @param balanceId 余额批次ID
     * @return 流水变动合计（分钟），无流水返回 null
     */
    public Integer sumChangeMinutes(Long orgId, Long balanceId) {
        return baseMapper.selectSumChangeMinutes(orgId, balanceId);
    }
}
