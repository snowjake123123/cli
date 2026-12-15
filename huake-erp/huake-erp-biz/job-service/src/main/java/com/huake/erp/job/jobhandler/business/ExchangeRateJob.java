package com.huake.erp.job.jobhandler.business;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.business.service.BizExchangeRateService;
import com.huake.erp.business.service.currency.BaseCurrencyFreezeService;
import com.huake.erp.system.service.SysExchangeRateService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * 每日汇率同步定时任务
 *
 * @author xiaokang
 * @since 2023-03-14
 */
@Slf4j
@Component
public class ExchangeRateJob {

    @Resource
    private BizExchangeRateService exchangeRateService;
  @Resource
    private SysExchangeRateService sysExchangeRateService;

    @Resource
    private BaseCurrencyFreezeService baseCurrencyFreezeService;


    /**
     * 每日汇率同步定时任务
     */
    @XxlJob("exchangeRateJobHandler")
    public void exchangeRateJobHandler() {
        XxlJobHelper.log("定时任务【汇率同步】============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("定时任务【汇率同步】==========================={}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        // GGXM-2285：切换执行窗口内跳过牌价同步——重算按业务日期窗口取价，牌价表删插会导致
        // 同一批次各表取到不同版本汇率；预检已在冻结前完成覆盖率验证，下轮调度自然补上
        if (baseCurrencyFreezeService.anyFrozen()) {
            log.warn("存在本位币切换执行中组织，跳过本轮汇率同步");
            XxlJobHelper.log("存在本位币切换执行中组织，跳过本轮汇率同步");
            return;
        }
        exchangeRateService.syncRate();
    }


    /**
     * 实时汇率同步定时任务
     */
    @XxlJob("exchangeRealTimeRateJobHandler")
    public void exchangeRealTimeRateJobHandler() {
        XxlJobHelper.log("定时任务【实时汇率同步】============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("定时任务【实时汇率汇率同步】==========================={}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        if (baseCurrencyFreezeService.anyFrozen()) {
            log.warn("存在本位币切换执行中组织，跳过本轮实时汇率同步");
            XxlJobHelper.log("存在本位币切换执行中组织，跳过本轮实时汇率同步");
            return;
        }
        sysExchangeRateService.syncRealTimeRate();
    }

}
