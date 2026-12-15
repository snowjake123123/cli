package com.huake.erp.job.jobhandler.business;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import com.huake.erp.business.service.BizFactoryInvoiceOrderService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Date;

/**
 * @author xiaokang
 * @since 2023-07-22
 */
@Slf4j
@Component
public class DailySynchronizationJob {

    @Resource
    private BizFactoryInvoiceOrderService factoryInvoiceOrderService;

    /**
     * 入库提醒单自动删除逻辑
     * 1.采购订单单据状态：已完成&&大于180天
     * 2.采购订单单据状态：已作废&&大于180天
     */
    @XxlJob("expireReceiptNoticeOrderClearJobHandler")
    public void expireReceiptNoticeOrderClearJobHandler() {
        XxlJobHelper.log("定时任务【入库提醒单自动删除】============================{}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("定时任务【入库提醒单自动删除】==========================={}",
                DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));

//        factoryInvoiceOrderService.expireOrderClear();
    }

}
