package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.business.service.wms.common.MaterialMovementOriginService;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.wms.api.dto.AllocatedInventoryWarehouseRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.CostContextDto;
import com.huake.erp.wms.api.dto.CostResultSyncReqDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.ReserveAllocatePickAndOutboundItemDto;
import com.huake.erp.wms.api.dto.ReserveAllocatePickAndOutboundReqDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.entity.WmsOtherOutOrder;
import com.huake.erp.wms.entity.WmsOtherOutPositionSel;
import com.huake.erp.wms.entity.WmsOtherOutProduct;
import com.huake.erp.wms.enums.WmsOtherBusinessEnum;
import com.huake.erp.wms.service.inv.WmsCostResultSyncService;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.service.inv.WmsInventoryCostOrchestrationService;
import com.huake.erp.wms.service.inv.model.CostBusinessAmountLine;
import com.huake.erp.wms.service.inv.model.CostEventCommand;
import com.huake.erp.wms.service.inv.model.CostEventType;
import com.huake.erp.wms.service.inv.model.CostExpectedLine;
import com.huake.erp.wms.service.inv.model.CostLineResult;
import com.huake.erp.wms.service.inv.model.CostSettlementResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 其它出库 WMS 请求与成本上下文构造服务。
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class WmsOtherOutOperationService {
    @Resource
    private MaterialMovementOriginService materialMovementOriginService;

    private final SysWarehouseService sysWarehouseService;
    private final WmsInvRemoteQueryService wmsInvRemoteQueryService;
    private final WmsInventoryCostOrchestrationService costOrchestrationService;
    private final WmsCostResultSyncService costResultSyncService;
    private final WmsOtherOutProductService wmsOtherOutProductService;

    /**
     * 查询并填充已分配的仓位批次快照。
     *
     * <p>动作 25 未在 WMS 侧成功建立分配（Saga 执行中、失败或退避重试）时，远程查询不返回
     * 该 SKU 的快照明细；空快照只说明分配尚未建立，不能用其覆盖产品行已保存的仓位批次选择，
     * 此时保留 wms_other_out_position_sel 本地行回显，与审批未通过期间的回显口径一致。</p>
     *
     * @param order 其它出库单
     * @param products 其它出库产品行
     */
    public void fillAllocatedPositions(WmsOtherOutOrder order, List<WmsOtherOutProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        log.debug("其它出库单 {} 查询 WMS 分配仓位快照，产品行数 {}", order.getOtherId(), products.size());
        // 1. 按单据与 SKU 批量查询 WMS 侧已分配的仓位批次快照
        List<AllocatedInventoryWarehouseRespDto> remote =
                wmsInvRemoteQueryService.allocatedInventoryWarehouseBatchQuery(order.getOrgId(), order.getOtherId(),
                        products.stream().map(WmsOtherOutProduct::getSkuPdId).distinct().toList(),
                        List.of(warehouse(order).getWarehouseType()));
        Map<Long, List<WmsOtherOutPositionSel>> positionsBySku = remote.stream().collect(Collectors.toMap(
                AllocatedInventoryWarehouseRespDto::getSkuPdId,
                item -> item.getAllocationDetails().stream().map(detail -> {
                    WmsOtherOutPositionSel position = new WmsOtherOutPositionSel();
                    position.setPositionId(Objects.requireNonNullElse(detail.getPositionId(), 0L));
                    position.setPositionCode(detail.getPositionCode());
                    position.setSystemBatchNo(detail.getSystemBatchNo());
                    position.setSystemBatchType(detail.getSystemBatchType());
                    position.setExternalBatchNo(detail.getExternalBatchNo());
                    position.setCount(detail.getAllocatedQuantity());
                    position.setAvlCount(detail.getAllocatedQuantity());
                    return position;
                }).toList(), (left, right) -> left));
        // 2. 用快照覆盖回显；空快照代表分配尚未建立，保留本地已保存的仓位行
        for (WmsOtherOutProduct product : products) {
            List<WmsOtherOutPositionSel> allocated = positionsBySku.get(product.getSkuPdId());
            if (CollUtil.isNotEmpty(allocated)) {
                product.setPositionSelList(allocated);
            } else {
                log.debug("其它出库单 {} SKU {} 无 WMS 分配快照，保留本地仓位行回显", order.getOtherId(), product.getSkuPdId());
            }
        }
    }

    /**
     * 构造其它出库整单占用、分配、拣货并出库请求。请求在登记 Saga 前一次性冻结，
     * 同一张单据的全部库存明细共用一个 operationId。
     *
     * @param order 其他出库单
     * @param products 其他出库产品
     * @param operationId 稳定操作号
     * @return 已冻结的 WMS 动作 25 请求
     */
    public WarehouseOperationReqDto<ReserveAllocatePickAndOutboundReqDto>
    buildReserveAllocatePickAndOutboundRequest(WmsOtherOutOrder order,
                                                List<WmsOtherOutProduct> products,
                                                String operationId) {
        ReserveAllocatePickAndOutboundReqDto data = new ReserveAllocatePickAndOutboundReqDto();
        data.setSourceBill(sourceBill(order));
        data.setOriginSourceBill(materialMovementOriginService.other(order, BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue()));
        data.setExecutionBill(executionBill(order));
        data.setReserveAllocatePickAndOutboundBatchId("ERP-OTHER-OUT-BATCH-" + order.getOtherId());
        if (CollUtil.isEmpty(products)) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, order.getBillCode());
        }
        data.setItems(products.stream().flatMap(product -> {
            List<WmsOtherOutPositionSel> positions = product.getPositionSelList();
            if (CollUtil.isEmpty(positions)) {
                return java.util.stream.Stream.of(buildAutomaticOutboundItem(order, product));
            }
            return positions.stream().map(position -> buildSpecifiedOutboundItem(order, product, position));
        }).toList());
        CostContextDto cost = new CostContextDto();
        cost.setCostMethod(0);
        cost.setCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        data.setCostContext(cost);
        // 其他出库包含过期库存：报损/盘亏出库对象可能正是过期批次（盘亏仓位行由盘点
        // 明细强制派生，无法改选），由调用方向 WMS 声明包含过期库存，出库链路不拦截过期货源
        data.setIncludeExpiredInventory(true);
        // 盘亏出库放开专项归属：盘点账面按库存余额口径含专采/备货归属库存，实物已盘亏必须出账，
        // 由调用方按单据业务类型声明包含专项归属，WMS 货源准入对专项实收放行；仅盘亏出库声明，
        // 手工报损等其他出库不经盘点派生、候选本就只认公共归属，维持原口径
        if (WmsOtherBusinessEnum.INVENTORY_LOSSES_OUTBOUND.getOtherBusinessType()
                .equals(order.getBusinessType())) {
            data.setIncludeDedicatedInventory(true);
        }
        return operation(operationId, order, data);
    }

    /**
     * 构造普通其它出库的自动选货明细；空仓位快照代表由 WMS 按库存策略推荐货源。
     */
    private ReserveAllocatePickAndOutboundItemDto buildAutomaticOutboundItem(
            WmsOtherOutOrder order, WmsOtherOutProduct product) {
        ReserveAllocatePickAndOutboundItemDto item = baseOutboundItem(order, product);
        item.setOutboundQuantity(product.getOutCount());
        return item;
    }

    /**
     * 构造盘亏指定仓位批次的组合出库明细。
     */
    private ReserveAllocatePickAndOutboundItemDto buildSpecifiedOutboundItem(
            WmsOtherOutOrder order, WmsOtherOutProduct product, WmsOtherOutPositionSel position) {
        ReserveAllocatePickAndOutboundItemDto item = baseOutboundItem(order, product);
        item.setWarehouseId(order.getWarehouseId());
        item.setPositionId(position.getPositionId());
        item.setSystemBatchNo(position.getSystemBatchNo());
        // 不转发 systemBatchType：sel 表该列非空默认 0，而 WMS 批次类型从 1 起（1 采购/2 生产/4 其他等），
        // 转发默认 0 会被 WMS 当作硬性过滤条件剔除全部货源（51007）；批次号+仓位已唯一定位物理批次，
        // 与调拨出库报文口径一致（调拨不传该字段）。
        item.setExternalBatchNo(position.getExternalBatchNo());
        item.setOutboundQuantity(position.getCount());
        return item;
    }

    private ReserveAllocatePickAndOutboundItemDto baseOutboundItem(
            WmsOtherOutOrder order, WmsOtherOutProduct product) {
        ReserveAllocatePickAndOutboundItemDto item = new ReserveAllocatePickAndOutboundItemDto();
        item.setSourceBillProduct(sourceProduct(product));
        item.setExecutionBillProduct(executionProduct(product));
        item.setPdId(product.getPdId());
        item.setSkuPdId(product.getSkuPdId());
        item.setWarehouseType(warehouse(order).getWarehouseType());
        return item;
    }

    /**
     * 在 Saga ERP 本地步骤中完成成本结转，并返回下一动作 21 的固化请求。
     *
     * @param order 其他出库单
     * @param products 其他出库产品
     * @param operationId WMS 实际出库操作号
     * @return 成本命令、结转结果和后续同步报文
     */
    public CostSyncContext settleOtherOutboundCostForSaga(WmsOtherOutOrder order,
                                                           List<WmsOtherOutProduct> products,
                                                           String operationId) {
        SysWarehouse warehouse = warehouse(order);
        CostEventCommand command = buildCostCommand(order, products, operationId, warehouse.getWarehouseType());
        CostSettlementResult result = costOrchestrationService.settleOutbound(command);
        if (result.getLineCostResults() == null || result.getLineCostResults().size() != products.size()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        Map<String, CostLineResult> resultByLine = result.getLineCostResults().stream()
                .collect(Collectors.toMap(CostLineResult::getLineKey, item -> item, (left, right) -> {
                    throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
                }));
        for (WmsOtherOutProduct product : products) {
            CostLineResult lineResult = resultByLine.get(costLineKey(product));
            if (lineResult == null || !sameQuantity(product.getOutCount(), lineResult.getQuantity())
                    || lineResult.getSelectedAmount() == null) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            product.setOutboundCost(lineResult.getSelectedAmount());
            product.setOutboundUnitPrice(lineResult.getSelectedAmount()
                    .divide(product.getOutCount(), 6, RoundingMode.HALF_UP));
        }
        if (!wmsOtherOutProductService.updateBatchById(products)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        WarehouseOperationReqDto<CostResultSyncReqDto> request =
                costResultSyncService.buildRequest(command, result, executionBill(order));
        return new CostSyncContext(command, result, request);
    }

    /**
     * 成本结转本地事实及动作 21 报文。
     *
     * @param command 成本命令
     * @param result 成本结转结果
     * @param request 动作 21 请求
     * @author 杨海生
     * @since 2026-08-25
     */
    public record CostSyncContext(CostEventCommand command, CostSettlementResult result,
                                  WarehouseOperationReqDto<CostResultSyncReqDto> request) {
    }

    private CostEventCommand buildCostCommand(WmsOtherOutOrder order, List<WmsOtherOutProduct> products,
                                              String operationId, Integer warehouseType) {
        CostEventCommand command = new CostEventCommand();
        command.setEventType(CostEventType.OUTBOUND);
        command.setOperationId(operationId);
        command.setExpectedLines(products.stream().map(product -> expectedLine(product, warehouseType)).toList());
        command.setBusinessAmountLines(products.stream().map(this::zeroBusinessAmount).toList());
        command.setCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        command.setTenantId(order.getTenantId());
        command.setOrgId(order.getOrgId());
        command.setPublicOnly(Boolean.TRUE);
        command.setBusinessSourceType(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue());
        command.setBusinessSubType(order.getBusinessType());
        if (Objects.equals(order.getBusinessType(),
                WmsOtherBusinessEnum.INVENTORY_LOSSES_OUTBOUND.getOtherBusinessType())) {
            command.setExpectedPhysicalQuantities(expectedPhysicalQuantities(products));
        }
        return command;
    }

    private Map<String, Map<String, BigDecimal>> expectedPhysicalQuantities(List<WmsOtherOutProduct> products) {
        Map<String, Map<String, BigDecimal>> result = new LinkedHashMap<>();
        for (WmsOtherOutProduct product : products) {
            Map<String, BigDecimal> quantities = new LinkedHashMap<>();
            List<WmsOtherOutPositionSel> positions = product.getPositionSelList() == null
                    ? List.of() : product.getPositionSelList();
            for (WmsOtherOutPositionSel position : positions) {
                String sourceKey = physicalSourceKey(product.getWarehouseId(), position.getPositionId(),
                        position.getSystemBatchNo(), position.getExternalBatchNo());
                quantities.merge(sourceKey, position.getCount(), BigDecimal::add);
            }
            result.put(costLineKey(product), quantities);
        }
        return result;
    }

    private String physicalSourceKey(Long warehouseId, Long positionId, String systemBatchNo,
                                     String externalBatchNo) {
        return Objects.requireNonNullElse(warehouseId, 0L) + "|"
                + Objects.requireNonNullElse(positionId, 0L) + "|"
                + Objects.requireNonNullElse(systemBatchNo, "") + "|"
                + Objects.requireNonNullElse(externalBatchNo, "");
    }

    private CostExpectedLine expectedLine(WmsOtherOutProduct product, Integer warehouseType) {
        CostExpectedLine line = new CostExpectedLine();
        line.setLineKey(costLineKey(product));
        line.setSourceLineId(product.getId());
        line.setExecutionLineId(product.getId());
        line.setPdId(product.getPdId());
        line.setSkuPdId(product.getSkuPdId());
        line.setWarehouseType(warehouseType);
        line.setExpectedQuantity(product.getOutCount());
        return line;
    }

    private CostBusinessAmountLine zeroBusinessAmount(WmsOtherOutProduct product) {
        CostBusinessAmountLine amount = new CostBusinessAmountLine();
        amount.setLineKey(costLineKey(product));
        amount.setBusinessAmount(BigDecimal.ZERO);
        return amount;
    }

    private String costLineKey(WmsOtherOutProduct product) {
        return product.getId() + ":" + product.getSkuPdId() + ":OTHER_OUT";
    }

    private <T> WarehouseOperationReqDto<T> operation(String operationId, WmsOtherOutOrder order, T data) {
        WarehouseOperationReqDto<T> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId);
        request.setOrgId(order.getOrgId());
        if (order.getBillDate() == null) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, order.getBillCode());
        }
        request.setEffectiveAt(LocalDateTime.ofInstant(order.getBillDate().toInstant(), ZoneId.systemDefault()));
        request.setData(data);
        return request;
    }

    private BusinessBillInfoDto sourceBill(WmsOtherOutOrder order) {
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue());
        bill.setBusinessBillId(order.getOtherId());
        bill.setBusinessBillCode(order.getBillCode());
        bill.setBusinessBillCreatorId(order.getPreparedBy());
        return bill;
    }

    private ExecutionBillInfoDto executionBill(WmsOtherOutOrder order) {
        ExecutionBillInfoDto bill = new ExecutionBillInfoDto();
        bill.setExecutionBillType(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue());
        bill.setExecutionBillId(order.getOtherId());
        bill.setExecutionBillCode(order.getBillCode());
        bill.setExecutionBillCreatorId(order.getPreparedBy());
        return bill;
    }

    private SourceBillProductInfoDto sourceProduct(WmsOtherOutProduct product) {
        SourceBillProductInfoDto item = new SourceBillProductInfoDto();
        item.setSourceBillPdId(product.getId());
        item.setLineKey(String.valueOf(product.getId()));
        return item;
    }

    private ExecutionBillProductInfoDto executionProduct(WmsOtherOutProduct product) {
        ExecutionBillProductInfoDto item = new ExecutionBillProductInfoDto();
        item.setExecutionBillPdId(product.getId());
        item.setLineKey(String.valueOf(product.getId()));
        return item;
    }

    private SysWarehouse warehouse(WmsOtherOutOrder order) {
        SysWarehouse warehouse = sysWarehouseService.getById(order.getWarehouseId());
        if (warehouse == null || Objects.equals(warehouse.getWarehouseStatus(), EnableDisableEnum.DISABLE.getValue())) {
            throw new ServiceException(WmsErrorCode.WAREHOUSE_DELETED_ERROR);
        }
        if (warehouse.getWarehouseType() == null || warehouse.getWarehouseType() < 1 || warehouse.getWarehouseType() > 4) {
            throw new ServiceException(WmsErrorCode.WMS_WAREHOUSE_TYPE_INVALID, warehouse.getWarehouseId());
        }
        return warehouse;
    }


    private boolean sameQuantity(BigDecimal expected, BigDecimal actual) {
        return expected != null && actual != null && expected.compareTo(actual) == 0;
    }

}
