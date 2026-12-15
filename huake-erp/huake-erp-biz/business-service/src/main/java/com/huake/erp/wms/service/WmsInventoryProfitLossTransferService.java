package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.api.dto.AllocationCandidateReqDto;
import com.huake.erp.wms.api.dto.AllocationCandidateRespDto;
import com.huake.erp.wms.entity.WmsInventoryCheckBillBase;
import com.huake.erp.wms.entity.WmsInventoryCheckPdDetails;
import com.huake.erp.wms.entity.WmsInventoryCheckProduct;
import com.huake.erp.wms.entity.WmsOtherInOrder;
import com.huake.erp.wms.entity.WmsOtherInPositionSel;
import com.huake.erp.wms.entity.WmsOtherInProduct;
import com.huake.erp.wms.entity.WmsOtherOrder;
import com.huake.erp.wms.entity.WmsOtherOutOrder;
import com.huake.erp.wms.entity.WmsOtherOutPositionSel;
import com.huake.erp.wms.entity.WmsOtherOutProduct;
import com.huake.erp.wms.enums.WmsOtherBusinessEnum;
import com.huake.erp.wms.service.inv.ProfitCostPriceKey;
import com.huake.erp.wms.service.inv.ProfitCostPriceQueryCommand;
import com.huake.erp.wms.service.inv.ProfitCostPriceResult;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.service.inv.WmsInventoryCostLayerService;
import com.huake.erp.wms.vo.resp.inv.WmsInventoryCheckBillRespVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 将盘点明细分别生成其它入库和其它出库单，不再经过旧共享单据表。
 */
@Service
public class WmsInventoryProfitLossTransferService {
    @Resource
    private WmsTakeStockBillService takeStockBillService;
    @Resource
    private WmsTakeStockResultService takeStockResultService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private SysWarehouseService warehouseService;

    @Resource
    private WmsOtherInOrderService wmsOtherInOrderService;
    @Resource
    private WmsOtherOutOrderService wmsOtherOutOrderService;
    @Resource
    private WmsInventoryCostLayerService wmsInventoryCostLayerService;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> transfer(Long checkId) {
        WmsInventoryCheckBillRespVo check = takeStockBillService.findById(checkId).getData();
        if (Objects.isNull(check) || Objects.isNull(check.getCheckBillBase())) {
            return BaseResult.ofFail(WmsErrorCode.SOURCE_DOCUMENT_DOES_NOT_EXIST);
        }
        WmsInventoryCheckBillBase bill = check.getCheckBillBase();
        if (hasGeneratedOrder(checkId)) {
            return BaseResult.ofFail(WmsErrorCode.CANNOT_BE_PROCESSED_REPEATEDLY);
        }
        List<WmsInventoryCheckProduct> products = check.getProductInfos();
        if (CollUtil.isEmpty(products)) {
            return BaseResult.ofFail(WmsErrorCode.PRODUCT_INFORMATION_OF_THE_INVENTORY_DOCUMENT_DOES_NOT_EXIST);
        }
        Map<Long, WmsInventoryCheckProduct> productMap = products.stream()
                .collect(Collectors.toMap(WmsInventoryCheckProduct::getId, value -> value));
        Map<Long, PdSkuPageVo> skuMap = pdInfoSkuService.getSkuInfoBySkuIds(products.stream()
                        .map(WmsInventoryCheckProduct::getSkuPdId).toList()).stream()
                .collect(Collectors.toMap(PdSkuPageVo::getSkuPdId, value -> value, (left, right) -> left));
        List<WmsInventoryCheckPdDetails> details = takeStockResultService.list(new LambdaQueryWrapper<WmsInventoryCheckPdDetails>()
                .in(WmsInventoryCheckPdDetails::getCheckProductId, productMap.keySet()));
        PcsBizEventResult profit = createProfitOrders(bill, productMap, skuMap, details);
        if (!profit.isResult()) {
            return BaseResult.ofFail(profit.errorCode());
        }
        PcsBizEventResult loss = createLossOrders(bill, productMap, skuMap, details);
        return loss.isResult() ? BaseResult.ofSuccess() : BaseResult.ofFail(loss.errorCode());
    }

    private boolean hasGeneratedOrder(Long checkId) {
        return wmsOtherInOrderService.getOrderPage(query(checkId)).getData().getTotal() > 0
                || wmsOtherOutOrderService.getOrderPage(query(checkId)).getData().getTotal() > 0;
    }

    private com.huake.erp.wms.vo.search.WmsOtherReqVo query(Long checkId) {
        com.huake.erp.wms.vo.search.WmsOtherReqVo request = new com.huake.erp.wms.vo.search.WmsOtherReqVo();
        request.setCheckId(checkId);
        request.setPageNum(1);
        request.setPageSize(1);
        return request;
    }

    private PcsBizEventResult createProfitOrders(WmsInventoryCheckBillBase bill,
                                                 Map<Long, WmsInventoryCheckProduct> products,
                                                 Map<Long, PdSkuPageVo> skus,
                                                 List<WmsInventoryCheckPdDetails> details) {
        List<WmsInventoryCheckPdDetails> profitDetails = details.stream()
                .filter(detail -> positive(detail.getProfitAmount())
                        && detail.getCheckAmount().compareTo(detail.getBookAmount()) > 0)
                .toList();
        if (CollUtil.isEmpty(profitDetails)) {
            return PcsBizEventResult.success();
        }
        Map<ProfitCostPriceKey, ProfitCostPriceResult> prices = latestPrices(bill, products, profitDetails);
        // 零账面且无批次的盘盈新建批次；非零账面无批次行仍按仓位既有批次拆分。
        // 同时以 WMS 实时批次属性覆盖盘点快照的效期字段：快照生成到转单之间批次效期可被
        // 效期维护调整，报文须与 WMS 现库批次一致，否则继承批次校验 51017 拒绝
        ProfitBatchSources batchSources = profitBatchSources(bill, products, profitDetails);
        Map<Long, List<WmsInventoryCheckPdDetails>> grouped = profitDetails.stream()
                .collect(Collectors.groupingBy(WmsInventoryCheckPdDetails::getCheckProductId));
        List<WmsOtherInProduct> lines = grouped.entrySet().stream()
                .map(entry -> profitLine(products.get(entry.getKey()), skus.get(products.get(entry.getKey()).getSkuPdId()),
                        entry.getValue(), prices, bill, batchSources))
                .toList();
        for (List<WmsOtherInProduct> supplierLines : lines.stream().collect(Collectors.groupingBy(WmsOtherInProduct::getSupplierId)).values()) {
            PcsBizEventResult result = wmsOtherInOrderService.createCompletedFromInventory(inOrder(bill), supplierLines);
            if (!result.isResult()) {
                return result;
            }
        }
        return PcsBizEventResult.success();
    }

    private PcsBizEventResult createLossOrders(WmsInventoryCheckBillBase bill,
                                               Map<Long, WmsInventoryCheckProduct> products,
                                               Map<Long, PdSkuPageVo> skus,
                                               List<WmsInventoryCheckPdDetails> details) {
        Map<Long, List<WmsInventoryCheckPdDetails>> grouped = details.stream()
                .filter(detail -> positive(detail.getShortagesAmount())
                        && detail.getCheckAmount().compareTo(detail.getBookAmount()) < 0)
                .collect(Collectors.groupingBy(WmsInventoryCheckPdDetails::getCheckProductId));
        for (List<WmsOtherOutProduct> supplierLines : grouped.entrySet().stream()
                .map(entry -> lossLine(products.get(entry.getKey()), skus.get(products.get(entry.getKey()).getSkuPdId()), entry.getValue()))
                .collect(Collectors.groupingBy(WmsOtherOutProduct::getSupplierId)).values()) {
            PcsBizEventResult result = wmsOtherOutOrderService.createCompletedFromInventory(outOrder(bill), supplierLines);
            if (!result.isResult()) {
                return result;
            }
        }
        return PcsBizEventResult.success();
    }

    private WmsOtherInProduct profitLine(WmsInventoryCheckProduct source, PdSkuPageVo sku,
                                         List<WmsInventoryCheckPdDetails> details,
                                         Map<ProfitCostPriceKey, ProfitCostPriceResult> prices,
                                         WmsInventoryCheckBillBase bill,
                                         ProfitBatchSources batchSources) {
        WmsOtherInProduct line = new WmsOtherInProduct();
        BeanUtil.copyProperties(source, line);
        line.setSupplierId(sku.getSupplierId());
        line.setSupplierName(sku.getSupplierName());
        line.setArrivalCount(sum(details, true));
        List<WmsOtherInPositionSel> positions = new ArrayList<>();
        for (WmsInventoryCheckPdDetails detail : details) {
            ProfitCostPriceResult price = prices.get(priceKey(source, detail,
                    warehouseType(bill)));
            for (WmsOtherInPositionSel position : splitProfitPositions(source, detail, batchSources)) {
                position.setEntryUnitPrice(price.unitCost());
                position.setEntryCost(settingAmountFormat(AmountUtil.multiplySevenPlaces(price.unitCost(), position.getCount())));
                position.setCostSourceLayerId(price.sourceCostLayerId());
                positions.add(position);
            }
        }
        line.setPositionSelList(positions);
        BigDecimal totalCost = positions.stream().map(WmsOtherInPositionSel::getEntryCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        line.setEntryCost(settingAmountFormat(totalCost));
        line.setEntryUnitPrice(line.getArrivalCount().compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO
                : totalCost.divide(line.getArrivalCount(), 6, java.math.RoundingMode.HALF_UP));
        return line;
    }

    /**
     * 盘盈明细展开为入库仓位行：带批次的明细原样透传（效期以 WMS 现库批次为准覆盖快照值）；
     * 批次为空的仓位行（批次关闭盘点）按该仓位既有批次的账面余额依次挂满拆分，
     * 零账面且无批次的明细生成新批次；其他无批次行仍校验既有批次账面数量。
     */
    private List<WmsOtherInPositionSel> splitProfitPositions(WmsInventoryCheckProduct source,
                                                             WmsInventoryCheckPdDetails detail,
                                                             ProfitBatchSources batchSources) {
        BigDecimal count = detail.getProfitAmount();
        if (StrUtil.isNotBlank(detail.getSystemBatchNo())) {
            return List.of(withLiveBatchAttributes(inPosition(detail, count), batchSources));
        }
        if (detail.getBookAmount() != null && detail.getBookAmount().signum() == 0) {
            // 账面为零的无来源新增库存不借用其他历史批次，由 WMS 生成独立 CB 批次。
            return List.of(inPosition(detail, count));
        }
        List<AllocationCandidateRespDto> candidates = batchSources.positionCandidates().getOrDefault(
                profitCandidateKey(detail.getPositionId(), source.getSkuPdId()), List.of());
        BigDecimal totalBatchQty = candidates.stream().map(AllocationCandidateRespDto::getInventoryQty)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (count.compareTo(totalBatchQty) > 0) {
            throw new ServiceException(WmsErrorCode.WMS_PROFIT_POSITION_BATCH_INSUFFICIENT,
                    source.getSkuPdCode(), count.toPlainString(), totalBatchQty.toPlainString());
        }
        List<WmsOtherInPositionSel> positions = new ArrayList<>();
        BigDecimal remaining = count;
        for (AllocationCandidateRespDto candidate : candidates) {
            if (remaining.signum() <= 0) {
                break;
            }
            BigDecimal allocated = remaining.min(
                    Objects.requireNonNullElse(candidate.getInventoryQty(), BigDecimal.ZERO));
            if (allocated.signum() <= 0) {
                continue;
            }
            WmsOtherInPositionSel position = inPosition(detail, allocated);
            position.setSystemBatchNo(candidate.getSystemBatchNo());
            position.setSystemBatchType(candidate.getSystemBatchType());
            position.setExternalBatchNo(Objects.toString(candidate.getExternalBatchNo(), ""));
            position.setProductionDate(candidate.getProductionDate());
            position.setExpiryDate(candidate.getExpiryDate());
            positions.add(position);
            remaining = remaining.subtract(allocated);
        }
        if (remaining.signum() > 0) {
            throw new ServiceException(WmsErrorCode.WMS_PROFIT_POSITION_BATCH_INSUFFICIENT,
                    source.getSkuPdCode(), count.toPlainString(), totalBatchQty.toPlainString());
        }
        return positions;
    }

    /**
     * 用 WMS 现库批次属性覆盖快照透传的效期字段。
     *
     * <p>盘点明细快照在开始盘点时生成，其后批次效期可被效期维护调整；盘盈入库按继承批次
     * 推送，WMS 将报文效期与现库批次严格比对（51017），故以转单时实时查询的批次日期为准，
     * 候选缺失时退回快照值保持原行为。批次定位必须用系统批次号+外部批次号复合键：
     * 同一系统批次可挂多个外部批次且效期各异，仅按系统批次号定位会把其他批次的日期
     * 错盖到本批次上，报文反而与现库不一致（QR-261012-015 实证）。</p>
     */
    private WmsOtherInPositionSel withLiveBatchAttributes(WmsOtherInPositionSel position,
                                                          ProfitBatchSources batchSources) {
        if (StrUtil.isNotBlank(position.getExternalBatchNo())) {
            AllocationCandidateRespDto candidate = batchSources.batchAttributes().get(
                    batchAttributeKey(position.getSystemBatchNo(), position.getExternalBatchNo()));
            if (Objects.nonNull(candidate)) {
                position.setProductionDate(candidate.getProductionDate());
                position.setExpiryDate(candidate.getExpiryDate());
            }
        }
        return position;
    }

    /**
     * 盘盈转单的 WMS 实时批次货源，一次查询产出两个口径：
     * 仓位维度候选供批次关闭盘点展开；批次维度属性供覆盖盘点快照的效期字段。
     * 盘盈要求继承批次，无批次的候选行不能作为继承目标，账面口径用库存量而非可分配量。
     */
    private ProfitBatchSources profitBatchSources(WmsInventoryCheckBillBase bill,
                                                  Map<Long, WmsInventoryCheckProduct> products,
                                                  List<WmsInventoryCheckPdDetails> profitDetails) {
        SysWarehouse warehouse = warehouseService.getById(bill.getWarehouseId());
        if (Objects.isNull(warehouse)) {
            throw new ServiceException(WmsErrorCode.E44328);
        }
        List<Long> skuPdIds = profitDetails.stream()
                .map(detail -> products.get(detail.getCheckProductId()).getSkuPdId())
                .distinct().toList();
        Map<String, List<AllocationCandidateRespDto>> positionCandidates = new LinkedHashMap<>();
        Map<String, AllocationCandidateRespDto> batchAttributes = new LinkedHashMap<>();
        for (Long skuPdId : skuPdIds) {
            AllocationCandidateReqDto request = new AllocationCandidateReqDto();
            request.setOrgId(SecurityUtil.getUser().getOrgId());
            request.setSkuPdId(skuPdId);
            request.setWarehouseType(warehouse.getWarehouseType());
            request.setWarehouseIds(List.of(bill.getWarehouseId()));
            for (AllocationCandidateRespDto candidate : wmsInvRemoteQueryService.allocationCandidate(request)) {
                if (StrUtil.isBlank(candidate.getSystemBatchNo())) {
                    continue;
                }
                // 外部批次号为空的候选无法与仓位行的批次身份对齐，不进属性映射（缺省退回快照值）
                if (StrUtil.isNotBlank(candidate.getExternalBatchNo())) {
                    batchAttributes.putIfAbsent(
                            batchAttributeKey(candidate.getSystemBatchNo(), candidate.getExternalBatchNo()),
                            candidate);
                }
                if (candidate.getInventoryQty() == null || candidate.getInventoryQty().signum() <= 0) {
                    continue;
                }
                positionCandidates.computeIfAbsent(profitCandidateKey(candidate.getPositionId(), candidate.getSkuPdId()),
                        ignored -> new ArrayList<>()).add(candidate);
            }
        }
        return new ProfitBatchSources(positionCandidates, batchAttributes);
    }

    /**
     * 盘盈转单的 WMS 实时批次货源双口径。
     *
     * @param positionCandidates 仓位×SKU 维度的可用候选行（现存大于 0 才计入）
     * @param batchAttributes    系统批次号+外部批次号复合键到批次属性（含效期）的映射（含零量批次）
     */
    private record ProfitBatchSources(Map<String, List<AllocationCandidateRespDto>> positionCandidates,
                                      Map<String, AllocationCandidateRespDto> batchAttributes) {
    }

    private String profitCandidateKey(Long positionId, Long skuPdId) {
        return Objects.requireNonNullElse(positionId, NumberConstants.LONG_ZERO) + ":" + skuPdId;
    }

    /**
     * WMS 批次属性映射键：系统批次号+外部批次号唯一定位一条 external_batch。
     */
    private String batchAttributeKey(String systemBatchNo, String externalBatchNo) {
        return systemBatchNo + ':' + externalBatchNo;
    }

    private WmsOtherOutProduct lossLine(WmsInventoryCheckProduct source, PdSkuPageVo sku,
                                        List<WmsInventoryCheckPdDetails> details) {
        WmsOtherOutProduct line = new WmsOtherOutProduct();
        BeanUtil.copyProperties(source, line);
        line.setSupplierId(sku.getSupplierId());
        line.setSupplierName(sku.getSupplierName());
        line.setOutCount(sum(details, false));
        line.setPositionSelList(details.stream().map(detail -> outPosition(detail, detail.getShortagesAmount())).toList());
        return line;
    }

    private WmsOtherInPositionSel inPosition(WmsInventoryCheckPdDetails detail, BigDecimal count) {
        WmsOtherInPositionSel position = new WmsOtherInPositionSel();
        position.setPositionId(Objects.requireNonNullElse(detail.getPositionId(), NumberConstants.LONG_ZERO));
        position.setPositionCode(detail.getPositionCode());
        position.setSystemBatchNo(Objects.toString(detail.getSystemBatchNo(), ""));
        position.setSystemBatchType(detail.getBatchSourceType());
        position.setExternalBatchNo(Objects.toString(detail.getExternalBatchNo(), ""));
        position.setProductionDate(detail.getProductionDate());
        position.setExpiryDate(detail.getExpiryDate());
        position.setCount(count);
        return position;
    }

    private WmsOtherOutPositionSel outPosition(WmsInventoryCheckPdDetails detail, BigDecimal count) {
        WmsOtherOutPositionSel position = new WmsOtherOutPositionSel();
        position.setPositionId(Objects.requireNonNullElse(detail.getPositionId(), NumberConstants.LONG_ZERO));
        position.setPositionCode(detail.getPositionCode());
        position.setSystemBatchNo(Objects.toString(detail.getSystemBatchNo(), ""));
        position.setSystemBatchType(detail.getBatchSourceType());
        position.setExternalBatchNo(Objects.toString(detail.getExternalBatchNo(), ""));
        position.setCount(count);
        return position;
    }

    private WmsOtherInOrder inOrder(WmsInventoryCheckBillBase bill) {
        WmsOtherInOrder order = new WmsOtherInOrder();
        fillBaseOrder(order, bill);
        order.setBillType(BizSourceBillTypeEnum.OTHER_ENTRY_ORDER.getValue());
        order.setBusinessType(WmsOtherBusinessEnum.INVENTORY_PROFIT_ENTRY.getOtherBusinessType());
        return order;
    }

    private WmsOtherOutOrder outOrder(WmsInventoryCheckBillBase bill) {
        WmsOtherOutOrder order = new WmsOtherOutOrder();
        fillBaseOrder(order, bill);
        order.setBillType(BizSourceBillTypeEnum.OTHER_OUT_ORDER.getValue());
        order.setBusinessType(WmsOtherBusinessEnum.INVENTORY_LOSSES_OUTBOUND.getOtherBusinessType());
        return order;
    }

    private void fillBaseOrder(WmsOtherOrder order, WmsInventoryCheckBillBase bill) {
        order.setBillStatus(BizOrderStatusEnum.COMPLETED.getValue());
        order.setFlowState(PcsFlowStateEnum.AGREED.getCode());
        order.setSourceBillId(bill.getCheckId());
        order.setSourceBillCode(bill.getCheckCode());
        order.setWarehouseId(bill.getWarehouseId());
        order.setWarehouseKeeperId(bill.getWarehouseLeader());
        order.setWarehouseName(bill.getWarehouseName());
        order.setWarehouseKeeperName(bill.getWarehouseLeaderName());
        order.setCreateBy(bill.getCreateBy());
        order.setPreparedBy(bill.getCreateBy());
        order.setPreparedName(bill.getCreateName());
        order.setOrgId(SecurityUtil.getUser().getOrgId());
        order.setTenantId(SecurityUtil.getUser().getTenantId());
    }

    private Map<ProfitCostPriceKey, ProfitCostPriceResult> latestPrices(WmsInventoryCheckBillBase bill,
                                                                        Map<Long, WmsInventoryCheckProduct> products,
                                                                        List<WmsInventoryCheckPdDetails> details) {
        SysWarehouse warehouse = warehouseService.getById(bill.getWarehouseId());
        if (Objects.isNull(warehouse)) {
            throw new ServiceException(WmsErrorCode.E44328);
        }
        List<ProfitCostPriceKey> keys = details.stream()
                .map(detail -> priceKey(products.get(detail.getCheckProductId()), detail, warehouse.getWarehouseType()))
                .distinct().toList();
        Map<ProfitCostPriceKey, ProfitCostPriceResult> prices = wmsInventoryCostLayerService.findLatestProfitPrices(
                new ProfitCostPriceQueryCommand(SecurityUtil.getUser().getTenantId(), SecurityUtil.getUser().getOrgId(),
                        warehouse.getWarehouseType(), keys));
        for (WmsInventoryCheckPdDetails detail : details) {
            WmsInventoryCheckProduct product = products.get(detail.getCheckProductId());
            if (!prices.containsKey(priceKey(product, detail, warehouse.getWarehouseType()))) {
                throw new ServiceException(WmsErrorCode.INVENTORY_PROFIT_COST_NOT_FOUND, product.getSkuPdCode());
            }
        }
        return prices;
    }

    private ProfitCostPriceKey priceKey(WmsInventoryCheckProduct source, WmsInventoryCheckPdDetails detail,
                                        Integer warehouseType) {
        Long skuPdId = source.getSkuPdId();
        return new ProfitCostPriceKey(skuPdId, warehouseType, Objects.toString(detail.getSystemBatchNo(), ""),
                detail.getBatchSourceType(), Objects.toString(detail.getExternalBatchNo(), ""));
    }

    private Integer warehouseType(WmsInventoryCheckBillBase bill) {
        SysWarehouse warehouse = warehouseService.getById(bill.getWarehouseId());
        if (Objects.isNull(warehouse)) {
            throw new ServiceException(WmsErrorCode.E44328);
        }
        return warehouse.getWarehouseType();
    }

    private boolean positive(BigDecimal quantity) {
        return Objects.nonNull(quantity) && quantity.compareTo(BigDecimal.ZERO) > 0;
    }

    private BigDecimal sum(List<WmsInventoryCheckPdDetails> details, boolean profit) {
        return details.stream().map(detail -> profit ? detail.getProfitAmount() : detail.getShortagesAmount())
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
