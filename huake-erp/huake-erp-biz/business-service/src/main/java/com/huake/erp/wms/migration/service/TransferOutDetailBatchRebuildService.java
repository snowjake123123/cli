package com.huake.erp.wms.migration.service;

import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.wms.api.dto.AllocatedInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.ExternalBatchSystemBatchDto;
import com.huake.erp.wms.dao.WmsTransferInOrderMapper;
import com.huake.erp.wms.dao.WmsTransferInProductDetailMapper;
import com.huake.erp.wms.dao.WmsTransferOutOrderMapper;
import com.huake.erp.wms.dao.WmsTransferOutProductDetailMapper;
import com.huake.erp.wms.entity.WmsTransferInOrder;
import com.huake.erp.wms.entity.WmsTransferOutOrder;
import com.huake.erp.wms.entity.WmsTransferOutProductDetail;
import com.huake.erp.wms.migration.model.TransferOutDetailBatchRebuildResult;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 历史调拨出库单仓位批次明细重建服务（TX-100）。
 *
 * <p>历史调拨出库单创建时批次管理未启用/旧库未维护批次，明细表（wms_transfer_out_product_detail）
 * 批次列为空；迁移补建了 WMS 分配行（经 inventory_balance_detail 关联批次），本服务据此把明细
 * 重建为实际分配批次结果：原明细行原地更新承载首批组，多余批次组克隆新行并复制原 line_key，
 * 保持调拨入库落位草稿（source_transfer_detail_id）与提交分组的既有引用稳定。
 * 按数据条件幂等：已带批次号的行自动跳过，WMS 无分配的行保留原样并记日志。</p>
 *
 * @author kimi0614
 * @since 2026-10-08
 */
@Slf4j
@Service
public class TransferOutDetailBatchRebuildService {

    private static final String EMPTY_BATCH = "";

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsTransferOutProductDetailMapper detailMapper;
    @Resource
    private WmsTransferOutOrderMapper transferOutOrderMapper;
    @Resource
    private WmsTransferInOrderMapper transferInOrderMapper;
    @Resource
    private WmsTransferInProductDetailMapper transferInProductDetailMapper;
    @Resource
    private MigrationRebuildPersistService rebuildPersistService;


    /**
     * 扫描并重建全部待处理调拨出库单的仓位批次明细。
     *
     * <p>处理步骤：1. 本地扫描候选单（状态执行中/已完成且存在批次号为空的明细行）；
     * 2. 逐单经 WMS 查询实际分配批次并在内存计算重建行（原行更新 + 克隆行）；
     * 3. 循环外批量落库。单内失败不影响其他单，整体幂等可重复执行。</p>
     *
     * @param user 当前操作用户（填充重建行的审计字段）
     * @return 重建结果统计
     */
    public TransferOutDetailBatchRebuildResult rebuildAllPending(SecurityUserInfo user) {
        TransferOutDetailBatchRebuildResult result = new TransferOutDetailBatchRebuildResult();
        // 1. 本地扫描候选单：存在空批次明细行且单据状态为执行中/已完成（跨租户迁移专用查询）
        List<WmsTransferOutProductDetail> emptyBatchDetails = detailMapper.selectEmptyBatchRows();
        List<Long> candidateOrderIds = emptyBatchDetails.stream()
                .map(WmsTransferOutProductDetail::getOrderId).distinct().toList();
        if (candidateOrderIds.isEmpty()) {
            log.info("调拨出库明细批次重建：无待处理候选单");
            return result;
        }
        Map<Long, List<WmsTransferOutProductDetail>> detailsByOrder = emptyBatchDetails.stream()
                .collect(Collectors.groupingBy(WmsTransferOutProductDetail::getOrderId));
        // 下游调拨入库单分两类处理（TX-100）：
        // 执行中(2)：提交报文按出库明细行 ID 锚定在途，重建拆行会打断报文组装，对应出库单暂不处理；
        // 未完成(1)：在途未提交，落位草稿引用旧出库明细行，重建后删除草稿由用户重新编辑落位。
        List<WmsTransferInOrder> downstreamInOrders = transferInOrderMapper
                .selectActiveDownstreamBySourceOrderIds(candidateOrderIds);
        Set<Long> excludedSourceOrderIds = downstreamInOrders.stream()
                .filter(order -> BizOrderStatusEnum.EXECUTE.getValue().equals(order.getOrderStatus()))
                .map(WmsTransferInOrder::getSourceOrderId).collect(Collectors.toSet());
        List<WmsTransferOutOrder> orders = transferOutOrderMapper.selectOrdersIgnoreTenant(candidateOrderIds).stream()
                .filter(order -> !Integer.valueOf(1).equals(order.getDeleteFlag()))
                .filter(order -> BizOrderStatusEnum.EXECUTE.getValue().equals(order.getOrderStatus())
                        || BizOrderStatusEnum.COMPLETED.getValue().equals(order.getOrderStatus()))
                .filter(order -> !excludedSourceOrderIds.contains(order.getOrderId()))
                .toList();
        result.setCandidateOrderCount(orders.size());
        // 2. 逐单远程查询实际分配并在内存计算重建行，失败单记录原因不中断整体
        List<Long> plannedOrderIds = new ArrayList<>();
        List<WmsTransferOutProductDetail> updatedRows = new ArrayList<>();
        List<WmsTransferOutProductDetail> clonedRows = new ArrayList<>();
        for (WmsTransferOutOrder order : orders) {
            // 忽略当前登录用户的组织/租户：按单据自身身份构造系统上下文调用 WMS（内部凭证降级），
            // 使跨组织的单据也能通过 WMS 组织范围校验；处理完恢复原上下文。
            SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
            SecurityUserInfo orderContext = SecurityUserInfo.build(
                    order.getTenantId(), order.getOrgId(), user == null ? null : user.getUserId());
            try {
                HuakeSecurityContextHolder.setContext(orderContext);
                SecurityUtil.setUser(orderContext);
                List<WmsTransferOutProductDetail> orderUpdates = new ArrayList<>();
                List<WmsTransferOutProductDetail> orderClones = new ArrayList<>();
                planOrderRebuild(order, user, result, detailsByOrder.getOrDefault(order.getOrderId(), new ArrayList<>()),
                        orderUpdates, orderClones);
                if (!orderUpdates.isEmpty() || !orderClones.isEmpty()) {
                    updatedRows.addAll(orderUpdates);
                    clonedRows.addAll(orderClones);
                    plannedOrderIds.add(order.getOrderId());
                }
            } catch (RuntimeException exception) {
                log.error("调拨出库明细批次重建失败，orderId={}", order.getOrderId(), exception);
                result.getFailedOrderMessages().add(order.getOrderId() + ":" + exception.getMessage());
            } finally {
                SecurityUtil.clearUser();
                if (previous != null) {
                    HuakeSecurityContextHolder.setContext(previous);
                }
            }
        }
        // 3. 循环外批量落库：原行更新 + 克隆行插入 + 下游落位草稿删除同事务（TX-048），
        //    避免任一步失败造成"原行已改批次而克隆行缺失/草稿残留旧引用"的半完成态
        List<Long> draftRemovalInOrderIds = downstreamInOrders.stream()
                .filter(order -> plannedOrderIds.contains(order.getSourceOrderId()))
                .filter(order -> BizOrderStatusEnum.UN_COMPLETED.getValue().equals(order.getOrderStatus()))
                .map(WmsTransferInOrder::getOrderId).toList();
        if (!updatedRows.isEmpty() || !clonedRows.isEmpty()) {
            int deletedPlacements = rebuildPersistService.persistTransferOutDetailRows(
                    updatedRows, clonedRows, draftRemovalInOrderIds);
            result.getRebuiltOrderIds().addAll(plannedOrderIds);
            result.setUpdatedRowCount(updatedRows.size());
            result.setClonedRowCount(clonedRows.size());
            result.setDeletedPlacementCount(result.getDeletedPlacementCount() + deletedPlacements);
        }
        log.info("调拨出库明细批次重建完成，候选单={}，重建单={}，原行更新={}，克隆行={}，无分配跳过行={}",
                result.getCandidateOrderCount(), result.getRebuiltOrderIds().size(),
                result.getUpdatedRowCount(), result.getClonedRowCount(), result.getSkippedRowCount());
        return result;
    }

    /**
     * 计算单张调拨出库单的重建行：远程查询实际分配，按原明细行分组后拆批次组。
     *
     * <p>行内按（仓库、仓位、系统批次、外部批次）聚合为批次组；首组原地更新原行，
     * 其余组克隆新行复制 line_key；无分配的行保留原样计数。</p>
     *
     * @param order       调拨出库单
     * @param user        当前操作用户
     * @param result      汇总结果（累计跳过计数）
     * @param updatedRows 出参：原地更新的原行
     * @param clonedRows  出参：克隆新增的行
     */
    private void planOrderRebuild(WmsTransferOutOrder order, SecurityUserInfo user,
                                  TransferOutDetailBatchRebuildResult result,
                                  List<WmsTransferOutProductDetail> details,
                                  List<WmsTransferOutProductDetail> updatedRows,
                                  List<WmsTransferOutProductDetail> clonedRows) {
        if (details.isEmpty()) {
            return;
        }
        Map<Long, List<AllocatedInventoryRespDto>> allocationsByLine = queryAllocationsByLine(order,
                details.stream().map(WmsTransferOutProductDetail::getSkuPdId).distinct().toList());
        // 批次类型按分配行携带的外部批次 ID 批查系统批次获得
        List<Long> externalBatchIds = allocationsByLine.values().stream().flatMap(List::stream)
                .map(AllocatedInventoryRespDto::getExternalBatchId).filter(Objects::nonNull).distinct().toList();
        Map<Long, ExternalBatchSystemBatchDto> batchInfoByExternalId = externalBatchIds.isEmpty()
                ? Map.of() : wmsInvRemoteQueryService.externalBatchSystemBatchBatchQuery(externalBatchIds).stream()
                .collect(Collectors.toMap(ExternalBatchSystemBatchDto::getExternalBatchId, value -> value,
                        (left, right) -> left));
        for (WmsTransferOutProductDetail detail : details) {
            Map<String, Integer> typeByGroup = new LinkedHashMap<>();
            Map<String, BigDecimal> groups = groupAllocations(
                    allocationsByLine.getOrDefault(detail.getId(), new ArrayList<>()), batchInfoByExternalId, typeByGroup);
            if (groups.isEmpty()) {
                result.setSkippedRowCount(result.getSkippedRowCount() + 1);
                throw new IllegalStateException("TRANSFER_ALLOCATION_SOURCE_MISSING");
            }
            boolean firstGroup = true;
            for (Map.Entry<String, BigDecimal> group : groups.entrySet()) {
                WmsTransferOutProductDetail target = detail;
                if (!firstGroup) {
                    target = new WmsTransferOutProductDetail();
                    target.setOrderId(detail.getOrderId());
                    target.setLineKey(detail.getLineKey());
                    target.setPdId(detail.getPdId());
                    target.setProductName(detail.getProductName());
                    target.setSkuPdId(detail.getSkuPdId());
                    target.setOrgId(detail.getOrgId());
                    target.setTenantId(detail.getTenantId());
                    target.setUpdateBy(user == null ? null : user.getUserId());
                    clonedRows.add(target);
                }
                applyGroup(target, group);
                target.setSystemBatchType(typeByGroup.get(group.getKey()));
                if (firstGroup) {
                    target.setUpdateBy(user == null ? null : user.getUserId());
                    updatedRows.add(target);
                    firstGroup = false;
                }
            }
        }
    }

    /**
     * 按（仓库、仓位、系统批次、外部批次）聚合分配行的有效分配量，保持首次出现顺序。
     *
     * @param allocations 该明细行的分配行
     * @return 组键 - 有效分配量合计
     */
    private Map<String, BigDecimal> groupAllocations(List<AllocatedInventoryRespDto> allocations,
                                                     Map<Long, ExternalBatchSystemBatchDto> batchInfoByExternalId,
                                                     Map<String, Integer> typeByGroup) {
        Map<String, BigDecimal> groups = new LinkedHashMap<>();
        for (AllocatedInventoryRespDto allocation : allocations) {
            String groupKey = Objects.requireNonNullElse(allocation.getWarehouseId(), 0L) + "|"
                    + Objects.requireNonNullElse(allocation.getPositionId(), 0L) + "|"
                    + Objects.requireNonNullElse(allocation.getSystemBatchNo(), EMPTY_BATCH) + "|"
                    + Objects.requireNonNullElse(allocation.getExternalBatchNo(), EMPTY_BATCH);
            BigDecimal quantity = Objects.requireNonNullElse(allocation.getEffectiveAllocationQty(), BigDecimal.ZERO);
            groups.merge(groupKey, quantity, BigDecimal::add);
            ExternalBatchSystemBatchDto batchInfo = batchInfoByExternalId.get(allocation.getExternalBatchId());
            if (batchInfo != null && batchInfo.getSystemBatchType() != null) {
                typeByGroup.putIfAbsent(groupKey, batchInfo.getSystemBatchType());
            }
        }
        return groups;
    }

    /**
     * 把批次组落到明细行：仓库、仓位、批次号与数量。
     *
     * @param detail 明细行
     * @param entry  组键与有效分配量合计
     */
    private void applyGroup(WmsTransferOutProductDetail detail, Map.Entry<String, BigDecimal> group) {
        String[] keys = group.getKey().split("\\|", -1);
        detail.setWarehouseId(Long.valueOf(keys[0]));
        detail.setPositionId(Long.valueOf(keys[1]));
        detail.setSystemBatchNo(keys[2]);
        detail.setExternalBatchNo(keys[3]);
        detail.setTransferCount(group.getValue());
    }

    /**
     * 查询调拨出库单在 WMS 的实际分配批次，按执行行（原明细行 ID）分组。
     *
     * @param order    调拨出库单
     * @param skuPdIds 单内 SKU 集合
     * @return 执行行 ID - 分配行
     */
    private Map<Long, List<AllocatedInventoryRespDto>> queryAllocationsByLine(
            WmsTransferOutOrder order, List<Long> skuPdIds) {
        AllocatedInventoryBatchQueryReqDto request = new AllocatedInventoryBatchQueryReqDto();
        request.setOrgId(order.getOrgId());
        BusinessBillInfoDto sourceBill = new BusinessBillInfoDto();
        sourceBill.setBusinessBillType(BizSourceBillTypeEnum.TRANSFER_OUT_ORDER.getValue());
        sourceBill.setBusinessBillId(order.getOrderId());
        request.setSourceBill(sourceBill);
        request.setSkuPdIds(skuPdIds);
        // 已完成单的分配已全部出库、无未拣量，必须携带已完成分配才能查到实际批次
        request.setIncludeCompleted(Boolean.TRUE);
        List<AllocatedInventoryRespDto> allocations = wmsInvRemoteQueryService.allocatedInventoryBatchQuery(request);
        Map<Long, List<AllocatedInventoryRespDto>> result = new LinkedHashMap<>();
        for (AllocatedInventoryRespDto allocation : allocations) {
            // 锚定预留行 ID（=调拨出库明细行 ID）；迁移分配行的执行行未填，不可用
            if (allocation.getReservationBillLineId() == null) {
                continue;
            }
            result.computeIfAbsent(allocation.getReservationBillLineId(), key -> new ArrayList<>()).add(allocation);
        }
        return result;
    }
}
