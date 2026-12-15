package com.huake.erp.pm.service.wms;

import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.vo.resp.PmOutsourcingWarehouseRespVo;
import com.huake.erp.wms.api.dto.AllocatedInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.service.WmsBatchSwitchService;
import com.huake.erp.wms.service.WmsTakeStockBillService;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.util.WmsAllocatedPositionUtil;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventorySkuTabRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 委外订单库存分配查询适配器。
 *
 * @author 杨海生
 * @since 2026-08-22
 */
@Slf4j
@Service
public class OutsourcingAllocationQueryService {

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;
    @Resource
    private WmsTakeStockBillService takeStockBillService;

    /**
     * 按委外订单分配事实反查仓库并校验是否处于盘点期间。
     *
     * <p>委外订单提交时已按动作 24 建立占用与分配，委外拣配（动作 7）与委外出库（动作 9）
     * 均按委外订单占用身份查找分配；委外拣配单、委外出库单提交前调用本校验，
     * 命中活动盘点（全盘与按商品盘点同口径整仓锁定）直接拦截。 </p>
     *
     * @param order 委外订单
     */
    public void checkOrderAllocationStocktakeGuard(PmOutsourcingOrder order) {
        if (order == null || order.getOrgId() == null || order.getOrderId() == null) {
            return;
        }
        AllocatedInventoryBatchQueryReqDto request = new AllocatedInventoryBatchQueryReqDto();
        request.setOrgId(order.getOrgId());
        request.setSourceBill(sourceBill(order));
        takeStockBillService.checkWarehousesForOutbound(
                wmsInvRemoteQueryService.allocatedInventoryBatchQuery(request).stream()
                        .map(AllocatedInventoryRespDto::getWarehouseId).filter(Objects::nonNull)
                        .collect(Collectors.toSet()));
    }

    /**
     * 查询委外订单物料行的全部有效分配。
     *
     * @param order       委外订单
     * @param materialIds 委外订单物料行 ID
     * @return 按物料行分组的分配明细
     */
    public Map<Long, List<AllocatedInventoryRespDto>> queryByMaterialLines(
            PmOutsourcingOrder order, Collection<Long> materialIds) {
        return queryByMaterialLines(order, materialIds, null);
    }

    /**
     * 查询委外订单物料行的已保存分配，可按当前执行单据收敛范围。
     *
     * @param order         委外订单
     * @param materialIds   委外订单物料行 ID
     * @param executionBill 当前执行单据，为空时查询占用单据全部有效分配
     * @return 按物料行分组的分配明细
     */
    public Map<Long, List<AllocatedInventoryRespDto>> queryByMaterialLines(
            PmOutsourcingOrder order, Collection<Long> materialIds, ExecutionBillInfoDto executionBill) {
        List<Long> lineIds = materialIds == null ? List.of() : materialIds.stream()
                .filter(Objects::nonNull).distinct().toList();
        if (order == null || order.getOrgId() == null || order.getOrderId() == null || lineIds.isEmpty()) {
            return Map.of();
        }
        AllocatedInventoryBatchQueryReqDto request = new AllocatedInventoryBatchQueryReqDto();
        request.setOrgId(order.getOrgId());
        request.setSourceBill(sourceBill(order));
        request.setSourceBillProductIds(lineIds);
        request.setWarehouseTypes(List.of(WarehouseTypeEnum.STANDARD.getValue()));
        request.setIncludeCompleted(Boolean.TRUE);
        request.setExecutionBill(executionBill);
        Map<Long, List<AllocatedInventoryRespDto>> result = wmsInvRemoteQueryService.allocatedInventoryBatchQuery(request).stream()
                .filter(item -> lineIds.contains(item.getReservationBillLineId()))
                .collect(Collectors.groupingBy(AllocatedInventoryRespDto::getReservationBillLineId,
                        LinkedHashMap::new, Collectors.toList()));
        log.debug("event=outsourcing_allocation_query_complete orderId={} lineCount={} allocationLineCount={}",
                order.getOrderId(), lineIds.size(), result.size());
        return result;
    }

    /**
     * 按本次请求固定的批次模式组装委外仓库仓位弹窗 SKU 页签，并按单据提交状态解析剩余有效天数。
     *
     * <p>页签明细与分配合计按有效分配数量累计，同一 SKU 多条物料行的
     * 分配明细可合并传入（明细按仓库、仓位、批次聚合）。</p>
     *
     * @param skuPdId                页签 SKU 产品 ID
     * @param skuPdCode              页签 SKU 产品编码
     * @param allocations            当前物料行的 WMS 分配明细
     * @param batchManagementEnabled 是否启用批次管理
     * @param submittedDate          单据提交时间，作为已提交单据的剩余天数基准日
     * @param submitted              单据是否已提交
     * @return SKU 页签（含仓库仓位分配明细与数量）
     */
    public WmsAllocatedInventorySkuTabRespVo buildSkuTab(
            Long skuPdId, String skuPdCode, List<AllocatedInventoryRespDto> allocations,
            boolean batchManagementEnabled, LocalDate submittedDate, boolean submitted) {
        WmsAllocatedInventorySkuTabRespVo skuTab = new WmsAllocatedInventorySkuTabRespVo();
        skuTab.setSkuPdId(skuPdId);
        skuTab.setSkuPdCode(skuPdCode);
        skuTab.setAllocationItems(WmsAllocatedPositionUtil.buildAllocationDetails(
                allocations, batchManagementEnabled, submittedDate, submitted));
        // 分配合计按有效分配数量累计
        skuTab.setAllocatedQty(WmsAllocatedPositionUtil.sumEffectiveQuantity(allocations));
        return skuTab;
    }

    /**
     * 查询当前组织是否启用批次管理。
     *
     * @return 是否启用批次管理
     */
    public boolean batchManagementEnabled() {
        return batchSwitchService.enabled();
    }

    /**
     * 组装委外仓库仓位弹窗的外层数量汇总。
     *
     * <p>拣配数量为已拣待发合计；待分配数量由发料需求减已分配计算，
     * demandQuantity 为空时不计算。</p>
     *
     * @param target         响应 VO
     * @param allocations    当前物料行的 WMS 分配明细
     * @param demandQuantity 发料需求数量，用于计算待分配数量
     */
    public void applyPosition(PmOutsourcingWarehouseRespVo target,
                              List<AllocatedInventoryRespDto> allocations,
                              BigDecimal demandQuantity) {
        target.setPickedQuantity(WmsAllocatedPositionUtil.sumPickedPendingQuantity(allocations));
        BigDecimal allocatedQuantity = WmsAllocatedPositionUtil.sumEffectiveQuantity(allocations);
        target.setAllocatedQuantity(allocatedQuantity);
        if (demandQuantity != null) {
            target.setUnallocatedQuantity(demandQuantity.subtract(allocatedQuantity).max(BigDecimal.ZERO));
        }
    }

    /**
     * 组装委外订单占用单据身份。
     *
     * @param order 委外订单
     * @return 占用单据身份
     */
    private BusinessBillInfoDto sourceBill(PmOutsourcingOrder order) {
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        bill.setBusinessBillId(order.getOrderId());
        bill.setBusinessBillCode(order.getBillCode());
        bill.setBusinessBillCreatorId(order.getPreparedBy());
        return bill;
    }

}
