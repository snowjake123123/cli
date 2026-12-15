package com.huake.erp.business.service.wms;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.business.entity.BizSupplyReturn;
import com.huake.erp.business.entity.BizSupplyReturnBatch;
import com.huake.erp.business.service.wms.common.MaterialMovementOriginService;
import com.huake.erp.business.service.wms.common.SaleOriginSourceSupport;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.CostContextDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmItemDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmItemRespDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmReqDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmRespDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckItemDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckReqDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import com.huake.erp.wms.api.dto.ReserveAndBatchAllocateItemDto;
import com.huake.erp.wms.api.dto.ReserveAndBatchAllocateItemRespDto;
import com.huake.erp.wms.api.dto.ReserveAndBatchAllocateReqDto;
import com.huake.erp.wms.api.dto.ReserveAndBatchAllocateRespDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.entity.WmsReturnOutboundDelivery;
import com.huake.erp.wms.entity.WmsReturnOutboundDeliveryProduct;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 供应退货单 WMS 占用、分配和拣货出库远程报文组装与响应校验支持。
 *
 * <p>写操作经可靠 Saga 底座（wms_saga_instance / wms_saga_step）执行：报文与 operationId 在登记事务
 * 一次固化，重试只反序列化原报文；本类只负责组装请求和逐行校验 WMS 响应。</p>
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Component
public class SupplyReturnWmsRemoteService {

    private static final int SUCCESS_STATUS = 1;
    private static final int INVENTORY_STOCK_UP_TYPE = 0;

    @Resource
    private MaterialMovementOriginService materialMovementOriginService;

    /**
     * 组装供应退货提交“占用并按指定批次分配”请求报文。
     *
     * @param base        供应退货单
     * @param rows        批次明细
     * @param effectiveAt 登记事务冻结的库存生效时间，重试不重新取值
     * @return WMS 请求报文
     */
    public WarehouseOperationReqDto<ReserveAndBatchAllocateReqDto> buildReserveAndAllocateRequest(
            BizSupplyReturn base, List<BizSupplyReturnBatch> rows, LocalDateTime effectiveAt) {
        ReserveAndBatchAllocateReqDto data = new ReserveAndBatchAllocateReqDto();
        data.setSourceBill(sourceBill(base));
        // 退货业务不校验效期：占用与指定批次分配包含过期批次，与批次候选、提交预检豁免同链路
        data.setIncludeExpiredInventory(true);
        // 退货占用/分配的源头单据即来源采购/生产订单，取退货单保存的来源订单快照
        data.setOriginSourceBill(originSourceBill(base));
        // 不声明源头链路实收准入：退货只占用、分配公共库存归属，订单专项归属批次不可退；
        // 确需退专项批次时，先由出运计划分配并经拣配单换配将该批专项归属转公共后再退
        // 占用/分配执行单据就是供应退货单本身，分配明细绑定供应退货产品行。
        // 占用/分配执行单据就是供应退货单本身，分配明细绑定供应退货产品行。
        data.setExecutionBill(supplyReturnExecutionBill(base));
        List<ReserveAndBatchAllocateItemDto> items = new ArrayList<>();
        for (BizSupplyReturnBatch row : rows) {
            ReserveAndBatchAllocateItemDto item = new ReserveAndBatchAllocateItemDto();
            item.setSourceBillProduct(sourceProduct(row));
            item.setExecutionBillProduct(supplyReturnExecutionProduct(row));
            item.setPdId(row.getPdId());
            item.setSkuPdId(row.getSkuPdId());
            item.setWarehouseType(row.getWarehouseType());
            item.setSystemBatchNo(row.getSystemBatchNo());
            item.setExternalBatchNo(row.getExternalBatchNo());
            item.setTargetReservationQuantity(row.getReturnQty());
            item.setTargetAllocationQuantity(row.getReturnQty());
            items.add(item);
        }
        data.setItems(items);
        return operation(operationId(base, "RA", base.getId(), effectiveAt), base, data, effectiveAt);
    }

    /**
     * 组装提交前可占用量同步预检请求（复用 WMS checkReservableQuantity，与动作 34 写侧同一校验与放行口径）。
     *
     * <p>每个 SKU+库存类型一条组织维度汇总行（数量为该组合批次行合计，与写侧合并占用口径一致），
     * 每个批次行一条指定范围行（校验指定批次可分配量）；占用单据身份、备货方式（0）与
     * 源头链路准入声明均与 RA 报文一致。预检只读不落库，与异步派发之间的时间窗由写侧校验兜底。</p>
     *
     * @param base 供应退货单
     * @param rows 批次明细
     * @return 可占用量预检请求
     */
    public ReservableQuantityCheckReqDto buildReservableCheckRequest(BizSupplyReturn base,
                                                                     List<BizSupplyReturnBatch> rows) {
        ReservableQuantityCheckReqDto request = new ReservableQuantityCheckReqDto();
        request.setOrgId(base.getOrgId());
        // 退货业务不校验效期：可占量预检包含过期批次，与动作 34 写侧豁免同口径，
        // 否则只有过期货源时预检先报 E39730，与写侧放行口径错位
        request.setIncludeExpiredInventory(true);
        // 整单源头只解析一次，预检各批次行复用，避免逐行查询上游。
        OriginSourceBillInfoDto origin = originSourceBill(base);
        Map<String, List<BizSupplyReturnBatch>> rowsBySkuAndType = rows.stream()
                .collect(Collectors.groupingBy(row -> row.getSkuPdId() + ":" + row.getWarehouseType(),
                        LinkedHashMap::new, Collectors.toList()));
        List<ReservableQuantityCheckItemDto> items = new ArrayList<>();
        for (Map.Entry<String, List<BizSupplyReturnBatch>> entry : rowsBySkuAndType.entrySet()) {
            // 组织维度汇总行：合计数量与 WMS 组合服务按行合并占用的口径一致
            BizSupplyReturnBatch first = entry.getValue().get(0);
            ReservableQuantityCheckItemDto orgItem = checkItem(base, first,
                    entry.getValue().stream().map(BizSupplyReturnBatch::getReturnQty)
                            .reduce(BigDecimal.ZERO, BigDecimal::add), origin);
            orgItem.setRequestKey("ORG:" + entry.getKey());
            items.add(orgItem);
            // 批次行指定范围行：校验指定批次可分配量
            for (BizSupplyReturnBatch row : entry.getValue()) {
                ReservableQuantityCheckItemDto batchItem = checkItem(base, row, row.getReturnQty(), origin);
                batchItem.setRequestKey(String.valueOf(row.getId()));
                batchItem.setSystemBatchNo(row.getSystemBatchNo());
                batchItem.setExternalBatchNo(row.getExternalBatchNo());
                batchItem.setAllocationQuantity(row.getReturnQty());
                items.add(batchItem);
            }
        }
        request.setItems(items);
        return request;
    }

    /**
     * 组装预检行：占用单据身份与 RA 报文一致（不声明源头链路准入，只放行公共库存归属），
     * 备货方式与组合服务 RA 转换一致固定 0。
     */
    private ReservableQuantityCheckItemDto checkItem(BizSupplyReturn base, BizSupplyReturnBatch row,
                                                     BigDecimal targetQuantity, OriginSourceBillInfoDto origin) {
        ReservableQuantityCheckItemDto item = new ReservableQuantityCheckItemDto();
        ReservationBillInfoDto bill = new ReservationBillInfoDto();
        bill.setReservationBillType(base.getBillType());
        bill.setReservationBillId(base.getId());
        bill.setReservationBillCode(base.getBillCode());
        bill.setReservationBillCreatorId(base.getCreateBy());
        bill.setOriginSourceBill(origin);
        item.setReservationBill(bill);
        ReservationBillProductInfoDto product = new ReservationBillProductInfoDto();
        product.setReservationBillPdId(row.getId());
        product.setLineKey(String.valueOf(row.getId()));
        item.setReservationBillProduct(product);
        item.setPdId(row.getPdId());
        item.setSkuPdId(row.getSkuPdId());
        item.setWarehouseType(row.getWarehouseType());
        item.setStockUpType(0);
        item.setTargetReservationQuantity(targetQuantity);
        return item;
    }

    /**
     * 组装退货出库单审核“拣货并确认出库”请求报文。
     *
     * @param base             供应退货单
     * @param outbound         退货出库单
     * @param rows             批次明细
     * @param outboundProducts 退货出库单产品行(按 skuPdId 与批次行对齐)
     * @return WMS 请求报文
     */
    public WarehouseOperationReqDto<PickAndOutboundConfirmReqDto> buildPickAndOutboundRequest(
            BizSupplyReturn base, WmsReturnOutboundDelivery outbound,
            List<BizSupplyReturnBatch> rows, List<WmsReturnOutboundDeliveryProduct> outboundProducts) {
        if (CollUtil.isEmpty(rows) || CollUtil.isEmpty(outboundProducts)) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, outbound.getBillCode());
        }
        Map<Long, WmsReturnOutboundDeliveryProduct> outboundProductBySku = new HashMap<>();
        for (WmsReturnOutboundDeliveryProduct product : outboundProducts) {
            if (outboundProductBySku.put(product.getSkuPdId(), product) != null) {
                throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_DUPLICATED, outbound.getBillCode(), product.getSkuPdId());
            }
        }
        PickAndOutboundConfirmReqDto data = new PickAndOutboundConfirmReqDto();
        // 生效时间即操作号版本：同一次登记的重试复用落库 operationId，重新发起审核时 submitDate 刷新生成新操作号
        LocalDateTime effectiveAt = stableEffectiveAt(outbound);
        data.setSourceBill(sourceBill(base));
        // 仅改变展示源头，不声明源头入库准入，仍沿用公共库存可退规则。
        data.setOriginSourceBill(originSourceBill(base));
        data.setExecutionBill(executionBill(outbound));
        // 原分配绑定供应退货单，按产品行和批次行 lineKey 精确消费分配。
        data.setAllocationExecutionBill(supplyReturnExecutionBill(base));
        data.setPickAndOutboundBatchId(operationId(base, "PO", outbound.getBillId(), effectiveAt));
        List<PickAndOutboundConfirmItemDto> items = new ArrayList<>();
        for (BizSupplyReturnBatch row : rows) {
            WmsReturnOutboundDeliveryProduct outboundProduct = outboundProductBySku.get(row.getSkuPdId());
            if (Objects.isNull(outboundProduct)) {
                throw new ServiceException(WmsErrorCode.WMS_BATCH_LINE_UNMATCHED, outbound.getBillCode(), row.getSkuPdId());
            }
            PickAndOutboundConfirmItemDto item = new PickAndOutboundConfirmItemDto();
            item.setSourceBillProduct(sourceProduct(row));
            item.setExecutionBillProduct(executionProduct(outboundProduct, row.getId()));
            item.setAllocationExecutionBillProduct(supplyReturnExecutionProduct(row));
            item.setPdId(row.getPdId());
            item.setSkuPdId(row.getSkuPdId());
            item.setWarehouseType(row.getWarehouseType());
            item.setStockUpType(INVENTORY_STOCK_UP_TYPE);
            item.setPickAndOutboundQuantity(row.getReturnQty());
            items.add(item);
        }
        data.setItems(items);
        CostContextDto cost = new CostContextDto();
        cost.setCostMethod(0);
        cost.setCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
        data.setCostContext(cost);
        return operation(operationId(base, "PO", outbound.getBillId(), effectiveAt), base, data, effectiveAt);
    }

    /**
     * 组装来源供应退货单身份。
     */
    private BusinessBillInfoDto sourceBill(BizSupplyReturn base) {
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(base.getBillType());
        bill.setBusinessBillId(base.getId());
        bill.setBusinessBillCode(base.getBillCode());
        bill.setBusinessBillCreatorId(base.getCreateBy());
        return bill;
    }

    /**
     * 退货按责任订单的真实供货计划解析源头；合并采购保留原口径。
     *
     * <p>无上游的手工退货显式以退货单自身为源头。</p>
     *
     * @param base 供应退货单
     * @return 源头单据身份
     */
    private OriginSourceBillInfoDto originSourceBill(BizSupplyReturn base) {
        if (base.getSourceBillType() == null || base.getSourceBillType() <= 0 || !JHLongUtil.isNotNullOrZero(base.getSourceBillId())) {
            return SaleOriginSourceSupport.of(base.getBillType(), base.getId(), base.getBillCode(), base.getCreateBy());
        }
        OriginSourceBillInfoDto origin = new OriginSourceBillInfoDto();
        origin.setOriginSourceBillType(base.getSourceBillType());
        origin.setOriginSourceBillId(base.getSourceBillId());
        origin.setOriginSourceBillCode(base.getSourceBillCode());
        origin.setOriginSourceBillCreatorId(base.getSourceCreateBy());
        return materialMovementOriginService.responsibility(origin, base.getOrgId());
    }

    /**
     * 组装占用/分配执行单据身份（供应退货单本身）。
     */
    private ExecutionBillInfoDto supplyReturnExecutionBill(BizSupplyReturn base) {
        ExecutionBillInfoDto bill = new ExecutionBillInfoDto();
        bill.setExecutionBillType(base.getBillType());
        bill.setExecutionBillId(base.getId());
        bill.setExecutionBillCode(base.getBillCode());
        bill.setExecutionBillCreatorId(base.getCreateBy());
        return bill;
    }

    /**
     * 组装占用/分配执行产品行（供应退货产品行）。
     */
    private ExecutionBillProductInfoDto supplyReturnExecutionProduct(BizSupplyReturnBatch row) {
        ExecutionBillProductInfoDto product = new ExecutionBillProductInfoDto();
        product.setExecutionBillPdId(row.getProductId());
        product.setLineKey(String.valueOf(row.getId()));
        return product;
    }

    /**
     * 组装执行单据身份(退货出库单)
     */
    private ExecutionBillInfoDto executionBill(WmsReturnOutboundDelivery outbound) {
        // 出库单由系统代生成时 preparedBy 可能为空，回退到上游供应退货单制单人快照。
        Long creatorId = outbound.getPreparedBy();
        if (creatorId == null) {
            creatorId = outbound.getSourceOrderPreparedBy();
        }
        ExecutionBillInfoDto bill = new ExecutionBillInfoDto();
        bill.setExecutionBillType(BizSourceBillTypeEnum.RETURN_OUTBOUND_DELIVERY.getValue());
        bill.setExecutionBillId(outbound.getBillId());
        bill.setExecutionBillCode(outbound.getBillCode());
        bill.setExecutionBillCreatorId(creatorId);
        return bill;
    }

    /**
     * 来源产品行（供应退货产品行=批次行 productId）。
     */
    private SourceBillProductInfoDto sourceProduct(BizSupplyReturnBatch row) {
        SourceBillProductInfoDto product = new SourceBillProductInfoDto();
        product.setSourceBillPdId(row.getProductId());
        product.setLineKey(String.valueOf(row.getId()));
        return product;
    }

    /**
     * 执行产品行(退货出库单产品行)
     */
    private ExecutionBillProductInfoDto executionProduct(WmsReturnOutboundDeliveryProduct outboundProduct,
                                                         Long lineKey) {
        ExecutionBillProductInfoDto product = new ExecutionBillProductInfoDto();
        product.setExecutionBillPdId(outboundProduct.getId());
        product.setLineKey(String.valueOf(lineKey));
        return product;
    }

    /**
     * 组装公共写请求
     */
    private <T> WarehouseOperationReqDto<T> operation(String operationId, BizSupplyReturn base, T data,
                                                      LocalDateTime effectiveAt) {
        WarehouseOperationReqDto<T> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId);
        request.setOrgId(base.getOrgId());
        request.setEffectiveAt(effectiveAt);
        request.setData(data);
        return request;
    }

    private LocalDateTime stableEffectiveAt(WmsReturnOutboundDelivery outbound) {
        Date source = outbound.getSubmitDate() != null ? outbound.getSubmitDate() : outbound.getBillDate();
        if (source == null) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, outbound.getBillCode());
        }
        return source.toInstant().atZone(ZoneId.of("Asia/Shanghai")).toLocalDateTime();
    }

    /**
     * 生成确定性幂等操作 ID。
     *
     * <p>操作号携带登记事务冻结的业务版本毫秒（RA 取退货单 update_time、PO 取出库单 submitDate）：
     * 同一派发组恢复重试按落库 operationId 原号重发保持幂等；动作被 WMS 明确拒绝按业务失败终态关闭后，
     * 人工调整重新提交/重新审核时业务版本刷新生成新操作号，避免与历史失败步骤在
     * wms_saga_step 唯一键 uk_ten_org_saga_operation(tenant_id, org_id, operation_id) 上冲突。</p>
     *
     * @param base        供应退货单
     * @param action      动作码（RA 占用分配 / PO 拣货出库）
     * @param billId      动作执行单据 ID
     * @param effectiveAt 登记事务冻结的库存生效时间
     * @return 幂等操作 ID
     */
    private String operationId(BizSupplyReturn base, String action, Long billId, LocalDateTime effectiveAt) {
        String domain = Objects.equals(base.getBillType(), BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue())
                ? "PURCHASE" : "PRODUCTION";
        return "ERP-" + domain + "-RETURN-" + action + "-" + billId + "-" + millis(effectiveAt);
    }

    /**
     * 业务版本毫秒，与供货计划操作号同款版本成分。
     */
    private long millis(LocalDateTime effectiveAt) {
        return effectiveAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    /**
     * 逐行校验占用/分配响应
     *
     * @param operationId 本次派发操作号
     * @param rows        登记时固化的批次行
     * @param response    WMS 成功响应
     */
    public void validateReserveResponse(String operationId, List<BizSupplyReturnBatch> rows,
                                        ReserveAndBatchAllocateRespDto response) {
        Map<String, BizSupplyReturnBatch> expected = rowMap(rows);
        if (!Objects.equals(operationId, response.getOperationId())) {
            // 回执操作号与请求不一致，回执不属于本次派发
            throw invalidResponse(WmsErrorCode.WMS_RESPONSE_OPERATION_MISMATCH, operationId, response.getOperationId());
        }
        if (response.getItems() == null || response.getItems().size() != expected.size()) {
            // 回执行数为空或与期望行数不一致
            throw invalidResponse(WmsErrorCode.WMS_RESPONSE_LINE_MISMATCH, expected.size(),
                    response.getItems() == null ? 0 : response.getItems().size());
        }
        Set<String> returned = new HashSet<>();
        for (ReserveAndBatchAllocateItemRespDto item : response.getItems()) {
            BizSupplyReturnBatch row = expected.get(item.getLineKey());
            if (row == null || !returned.add(item.getLineKey())) {
                // 回执行键无法匹配请求明细或存在重复返回
                throw invalidResponse(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, item.getLineKey());
            }
            if (!Objects.equals(SUCCESS_STATUS, item.getStatus())) {
                // 回执行处理状态非成功
                throw invalidResponse(WmsErrorCode.WMS_RESPONSE_LINE_STATUS_INVALID, item.getLineKey(), item.getStatus());
            }
            if (!sameQuantity(row.getReturnQty(), item.getReservedQuantity())) {
                // 回执行预留量与退货数量不一致
                throw invalidResponse(WmsErrorCode.WMS_RESPONSE_LINE_QTY_MISMATCH, item.getLineKey(),
                        row.getReturnQty(), item.getReservedQuantity());
            }
            if (!sameQuantity(row.getReturnQty(), item.getAllocatedQuantity())) {
                // 回执行分配量与退货数量不一致
                throw invalidResponse(WmsErrorCode.WMS_RESPONSE_LINE_QTY_MISMATCH, item.getLineKey(),
                        row.getReturnQty(), item.getAllocatedQuantity());
            }
        }
    }

    /**
     * 逐行校验确认出库响应
     *
     * @param operationId 本次派发操作号
     * @param rows        登记时固化的批次行
     * @param response    WMS 成功响应
     */
    public void validatePickAndOutboundResponse(String operationId, List<BizSupplyReturnBatch> rows,
                                                PickAndOutboundConfirmRespDto response) {
        Map<String, BizSupplyReturnBatch> expected = rowMap(rows);
        if (!Objects.equals(operationId, response.getOperationId())) {
            // 回执操作号与请求不一致，回执不属于本次派发
            throw invalidResponse(WmsErrorCode.WMS_RESPONSE_OPERATION_MISMATCH, operationId, response.getOperationId());
        }
        if (response.getItems() == null || response.getItems().size() != expected.size()) {
            // 回执行数为空或与期望行数不一致
            throw invalidResponse(WmsErrorCode.WMS_RESPONSE_LINE_MISMATCH, expected.size(),
                    response.getItems() == null ? 0 : response.getItems().size());
        }
        Set<String> returned = new HashSet<>();
        for (PickAndOutboundConfirmItemRespDto item : response.getItems()) {
            BizSupplyReturnBatch row = expected.get(item.getLineKey());
            if (row == null || !returned.add(item.getLineKey())) {
                // 回执行键无法匹配请求明细或存在重复返回
                throw invalidResponse(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, item.getLineKey());
            }
            if (!Objects.equals(SUCCESS_STATUS, item.getStatus())) {
                // 回执行处理状态非成功
                throw invalidResponse(WmsErrorCode.WMS_RESPONSE_LINE_STATUS_INVALID, item.getLineKey(), item.getStatus());
            }
            if (!sameQuantity(row.getReturnQty(), item.getPickedQuantity())) {
                // 回执行拣货量与退货数量不一致
                throw invalidResponse(WmsErrorCode.WMS_RESPONSE_LINE_QTY_MISMATCH, item.getLineKey(),
                        row.getReturnQty(), item.getPickedQuantity());
            }
            if (!sameQuantity(row.getReturnQty(), item.getOutboundQuantity())) {
                // 回执行出库量与退货数量不一致
                throw invalidResponse(WmsErrorCode.WMS_RESPONSE_LINE_QTY_MISMATCH, item.getLineKey(),
                        row.getReturnQty(), item.getOutboundQuantity());
            }
        }
    }

    private Map<String, BizSupplyReturnBatch> rowMap(List<BizSupplyReturnBatch> rows) {
        Map<String, BizSupplyReturnBatch> map = new HashMap<>();
        for (BizSupplyReturnBatch row : rows) {
            if (map.put(String.valueOf(row.getId()), row) != null) {
                // 批次行 id 重复，用行自身携带的单据 id 定位（调用方为 public 校验方法，无法取得单据编号）
                throw invalidResponse(WmsErrorCode.WMS_BILL_LINE_DUPLICATED, row.getBillId(), row.getId());
            }
        }
        return map;
    }

    private boolean sameQuantity(BigDecimal expected, BigDecimal actual) {
        return actual != null && expected != null && expected.compareTo(actual) == 0;
    }

    /**
     * 构造携带场景化错误码与定位参数的 WMS 响应异常。
     *
     * @param code 场景化错误码
     * @param args 错误文案占位符参数
     * @return 业务异常
     */
    private ServiceException invalidResponse(ErrorCodeModel code, Object... args) {
        return new ServiceException(code, args);
    }
}
