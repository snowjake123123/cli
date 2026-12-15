package com.huake.erp.job.jobhandler.business;

import com.huake.erp.business.entity.BizBaseCurrencySwitchBatch;
import com.huake.erp.business.service.currency.BaseCurrencySwitchService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;

/**
 * 本位币切换低频兜底补扫任务（GGXM-2285）。
 *
 * <p>每30分钟扫描已到计划时间的待执行批次（status=1 且 scheduled_time<=now，兼容历史空时间），逐个异步补投：
 * 异步领取 CAS 1→2 → 冻结踢人 → 预检 → 重算（详见 {@link BaseCurrencySwitchService#executeScheduledBatch}）。
 * 正常由保存后的本地计时到点投递，启动重建计时；节点故障或漏投由本任务补漏。
 * 多节点/与取消改期的竞态由组织锁和批次 CAS 保证单飞；错过到点的批次下轮扫描迟到执行
 * （scheduled_time<=now 持续命中），不会丢失。执行异常按批次隔离，不影响其余批次。</p>
 *
 * <p>XXL 控制台配置建议：每30分钟（0 0/30 * * * ?），路由策略取第一个/一致性哈希均可（CAS 兜底）。</p>
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Slf4j
@Component
public class BaseCurrencySwitchScheduleJob {

    @Resource
    private BaseCurrencySwitchService baseCurrencySwitchService;

    /**
     * 扫描并补投到期计划，同时恢复中断批次及清理终态遗留冻结。
     */
    @XxlJob("baseCurrencySwitchScheduleJobHandler")
    public void executeDueScheduledSwitches() {
        // 启动扫描可能早于崩溃节点的锁释放，每30分钟调度持续补扫，正常执行由组织锁保护。
        baseCurrencySwitchService.recoverInterruptedBatches();
        List<BizBaseCurrencySwitchBatch> dueBatches = baseCurrencySwitchService.findDueScheduledBatches();
        if (dueBatches.isEmpty()) {
            // 常态空轮询不打调度日志
            return;
        }
        log.info("本位币定时切换到点扫描，dueCount = {}", dueBatches.size());
        XxlJobHelper.log("本位币定时切换到点扫描，dueCount = {}", dueBatches.size());
        int triggered = 0;
        for (BizBaseCurrencySwitchBatch batch : dueBatches) {
            try {
                baseCurrencySwitchService.executeScheduledBatch(batch);
                triggered++;
            } catch (Exception e) {
                // 单批次异常隔离：未领取的批次保留待执行态由下轮重试，不影响其余批次
                log.error("定时切换到点触发失败，batchId = {}, orgId = {}", batch.getId(), batch.getOrgId(), e);
                XxlJobHelper.log("定时切换到点触发失败，batchId = {}，原因：{}", batch.getId(), e.getMessage());
            }
        }
        log.info("本位币定时切换到点触发完成，dueCount = {}, triggered = {}", dueBatches.size(), triggered);
        XxlJobHelper.handleSuccess("dueCount=" + dueBatches.size() + ", triggered=" + triggered);
    }
}
