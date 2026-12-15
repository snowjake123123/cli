package com.huake.erp.pm.service.wms;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.wms.service.inv.WmsInventoryCostOrchestrationService;
import com.huake.erp.wms.service.inv.model.CostBusinessAmountLine;
import com.huake.erp.wms.service.inv.model.CostEventCommand;
import com.huake.erp.wms.service.inv.model.CostEventType;
import com.huake.erp.wms.service.inv.model.CostExpectedLine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 冲销出库成本结转通用 Saga 步骤处理器。
 *
 * <p>冲销出库（动作 10）成功后，只按登记时固化的成本期望行结转 ERP 逆向双账成本；
 * 成本结转按冲销操作号幂等，本地步骤重试不会重复计算。生产领料、委外发料等
 * 冲销链路共用本处理器，业务来源单据类型由冻结上下文携带。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class ReverseOutboundCostSettlementSagaHandler implements SagaStepHandler {

    /**
     * 冲销成本结转步骤路由键。
     */
    public static final String HANDLER_KEY = "REVERSE_OUTBOUND_COST_SETTLEMENT";

    /**
     * 标准仓库类型。
     */
    private static final int STANDARD_WAREHOUSE_TYPE = WarehouseTypeEnum.STANDARD.getValue();

    @Resource
    private SagaStepService sagaStepService;

    @Resource
    private WmsInventoryCostOrchestrationService costOrchestrationService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 冲销出库成功后的 ERP 逆向成本结转。
     *
     * @param saga Saga 实例
     * @param step 当前本地步骤，含固化的冲销成本上下文
     */
    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        // 1. 还原登记事务固化的冲销上下文，成本行不重新读取 WMS 或可变单据。
        ReverseOutboundCostSagaContext context = JSON.parseObject(
                step.getHandlerPayload(), ReverseOutboundCostSagaContext.class);
        SagaStep reverseStep = sagaStepService.requireSucceededDependency(step);
        // 2. 按冲销操作号组装幂等成本事件，结转 ERP 逆向双账成本。
        List<CostExpectedLine> expectedLines = expectedLines(context);
        CostEventCommand command = new CostEventCommand();
        command.setEventType(CostEventType.REVERSE_OUTBOUND);
        command.setOperationId(reverseStep.getOperationId());
        command.setExpectedLines(expectedLines);
        command.setBusinessAmountLines(amountLines(expectedLines));
        command.setCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        command.setTenantId(context.getTenantId());
        command.setOrgId(context.getOrgId());
        command.setBusinessSourceType(context.getBusinessSourceType());
        costOrchestrationService.settleReverse(command);
        log.info("冲销出库成本结转 Saga 步骤已完成，sagaId={}，billId={}，operationId={}",
                saga.getId(), context.getBillId(), reverseStep.getOperationId());
    }

    /**
     * 按固化成本行组装期望行。
     */
    private List<CostExpectedLine> expectedLines(ReverseOutboundCostSagaContext context) {
        List<CostExpectedLine> lines = new ArrayList<>();
        for (ReverseOutboundCostLineContext line : context.getCostLines()) {
            if (line == null || line.getReverseQuantity() == null
                    || line.getReverseQuantity().signum() <= 0) {
                continue;
            }
            CostExpectedLine expected = new CostExpectedLine();
            expected.setLineKey(line.getLineKey());
            expected.setSourceLineId(line.getSourceLineId());
            expected.setExecutionLineId(line.getExecutionLineId());
            expected.setPdId(line.getPdId());
            expected.setSkuPdId(line.getSkuPdId());
            expected.setWarehouseType(STANDARD_WAREHOUSE_TYPE);
            expected.setExpectedQuantity(line.getReverseQuantity());
            lines.add(expected);
        }
        return lines;
    }

    /**
     * 逆向冲销不携带业务金额，全部置零。
     */
    private List<CostBusinessAmountLine> amountLines(List<CostExpectedLine> expectedLines) {
        List<CostBusinessAmountLine> amounts = new ArrayList<>();
        for (CostExpectedLine line : expectedLines) {
            CostBusinessAmountLine amount = new CostBusinessAmountLine();
            amount.setLineKey(line.getLineKey());
            amount.setBusinessAmount(BigDecimal.ZERO);
            amounts.add(amount);
        }
        return amounts;
    }
}
