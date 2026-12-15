package com.huake.erp.wms.service.inv;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.ActualReceiptBatchQueryReqDto;
import com.huake.erp.wms.api.dto.ActualReceiptRespDto;
import com.huake.erp.wms.api.dto.ActualShipmentBatchQueryReqDto;
import com.huake.erp.wms.api.dto.ActualShipmentRespDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryWarehouseBatchQueryReqDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryWarehouseRespDto;
import com.huake.erp.wms.api.dto.AllocationCandidateOptionPageReqDto;
import com.huake.erp.wms.api.dto.AllocationCandidateOptionPageRespDto;
import com.huake.erp.wms.api.dto.AllocationCandidatePageReqDto;
import com.huake.erp.wms.api.dto.AllocationCandidatePageRespDto;
import com.huake.erp.wms.api.dto.AllocationCandidateReqDto;
import com.huake.erp.wms.api.dto.AllocationCandidateRespDto;
import com.huake.erp.wms.api.dto.AllocationRecommendReqDto;
import com.huake.erp.wms.api.dto.AllocationRecommendRespDto;
import com.huake.erp.wms.api.dto.AllocationSaveValidationReqDto;
import com.huake.erp.wms.api.dto.AllocationSaveValidationRespDto;
import com.huake.erp.wms.api.dto.CommitmentReleaseSourceQueryItemDto;
import com.huake.erp.wms.api.dto.CommitmentReleaseSourceRespDto;
import com.huake.erp.wms.api.dto.CommitmentReleaseSourcesBatchQueryReqDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExistingSkuSnapshotBatchQueryReqDto;
import com.huake.erp.wms.api.dto.ExternalBatchSystemBatchDto;
import com.huake.erp.wms.api.dto.InboundReceiptTraceBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InboundReceiptTraceRespDto;
import com.huake.erp.wms.api.dto.InventoryBalanceBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InventoryBalanceQueryItemDto;
import com.huake.erp.wms.api.dto.InventoryBalanceRespDto;
import com.huake.erp.wms.api.dto.InventoryCommitmentSummaryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InventoryCommitmentSummaryRespDto;
import com.huake.erp.wms.api.dto.InventoryMovementPageReqDto;
import com.huake.erp.wms.api.dto.InventoryMovementPageRespDto;
import com.huake.erp.wms.api.dto.InventoryReferenceBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InventoryReferenceBatchQueryRespDto;
import com.huake.erp.wms.api.dto.InventoryRelationBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InventoryRelationRespDto;
import com.huake.erp.wms.api.dto.InvoiceOutboundSourceBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InvoiceOutboundSourceRespDto;
import com.huake.erp.wms.api.dto.OperationResultReqDto;
import com.huake.erp.wms.api.dto.OperationResultRespDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.api.dto.PublicAvailableBatchQueryItemRespDto;
import com.huake.erp.wms.api.dto.PublicAvailableBatchQueryReqDto;
import com.huake.erp.wms.api.dto.PublicAvailableBatchQueryRespDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckReqDto;
import com.huake.erp.wms.api.dto.ReservableQuantityCheckRespDto;
import com.huake.erp.wms.api.dto.SaleReturnableShipmentBatchQueryReqDto;
import com.huake.erp.wms.api.dto.SaleReturnableShipmentBatchRespDto;
import com.huake.erp.wms.api.dto.SalesOrderEntryBillBatchQueryReqDto;
import com.huake.erp.wms.api.dto.SalesOrderEntryBillRespDto;
import com.huake.erp.wms.api.dto.SpecialOwnershipListRespDto;
import com.huake.erp.wms.api.dto.StockedSkuPageReqDto;
import com.huake.erp.wms.api.dto.StockedSkuPageRespDto;
import com.huake.erp.wms.api.dto.StocktakeInventoryDetailPageReqDto;
import com.huake.erp.wms.api.dto.StocktakeInventoryDetailPageRespDto;
import com.huake.erp.wms.api.feign.RemoteWmsQueryService;
import com.huake.erp.wms.util.WmsInvUtil;
import com.huake.erp.wms.vo.req.WmsInvStatsParam;
import com.huake.erp.wms.vo.resp.inv.WmsInvStatsCount;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * ERP 访问 WMS 库存查询的统一门面。
 *
 * <p>旧 {@link WmsInvQueryService} 保留至完成迁移；新代码不得直接注入
 * {@link RemoteWmsQueryService} 查询库存。</p>
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class WmsInvRemoteQueryService {

    @Resource
    private RemoteWmsQueryService remoteWmsQueryService;

    public List<InventoryBalanceRespDto> balanceBatchQuery(Long orgId,
                                                           List<InventoryBalanceQueryItemDto> items) {
        return balanceBatchQuery(orgId, items, false);
    }

    /**
     * 批量查询库存余额；调用方声明包含过期库存时，可用量不剔除过期批次。
     *
     * @param orgId                   业务组织 ID
     * @param items                   库存余额查询项
     * @param includeExpiredInventory 是否包含过期库存（调拨/其他出库详情回显与校验传 true）
     * @return 库存余额列表
     */
    public List<InventoryBalanceRespDto> balanceBatchQuery(Long orgId,
                                                           List<InventoryBalanceQueryItemDto> items,
                                                           boolean includeExpiredInventory) {
        if (CollUtil.isEmpty(items)) {
            return Collections.emptyList();
        }
        InventoryBalanceBatchQueryReqDto request = new InventoryBalanceBatchQueryReqDto();
        request.setOrgId(orgId);
        request.setItems(items);
        request.setIncludeExpiredInventory(includeExpiredInventory);
        return requireData(remoteWmsQueryService.balanceBatchQuery(request));
    }

    /**
     * 分页查询有库存的 SKU（现存大于 0，库存最近变动优先），供手机端库存列表分页。
     *
     * @param skuPdIds SKU 收敛范围，通常为产品中心可见集合
     * @param pageNum  页码，从 1 开始
     * @param pageSize 每页数量
     * @return 有库存的 SKU 分页
     */
    public Page<StockedSkuPageRespDto> stockedSkuPage(List<Long> skuPdIds, long pageNum, long pageSize) {
        StockedSkuPageReqDto request = new StockedSkuPageReqDto();
        request.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        request.setSkuPdIds(skuPdIds);
        request.setPageNum(pageNum);
        request.setPageSize(pageSize);
        return requireData(remoteWmsQueryService.stockedSkuPage(request));
    }

    /**
     * 查询 SKU + 仓库维度的库存统计。
     *
     * <p>返回 Map 的 key 与旧库存统计保持一致，为 {@code skuPdId + warehouseId}；请求包含仓位时，
     * 仅以该仓位范围参与余额计算，再汇总至仓库维度。</p>
     *
     * @param params         SKU、仓库及可选仓位查询条件
     * @param warehouseTypes 仓库类型；为空时查询全部库存类型
     * @return SKU + 仓库维度的库存统计
     */
    public Map<String, WmsInvStatsCount> querySkuWarehouseInventoryStats(
            List<WmsInvStatsParam> params, List<Integer> warehouseTypes) {
        List<WmsInvStatsCount> stats = queryInventoryStats(params, warehouseTypes);
        Map<String, List<WmsInvStatsCount>> grouped = stats.stream()
                .collect(Collectors.groupingBy(WmsInvStatsCount::groupBySkuPdWhs));
        return aggregateStats(grouped);
    }

    /**
     * 查询 SKU + 仓库 + 仓位维度的库存统计。
     *
     * <p>返回 Map 的 key 与旧库存统计保持一致，为 {@code skuPdId + warehouseId + positionId}；未传仓位时，
     * 返回聚合仓位 {@code positionId=0} 的统计结果。</p>
     *
     * @param params         SKU、仓库及可选仓位查询条件
     * @param warehouseTypes 仓库类型；为空时查询全部库存类型
     * @return SKU + 仓库 + 仓位维度的库存统计
     */
    public Map<String, WmsInvStatsCount> querySkuWarehousePositionInventoryStats(
            List<WmsInvStatsParam> params, List<Integer> warehouseTypes) {
        List<WmsInvStatsCount> stats = queryInventoryStats(params, warehouseTypes);
        Map<String, List<WmsInvStatsCount>> grouped = stats.stream()
                .collect(Collectors.groupingBy(WmsInvStatsCount::groupBySkuPdWhsPos));
        return aggregateStats(grouped);
    }

    /**
     * 查询存在库存余额明细引用的产品 ID。
     *
     * @param pdIds 待检查的产品 ID
     * @return 存在库存引用的产品 ID
     */
    public List<Long> pdRelatedInvs(List<Long> pdIds) {
        List<Long> ids = distinctIds(pdIds);
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        InventoryReferenceBatchQueryReqDto request = new InventoryReferenceBatchQueryReqDto();
        request.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        request.setPdIds(ids);
        InventoryReferenceBatchQueryRespDto response = requireData(
                remoteWmsQueryService.inventoryReferenceBatchQuery(request));
        return response == null || response.getRelatedPdIds() == null
                ? Collections.emptyList() : response.getRelatedPdIds();
    }

    /**
     * 查询存在库存余额明细引用的 SKU 产品 ID。
     *
     * @param skuPdIds 待检查的 SKU 产品 ID
     * @return 存在库存引用的 SKU 产品 ID
     */
    public List<Long> skuRelatedInvs(List<Long> skuPdIds) {
        List<Long> ids = distinctIds(skuPdIds);
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        InventoryReferenceBatchQueryReqDto request = new InventoryReferenceBatchQueryReqDto();
        request.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        request.setSkuPdIds(ids);
        InventoryReferenceBatchQueryRespDto response = requireData(
                remoteWmsQueryService.inventoryReferenceBatchQuery(request));
        return response == null || response.getRelatedSkuPdIds() == null
                ? Collections.emptyList() : response.getRelatedSkuPdIds();
    }

    /**
     * 查询 SKU 在标准仓的可用库存。
     */
    public Map<Long, BigDecimal> querySkuPdInventoryMap(Collection<Long> skuPdIds) {
        List<Long> ids = distinctIds(skuPdIds);
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyMap();
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        List<InventoryBalanceQueryItemDto> items = ids.stream()
                .map(skuPdId -> balanceQueryItem(skuPdId.toString(), null, skuPdId,
                        WarehouseTypeEnum.STANDARD.getValue()))
                .toList();
        return availableQuantityMap(user.getOrgId(), items, ids);
    }

    /**
     * 批量校验当前组织的 SKU 是否还能建立目标占用。
     */
    public ReservableQuantityCheckRespDto checkReservableQuantity(ReservableQuantityCheckReqDto request) {
        return requireData(remoteWmsQueryService.checkReservableQuantity(request));
    }

    /**
     * 批量查询批次公共库存可分配数量。
     *
     * <p>与退料占用预检指定范围、写侧分配放行同口径：仅公共归属、扣除有效分配、
     * 排除盘点保护与过期库存后的入库实收可分配数量。</p>
     *
     * @param request 请求参数
     * @return 按请求项返回的公共可分配数量
     */
    public List<PublicAvailableBatchQueryItemRespDto> publicAvailableBatchQuery(
            PublicAvailableBatchQueryReqDto request) {
        PublicAvailableBatchQueryRespDto data = requireData(
                remoteWmsQueryService.publicAvailableBatchQuery(request));
        return data == null || data.getItems() == null ? Collections.emptyList() : data.getItems();
    }

    /**
     * 按产品聚合可用库存；仓库类型为空时查询全部仓库类型。
     */
    public Map<Long, BigDecimal> queryPdInventoryMap(Collection<Long> pdIds,
                                                     Collection<Integer> warehouseTypes) {
        List<Long> ids = distinctIds(pdIds);
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyMap();
        }
        List<Integer> types = warehouseTypes == null ? Collections.emptyList()
                : warehouseTypes.stream().filter(Objects::nonNull).distinct().toList();
        if (types.size() > 1) {
            // WMS 按请求键聚合时要求同一键的仓库类型一致，多类型需拆分查询后本地累加
            Map<Long, BigDecimal> total = new LinkedHashMap<>();
            for (Integer type : types) {
                queryPdInventoryMapByType(ids, type)
                        .forEach((id, qty) -> total.merge(id, qty, BigDecimal::add));
            }
            return total;
        }
        return queryPdInventoryMapByType(ids, types.isEmpty() ? null : types.get(0));
    }

    private Map<Long, BigDecimal> queryPdInventoryMapByType(List<Long> ids, Integer warehouseType) {
        List<InventoryBalanceQueryItemDto> items = ids.stream()
                .map(pdId -> balanceQueryItem(pdId.toString(), pdId, null, warehouseType))
                .toList();
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return availableQuantityMap(user.getOrgId(), items, ids);
    }

    private Map<Long, BigDecimal> availableQuantityMap(Long orgId,
                                                       List<InventoryBalanceQueryItemDto> items,
                                                       List<Long> requestedIds) {
        Map<Long, BigDecimal> quantities = balanceBatchQuery(orgId, items).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(result -> Long.valueOf(result.getRequestKey()),
                        result -> Objects.requireNonNullElse(result.getAvailableQty(), BigDecimal.ZERO),
                        BigDecimal::add));
        requestedIds.forEach(id -> quantities.putIfAbsent(id, BigDecimal.ZERO));
        return quantities;
    }

    private InventoryBalanceQueryItemDto balanceQueryItem(String requestKey, Long pdId, Long skuPdId,
                                                          Integer warehouseType) {
        InventoryBalanceQueryItemDto item = new InventoryBalanceQueryItemDto();
        item.setRequestKey(requestKey);
        item.setPdId(pdId);
        item.setSkuPdId(skuPdId);
        item.setWarehouseType(warehouseType);
        return item;
    }

    private List<WmsInvStatsCount> queryInventoryStats(List<WmsInvStatsParam> params,
                                                       List<Integer> warehouseTypes) {
        if (CollUtil.isEmpty(params)) {
            return Collections.emptyList();
        }
        List<Integer> types = warehouseTypes == null ? Collections.singletonList(null)
                : warehouseTypes.stream().filter(Objects::nonNull).distinct().toList();
        if (types.isEmpty()) {
            types = Collections.singletonList(null);
        }
        List<InventoryBalanceQueryItemDto> items = new ArrayList<>();
        for (int index = 0; index < params.size(); index++) {
            WmsInvStatsParam param = params.get(index);
            if (param == null || (param.getPdId() == null && param.getSkuPdId() == null)) {
                continue;
            }
            List<Long> positions = CollUtil.isNotEmpty(param.getPositionId())
                    ? param.getPositionId() : Collections.singletonList(null);
            for (Integer warehouseType : types) {
                for (Long positionId : positions) {
                    InventoryBalanceQueryItemDto item = balanceQueryItem(
                            index + "-" + warehouseType + "-" + positionId,
                            param.getPdId(), param.getSkuPdId(), warehouseType);
                    item.setWarehouseId(param.getWarehouseId());
                    item.setPositionId(positionId);
                    items.add(item);
                }
            }
        }
        if (items.isEmpty()) {
            return Collections.emptyList();
        }
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        // 调用方在查询参数上声明包含过期库存时（调拨/其他出库详情回显与校验），可用量不剔除过期批次
        boolean includeExpiredInventory = params.stream()
                .anyMatch(param -> Boolean.TRUE.equals(param.getIncludeExpiredInventory()));
        return balanceBatchQuery(orgId, items, includeExpiredInventory).stream().map(this::toStatsCount).toList();
    }

    private Map<String, WmsInvStatsCount> aggregateStats(Map<String, List<WmsInvStatsCount>> grouped) {
        Map<String, WmsInvStatsCount> result = WmsInvUtil.stats(grouped);
        grouped.forEach((key, values) -> result.get(key).setLockCount(values.stream()
                .map(WmsInvStatsCount::getLockCount).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)));
        return result;
    }

    private WmsInvStatsCount toStatsCount(InventoryBalanceRespDto balance) {
        WmsInvStatsCount stats = new WmsInvStatsCount();
        stats.setPdId(balance.getPdId());
        stats.setSkuPdId(balance.getSkuPdId());
        stats.setWarehouseType(balance.getWarehouseType());
        stats.setWarehouseId(Objects.requireNonNullElse(balance.getWarehouseId(), 0L));
        stats.setPositionId(Objects.requireNonNullElse(balance.getPositionId(), 0L));
        stats.setInvCount(Objects.requireNonNullElse(balance.getInventoryQty(), BigDecimal.ZERO));
        stats.setAvlCount(Objects.requireNonNullElse(balance.getAvailableQty(), BigDecimal.ZERO));
        stats.setFrzCount(Objects.requireNonNullElse(balance.getUnallocatedReservedQty(), BigDecimal.ZERO)
                .add(Objects.requireNonNullElse(balance.getAllocatedQty(), BigDecimal.ZERO))
                .add(Objects.requireNonNullElse(balance.getPickedPendingQty(), BigDecimal.ZERO)));
        stats.setLockCount(Objects.requireNonNullElse(balance.getLockedQty(), BigDecimal.ZERO));
        return stats;
    }

    private List<Long> distinctIds(Collection<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return ids.stream().filter(Objects::nonNull).distinct().toList();
    }

    public Page<AllocationCandidatePageRespDto> allocationCandidatePage(AllocationCandidatePageReqDto request) {
        return requireData(remoteWmsQueryService.allocationCandidatePage(request));
    }

    /**
     * 分页查询库存变动。
     *
     * @param request 查询条件，orgId 由当前登录用户填充
     * @return 库存变动分页
     */
    public Page<InventoryMovementPageRespDto> inventoryMovementPage(InventoryMovementPageReqDto request) {
        request.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        return requireData(remoteWmsQueryService.inventoryMovementPage(request));
    }

    /**
     * 查询库存变动来源单据制单人候选。
     *
     * @param request 查询条件，orgId 由当前登录用户填充
     * @return 非零来源单据制单人 ID 集合
     */
    public List<Long> inventoryMovementSourceBillCreatorIds(InventoryMovementPageReqDto request) {
        request.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        return requireData(remoteWmsQueryService.inventoryMovementSourceBillCreatorIds(request));
    }

    /**
     * 分页查询仓位批次账面库存明细。
     *
     * @param request 查询条件，orgId 由当前登录用户填充
     * @return 仓位批次账面库存分页
     */
    public Page<StocktakeInventoryDetailPageRespDto> stocktakeInventoryDetailPage(
            StocktakeInventoryDetailPageReqDto request) {
        request.setOrgId(SecurityUtil.getSimpleUser().getOrgId());
        return requireData(remoteWmsQueryService.stocktakeInventoryDetailPage(request));
    }

    public Page<AllocationCandidateOptionPageRespDto> allocationCandidateOptionPage(
            AllocationCandidateOptionPageReqDto request) {
        return requireData(remoteWmsQueryService.allocationCandidateOptionPage(request));
    }

    @SuppressWarnings("deprecation")
    public List<AllocationCandidateRespDto> allocationCandidate(AllocationCandidateReqDto request) {
        return requireData(remoteWmsQueryService.allocationCandidate(request));
    }

    public AllocationRecommendRespDto recommendAllocation(AllocationRecommendReqDto request) {
        return requireData(remoteWmsQueryService.recommendAllocation(request));
    }

    public AllocationSaveValidationRespDto validateAllocationSave(AllocationSaveValidationReqDto request) {
        return requireData(remoteWmsQueryService.validateAllocationSave(request));
    }

    public List<AllocatedInventoryRespDto> allocatedInventoryBatchQuery(
            AllocatedInventoryBatchQueryReqDto request) {
        List<AllocatedInventoryRespDto> data =
                requireData(remoteWmsQueryService.allocatedInventoryBatchQuery(request));
        return data == null ? Collections.emptyList() : data;
    }

    /**
     * 按外部批次 ID 批量查询关联的系统批次信息（批次号与批次类型）。
     *
     * @param externalBatchIds 外部批次 ID 集合
     * @return 外部批次关联系统批次信息
     */
    public List<ExternalBatchSystemBatchDto> externalBatchSystemBatchBatchQuery(List<Long> externalBatchIds) {
        List<ExternalBatchSystemBatchDto> data =
                requireData(remoteWmsQueryService.externalBatchSystemBatchBatchQuery(externalBatchIds));
        return data == null ? Collections.emptyList() : data;
    }

    public List<OutboundExecutionInventoryRespDto> outboundExecutionInventoryBatchQuery(
            OutboundExecutionInventoryBatchQueryReqDto request) {
        List<OutboundExecutionInventoryRespDto> data =
                requireData(remoteWmsQueryService.outboundExecutionInventoryBatchQuery(request));
        return data == null ? Collections.emptyList() : data;
    }

    public List<InventoryRelationRespDto> relationBatchQuery(InventoryRelationBatchQueryReqDto request) {
        List<InventoryRelationRespDto> data = requireData(remoteWmsQueryService.relationBatchQuery(request));
        return data == null ? Collections.emptyList() : data;
    }

    public List<InboundReceiptTraceRespDto> inboundReceiptTraceBatchQuery(
            InboundReceiptTraceBatchQueryReqDto request) {
        List<InboundReceiptTraceRespDto> data =
                requireData(remoteWmsQueryService.inboundReceiptTraceBatchQuery(request));
        return data == null ? Collections.emptyList() : data;
    }

    public List<ActualShipmentRespDto> actualShipmentBatchQuery(ActualShipmentBatchQueryReqDto request) {
        List<ActualShipmentRespDto> data = requireData(remoteWmsQueryService.actualShipmentBatchQuery(request));
        return data == null ? Collections.emptyList() : data;
    }

    public List<ActualReceiptRespDto> actualReceiptBatchQuery(ActualReceiptBatchQueryReqDto request) {
        List<ActualReceiptRespDto> data = requireData(remoteWmsQueryService.actualReceiptBatchQuery(request));
        return data == null ? Collections.emptyList() : data;
    }

    /**
     * 批量查询销售来源精确备货桶的库存承诺。
     *
     * @param request 查询条件
     * @return 按请求项返回的库存承诺
     */
    public List<InventoryCommitmentSummaryRespDto> inventoryCommitmentSummaryBatchQuery(
            InventoryCommitmentSummaryBatchQueryReqDto request) {
        List<InventoryCommitmentSummaryRespDto> data = requireData(
                remoteWmsQueryService.inventoryCommitmentSummaryBatchQuery(request));
        return data == null ? Collections.emptyList() : data;
    }

    /**
     * 按销售产品的库存占用记录和指定入库实收明细分批查询，每批最多500个组合，并核对响应是否完整。
     *
     * @param request 当前组织、销售订单及已确认属于该销售的入库实收明细
     * @return 所有请求组合的当前数量；查询条件为空时不调用WMS
     * @throws ServiceException 来源缺失、重复或响应数量异常时停止规划
     */
    public List<CommitmentReleaseSourceRespDto> commitmentReleaseSourcesBatchQuery(
            CommitmentReleaseSourcesBatchQueryReqDto request) {
        // 1. 校验后展开查询组合；没有实收来源时不调用WMS，也不能将未查询的数量当作零。
        if (request == null || request.getItems() == null
                || !JHLongUtil.isNotNullOrZero(request.getOrgId()) || request.getOrgId() <= 0
                || request.getReservationBill() == null) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, "来源查询", "请求身份缺失");
        }
        List<CommitmentReleaseSourceQueryItemDto> combinations = new ArrayList<>();
        Set<String> identities = new HashSet<>();
        Set<String> requestKeys = new HashSet<>();
        for (CommitmentReleaseSourceQueryItemDto item : request.getItems()) {
            if (item == null || item.getRequestKey() == null || item.getRequestKey().isBlank()
                    || !requestKeys.add(item.getRequestKey()) || item.getReservationBillProduct() == null
                    || item.getInboundReceiptDetailIds() == null || item.getInboundReceiptDetailIds().isEmpty()) {
                throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, "来源查询", "请求键或来源缺失、重复");
            }
            for (Long receiptId : item.getInboundReceiptDetailIds()) {
                String identity = item.getReservationBillProduct().getReservationBillPdId() + ":" + item.getPdId()
                        + ":" + item.getSkuPdId() + ":" + item.getWarehouseType() + ":" + item.getStockUpType() + ":" + receiptId;
                if (!JHLongUtil.isNotNullOrZero(receiptId) || receiptId <= 0 || !identities.add(identity)) {
                    throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, receiptId, "重复实收组合");
                }
                CommitmentReleaseSourceQueryItemDto single = new CommitmentReleaseSourceQueryItemDto();
                single.setRequestKey(item.getRequestKey());
                single.setReservationBillProduct(item.getReservationBillProduct());
                single.setPdId(item.getPdId());
                single.setSkuPdId(item.getSkuPdId());
                single.setWarehouseType(item.getWarehouseType());
                single.setStockUpType(item.getStockUpType());
                single.setInboundReceiptDetailIds(List.of(receiptId));
                combinations.add(single);
            }
        }
        // 2. 每批最多500个组合，保留调用方原请求键；每批全部响应核对通过后才汇总结果。
        List<CommitmentReleaseSourceRespDto> results = new ArrayList<>();
        for (int from = 0; from < combinations.size(); from += 500) {
            CommitmentReleaseSourcesBatchQueryReqDto batch = new CommitmentReleaseSourcesBatchQueryReqDto();
            batch.setOrgId(request.getOrgId());
            batch.setReservationBill(request.getReservationBill());
            Map<String, CommitmentReleaseSourceQueryItemDto> items = new LinkedHashMap<>();
            for (CommitmentReleaseSourceQueryItemDto single : combinations.subList(from, Math.min(from + 500, combinations.size()))) {
                CommitmentReleaseSourceQueryItemDto merged = items.get(single.getRequestKey());
                if (merged == null) {
                    single.setInboundReceiptDetailIds(new ArrayList<>(single.getInboundReceiptDetailIds()));
                    items.put(single.getRequestKey(), single);
                } else {
                    merged.getInboundReceiptDetailIds().addAll(single.getInboundReceiptDetailIds());
                }
            }
            batch.setItems(new ArrayList<>(items.values()));
            results.addAll(requireReleaseSources(batch));
        }
        log.debug("指定普通入库实收明细的销售占用数量查询及核对完成，orgId={}，combinationCount={}，batchCount={}",
                request.getOrgId(), results.size(), (combinations.size() + 499) / 500);
        return results;
    }

    private List<CommitmentReleaseSourceRespDto> requireReleaseSources(CommitmentReleaseSourcesBatchQueryReqDto request) {
        Set<String> expected = request.getItems().stream()
                .flatMap(item -> item.getInboundReceiptDetailIds().stream().map(id -> item.getRequestKey() + ":" + id))
                .collect(Collectors.toSet());
        List<CommitmentReleaseSourceRespDto> data = requireData(remoteWmsQueryService.commitmentReleaseSourcesBatchQuery(request));
        Set<String> actual = new HashSet<>();
        if (data != null) {
            for (CommitmentReleaseSourceRespDto row : data) {
                if (row == null) {
                    throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, "来源查询", "响应含空行");
                }
                String key = row.getRequestKey() + ":" + row.getInboundReceiptDetailId();
                if (!expected.contains(key) || !actual.add(key) || row.getOwnershipQuantity() == null
                        || row.getOwnershipQuantity().signum() < 0 || row.getEffectiveAllocationQuantity() == null
                        || row.getEffectiveAllocationQuantity().signum() < 0 || row.getGuardedQuantity() == null
                        || row.getGuardedQuantity().signum() < 0) {
                    throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, key, "归属查询响应异常");
                }
            }
        }
        if (!actual.equals(expected)) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, "来源查询", "响应不完整");
        }
        return data;
    }

    public List<SaleReturnableShipmentBatchRespDto> saleReturnableShipmentBatchQuery(
            SaleReturnableShipmentBatchQueryReqDto request) {
        List<SaleReturnableShipmentBatchRespDto> data =
                requireData(remoteWmsQueryService.saleReturnableShipmentBatchQuery(request));
        return data == null ? Collections.emptyList() : data;
    }

    /**
     * 批量查询出口销售订单经库存实际出库回溯的采购入库单。
     *
     * @param orgId         业务组织 ID
     * @param salesOrderIds 出口销售订单 ID 集合
     * @return 销售订单与采购入库单映射，请求为空或无命中时返回空列表
     */
    public List<SalesOrderEntryBillRespDto> salesOrderEntryBillBatchQuery(Long orgId,
                                                                          List<Long> salesOrderIds) {
        if (orgId == null || CollUtil.isEmpty(salesOrderIds)) {
            return Collections.emptyList();
        }
        SalesOrderEntryBillBatchQueryReqDto request = new SalesOrderEntryBillBatchQueryReqDto();
        request.setOrgId(orgId);
        request.setSalesOrderIds(salesOrderIds.stream().filter(Objects::nonNull).distinct().toList());
        List<SalesOrderEntryBillRespDto> data = requireData(
                remoteWmsQueryService.salesOrderEntryBillBatchQuery(request));
        return data == null ? Collections.emptyList() : data;
    }

    /**
     * 批量查询出运计划单出库消耗的入库源单。
     *
     * @param orgId      业务组织 ID
     * @param invoiceIds 出运计划单 ID 集合
     * @return 出库入库源单链式结果，请求为空或无命中时返回空列表
     */
    public List<InvoiceOutboundSourceRespDto> invoiceOutboundSourceBatchQuery(Long orgId,
                                                                              List<Long> invoiceIds) {
        if (orgId == null || CollUtil.isEmpty(invoiceIds)) {
            return Collections.emptyList();
        }
        InvoiceOutboundSourceBatchQueryReqDto request = new InvoiceOutboundSourceBatchQueryReqDto();
        request.setOrgId(orgId);
        request.setInvoiceIds(invoiceIds.stream().filter(Objects::nonNull).distinct().toList());
        List<InvoiceOutboundSourceRespDto> data = requireData(
                remoteWmsQueryService.invoiceOutboundSourceBatchQuery(request));
        return data == null ? Collections.emptyList() : data;
    }

    /**
     * 查询被分配单据的仓库仓位批次明细。
     *
     * @param orgId           组织 ID
     * @param allocatedBillId 被分配单据 ID
     * @param skuPdIds        SKU 产品 ID
     * @param warehouseTypes  仓库类型
     * @return 按 SKU 聚合的分配明细
     */
    /**
     * 查询专项库存归属余量清单（迁移成本层修复专用）。
     *
     * @return 专项归属余量清单
     */
    public SpecialOwnershipListRespDto specialOwnershipList() {
        SpecialOwnershipListRespDto data =
                requireData(remoteWmsQueryService.specialOwnershipList());
        return data == null ? new SpecialOwnershipListRespDto() : data;
    }

    /**
     * 查询已明确来源、执行行及原拣货范围的仓库仓位分配。
     *
     * @param request WMS查询条件，范围由调用方按已鉴权单据构造
     * @return 按SKU聚合的分配明细
     */
    public List<AllocatedInventoryWarehouseRespDto> allocatedInventoryWarehouseBatchQuery(
            AllocatedInventoryWarehouseBatchQueryReqDto request) {
        List<AllocatedInventoryWarehouseRespDto> data =
                requireData(remoteWmsQueryService.allocatedInventoryWarehouseBatchQuery(request));
        return data == null ? Collections.emptyList() : data;
    }

    public List<AllocatedInventoryWarehouseRespDto> allocatedInventoryWarehouseBatchQuery(
            Long orgId, Long allocatedBillId, List<Long> skuPdIds, List<Integer> warehouseTypes) {
        return allocatedInventoryWarehouseBatchQuery(
                orgId, allocatedBillId, null, skuPdIds, warehouseTypes, Collections.<Long>emptyList());
    }

    /**
     * 查询被分配单据的仓库仓位批次明细，按执行行收敛查询范围。
     *
     * <p>2026-09-11 起拣配分配的执行单据锚点由拣配包装单（19）调整为出运计划单（18），
     * 按执行单据锚点收敛会漏查锚点调整后的分配；执行行（包装单产品行）在两种口径下
     * 保持不变，按执行行收敛与出库确认按执行行扣减的范围一致，且可同时命中锚点调整
     * 前后的数据。此时占用单据类型必传。</p>
     *
     * @param orgId               组织 ID
     * @param allocatedBillId     被分配单据 ID
     * @param reservationBillType 占用单据类型；executionLineIds 非空时必传
     * @param skuPdIds            SKU 产品 ID
     * @param warehouseTypes      仓库类型
     * @param executionLineIds    执行行 ID 集合；为空时不收敛，保持按占用单据全量查询
     * @return 按 SKU 聚合的分配明细
     */
    public List<AllocatedInventoryWarehouseRespDto> allocatedInventoryWarehouseBatchQuery(
            Long orgId, Long allocatedBillId, Integer reservationBillType, List<Long> skuPdIds,
            List<Integer> warehouseTypes, List<Long> executionLineIds) {
        if (CollUtil.isEmpty(skuPdIds) || CollUtil.isEmpty(warehouseTypes)) {
            return Collections.emptyList();
        }
        AllocatedInventoryWarehouseBatchQueryReqDto request =
                new AllocatedInventoryWarehouseBatchQueryReqDto();
        request.setOrgId(orgId);
        request.setAllocatedBillId(allocatedBillId);
        request.setSkuPdIds(skuPdIds);
        request.setWarehouseTypes(warehouseTypes);
        request.setReservationBillType(reservationBillType);
        if (CollUtil.isNotEmpty(executionLineIds)) {
            request.setExecutionBillProductIds(executionLineIds.stream()
                    .filter(Objects::nonNull).distinct().toList());
        }
        List<AllocatedInventoryWarehouseRespDto> data =
                requireData(remoteWmsQueryService.allocatedInventoryWarehouseBatchQuery(request));
        return data == null ? Collections.emptyList() : data;
    }

    /**
     * 查询被分配单据的仓库仓位批次明细，按执行单据收敛查询范围。
     *
     * <p>同一占用单据分批执行时（如一张出运计划单先后产生直发与非直发出库、
     * 多次直发各建一张出运计划），未收敛会跨执行单据重复展示分配明细；
     * 按执行单据收敛到该执行单据建立的分配，配合仓库类型过滤可精确定位
     * 单一执行链路的分配。</p>
     *
     * @param orgId               组织 ID
     * @param allocatedBillId     被分配（占用）单据 ID
     * @param reservationBillType 占用单据类型
     * @param skuPdIds            SKU 产品 ID
     * @param warehouseTypes      仓库类型
     * @param executionBill       执行单据身份，类型与 ID 必传
     * @return 按 SKU 聚合的分配明细
     */
    public List<AllocatedInventoryWarehouseRespDto> allocatedInventoryWarehouseBatchQuery(
            Long orgId, Long allocatedBillId, Integer reservationBillType, List<Long> skuPdIds,
            List<Integer> warehouseTypes, ExecutionBillInfoDto executionBill) {
        if (CollUtil.isEmpty(skuPdIds) || CollUtil.isEmpty(warehouseTypes)
                || executionBill == null || executionBill.getExecutionBillType() == null
                || executionBill.getExecutionBillId() == null) {
            return Collections.emptyList();
        }
        AllocatedInventoryWarehouseBatchQueryReqDto request =
                new AllocatedInventoryWarehouseBatchQueryReqDto();
        request.setOrgId(orgId);
        request.setAllocatedBillId(allocatedBillId);
        request.setSkuPdIds(skuPdIds);
        request.setWarehouseTypes(warehouseTypes);
        request.setReservationBillType(reservationBillType);
        request.setExecutionBillType(executionBill.getExecutionBillType());
        request.setExecutionBillId(executionBill.getExecutionBillId());
        List<AllocatedInventoryWarehouseRespDto> data =
                requireData(remoteWmsQueryService.allocatedInventoryWarehouseBatchQuery(request));
        return data == null ? Collections.emptyList() : data;
    }

    public List<Long> existingSkuSnapshotSkuPdIdBatchQuery(ExistingSkuSnapshotBatchQueryReqDto request) {
        List<Long> skuPdIds = requireData(remoteWmsQueryService.existingSkuSnapshotSkuPdIdBatchQuery(request));
        return skuPdIds == null ? Collections.emptyList() : skuPdIds;
    }

    /**
     * 查询已冻结操作的参与服务结果，不执行重试或补偿。
     *
     * @param orgId       当前组织
     * @param operationId 冻结操作号
     * @return 持久操作结果
     */
    public OperationResultRespDto operationResult(Long orgId, String operationId) {
        OperationResultReqDto request = new OperationResultReqDto();
        request.setOrgId(orgId);
        request.setOperationId(operationId);
        return requireData(remoteWmsQueryService.getOperationResult(request));
    }

    private <T> T requireData(BaseResult<T> result) {
        if (result == null) {
            throw new ServiceException(WmsErrorCode.WMS_REMOTE_EMPTY_RESPONSE);
        }
        if (!result.isSuccess()) {
            throw new ServiceException(result.errorCode(), result.getArgs());
        }
        return result.getData();
    }
}
