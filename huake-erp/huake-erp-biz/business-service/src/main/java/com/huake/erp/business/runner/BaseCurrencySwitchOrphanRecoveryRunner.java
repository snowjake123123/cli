package com.huake.erp.business.runner;

import com.huake.erp.business.service.currency.BaseCurrencySwitchService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 本位币切换启动恢复与待执行计划计时重建（GGXM-2285）。
 *
 * <p>复用低频补扫的跨租户扫描及组织锁：2/4 状态按审计恢复，3/5/7 终态
 * 仅清理属于该批次的 Redis 冻结标记；待执行计划重建本地到点计时，旧锁未释放的批次由补扫重试。</p>
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Slf4j
@Component
public class BaseCurrencySwitchOrphanRecoveryRunner implements ApplicationRunner {

    @Resource
    private BaseCurrencySwitchService switchService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            switchService.recoverInterruptedBatches();
        } catch (Exception e) {
            // 两类扫描相互独立，恢复失败不得阻止待执行计划重建计时。
            log.error("本位币切换批次启动扫尾失败，等待定时补扫重试", e);
        }
        try {
            switchService.restorePendingTimers();
        } catch (Exception e) {
            log.error("本位币待执行计划计时重建失败，等待定时补扫", e);
        }
    }
}
