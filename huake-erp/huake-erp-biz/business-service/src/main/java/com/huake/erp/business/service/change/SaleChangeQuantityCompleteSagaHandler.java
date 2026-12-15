package com.huake.erp.business.service.change;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.internal.model.SaleChangeQuantitySagaContext;
import com.huake.erp.business.service.sale.BizSaleChangeApprovalService;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 库存操作和成本处理完成后，在本地事务中更新销售变更结果、通知和任务步骤状态。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class SaleChangeQuantityCompleteSagaHandler implements SagaStepHandler {

    /**
     * 用于选择“写入销售数量变更最终结果”处理步骤的标识。
     */
    public static final String HANDLER_KEY = "SALE_CHANGE_QUANTITY_COMPLETE";

    @Resource
    private BizSaleChangeApprovalService approvalService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        // 旧任务已保存的拣配单重建请求不能因字段改名而丢失；重试也不能按新规则重算旧任务的库存操作。
        var shipment = JSON.parseObject(step.getHandlerPayload()).getJSONObject("execution")
                .getJSONObject("writes").getJSONObject("shipment");
        var legacyRebuilds = shipment.getJSONObject("packingRebuilds");
        if (legacyRebuilds != null && !legacyRebuilds.isEmpty()) {
            throw new IllegalStateException("销售变更含旧版JP重建计划，须核对原任务后恢复，sagaId=" + saga.getId());
        }
        SaleChangeQuantitySagaContext context = JSON.parseObject(step.getHandlerPayload(), SaleChangeQuantitySagaContext.class);
        approvalService.complete(context, saga.getId());
        log.info("销售数量变更的业务数据及完成状态已更新，sagaId={}，changeId={}", saga.getId(), context.changeId());
    }
}
