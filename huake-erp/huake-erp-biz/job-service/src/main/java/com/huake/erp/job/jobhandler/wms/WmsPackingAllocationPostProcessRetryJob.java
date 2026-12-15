package com.huake.erp.job.jobhandler.wms;

import com.huake.erp.wms.service.WmsPackingAllocationPostProcessService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * 拣配包装分配 ERP 后处理重试任务。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Slf4j
@Component
public class WmsPackingAllocationPostProcessRetryJob {

    @Resource
    private WmsPackingAllocationPostProcessService postProcessService;

    /**
     * 重试 WMS 已成功但 ERP 本地副作用尚未完成的记录。
     */
    @XxlJob("wmsPackingAllocationPostProcessRetryJob")
    public void retry() {
        int successCount = postProcessService.retryFailed();
        log.info("拣配包装分配后处理重试任务完成，successCount={}", successCount);
        XxlJobHelper.handleSuccess("successCount=" + successCount);
    }
}
