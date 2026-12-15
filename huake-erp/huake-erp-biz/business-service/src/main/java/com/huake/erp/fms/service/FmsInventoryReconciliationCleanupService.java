package com.huake.erp.fms.service;

import com.huake.erp.fms.dao.FmsInventoryReconciliationBuildMapper;
import com.huake.erp.fms.dao.FmsInventoryReconciliationResultMapper;
import com.huake.erp.fms.entity.FmsInventoryReconciliationBuild;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 库存对账超时标记与过期结果清理服务。
 *
 * @author kimi0614
 * @since 2026-08-20
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FmsInventoryReconciliationCleanupService {

    private static final int BUILD_BATCH_SIZE = 100;
    private static final int RESULT_BATCH_SIZE = 100000;
    private final FmsInventoryReconciliationBuildMapper buildMapper;
    private final FmsInventoryReconciliationResultMapper resultMapper;

    /**
     * 标记超时任务并分批清理过期库存对账结果。
     */
    @Scheduled(cron = "0 0 * * * ?")
    public void cleanup() {
        LocalDateTime now = LocalDateTime.now();
        buildMapper.failTimedOutBuilding(now.minusMinutes(30));
        buildMapper.expireReady(now);
        List<FmsInventoryReconciliationBuild> builds = buildMapper.selectCleanupBatch(now, BUILD_BATCH_SIZE);
        if (!builds.isEmpty()) {
            resultMapper.deleteCleanupBatch(builds, RESULT_BATCH_SIZE);
            buildMapper.deleteCleanBuilds(builds);
            log.info("库存对账过期构建清理完成，buildCount={}", builds.size());
        }
    }
}
