package com.huake.erp.hr.service.attendance;

import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.concurrent.TimeUnit;

/**
 * 可靠消费线程中的组织级导入执行入口，不再叠加进程内异步任务。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Slf4j
@Service
public class HrAttImportAsyncService {
    @Resource
    private HrAttImportWriteService writeService;

    /**
     * 在消费线程获取组织锁，失败交由原消息重投。
     *
     * @param batchId 批次ID
     * @param operator 可信操作人快照
     */
    public void execute(Long batchId, SimpleUserInfo operator) {
        long started = System.nanoTime();
        // 1. 组织锁内完成业务落账和最终计数，失败交由原消息重投。
        String key = "hr:att:import:" + operator.getTenantId() + ":" + operator.getOrgId();
        if (!RedissonUtil.tryLock(key, 5, TimeUnit.SECONDS)) {
            throw new ServiceException(HrErrorCode.HR_ATT_IMPORT_CONCURRENT);
        }
        boolean completed;
        try {
            log.info("考勤历史导入执行开始，orgId={}，batchId={}", operator.getOrgId(), batchId);
            completed = writeService.execute(batchId, operator);
        } finally {
            RedissonUtil.unlock(key);
        }
        // 2. 业务完成即释放组织锁，报告上传只持有本批次的报告锁。
        long reporting = System.nanoTime();
        if (completed) {
            writeService.regenerateReport(batchId, operator);
        }
        log.info("考勤历史导入消费完成，orgId={}，batchId={}，reportNeeded={}，reportMs={}，totalMs={}",
                operator.getOrgId(), batchId, completed, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - reporting),
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
    }
}
