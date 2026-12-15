package com.huake.erp.hr.service.attendance.internal;

import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.HrErrorCode;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 组织日期原生日结果与历史导入互斥，按日期升序取锁。
 *
 * @author lwk
 * @since 2026-10-26
 */
public final class HrAttImportDateGuard {
    private HrAttImportDateGuard() {
    }

    /**
     * 在员工锁之后保护涉及的组织日期，持有至外层事务完成。
     *
     * @param tenantId 租户ID
     * @param orgId 组织ID
     * @param from 开始业务日
     * @param to 结束业务日，包含
     * @return 已获取的锁
     */
    public static List<String> acquire(Long tenantId, Long orgId, LocalDate from, LocalDate to) {
        List<String> locks = new ArrayList<>();
        try {
            for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
                String key = "att:import-date:" + tenantId + ":" + orgId + ":" + day;
                if (!RedissonUtil.tryLock(key, 5, TimeUnit.SECONDS)) {
                    throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_CONCURRENT);
                }
                locks.add(key);
            }
            return locks;
        } catch (RuntimeException exception) {
            for (int index = locks.size() - 1; index >= 0; index--) {
                RedissonUtil.unlock(locks.get(index));
            }
            throw exception;
        }
    }
}
