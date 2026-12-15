package com.huake.erp.risk.config;

import com.huake.erp.risk.service.RiskCheckService;
import com.huake.erp.risk.service.RiskEventService;
import com.huake.erp.risk.service.RiskNotifyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 风控定时任务
 * <p>1. 自动解锁锁定已到期的拦截事件，避免事件长期滞留「拦截中」状态；
 * 2. 将 Redis 中的浏览量计数批量落库，保证降级链路数据可见；
 * 3. 下发被聚合的风控通知（同模块+梯次 5 分钟窗口内只即时推一条，其余汇总推送）。</p>
 *
 * @author workbuddy
 * @since 2026-08-14
 */
@Slf4j
@Component
public class RiskScheduleTask {

    @Resource
    private RiskEventService riskEventService;

    @Resource
    private RiskCheckService riskCheckService;

    @Resource
    private RiskNotifyService riskNotifyService;

    /**
     * 自动解锁到期拦截事件（每 5 分钟）
     */
    @Scheduled(fixedDelay = 5 * 60 * 1000L)
    public void autoUnlockExpiredEvents() {
        try {
            int rows = riskEventService.autoUnlockExpired();
            if (rows > 0) {
                log.info("[risk] 定时自动解锁到期拦截事件完成，处理条数：{}", rows);
            }
        } catch (Exception e) {
            log.error("[risk] 定时自动解锁到期拦截事件失败", e);
        }
    }

    /**
     * 浏览量计数落库（每 10 分钟）
     */
    @Scheduled(fixedDelay = 10 * 60 * 1000L)
    public void flushBrowseCountToDb() {
        try {
            int total = riskCheckService.flushCountToDb();
            log.info("[risk] 定时浏览量计数落库完成，落库条数：{}", total);
        } catch (Exception e) {
            log.error("[risk] 定时浏览量计数落库失败", e);
        }
    }

    /**
     * 下发聚合风控通知（每 5 分钟）
     * <p>命中梯次的事件若同模块+梯次 5 分钟聚合窗口已被前一条占用，会标记 aggregatedFlag=1
     * 转为待聚合（不即时推送），由本任务按 组织+模块+梯次 汇总为一条通知下发。
     * 若缺失本任务，被聚合的事件将永远停留在 notifyStatus=NONE，
     * 表现为「解锁后再次触发拦截没有消息通知」。</p>
     */
    @Scheduled(fixedDelay = 5 * 60 * 1000L)
    public void flushAggregatedNotifications() {
        try {
            int rows = riskNotifyService.flushAggregated();
            if (rows > 0) {
                log.info("[risk] 定时聚合风控通知下发完成，处理事件数：{}", rows);
            }
        } catch (Exception e) {
            log.error("[risk] 定时聚合风控通知下发失败", e);
        }
    }

}