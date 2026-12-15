package com.huake.erp.wms.service;

import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.wms.api.dto.AllocatedInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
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
 * 生产领料单库存分配查询适配器。
 *
 * <p>按生产任务单物料行查询 WMS 行级分配事实，并组装仓库仓位
 * 弹窗批次明细与数量。</p>
 *
 * @author 杨海生
 * @since 2026-08-22
 */
@Slf4j
@Service
public class RequisitionAllocationQueryService {

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;

    /**
     * 按生产任务单物料行查询 WMS 当前有效分配。
     *
     * <p>占用单据固定为生产任务单（PRODUCTION_TASK_SHEET），行 ID 为
     * biz_production_material.material_id；只保留未拣或已拣待发数量大于 0 的分配行，
     * 按占用行 ID 分组返回。</p>
     *
     * @param order       生产任务单
     * @param materialIds 生产任务单物料行 ID 集合
     * @return 占用行 ID 到分配明细的映射，无有效分配时返回空 Map
     */
    public Map<Long, List<AllocatedInventoryRespDto>> queryByMaterialLines(
            BizProductionOrderBase order, Collection<Long> materialIds) {
        List<Long> lineIds = materialIds == null ? List.of() : materialIds.stream()
                .filter(Objects::nonNull).distinct().toList();
        if (order == null || order.getOrgId() == null || order.getId() == null || lineIds.isEmpty()) {
            return Map.of();
        }
        AllocatedInventoryBatchQueryReqDto request = new AllocatedInventoryBatchQueryReqDto();
        request.setOrgId(order.getOrgId());
        request.setSourceBill(sourceBill(order));
        request.setSourceBillProductIds(lineIds);
        request.setWarehouseTypes(List.of(WarehouseTypeEnum.STANDARD.getValue()));
        request.setIncludeCompleted(Boolean.TRUE);
        Map<Long, List<AllocatedInventoryRespDto>> result = wmsInvRemoteQueryService.allocatedInventoryBatchQuery(request).stream()
                .filter(item -> lineIds.contains(item.getReservationBillLineId()))
                .collect(Collectors.groupingBy(AllocatedInventoryRespDto::getReservationBillLineId,
                        LinkedHashMap::new, Collectors.toList()));
        log.debug("event=requisition_allocation_query_complete orderId={} lineCount={} allocationLineCount={}",
                order.getId(), lineIds.size(), result.size());
        return result;
    }

    /**
     * 组装领料场景仓库仓位弹窗的 SKU 页签，并按单据提交状态解析剩余有效天数。
     *
     * @param skuPdId       页签 SKU 产品 ID
     * @param skuPdCode     页签 SKU 产品编码
     * @param allocations   当前物料行的 WMS 分配明细
     * @param submittedDate 单据提交时间，作为已提交单据的剩余天数基准日
     * @param submitted     单据是否已提交
     * @return SKU 页签（含仓库仓位批次明细与数量）
     */
    public WmsAllocatedInventorySkuTabRespVo buildSkuTab(Long skuPdId, String skuPdCode,
                                                         List<AllocatedInventoryRespDto> allocations,
                                                         LocalDate submittedDate, boolean submitted) {
        WmsAllocatedInventorySkuTabRespVo skuTab = new WmsAllocatedInventorySkuTabRespVo();
        skuTab.setSkuPdId(skuPdId);
        skuTab.setSkuPdCode(skuPdCode);
        skuTab.setDirectDeliveryNum(BigDecimal.ZERO);
        skuTab.setAllocationItems(WmsAllocatedPositionUtil.buildAllocationDetails(
                allocations, batchSwitchService.enabled(), submittedDate, submitted));
        // 分配合计 = 有效分配数量合计；拣配数量 = 已拣待发数量合计
        skuTab.setAllocatedQty(WmsAllocatedPositionUtil.sumEffectiveQuantity(allocations));
        skuTab.setNonDirectDeliveryNum(WmsAllocatedPositionUtil.sumPickedPendingQuantity(allocations));
        return skuTab;
    }

    /**
     * 组装生产任务单占用单据身份。
     *
     * @param order 生产任务单
     * @return 占用单据身份
     */
    private BusinessBillInfoDto sourceBill(BizProductionOrderBase order) {
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        bill.setBusinessBillId(order.getId());
        bill.setBusinessBillCode(order.getOrderCode());
        bill.setBusinessBillCreatorId(order.getPreparedBy());
        return bill;
    }

}
