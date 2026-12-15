package com.huake.erp.job.jobhandler.business;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.business.service.currency.BaseCurrencyFreezeService;
import com.huake.erp.report.service.BizSaleReconciliationService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;


/**
 * 业务对账数据清理job
 *
 * @author xiaokang
 * @since 2025-04-09
 */
@Slf4j
@Component
public class BizSaleReconciliationCleanJob {

    @Resource
    private BizSaleReconciliationService saleReconciliationService;

    @Resource
    private BaseCurrencyFreezeService baseCurrencyFreezeService;


    @XxlJob("saleReconciliationCleanJobHandler")
    public void saleReconciliationCleanJobHandler() {
        log.info("定时任务start【业务对账数据清理job】");
        XxlJobHelper.log("定时任务begin【业务对账数据清理job】============================{}", formatDate());
        try {
            // GGXM-2285：任一组织本位币切换执行中则跳过本轮——清空重建 biz_sale_reconciliation
            // （本位币重算表）会与重算并发交叉，下轮调度自然补上
            if (baseCurrencyFreezeService.anyFrozen()) {
                log.warn("存在本位币切换执行中组织，跳过本轮业务对账数据清理");
                XxlJobHelper.log("存在本位币切换执行中组织，跳过本轮业务对账数据清理");
                return;
            }
            saleReconciliationService.emptyBizSaleReconciliation();
        } catch (Exception e) {
            log.error("saleReconciliationCleanJobHandler exception", e);
        } finally {
            log.info("=========== 定时任务end【业务对账数据清理job】=========== {}", formatDate());
            XxlJobHelper.log("定时任务begin【业务对账数据清理job】============================{}", formatDate());
        }
    }

    private String formatDate() {
        return DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT);
    }

}
