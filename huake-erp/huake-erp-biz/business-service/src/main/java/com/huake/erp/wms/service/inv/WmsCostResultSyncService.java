package com.huake.erp.wms.service.inv;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.api.dto.CostResultSyncItemDto;
import com.huake.erp.wms.api.dto.CostResultSyncReqDto;
import com.huake.erp.wms.api.dto.CostResultSyncRespDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.feign.RemoteWmsOperateService;
import com.huake.erp.wms.entity.WmsInventoryCostSettlement;
import com.huake.erp.wms.service.inv.model.CostActualFact;
import com.huake.erp.wms.service.inv.model.CostEventCommand;
import com.huake.erp.wms.service.inv.model.CostExpectedLine;
import com.huake.erp.wms.service.inv.model.CostSettlementResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * ERP 成本结果统一回写 WMS 服务。
 *
 * <p>只负责同步已经完成的 ERP 双账结转，不重新计算成本；同步失败由上层任务重试同一操作号和结果版本。</p>
 *
 * @author 杨海生
 * @since 2026-08-24
 */
@Slf4j
@Service
public class WmsCostResultSyncService {

    private static final int SCALE = 6;

    @Resource
    private RemoteWmsOperateService remoteWmsOperateService;

    /**
     * 同步已经完成的成本结转结果。
     *
     * @param command 成本事件命令
     * @param result 已完成的双账结转结果
     * @param executionBill 执行出库单快照
     */
    public void sync(CostEventCommand command, CostSettlementResult result,
                     ExecutionBillInfoDto executionBill) {
        log.info("开始同步成本结果，operationId={}", command == null ? null : command.getOperationId());
        WarehouseOperationReqDto<CostResultSyncReqDto> request = buildRequest(command, result, executionBill);
        CostResultSyncRespDto response = require(remoteWmsOperateService.syncCostResult(request));
        verifyResponse(request, response);
        log.info("成本结果同步完成，operationId={}", request.getOperationId());
    }

    /**
     * 将已经落库的 ERP 双账结转结果组装为不可变的 WMS 成本同步请求（单出库操作）。
     *
     * <p>可靠派发链路在本地完成事务内调用本方法并持久化返回报文，重试只能使用该报文，
     * 不得再次计算成本结果或重新生成操作号。</p>
     *
     * @param command 成本事件命令
     * @param result 已完成的双账结转结果
     * @param executionBill 执行出库单快照
     * @return WMS 成本结果同步请求
     */
    public WarehouseOperationReqDto<CostResultSyncReqDto> buildRequest(
            CostEventCommand command, CostSettlementResult result, ExecutionBillInfoDto executionBill) {
        List<WarehouseOperationReqDto<CostResultSyncReqDto>> requests =
                buildRequests(command, result, executionBill);
        if (requests.size() != 1) {
            throw invalid();
        }
        return requests.get(0);
    }

    /**
     * 按原出库操作号分组组装成本同步请求。
     *
     * <p>WMS 动作 21 按单一原出库变动定位行号并逐行核验，跨销售订单合并单的一次整单结转
     * 覆盖多个出库操作时必须拆分为逐操作请求；返回顺序与命令的 factOperationIds 一致，
     * 与 Saga 登记的动作 21 步骤一一对应。单出库操作场景仅返回一个请求，行为不变。</p>
     *
     * @param command 成本事件命令
     * @param result 已完成的双账结转结果
     * @param executionBill 执行出库单快照
     * @return 按出库操作排序的成本同步请求列表
     */
    public List<WarehouseOperationReqDto<CostResultSyncReqDto>> buildRequests(
            CostEventCommand command, CostSettlementResult result, ExecutionBillInfoDto executionBill) {
        log.debug("开始构建成本同步报文，outboundOperationId={}",
                command == null ? null : command.getOperationId());
        // 1. 校验成本事件、双账结转与执行单快照完整可重放。
        if (command == null || result == null || executionBill == null
                || command.getOperationId() == null || command.getOperationId().isBlank()
                || command.getExpectedLines() == null || command.getExpectedLines().isEmpty()
                || result.getActualFacts() == null || result.getActualFacts().isEmpty()
                || result.getFifoSettlements() == null || result.getMwamSettlements() == null
                || result.getFifoSettlements().isEmpty() || result.getMwamSettlements().isEmpty()) {
            throw invalid();
        }
        // 2. 按实际成本事实组装 FIFO/MWAM 成对的不可变同步明细。
        Map<String, CostExpectedLine> expectedByFact = command.getExpectedLines().stream()
                .collect(Collectors.toMap(this::expectedMatchKey, item -> item, (left, right) -> {
                    throw invalid();
                }));
        Map<String, List<WmsInventoryCostSettlement>> settlementsByFact = new HashMap<>();
        result.getFifoSettlements().forEach(item -> settlementsByFact
                .computeIfAbsent(item.getCostFactKey(), ignored -> new ArrayList<>()).add(item));
        result.getMwamSettlements().forEach(item -> settlementsByFact
                .computeIfAbsent(item.getCostFactKey(), ignored -> new ArrayList<>()).add(item));
        // 3. 按原出库操作号分组事实；分组顺序跟随命令的 factOperationIds，与 Saga 动作 21 步骤对齐
        Map<String, List<CostActualFact>> factsByOperation = new LinkedHashMap<>();
        for (String operationId : factOperationIds(command)) {
            factsByOperation.put(operationId, new ArrayList<>());
        }
        for (CostActualFact fact : result.getActualFacts()) {
            if (fact.getOperationId() == null) {
                throw invalid();
            }
            factsByOperation.computeIfAbsent(fact.getOperationId(), ignored -> new ArrayList<>()).add(fact);
        }
        List<WarehouseOperationReqDto<CostResultSyncReqDto>> requests = new ArrayList<>();
        for (Map.Entry<String, List<CostActualFact>> entry : factsByOperation.entrySet()) {
            requests.add(buildOperationRequest(command, result, executionBill, entry.getKey(),
                    entry.getValue(), expectedByFact, settlementsByFact));
        }
        if (requests.isEmpty()) {
            throw invalid();
        }
        return requests;
    }

    /**
     * 组装单个原出库操作的成本同步请求。
     */
    private WarehouseOperationReqDto<CostResultSyncReqDto> buildOperationRequest(
            CostEventCommand command, CostSettlementResult result, ExecutionBillInfoDto executionBill,
            String originalOperationId, List<CostActualFact> facts,
            Map<String, CostExpectedLine> expectedByFact,
            Map<String, List<WmsInventoryCostSettlement>> settlementsByFact) {
        if (facts.isEmpty()) {
            throw invalid();
        }
        CostResultSyncReqDto data = new CostResultSyncReqDto();
        data.setExecutionBill(executionBill);
        data.setOriginalOutboundOperationId(originalOperationId);
        data.setCostSettlementId(result.getFifoSettlements().get(0).getId());
        data.setCostResultVersion(result.getFifoSettlements().get(0).getCostResultVersion());
        data.setItems(new ArrayList<>());
        for (CostActualFact fact : facts) {
            CostExpectedLine expected = findExpectedLine(expectedByFact, fact);
            if (expected == null || fact.getLineSeq() == null) {
                throw invalid();
            }
            List<WmsInventoryCostSettlement> pair = settlementsByFact.get(
                    command.getEventType().name() + ":" + fact.getCostFactKey());
            if (pair == null || pair.size() != 2
                    || pair.stream().map(WmsInventoryCostSettlement::getCostMethod).distinct().count() != 2) {
                throw invalid();
            }
            for (WmsInventoryCostSettlement settlement : pair) {
                if (settlement.getQuantity() == null || settlement.getQuantity().signum() <= 0
                        || settlement.getInventoryCostAmount() == null) {
                    throw invalid();
                }
                CostResultSyncItemDto item = new CostResultSyncItemDto();
                ExecutionBillProductInfoDto executionProduct = new ExecutionBillProductInfoDto();
                executionProduct.setExecutionBillPdId(expected.getExecutionLineId());
                executionProduct.setLineKey(expected.getLineKey());
                item.setExecutionBillProduct(executionProduct);
                item.setLineSeq(fact.getLineSeq());
                item.setQuantity(settlement.getQuantity());
                item.setUnitCost(settlement.getInventoryCostAmount()
                        .divide(settlement.getQuantity(), SCALE, RoundingMode.HALF_UP));
                item.setAmount(settlement.getInventoryCostAmount());
                item.setCurrency(command.getCurrency());
                item.setCostMethod(settlement.getCostMethod());
                item.setErpCostSettlementId(settlement.getId());
                data.getItems().add(item);
            }
        }
        WarehouseOperationReqDto<CostResultSyncReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId(originalOperationId + "-COST-SYNC");
        request.setOrgId(command.getOrgId());
        request.setEffectiveAt(facts.get(0).getEffectiveAt());
        request.setData(data);
        log.debug("成本同步报文已构建，operationId={}，itemCount={}",
                request.getOperationId(), data.getItems().size());
        return request;
    }

    /**
     * 参与事实聚合的操作号顺序；缺省回落单操作号。
     */
    private List<String> factOperationIds(CostEventCommand command) {
        return command.getFactOperationIds() == null || command.getFactOperationIds().isEmpty()
                ? List.of(command.getOperationId()) : command.getFactOperationIds();
    }

    /**
     * 校验 WMS 成本同步成功回执与已落库请求完全一致。
     *
     * @param request 已派发的成本同步请求
     * @param response WMS 成功回执
     */
    public void verifyResponse(WarehouseOperationReqDto<CostResultSyncReqDto> request,
                               CostResultSyncRespDto response) {
        if (request == null || request.getData() == null || response == null
                || !Objects.equals(request.getOperationId(), response.getOperationId())
                || !Objects.equals(response.getStatus(), 1)
                || response.getItems() == null || response.getItems().size() != request.getData().getItems().size()
                || request.getData().getItems().stream().anyMatch(item -> item == null
                || item.getExecutionBillProduct() == null
                || item.getExecutionBillProduct().getLineKey() == null || item.getLineSeq() == null)
                || response.getItems().stream().anyMatch(item -> item == null || item.getLineKey() == null
                || item.getLineSeq() == null || !Boolean.TRUE.equals(item.getAppliedFlag())
                || !Objects.equals(item.getStatus(), 1))
                || !costSyncRequestLines(request).equals(costSyncResponseLines(response))) {
            throw invalid();
        }
    }

    /**
     * 统计请求中的稳定行键，保留 FIFO/MWAM 成对明细的重复次数。
     */
    private Map<String, Long> costSyncRequestLines(WarehouseOperationReqDto<CostResultSyncReqDto> request) {
        return request.getData().getItems().stream().collect(Collectors.groupingBy(
                item -> item.getExecutionBillProduct().getLineKey() + "|" + item.getLineSeq(),
                Collectors.counting()));
    }

    /**
     * 统计 WMS 回执中的稳定行键，防止重复回执掩盖缺失成本行。
     */
    private Map<String, Long> costSyncResponseLines(CostResultSyncRespDto response) {
        return response.getItems().stream().collect(Collectors.groupingBy(
                item -> item.getLineKey() + "|" + item.getLineSeq(), Collectors.counting()));
    }

    /**
     * 预期行身份键：同一执行行按备货方式拆成专项与公共多行时以成本范围区分；
     * 未声明成本范围（null）的历史链路保持四元组原样，不参与维度区分。
     */
    private String expectedMatchKey(CostExpectedLine line) {
        String base = line.getSourceLineId() + ":" + line.getExecutionLineId() + ":"
                + line.getSkuPdId() + ":" + line.getWarehouseType();
        return line.getCostScopeType() == null ? base : base + ":" + line.getCostScopeType();
    }

    /**
     * 事实行身份键：与预期键的对齐口径一致，成本范围缺失按公共（0）处理。
     */
    private String actualMatchKey(CostActualFact fact) {
        return fact.getSourceLineId() + ":" + fact.getExecutionLineId() + ":"
                + fact.getSkuPdId() + ":" + fact.getWarehouseType() + ":"
                + Objects.requireNonNullElse(fact.getCostScopeType(), 0);
    }

    /**
     * 按事实定位预期行：先按带成本范围的键精确匹配（拆分了专项与公共行的链路），
     * 未命中再回落四元组键（未声明成本范围的历史链路，不区分专项与公共）。
     */
    private CostExpectedLine findExpectedLine(Map<String, CostExpectedLine> expectedByFact, CostActualFact fact) {
        CostExpectedLine expected = expectedByFact.get(actualMatchKey(fact));
        if (expected != null) {
            return expected;
        }
        String legacyKey = fact.getSourceLineId() + ":" + fact.getExecutionLineId() + ":"
                + fact.getSkuPdId() + ":" + fact.getWarehouseType();
        return expectedByFact.get(legacyKey);
    }

    private <T> T require(BaseResult<T> result) {
        if (result == null || !result.isSuccess() || result.getData() == null) {
            throw invalid();
        }
        return result.getData();
    }

    private ServiceException invalid() {
        return new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
    }
}
