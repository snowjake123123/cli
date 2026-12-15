package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.enums.SagaStepStatusEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import com.huake.erp.wms.api.dto.CostResultSyncReqDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.internal.model.InvoiceOutboundSagaContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 普通销售出库成本结转 Saga 步骤处理器。
 *
 * <p>只使用整单出库步骤的固化操作号和登记时成本快照；成本落库成功后将动作 21
 * 完整请求绑定到下一远程步骤，不在本步骤直接调用 WMS。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class InvoiceOutboundCostSettlementSagaHandler implements SagaStepHandler {

    /**
     * 普通销售出库成本结转步骤路由键。
     */
    public static final String HANDLER_KEY = "INVOICE_OUTBOUND_COST_SETTLEMENT";

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private WmsInvoiceAllocationSupport allocationSupport;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 执行普通销售出库成本结转。
     *
     * @param saga 所属 Saga 实例
     * @param step 当前本地步骤
     */
    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        log.info("开始执行普通销售出库成本结转 Saga 步骤，sagaId={}，stepId={}",
                saga.getId(), step.getId());
        InvoiceOutboundSagaContext context = JSON.parseObject(
                step.getHandlerPayload(), InvoiceOutboundSagaContext.class);
        // 跨销售订单合并单的整单出库按订单拆分为 N 个远程步骤，成本按整单一次结转：
        // 聚合当前步骤之前全部已成功的出库操作号的事实；代表操作号取首个，
        // 动作 21 的操作号按代表操作号派生，与 Saga 登记步骤的口径一致
        List<String> operationIds = sagaStepService.listBySagaInstanceId(saga.getId()).stream()
                .filter(item -> SagaStepTypeEnum.REMOTE.getValue().equals(item.getStepType()))
                .filter(item -> item.getStepNo() < step.getStepNo())
                .filter(item -> SagaStepStatusEnum.SUCCEEDED.getValue().equals(item.getStepStatus()))
                .sorted(Comparator.comparing(SagaStep::getStepNo))
                .map(SagaStep::getOperationId)
                .collect(Collectors.toList());
        if (operationIds.isEmpty() || operationIds.contains(null)) {
            log.warn("普通销售出库成本结转前置步骤缺少成功操作号，sagaId={}，businessId={}",
                    saga.getId(), saga.getBusinessId());
            throw new ServiceException(WmsErrorCode.WMS_SAGA_DEFINITION_INVALID);
        }
        List<WarehouseOperationReqDto<CostResultSyncReqDto>> costSyncRequests = allocationSupport
                .settleOutboundCostForSaga(context, operationIds);
        if (costSyncRequests.size() != operationIds.size()) {
            log.warn("普通销售出库成本结转请求数与前置操作号数不一致，sagaId={}，businessId={}，operationCount={}，requestCount={}",
                    saga.getId(), saga.getBusinessId(), operationIds.size(), costSyncRequests.size());
            throw new ServiceException(WmsErrorCode.WMS_SAGA_DEFINITION_INVALID);
        }
        // 动作 21 同步步骤按出库操作一一紧随成本结转步骤；请求顺序与步骤顺序一致（按步骤号）
        for (int index = 0; index < costSyncRequests.size(); index++) {
            sagaStepService.bindRemoteRequest(saga.getId(), step.getStepNo() + 1 + index,
                    WmsActionTypeEnum.COST_SYNC.getActionType(), costSyncRequests.get(index));
        }
        log.info("普通销售出库成本结转 Saga 步骤已完成，sagaId={}，outboundBillId={}",
                saga.getId(), context.getOutboundBillId());
    }
}
