package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizSupplyReturnBatchMapper;
import com.huake.erp.business.dao.BizSupplyReturnMapper;
import com.huake.erp.business.entity.BizSupplyReturn;
import com.huake.erp.business.entity.BizSupplyReturnBatch;
import com.huake.erp.business.entity.BizSupplyReturnProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.vo.req.BizSupplyReturnBatchQueryReq;
import com.huake.erp.business.vo.resp.BizSupplyReturnAllocatedBatchVo;
import com.huake.erp.business.vo.resp.BizSupplyReturnBatchVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.wms.api.dto.ActualReceiptBatchQueryReqDto;
import com.huake.erp.wms.api.dto.ActualReceiptQueryItemDto;
import com.huake.erp.wms.api.dto.ActualReceiptRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.InboundBillInfoDto;
import com.huake.erp.wms.api.dto.InboundBillProductInfoDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.api.dto.PublicAvailableBatchQueryItemDto;
import com.huake.erp.wms.api.dto.PublicAvailableBatchQueryItemRespDto;
import com.huake.erp.wms.api.dto.PublicAvailableBatchQueryReqDto;
import com.huake.erp.wms.service.EntryConfirmFactService;
import com.huake.erp.wms.service.WmsBatchSwitchService;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 供应退货批次明细服务。
 *
 * <p>负责批次候选查询（WMS 实收现查）、草稿批次保存、历史已退聚合；不直接读写 WMS 内部分配数据。</p>
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Service
@Slf4j
public class BizSupplyReturnBatchService extends ServiceImpl<BizSupplyReturnBatchMapper, BizSupplyReturnBatch> {

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;

    @Resource
    private EntryConfirmFactService entryConfirmFactService;

    @Resource
    private WmsBatchSwitchService batchSwitchService;

    @Resource
    private SysWarehouseService sysWarehouseService;

    @Resource
    private BizSupplyReturnMapper bizSupplyReturnMapper;

    /**
     * 查询供应退货单的批次候选明细（WMS 实收现查 + 公共库存可分配量 + 历史已退聚合 + 当前单据已录数量回填）。
     *
     * @param req 查询条件
     * @param billType 单据类型
     * @return 批次候选明细
     */
    public List<BizSupplyReturnBatchVo> queryCandidates(BizSupplyReturnBatchQueryReq req, Integer billType) {
        validateSupplyReturnType(billType);
        validateWarehouseType(billType, req.getWarehouseType());
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        log.debug("供应退货批次候选查询，billType={}，billId={}，sourceOrderId={}，skuPdId={}，warehouseType={}",
                billType, req.getBillId(), req.getSourceOrderId(), req.getSkuPdId(), req.getWarehouseType());
        if (req.getBillId() != null) {
            BizSupplyReturn order = bizSupplyReturnMapper.selectById(req.getBillId());
            if (order == null || !Objects.equals(order.getBillType(), billType)
                    || !Objects.equals(order.getOrgId(), user.getOrgId())
                    || !Objects.equals(order.getSourceBillId(), req.getSourceOrderId())) {
                throw new ServiceException(BusinessCenterErrorCode.E39727, "");
            }
            if (!Objects.equals(order.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                // 非草稿单返回持久化快照；来源订单编号不在批次表持久化，统一取退货单主表源单编号
                List<BizSupplyReturnBatchVo> snapshot = queryPersistedSnapshot(req, user.getOrgId());
                snapshot.forEach(vo -> vo.setSourceOrderCode(order.getSourceBillCode()));
                return snapshot;
            }
        }
        return draftCandidates(billType, req.getSourceOrderId(), user.getOrgId(), req.getBillId(),
                req.getSkuPdId() == null ? Collections.emptySet() : Set.of(req.getSkuPdId()),
                req.getWarehouseType());
    }

    /**
     * 草稿候选核心查询：支持单 SKU 弹窗与整单提交复核共用一次合并查询。
     *
     * <p>可退数量 = min(入库净数量 − 历史已退, 公共库存可分配数量)，其中公共可分配量与
     * 提交预检/写侧分配放行同源（仅公共归属、扣除有效分配、排除盘点保护与过期库存），
     * 全部为订单专项库存的批次可退为 0。按产品要求可退为 0 的批次保留展示、不过滤，
     * 由前端按可退数量限制录入、提交复核按同口径拦截。</p>
     *
     * @param billType 单据类型
     * @param sourceOrderId 来源订单 ID
     * @param orgId 组织 ID
     * @param billId 退货单 ID，可为空（新增未保存）
     * @param skuPdIds SKU 产品 ID 集合
     * @param warehouseType 仓库类型过滤，可为空
     * @return 批次候选明细
     */
    private List<BizSupplyReturnBatchVo> draftCandidates(Integer billType, Long sourceOrderId, Long orgId,
                                                         Long billId, Set<Long> skuPdIds, Integer warehouseType) {
        // 1. 按供应退货类型解析已完成的来源入库产品行，按 SKU 与仓库类型过滤。
        List<BizSupplyReturnBatch> entryProducts = listEntryProducts(billType, sourceOrderId, orgId);
        if (CollUtil.isEmpty(entryProducts)) {
            return Collections.emptyList();
        }
        entryProducts = entryProducts.stream()
                .filter(item -> skuPdIds.contains(item.getSkuPdId()))
                .filter(item -> Objects.isNull(warehouseType)
                        || Objects.equals(item.getWarehouseType(), warehouseType))
                .toList();
        if (CollUtil.isEmpty(entryProducts)) {
            return Collections.emptyList();
        }
        // 2. 按入库产品行现查 WMS 实际入库批次（入库 3 / 冲销 4 求净数量）
        List<BizSupplyReturnBatchVo> candidates = queryActualReceiptBatches(orgId, entryProducts);
        if (CollUtil.isEmpty(candidates)) {
            return Collections.emptyList();
        }
        // 3. 按批次身份现查 WMS 公共库存可分配量（与提交预检/写侧分配同源口径）
        Map<BatchKey, BigDecimal> publicAvailableMap = queryPublicAvailableMap(orgId, candidates);
        // 3.1 采购退货单：同一批次在赠品仓/次品仓的公共可分配量按维度分别组装候选行
        //     （标品行=实收仓行）；生产退货单只统计批次标品数量（仓库类型锁定标准仓），
        //     不追加赠品/次品维度
        if (Objects.equals(billType, BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue())) {
            appendGiveawayDefectiveCandidates(orgId, candidates, publicAvailableMap);
        }
        // 4. 聚合其他已完成/执行中退货单的历史已退数量与本单已录数量，合成可退口径
        Map<BatchKey, BigDecimal> returnedMap = queryReturnedMap(sourceOrderId, billType, orgId);
        Map<BatchKey, BigDecimal> currentQtyMap = queryCurrentQtyMap(billId);
        List<BizSupplyReturnBatchVo> result = new ArrayList<>();
        for (BizSupplyReturnBatchVo vo : candidates) {
            BatchKey key = BatchKey.of(vo);
            BigDecimal returned = returnedMap.getOrDefault(key, BigDecimal.ZERO);
            BigDecimal current = currentQtyMap.getOrDefault(key, BigDecimal.ZERO);
            vo.setReturnedQty(returned);
            // 两个上限分别由提交复核 E39723（理论超退）与 E39730（公共可分配不足）拦截
            BigDecimal theoretical = defaultQty(vo.getInboundQty()).subtract(returned).max(BigDecimal.ZERO);
            vo.setReturnableQty(theoretical.min(publicAvailableMap.getOrDefault(key, BigDecimal.ZERO)
                    .max(BigDecimal.ZERO)));
            vo.setReturnQty(current);
            // 产品要求：可退为 0 的批次（如全部为订单专项库存）保留展示不过滤，
            // 前端按可退数量限制录入，超退由提交复核按同口径兜底
            result.add(vo);
        }
        List<BizSupplyReturnBatchVo> sorted = result.stream()
                .sorted(Comparator.comparing(BizSupplyReturnBatchVo::getWarehouseType)
                        .thenComparing(BizSupplyReturnBatchVo::getInboundBillId,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(BizSupplyReturnBatchVo::getSystemBatchNo,
                                Comparator.nullsFirst(Comparator.naturalOrder())))
                .toList();
        log.info("供应退货批次候选组装完成，billType={}，sourceOrderId={}，SKU 数 {}，候选 {} 行",
                billType, sourceOrderId, skuPdIds.size(), sorted.size());
        return sorted;
    }

    /**
     * 按批次身份现查 WMS 公共库存可分配数量。
     *
     * <p>一次远程查询整批候选，请求键使用候选行下标；未命中的批次键视为 0
     * （如批次已无公共归属库存）。</p>
     *
     * @param orgId 组织 ID
     * @param candidates 批次候选行
     * @return 批次候选键到公共可分配数量的映射
     */
    private Map<BatchKey, BigDecimal> queryPublicAvailableMap(Long orgId, List<BizSupplyReturnBatchVo> candidates) {
        PublicAvailableBatchQueryReqDto request = new PublicAvailableBatchQueryReqDto();
        request.setOrgId(orgId);
        // 退货业务不校验效期：候选公共可分配量包含过期批次，与提交预检、动作 34 写侧豁免同链路
        request.setIncludeExpiredInventory(true);
        List<PublicAvailableBatchQueryItemDto> items = new ArrayList<>();
        Map<String, BatchKey> keysByRequest = new LinkedHashMap<>();
        for (int index = 0; index < candidates.size(); index++) {
            BizSupplyReturnBatchVo vo = candidates.get(index);
            PublicAvailableBatchQueryItemDto item = new PublicAvailableBatchQueryItemDto();
            item.setRequestKey(String.valueOf(index));
            item.setPdId(vo.getPdId());
            item.setSkuPdId(vo.getSkuPdId());
            item.setWarehouseType(vo.getWarehouseType());
            item.setSystemBatchNo(vo.getSystemBatchNo());
            item.setExternalBatchNo(vo.getExternalBatchNo());
            items.add(item);
            keysByRequest.put(item.getRequestKey(), BatchKey.of(vo));
        }
        request.setItems(items);
        List<PublicAvailableBatchQueryItemRespDto> responses =
                wmsInvRemoteQueryService.publicAvailableBatchQuery(request);
        Map<BatchKey, BigDecimal> map = new HashMap<>();
        for (PublicAvailableBatchQueryItemRespDto resp : responses) {
            BatchKey key = keysByRequest.get(resp.getRequestKey());
            if (key != null && resp.getPublicAvailableQty() != null) {
                map.merge(key, resp.getPublicAvailableQty(), BigDecimal::add);
            }
        }
        return map;
    }

    /**
     * 采购退货单：同一批次按赠品仓/次品仓维度追加公共库存候选行。
     *
     * <p>采购退货时货物可入赠品仓/次品仓：同一实收批次的公共库存除实收仓（标品）维度外，
     * 还可能分布在赠品仓(2)/次品仓(3)，按 <b>赠品/次品/标品</b> 三个仓库维度分别查询
     * 该批次可用公共库存并组装独立候选行。非实收仓维度量大于 0 才追加行，
     * 行的入库数量继承批次总量、已退/已录按同批次同仓维度键取用，可退数量沿用
     * min(理论可退, 该仓公共可分配) 统一公式；量可分配接口不返回仓库 ID，追加行
     * 仓库 ID/名称留空由前端按仓库类型展示。生产退货单不进入本方法（只统计标品）。</p>
     *
     * @param orgId 组织 ID
     * @param candidates 批次候选行（就地追加赠品/次品维度行）
     * @param publicAvailableMap 批次候选键到公共可分配数量的映射（就地补充追加行键值）
     */
    private void appendGiveawayDefectiveCandidates(Long orgId, List<BizSupplyReturnBatchVo> candidates,
                                                   Map<BatchKey, BigDecimal> publicAvailableMap) {
        if (CollUtil.isEmpty(candidates)) {
            return;
        }
        List<Integer> dimensions = List.of(WarehouseTypeEnum.GIVEAWAYS.getValue(),
                WarehouseTypeEnum.DEFECTIVE.getValue());
        PublicAvailableBatchQueryReqDto request = new PublicAvailableBatchQueryReqDto();
        request.setOrgId(orgId);
        // 退货业务不校验效期，与实收仓维度同链路（见 queryPublicAvailableMap）
        request.setIncludeExpiredInventory(true);
        List<PublicAvailableBatchQueryItemDto> items = new ArrayList<>();
        Map<String, BizSupplyReturnBatchVo> rowsByRequest = new LinkedHashMap<>();
        for (int index = 0; index < candidates.size(); index++) {
            BizSupplyReturnBatchVo candidate = candidates.get(index);
            for (Integer warehouseType : dimensions) {
                PublicAvailableBatchQueryItemDto item = new PublicAvailableBatchQueryItemDto();
                item.setRequestKey(index + "|" + warehouseType);
                item.setPdId(candidate.getPdId());
                item.setSkuPdId(candidate.getSkuPdId());
                item.setWarehouseType(warehouseType);
                item.setSystemBatchNo(candidate.getSystemBatchNo());
                item.setExternalBatchNo(candidate.getExternalBatchNo());
                items.add(item);
                rowsByRequest.put(item.getRequestKey(), candidate);
            }
        }
        if (items.isEmpty()) {
            return;
        }
        request.setItems(items);
        List<PublicAvailableBatchQueryItemRespDto> responses =
                wmsInvRemoteQueryService.publicAvailableBatchQuery(request);
        List<BizSupplyReturnBatchVo> appended = new ArrayList<>();
        for (PublicAvailableBatchQueryItemRespDto resp : responses) {
            BizSupplyReturnBatchVo source = rowsByRequest.get(resp.getRequestKey());
            BigDecimal available = resp == null ? null : resp.getPublicAvailableQty();
            if (source == null || available == null || available.signum() <= 0) {
                continue;
            }
            int warehouseType = Integer.parseInt(resp.getRequestKey()
                    .substring(resp.getRequestKey().indexOf('|') + 1));
            BizSupplyReturnBatchVo row = new BizSupplyReturnBatchVo();
            row.setSourceOrderId(source.getSourceOrderId());
            row.setSourceOrderCode(source.getSourceOrderCode());
            row.setInboundBillType(source.getInboundBillType());
            row.setInboundBillId(source.getInboundBillId());
            row.setInboundBillCode(source.getInboundBillCode());
            row.setInboundBillProductId(source.getInboundBillProductId());
            row.setSkuSnapshotId(source.getSkuSnapshotId());
            row.setSkuPdId(source.getSkuPdId());
            row.setPdId(source.getPdId());
            row.setWarehouseType(warehouseType);
            row.setSystemBatchNo(source.getSystemBatchNo());
            row.setExternalBatchNo(source.getExternalBatchNo());
            row.setInboundQty(source.getInboundQty());
            row.setReturnedQty(BigDecimal.ZERO);
            row.setReturnableQty(available);
            row.setReturnQty(BigDecimal.ZERO);
            appended.add(row);
            publicAvailableMap.put(BatchKey.of(row), available);
        }
        candidates.addAll(appended);
        if (CollUtil.isNotEmpty(appended)) {
            log.info("供应退货批次候选追加赠品/次品仓维度行，追加 {} 行", appended.size());
        }
    }

    /**
     * 查询批次候选的页面展示口径。
     *
     * <p>批次管理关闭时，弹窗不再按批次拆行：同库存类型同仓库的候选聚合为一行，
     * 数量累加，系统批次号、外部批次号返回空。仅收敛展示层，不改草稿快照与提交校验事实；
     * 保存链路的空批次伪行仍由 {@link #saveBatches} 按真实批次候选先进先出补全，
     * 提交前复核直接使用 {@link #draftCandidates} 的批次粒度结果。</p>
     *
     * @param req 查询条件
     * @param billType 单据类型
     * @return 批次候选明细
     */
    public List<BizSupplyReturnBatchVo> queryCandidatesForDisplay(BizSupplyReturnBatchQueryReq req,
                                                                  Integer billType) {
        List<BizSupplyReturnBatchVo> candidates = queryCandidates(req, billType);
        // 批次管理开启时保持批次粒度，关闭时按仓库收敛批次维度
        if (batchSwitchService.enabled() || CollUtil.isEmpty(candidates)) {
            return candidates;
        }
        return aggregateByWarehouseWhenBatchDisabled(candidates);
    }

    /**
     * 批次管理关闭时按库存类型与仓库聚合候选行。
     *
     * <p>单据可能在批次开关开启时保存过批次明细，开关关闭后弹窗不再区分批次：
     * 同仓库的入库、已退、本次退货数量累加，系统批次号、外部批次号统一置空；
     * 仓库内归并了多个来源入库单时入库单身份不再唯一，一并置空避免展示错误归属。
     * 数据本体不动，仅展示层收敛。</p>
     *
     * @param candidates 批次粒度候选行
     * @return 按仓库聚合后的候选行
     */
    private List<BizSupplyReturnBatchVo> aggregateByWarehouseWhenBatchDisabled(
            List<BizSupplyReturnBatchVo> candidates) {
        Map<String, BizSupplyReturnBatchVo> rowsByWarehouse = new LinkedHashMap<>();
        Set<String> mixedInboundWarehouses = new HashSet<>();
        for (BizSupplyReturnBatchVo candidate : candidates) {
            String warehouseKey = candidate.getWarehouseType() + "|"
                    + Objects.requireNonNullElse(candidate.getWarehouseId(), 0L);
            BizSupplyReturnBatchVo current = rowsByWarehouse.get(warehouseKey);
            if (current == null) {
                candidate.setSystemBatchNo(null);
                candidate.setExternalBatchNo(null);
                rowsByWarehouse.put(warehouseKey, candidate);
                continue;
            }
            current.setInboundQty(defaultQty(current.getInboundQty()).add(defaultQty(candidate.getInboundQty())));
            current.setReturnedQty(defaultQty(current.getReturnedQty()).add(defaultQty(candidate.getReturnedQty())));
            // 可退数量累加各行公共可退口径，与批次粒度候选保持一致
            current.setReturnableQty(defaultQty(current.getReturnableQty())
                    .add(defaultQty(candidate.getReturnableQty())));
            current.setReturnQty(defaultQty(current.getReturnQty()).add(defaultQty(candidate.getReturnQty())));
            if (!sameInboundBill(current, candidate)) {
                mixedInboundWarehouses.add(warehouseKey);
            }
        }
        for (Map.Entry<String, BizSupplyReturnBatchVo> entry : rowsByWarehouse.entrySet()) {
            if (mixedInboundWarehouses.contains(entry.getKey())) {
                clearInboundBillFields(entry.getValue());
            }
        }
        return rowsByWarehouse.values().stream()
                .sorted(Comparator.comparing(BizSupplyReturnBatchVo::getWarehouseType)
                        .thenComparing(BizSupplyReturnBatchVo::getWarehouseId,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(BizSupplyReturnBatchVo::getInboundBillId,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    /**
     * 判断两行候选是否来自同一来源入库单产品行。
     *
     * @param left  候选行
     * @param right 候选行
     * @return 入库单与入库产品行身份均一致时返回 true
     */
    private boolean sameInboundBill(BizSupplyReturnBatchVo left, BizSupplyReturnBatchVo right) {
        return Objects.equals(left.getInboundBillType(), right.getInboundBillType())
                && Objects.equals(left.getInboundBillId(), right.getInboundBillId())
                && Objects.equals(left.getInboundBillCode(), right.getInboundBillCode())
                && Objects.equals(left.getInboundBillProductId(), right.getInboundBillProductId());
    }

    /**
     * 置空候选行的来源入库单身份（仓库聚合后不唯一时调用）。
     *
     * @param row 候选行
     */
    private void clearInboundBillFields(BizSupplyReturnBatchVo row) {
        row.setInboundBillType(null);
        row.setInboundBillId(null);
        row.setInboundBillCode(null);
        row.setInboundBillProductId(null);
    }

    /**
     * 现查供应退货在 WMS 的实际分配批次及其来源入库单。
     *
     * <p>该查询同时覆盖历史单据和新单据，不读取或回写 ERP 供应退货批次表。</p>
     *
     * @param billId   供应退货单 ID
     * @param billType 供应退货单据类型
     * @return 实际分配批次及来源入库单
     */
    public List<BizSupplyReturnAllocatedBatchVo> queryAllocatedBatches(Long billId, Integer billType) {
        validateSupplyReturnType(billType);
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        BizSupplyReturn order = bizSupplyReturnMapper.selectById(billId);
        if (order == null || Boolean.TRUE.equals(order.getDeleteFlag())
                || !Objects.equals(order.getBillType(), billType)
                || !Objects.equals(order.getOrgId(), user.getOrgId())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        // 1. 按供应退货单身份查询 WMS 全生命周期分配，已完成分配也必须返回。
        List<Integer> warehouseTypes = allocatedWarehouseTypes(billType);
        OutboundExecutionInventoryBatchQueryReqDto request = allocatedBatchQuery(order, warehouseTypes);
        List<OutboundExecutionInventoryRespDto> allocations =
                wmsInvRemoteQueryService.outboundExecutionInventoryBatchQuery(request);
        if (CollUtil.isEmpty(allocations)) {
            return Collections.emptyList();
        }
        // 2. 只转换 ERP 页面需要的业务身份，不暴露 WMS 内部余额、分配或库存变动 ID。
        // 完成出库后 WMS 事实行有效分配清零、仅保留出库量，按“已完成出库+当前有效分配”过滤，已退空批次不再被吞掉
        List<BizSupplyReturnAllocatedBatchVo> result = allocations.stream()
                .filter(allocation -> warehouseTypes.contains(allocation.getWarehouseType()))
                .filter(allocation -> allocatedReturnQty(allocation).signum() > 0)
                .map(this::toAllocatedBatchVo)
                .sorted(Comparator.comparing(BizSupplyReturnAllocatedBatchVo::getProductId,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(BizSupplyReturnAllocatedBatchVo::getWarehouseType,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(BizSupplyReturnAllocatedBatchVo::getSystemBatchNo,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(BizSupplyReturnAllocatedBatchVo::getExternalBatchNo,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        log.info("供应退货实际分配批次查询完成，billType={}，billId={}，resultCount={}",
                billType, billId, result.size());
        return result;
    }

    /**
     * 分配行的退货数量口径：已完成出库数量 + 当前有效分配数量。
     *
     * <p>WMS 完成出库后事实行有效分配清零、仅保留出库量；执行中行仅保留有效分配量。
     * 两者相加才能让已退空批次继续参与详情回显，不被过滤。</p>
     *
     * @param allocation WMS 出库执行分配行
     * @return 该行代表的退货数量
     */
    private BigDecimal allocatedReturnQty(OutboundExecutionInventoryRespDto allocation) {
        return defaultQty(allocation.getOutboundQty()).add(defaultQty(allocation.getEffectiveAllocationQty()));
    }

    private OutboundExecutionInventoryBatchQueryReqDto allocatedBatchQuery(BizSupplyReturn order,
                                                                           List<Integer> warehouseTypes) {
        BusinessBillInfoDto sourceBill = new BusinessBillInfoDto();
        sourceBill.setBusinessBillType(order.getBillType());
        sourceBill.setBusinessBillId(order.getId());
        sourceBill.setBusinessBillCode(order.getBillCode());
        sourceBill.setBusinessBillCreatorId(Objects.requireNonNullElse(order.getCreateBy(), 0L));
        OutboundExecutionInventoryBatchQueryReqDto request = new OutboundExecutionInventoryBatchQueryReqDto();
        request.setOrgId(order.getOrgId());
        request.setSourceBill(sourceBill);
        request.setIncludeClosed(true);
        request.setWarehouseTypes(warehouseTypes);
        return request;
    }

    private List<Integer> allocatedWarehouseTypes(Integer billType) {
        if (Objects.equals(billType, BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue())) {
            return List.of(WarehouseTypeEnum.STANDARD.getValue());
        }
        return List.of(WarehouseTypeEnum.STANDARD.getValue(), WarehouseTypeEnum.GIVEAWAYS.getValue(),
                WarehouseTypeEnum.DEFECTIVE.getValue());
    }

    private BizSupplyReturnAllocatedBatchVo toAllocatedBatchVo(OutboundExecutionInventoryRespDto allocation) {
        BizSupplyReturnAllocatedBatchVo result = new BizSupplyReturnAllocatedBatchVo();
        result.setProductId(allocation.getSourceLineId());
        result.setPdId(allocation.getPdId());
        result.setSkuPdId(allocation.getSkuPdId());
        result.setWarehouseType(allocation.getWarehouseType());
        result.setWarehouseId(allocation.getWarehouseId());
        result.setWarehouseName(allocation.getWarehouseName());
        result.setPositionId(allocation.getPositionId());
        result.setPositionCode(allocation.getPositionCode());
        result.setPositionName(allocation.getPositionName());
        result.setSystemBatchNo(allocation.getSystemBatchNo());
        result.setSystemBatchType(allocation.getSystemBatchType());
        result.setExternalBatchNo(allocation.getExternalBatchNo());
        result.setProductionDate(allocation.getProductionDate());
        result.setExpiryDate(allocation.getExpiryDate());
        result.setEffectiveAllocationQty(allocation.getEffectiveAllocationQty());
        result.setOutboundQty(allocation.getOutboundQty());
        fillInboundBill(result, allocation.getSystemBatchInboundBill(),
                allocation.getSystemBatchInboundBillProduct());
        return result;
    }

    private void fillInboundBill(BizSupplyReturnAllocatedBatchVo result, InboundBillInfoDto inboundBill,
                                 InboundBillProductInfoDto inboundProduct) {
        if (inboundBill != null) {
            result.setInboundBillType(inboundBill.getInboundBillType());
            result.setInboundBillId(inboundBill.getInboundBillId());
            result.setInboundBillCode(inboundBill.getInboundBillCode());
            result.setInboundBillCreatorId(inboundBill.getInboundBillCreatorId());
        }
        if (inboundProduct != null) {
            result.setInboundBillProductId(inboundProduct.getInboundBillPdId());
        }
    }

    private List<BizSupplyReturnBatch> listEntryProducts(Integer billType, Long sourceOrderId, Long orgId) {
        if (Objects.equals(billType, BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue())) {
            return baseMapper.listPurchaseEntryProductsBySource(sourceOrderId, orgId);
        }
        return baseMapper.listProductionEntryProductsBySource(sourceOrderId, orgId);
    }

    private List<BizSupplyReturnBatchVo> queryPersistedSnapshot(BizSupplyReturnBatchQueryReq req, Long orgId) {
        // 执行中、已完成单据直接读持久化快照列（提交复核定格的 min(入库净数量-历史已退, 公共库存可分配)），
        // 不再实时现算；存量行由 V6.0.0.1013.1065 按理论可退回填
        return listByBill(req.getBillId(), orgId).stream()
                .filter(row -> Objects.equals(row.getSourceOrderId(), req.getSourceOrderId()))
                .filter(row -> Objects.equals(row.getSkuPdId(), req.getSkuPdId()))
                .filter(row -> req.getWarehouseType() == null
                        || Objects.equals(row.getWarehouseType(), req.getWarehouseType()))
                .map(row -> {
                    BizSupplyReturnBatchVo vo = toBatchVo(row);
                    vo.setReturnableQty(defaultQty(row.getReturnableQty()));
                    return vo;
                })
                .toList();
    }

    /**
     * 现查 WMS 实际入库并按入库单+批次求净数量
     *
     * <p>查询项不传品级充当当仓型过滤：实收已按入库单+产品行圈定，
     * 同行实收只落一个仓库，不传即不过滤；传入品级会被 WMS 当仓型比对，
     * 工厂直发仓（仓型 4）的实收恒不匹配、候选整行丢失（TX-195）。</p>
     *
     * @param orgId        组织ID
     * @param entryProducts 入库产品行身份
     * @return 批次候选明细
     */
    private List<BizSupplyReturnBatchVo> queryActualReceiptBatches(Long orgId,
                                                                   List<BizSupplyReturnBatch> entryProducts) {
        ActualReceiptBatchQueryReqDto request = new ActualReceiptBatchQueryReqDto();
        request.setOrgId(orgId);
        List<ActualReceiptQueryItemDto> items = new ArrayList<>();
        for (BizSupplyReturnBatch entryProduct : entryProducts) {
            ActualReceiptQueryItemDto item = new ActualReceiptQueryItemDto();
            item.setRequestKey(String.valueOf(entryProduct.getInboundBillProductId()));
            item.setInboundBill(toInboundBill(entryProduct));
            item.setInboundBillProductId(entryProduct.getInboundBillProductId());
            item.setSkuPdId(entryProduct.getSkuPdId());
            items.add(item);
        }
        appendOverLineItems(orgId, entryProducts, items);
        request.setItems(items);
        List<ActualReceiptRespDto> receipts = wmsInvRemoteQueryService.actualReceiptBatchQuery(request);
        if (CollUtil.isEmpty(receipts)) {
            return Collections.emptyList();
        }
        Map<BizSupplyReturnBatch, Map<BatchKey, BigDecimal>> netByEntry = new HashMap<>();
        for (ActualReceiptRespDto receipt : receipts) {
            if (Objects.isNull(receipt.getRequestKey()) || Objects.isNull(receipt.getQuantity())
                    || Objects.isNull(receipt.getFound()) || !receipt.getFound()) {
                continue;
            }
            Long entryProductId;
            try {
                entryProductId = Long.valueOf(receipt.getRequestKey());
            } catch (NumberFormatException ignored) {
                continue;
            }
            BizSupplyReturnBatch entryProduct = entryProducts.stream()
                    .filter(item -> Objects.equals(item.getInboundBillProductId(), entryProductId))
                    .findFirst().orElse(null);
            if (Objects.isNull(entryProduct)) {
                continue;
            }
            int sign = Integer.valueOf(3).equals(receipt.getActionType()) ? 1 : -1;
            BatchKey key = new BatchKey(entryProduct.getInboundBillId(), entryProduct.getInboundBillCode(),
                    entryProduct.getInboundBillProductId(), entryProduct.getWarehouseType(),
                    normalizeRequiredBatchNo(receipt.getSystemBatchNo()), normalizeExternalBatchNo(receipt.getExternalBatchNo()));
            netByEntry.computeIfAbsent(entryProduct, ignored -> new HashMap<>())
                    .merge(key, receipt.getQuantity().multiply(BigDecimal.valueOf(sign)), BigDecimal::add);
        }
        if (netByEntry.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, List<ActualReceiptRespDto>> receiptsByEntryProduct = receipts.stream()
                .filter(receipt -> Boolean.TRUE.equals(receipt.getFound()))
                .collect(Collectors.groupingBy(receipt -> {
                    try {
                        return Long.valueOf(receipt.getRequestKey());
                    } catch (NumberFormatException ignored) {
                        return -1L;
                    }
                }));
        List<BizSupplyReturnBatchVo> result = new ArrayList<>();
        Set<Long> warehouseIds = new HashSet<>();
        for (BizSupplyReturnBatch entryProduct : netByEntry.keySet()) {
            for (Map.Entry<BatchKey, BigDecimal> entry : netByEntry.get(entryProduct).entrySet()) {
                if (entry.getValue().signum() <= 0) {
                    continue;
                }
                BizSupplyReturnBatchVo vo = toCandidateVo(entryProduct, entry.getKey(), entry.getValue());
                fillWarehouse(vo, entry.getKey(), receiptsByEntryProduct);
                if (vo.getWarehouseId() != null) {
                    warehouseIds.add(vo.getWarehouseId());
                }
                result.add(vo);
            }
        }
        if (CollUtil.isNotEmpty(warehouseIds)) {
            Map<Long, String> warehouseNameMap = sysWarehouseService.listByIds(warehouseIds).stream()
                    .collect(Collectors.toMap(SysWarehouse::getWarehouseId, SysWarehouse::getWarehouseName,
                            (left, right) -> left));
            result.forEach(vo -> vo.setWarehouseName(warehouseNameMap.get(vo.getWarehouseId())));
        }
        return result;
    }

    /**
     * 回填仓库。候选按批次聚合，不返回可能存在多值的仓位。
     */
    private void fillWarehouse(BizSupplyReturnBatchVo vo, BatchKey key,
                               Map<Long, List<ActualReceiptRespDto>> receiptsByEntryProduct) {
        List<ActualReceiptRespDto> receipts = receiptsByEntryProduct.get(vo.getInboundBillProductId());
        if (CollUtil.isEmpty(receipts)) {
            return;
        }
        for (ActualReceiptRespDto receipt : receipts) {
            // 实收已按入库单产品行分组，同一行实收只落一个仓库，
            // 不用品级比对实收仓型，避免工厂直发仓（仓型 4）行回填不到仓库（TX-195）
            if (!Objects.equals(normalizeRequiredBatchNo(receipt.getSystemBatchNo()), key.systemBatchNo())
                    || !Objects.equals(normalizeExternalBatchNo(receipt.getExternalBatchNo()),
                            key.externalBatchNo())) {
                continue;
            }
            vo.setWarehouseId(receipt.getWarehouseId());
            return;
        }
    }

    /**
     * 保存草稿批次明细，按批次稳定键复用原行 ID，保证 WMS 幂等重试时 lineKey 不漂移。
     *
     * <p>本次退货数量为 0 的批次行视为未选择，保存时直接丢弃不落库：
     * 前端批次弹窗确认时把候选行全量回传，未填数量的行数量为 0，
     * 落库会被提交校验（批次行非零，E39433）误拦有效单据。</p>
     *
     * <p>批次关闭时产品行 {@code returnsCount} 是唯一权威退货数量，伪行与空批次列表
     * 统一先进先出补全；批次开启时弹窗写入的 returnsCount 恒等于批次行合计，
     * 批次行按报文原样落库。</p>
     *
     * @param base       退货单
     * @param productList 退货单产品行
     * @param batchList  批次明细
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveBatches(BizSupplyReturn base, List<BizSupplyReturnProduct> productList,
                            List<BizSupplyReturnBatch> batchList) {
        validateSupplyReturnType(base.getBillType());
        log.info("供应退货草稿批次保存开始，billType={}，billId={}，产品 {} 行，批次报文 {} 行",
                base.getBillType(), base.getId(),
                CollUtil.isEmpty(productList) ? 0 : productList.size(),
                CollUtil.isEmpty(batchList) ? 0 : batchList.size());
        // 1. 读取存量批次行，作为稳定键复用与差集删除的基准
        List<BizSupplyReturnBatch> existingRows = listByBill(base.getId(), base.getOrgId());
        // 2. 批次关闭时产品行 returnsCount 是唯一权威退货数量：伪行与空批次列表统一按
        //    returnsCount 先进先出补全为真实批次行，行内直输的修改不再被存量伪行旧值覆盖
        if (!batchSwitchService.enabled()) {
            batchList = autoFillBlankBatchRows(base, productList, batchList);
        }
        // 3. 空批次列表视为清空草稿（批次开启的空报文，或批次关闭但产品行无退货数量）
        if (CollUtil.isEmpty(batchList)) {
            baseMapper.deleteByBill(base.getId(), base.getOrgId());
            return;
        }
        if (CollUtil.isEmpty(productList)) {
            throw new ServiceException(BusinessCenterErrorCode.E39721, "");
        }
        // 4. 本次退货数量为空的批次行视为未选择，不落库；负数不在保存侧静默吞掉，仍由提交校验 E39433 拦截
        //    （批次关闭的行已在步骤 2 补全为正数，本过滤实际只作用于批次开启报文）
        batchList = batchList.stream()
                .filter(row -> row.getReturnQty() != null && row.getReturnQty().signum() != 0)
                .toList();
        if (CollUtil.isEmpty(batchList)) {
            baseMapper.deleteByBill(base.getId(), base.getOrgId());
            return;
        }
        // 5. 按批次稳定键复用原行 ID 全量替换落库，并删除差集行
        Map<BatchKey, BizSupplyReturnBatch> existingByKey = existingRows.stream()
                .collect(Collectors.toMap(BatchKey::of, Function.identity(), (left, right) -> left));
        Map<Long, BizSupplyReturnProduct> productById = productList.stream()
                .filter(product -> Objects.nonNull(product.getId()))
                .collect(Collectors.toMap(BizSupplyReturnProduct::getId, Function.identity(), (left, right) -> {
                    throw new ServiceException(BusinessCenterErrorCode.E39721, left.getSkuPdCode());
                }));
        List<BizSupplyReturnBatch> rows = new ArrayList<>();
        Set<BatchKey> incomingKeys = new HashSet<>();
        Set<Long> retainedIds = new HashSet<>();
        for (BizSupplyReturnBatch input : batchList) {
            validateWarehouseType(base.getBillType(), input.getWarehouseType());
            input.setSystemBatchNo(normalizeRequiredBatchNo(input.getSystemBatchNo()));
            input.setExternalBatchNo(normalizeExternalBatchNo(input.getExternalBatchNo()));
            BatchKey batchKey = BatchKey.of(input);
            if (!incomingKeys.add(batchKey)) {
                throw new ServiceException(BusinessCenterErrorCode.E39726);
            }
            BizSupplyReturnProduct product = productById.get(input.getProductId());
            if (Objects.isNull(product) || Objects.isNull(product.getId())) {
                throw new ServiceException(BusinessCenterErrorCode.E39721, input.getSkuPdId());
            }
            BizSupplyReturnBatch row = new BizSupplyReturnBatch();
            BizSupplyReturnBatch existing = existingByKey.get(batchKey);
            row.setId(existing == null ? IdWorker.getId() : existing.getId());
            retainedIds.add(row.getId());
            row.setBillId(base.getId());
            row.setBillType(base.getBillType());
            row.setProductId(product.getId());
            row.setSourceOrderId(input.getSourceOrderId());
            row.setInboundBillType(input.getInboundBillType());
            row.setInboundBillId(input.getInboundBillId());
            row.setInboundBillCode(input.getInboundBillCode());
            row.setInboundBillProductId(input.getInboundBillProductId());
            row.setSkuSnapshotId(product.getSkuSnapshotId());
            row.setSkuPdId(product.getSkuPdId());
            row.setPdId(product.getPdId());
            row.setWarehouseType(input.getWarehouseType());
            row.setSystemBatchNo(input.getSystemBatchNo());
            row.setExternalBatchNo(input.getExternalBatchNo());
            row.setInboundQty(input.getInboundQty());
            row.setReturnedQty(input.getReturnedQty());
            row.setReturnQty(input.getReturnQty());
            row.setRemark(input.getRemark());
            row.setOrgId(base.getOrgId());
            row.setTenantId(base.getTenantId());
            rows.add(row);
        }
        this.saveOrUpdateBatch(rows);
        List<Long> removedIds = existingRows.stream()
                .map(BizSupplyReturnBatch::getId)
                .filter(id -> !retainedIds.contains(id))
                .toList();
        if (CollUtil.isNotEmpty(removedIds)) {
            baseMapper.deleteByIds(removedIds, base.getOrgId());
        }
        log.info("供应退货草稿批次保存完成，billType={}，billId={}，落库 {} 行，删除 {} 行",
                base.getBillType(), base.getId(), rows.size(), removedIds.size());
    }

    /**
     * 查询退货单批次明细
     *
     * @param billId 退货单ID
     * @return 批次明细
     */
    public List<BizSupplyReturnBatch> listByBill(Long billId) {
        return listByBill(billId, SecurityUtil.getUser().getOrgId());
    }

    /**
     * 批次关闭组织把空批次伪行按 WMS 候选先进先出补成真实批次行。
     * 伪行只承载品级与退货数量，批次身份与入库单来源由候选回填；
     * 候选按入库单 ID 升序（雪花 ID 即入库时间序）分配，先入库先退。
     *
     * <p>目标数量统一锚定产品行 {@code returnsCount}：单品级或无伪行的产品直接取
     * returnsCount 作为该品级目标（空批次列表同样进入补全）；伪行跨多品级时保留
     * 伪行分布，三品级合计不可由 returnsCount 反推。</p>
     *
     * @param base 供应退货单
     * @param productList 产品行
     * @param batchList 前端提交的批次行（可能含空批次伪行，可为空列表）
     * @return 补齐批次身份后的批次行
     */
    private List<BizSupplyReturnBatch> autoFillBlankBatchRows(BizSupplyReturn base,
                                                              List<BizSupplyReturnProduct> productList,
                                                              List<BizSupplyReturnBatch> batchList) {
        if (CollUtil.isNotEmpty(batchList)) {
            boolean hasBlank = batchList.stream().anyMatch(row ->
                    row.getSystemBatchNo() == null || row.getSystemBatchNo().isBlank());
            if (!hasBlank) {
                // 全真实批次行：批次开启口径的报文原样返回
                return batchList;
            }
            if (batchList.stream().anyMatch(row ->
                    row.getSystemBatchNo() != null && !row.getSystemBatchNo().isBlank())) {
                // 同单混传真实批次行与空批次伪行视为脏数据
                throw new ServiceException(BusinessCenterErrorCode.E39727, "");
            }
        }
        // 伪行按产品+品级聚合目标数量，同时记录各产品占用的品级集合
        Map<String, BigDecimal> targetByKey = new HashMap<>();
        Map<Long, Set<Integer>> gradesByProduct = new HashMap<>();
        for (BizSupplyReturnBatch row : batchList) {
            if (row.getReturnQty() == null || row.getReturnQty().signum() <= 0) {
                continue;
            }
            targetByKey.merge(row.getProductId() + ":" + row.getWarehouseType(),
                    row.getReturnQty(), BigDecimal::add);
            gradesByProduct.computeIfAbsent(row.getProductId(), k -> new HashSet<>())
                    .add(row.getWarehouseType());
        }
        // 产品行 returnsCount 恒为权威退货总数：单品级或无伪行的产品（生产退货行内直输、
        // 详情回显的存量伪行）直接以 returnsCount 覆盖该品级目标，避免旧伪行数量覆盖本次修改；
        // 伪行跨多品级时保留伪行分布（三品级合计不可由 returnsCount 反推，弹窗保证合计与其一致）
        for (BizSupplyReturnProduct product : productList) {
            if (Objects.isNull(product.getId()) || Objects.isNull(product.getReturnsCount())) {
                continue;
            }
            Set<Integer> grades = gradesByProduct.getOrDefault(product.getId(), Set.of());
            if (grades.size() > 1) {
                continue;
            }
            Integer grade = grades.isEmpty() ? targetWarehouses(base.getBillType()).get(0)
                    : grades.iterator().next();
            targetByKey.put(product.getId() + ":" + grade, product.getReturnsCount());
        }
        // 1. 收集待补组合（SKU+仓库类型），整单一次装载候选后按组合分组，循环内不再访问数据库
        List<Integer> warehouseTypes = targetWarehouses(base.getBillType());
        Set<Long> skuPdIds = new HashSet<>();
        Set<String> pendingKeys = new HashSet<>();
        for (BizSupplyReturnProduct product : productList) {
            for (Integer warehouseType : warehouseTypes) {
                BigDecimal target = targetByKey.get(product.getId() + ":" + warehouseType);
                if (target == null || target.signum() <= 0) {
                    continue;
                }
                skuPdIds.add(product.getSkuPdId());
                pendingKeys.add(product.getSkuPdId() + ":" + warehouseType);
            }
        }
        if (skuPdIds.isEmpty()) {
            return new ArrayList<>();
        }
        Map<String, List<BizSupplyReturnBatchVo>> candidatesByGroup = draftCandidates(base.getBillType(),
                        base.getSourceBillId(), SecurityUtil.getSimpleUser().getOrgId(), base.getId(),
                        skuPdIds, null).stream()
                .filter(vo -> pendingKeys.contains(vo.getSkuPdId() + ":" + vo.getWarehouseType()))
                .collect(Collectors.groupingBy(vo -> vo.getSkuPdId() + ":" + vo.getWarehouseType(),
                        LinkedHashMap::new, Collectors.toList()));
        // 2. 逐伪行内存先进先出分配
        List<BizSupplyReturnBatch> filled = new ArrayList<>();
        for (BizSupplyReturnProduct product : productList) {
            for (Integer warehouseType : warehouseTypes) {
                BigDecimal target = targetByKey.get(product.getId() + ":" + warehouseType);
                if (target == null || target.signum() <= 0) {
                    continue;
                }
                filled.addAll(autoFillProductGrade(base, product, warehouseType, target,
                        candidatesByGroup.getOrDefault(product.getSkuPdId() + ":" + warehouseType, List.of())));
            }
        }
        return filled;
    }

    private List<Integer> targetWarehouses(Integer billType) {
        if (Objects.equals(billType, BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue())) {
            return Collections.singletonList(WarehouseTypeEnum.STANDARD.getValue());
        }
        return List.of(WarehouseTypeEnum.STANDARD.getValue(), WarehouseTypeEnum.GIVEAWAYS.getValue(),
                WarehouseTypeEnum.DEFECTIVE.getValue());
    }

    /**
     * 单个伪行按候选先进先出分配退货数量。
     *
     * @param base 供应退货单
     * @param product 产品行
     * @param warehouseType 仓库类型
     * @param target 待分配目标数量
     * @param candidates 该 SKU 与仓库类型下已装载的批次候选
     * @return 补齐批次身份后的批次行
     */
    private List<BizSupplyReturnBatch> autoFillProductGrade(BizSupplyReturn base, BizSupplyReturnProduct product,
                                                            Integer warehouseType, BigDecimal target,
                                                            List<BizSupplyReturnBatchVo> candidates) {
        // 候选已含公共可分配量口径（可退=入库-已退与公共可分配量的较小值），
        // 不扣本单旧草稿占用（本单行即将全量替换）；全专项批次可退为 0 不参与先进先出分配
        List<BizSupplyReturnBatch> rows = new ArrayList<>();
        BigDecimal remaining = target;
        for (BizSupplyReturnBatchVo candidate : candidates) {
            if (remaining.signum() <= 0) {
                break;
            }
            BigDecimal available = defaultQty(candidate.getReturnableQty()).max(BigDecimal.ZERO);
            if (available.signum() <= 0) {
                continue;
            }
            BigDecimal allocated = remaining.min(available);
            BizSupplyReturnBatch row = new BizSupplyReturnBatch();
            row.setBillId(base.getId());
            row.setBillType(base.getBillType());
            row.setProductId(product.getId());
            row.setSourceOrderId(candidate.getSourceOrderId());
            row.setInboundBillType(candidate.getInboundBillType());
            row.setInboundBillId(candidate.getInboundBillId());
            row.setInboundBillCode(candidate.getInboundBillCode());
            row.setInboundBillProductId(candidate.getInboundBillProductId());
            row.setSkuSnapshotId(product.getSkuSnapshotId());
            row.setSkuPdId(product.getSkuPdId());
            row.setPdId(product.getPdId());
            row.setWarehouseType(candidate.getWarehouseType());
            row.setSystemBatchNo(candidate.getSystemBatchNo());
            row.setExternalBatchNo(normalizeExternalBatchNo(candidate.getExternalBatchNo()));
            row.setInboundQty(candidate.getInboundQty());
            row.setReturnedQty(candidate.getReturnedQty());
            row.setReturnQty(allocated);
            row.setOrgId(base.getOrgId());
            row.setTenantId(base.getTenantId());
            rows.add(row);
            remaining = remaining.subtract(allocated);
        }
        if (remaining.signum() > 0) {
            throw new ServiceException(BusinessCenterErrorCode.E39723, product.getSkuPdCode());
        }
        return rows;
    }

    /**
     * 按单据 ID 集合查询批次明细（当前组织）。
     *
     * @param billIds 单据 ID 集合
     * @return 批次明细
     */
    public List<BizSupplyReturnBatch> listByBills(List<Long> billIds) {
        if (CollUtil.isEmpty(billIds)) {
            return Collections.emptyList();
        }
        return baseMapper.listByBills(billIds, SecurityUtil.getUser().getOrgId());
    }

    /**
     * 按单据 ID 与组织查询批次明细。
     *
     * @param billId 单据 ID
     * @param orgId  组织 ID
     * @return 批次明细
     */
    public List<BizSupplyReturnBatch> listByBill(Long billId, Long orgId) {
        return baseMapper.listByBill(billId, orgId);
    }

    /**
     * 提交前按 WMS 最新实收、公共库存可分配量和 ERP 最新历史已退重新核验批次事实，并刷新提交快照。
     *
     * <p>整单 SKU 合并一次装载草稿候选（含公共可分配量同口径），循环内仅做内存校验；
     * 批次候选全量下发不过滤（产品要求），已保存行按批次身份对齐候选后按可退口径拦截
     * （E39723）；身份变化无候选命中的行抛 E39727。</p>
     *
     * @param base 供应退货单
     * @param rows 已保存的草稿批次行
     */
    public void validateAndRefreshForSubmit(BizSupplyReturn base, List<BizSupplyReturnBatch> rows) {
        // 1. 整单一次装载草稿候选，避免逐 SKU 远程查询放大调用次数
        Set<Long> skuPdIds = rows.stream().map(BizSupplyReturnBatch::getSkuPdId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        List<BizSupplyReturnBatchVo> candidates = draftCandidates(base.getBillType(), base.getSourceBillId(),
                SecurityUtil.getSimpleUser().getOrgId(), base.getId(), skuPdIds, null);
        Map<BatchKey, BizSupplyReturnBatchVo> candidateByKey = candidates.stream()
                .collect(Collectors.toMap(BatchKey::of, Function.identity(), (left, right) -> left));
        // 2. 逐行校验批次身份与可退口径并刷新提交快照
        for (BizSupplyReturnBatch row : rows) {
            BizSupplyReturnBatchVo candidate = candidateByKey.get(BatchKey.of(row));
            if (candidate == null
                    || !Objects.equals(row.getSourceOrderId(), base.getSourceBillId())
                    || !Objects.equals(candidate.getSourceOrderId(), base.getSourceBillId())
                    || !Objects.equals(row.getInboundBillType(), candidate.getInboundBillType())
                    || !Objects.equals(row.getSkuPdId(), candidate.getSkuPdId())
                    || !Objects.equals(row.getPdId(), candidate.getPdId())) {
                throw new ServiceException(BusinessCenterErrorCode.E39727, row.getSystemBatchNo());
            }
            if (row.getReturnQty() == null || candidate.getReturnableQty() == null
                    || row.getReturnQty().compareTo(candidate.getReturnableQty()) > 0) {
                throw new ServiceException(BusinessCenterErrorCode.E39723, row.getSystemBatchNo());
            }
            row.setInboundQty(candidate.getInboundQty());
            row.setReturnedQty(candidate.getReturnedQty());
            // 可退数量快照定格：执行中、已完成单据的批次查询直接读取本列，不再实时现算
            row.setReturnableQty(candidate.getReturnableQty());
        }
        updateBatchById(rows);
        log.info("供应退货单 {} 提交前批次复核完成，刷新 {} 行提交快照", base.getId(), rows.size());
    }

    /**
     * 聚合历史已退数量（其他已完成/执行中单据，全部 SKU 一次装载）
     */
    private Map<BatchKey, BigDecimal> queryReturnedMap(Long sourceOrderId, Integer billType, Long orgId) {
        List<BizSupplyReturnBatch> aggregates = baseMapper.listReturnedBySource(sourceOrderId, billType, orgId);
        Map<BatchKey, BigDecimal> map = new HashMap<>();
        if (CollUtil.isNotEmpty(aggregates)) {
            for (BizSupplyReturnBatch aggregate : aggregates) {
                BatchKey key = new BatchKey(aggregate.getInboundBillId(), aggregate.getInboundBillCode(),
                        aggregate.getInboundBillProductId(), aggregate.getWarehouseType(),
                        aggregate.getSystemBatchNo(), aggregate.getExternalBatchNo());
                map.merge(key, aggregate.getReturnedQty(), BigDecimal::add);
            }
        }
        return map;
    }

    /**
     * 查询当前单据已录入数量（草稿回显，全部 SKU 一次装载）
     */
    private Map<BatchKey, BigDecimal> queryCurrentQtyMap(Long billId) {
        Map<BatchKey, BigDecimal> map = new HashMap<>();
        if (Objects.isNull(billId)) {
            return map;
        }
        for (BizSupplyReturnBatch row : listByBill(billId)) {
            BatchKey key = BatchKey.of(row);
            map.merge(key, row.getReturnQty(), BigDecimal::add);
        }
        return map;
    }

    /**
     * 组装候选行 VO
     */
    private BizSupplyReturnBatchVo toCandidateVo(BizSupplyReturnBatch entryProduct, BatchKey key,
                                                  BigDecimal inboundQty) {
        BizSupplyReturnBatchVo vo = new BizSupplyReturnBatchVo();
        vo.setSourceOrderId(entryProduct.getSourceOrderId());
        vo.setSourceOrderCode(entryProduct.getSourceOrderCode());
        vo.setInboundBillType(entryProduct.getInboundBillType());
        vo.setInboundBillId(key.inboundBillId());
        vo.setInboundBillCode(key.inboundBillCode());
        vo.setInboundBillProductId(key.inboundBillProductId());
        vo.setSkuSnapshotId(entryProduct.getSkuSnapshotId());
        vo.setSkuPdId(entryProduct.getSkuPdId());
        vo.setPdId(entryProduct.getPdId());
        vo.setWarehouseType(key.warehouseType());
        vo.setSystemBatchNo(key.systemBatchNo());
        vo.setExternalBatchNo(key.externalBatchNo());
        vo.setInboundQty(inboundQty);
        vo.setReturnedQty(BigDecimal.ZERO);
        vo.setReturnableQty(inboundQty);
        vo.setReturnQty(BigDecimal.ZERO);
        return vo;
    }

    /**
     * 按确认 Saga 冻结行把超量拆分合成行补入实收查询。
     *
     * <p>超量入库确认冻结时拆成"计划内 + 超量"两条实收行，超量段在 WMS 流水中的
     * 执行行 ID 是冻结报文里的合成行 ID，按真实产品行 ID 查询恒缺超量段（TX-148）。
     * 合成行查询结果仍按真实产品行（requestKey）归并；无冻结记录的入库单跳过，
     * 保持原行为。</p>
     *
     * @param orgId         组织 ID
     * @param entryProducts 来源入库产品行
     * @param items         待补充的实收查询项
     */
    private void appendOverLineItems(Long orgId, List<BizSupplyReturnBatch> entryProducts,
                                     List<ActualReceiptQueryItemDto> items) {
        Map<Long, List<BizSupplyReturnBatch>> entryProductsByEntryId = entryProducts.stream()
                .collect(Collectors.groupingBy(BizSupplyReturnBatch::getInboundBillId));
        for (Map.Entry<Long, List<BizSupplyReturnBatch>> entryGroup : entryProductsByEntryId.entrySet()) {
            List<BizSupplyReturnBatch> groupProducts = entryGroup.getValue();
            List<EntryConfirmFactService.FrozenEntryLine> frozenLines = entryConfirmFactService.latestConfirmedLines(
                    orgId, groupProducts.get(0).getInboundBillType(), entryGroup.getKey());
            if (frozenLines == null) {
                continue;
            }
            for (BizSupplyReturnBatch entryProduct : groupProducts) {
                for (EntryConfirmFactService.FrozenEntryLine frozen : frozenLines) {
                    // 计划内行的行身份即产品行本身，已由原查询项覆盖，只补合成行
                    if (!Objects.equals(frozen.productId(), entryProduct.getInboundBillProductId())
                            || Objects.equals(frozen.lineId(), frozen.productId())) {
                        continue;
                    }
                    ActualReceiptQueryItemDto item = new ActualReceiptQueryItemDto();
                    item.setRequestKey(String.valueOf(entryProduct.getInboundBillProductId()));
                    item.setInboundBill(toInboundBill(entryProduct));
                    item.setInboundBillProductId(frozen.lineId());
                    item.setSkuPdId(entryProduct.getSkuPdId());
                    // 同 queryActualReceiptBatches：合成行同样不传品级当仓型，直发仓超量行一并可见
                    items.add(item);
                }
            }
        }
    }

    /**
     * 组装入库单据身份
     */
    private InboundBillInfoDto toInboundBill(BizSupplyReturnBatch entryProduct) {
        InboundBillInfoDto bill = new InboundBillInfoDto();
        bill.setInboundBillType(entryProduct.getInboundBillType());
        bill.setInboundBillId(entryProduct.getInboundBillId());
        bill.setInboundBillCode(entryProduct.getInboundBillCode());
        bill.setInboundBillCreatorId(entryProduct.getInboundBillCreatorId());
        return bill;
    }

    private BizSupplyReturnBatchVo toBatchVo(BizSupplyReturnBatch row) {
        BizSupplyReturnBatchVo vo = new BizSupplyReturnBatchVo();
        vo.setId(row.getId());
        vo.setProductId(row.getProductId());
        vo.setSourceOrderId(row.getSourceOrderId());
        vo.setInboundBillType(row.getInboundBillType());
        vo.setInboundBillId(row.getInboundBillId());
        vo.setInboundBillCode(row.getInboundBillCode());
        vo.setInboundBillProductId(row.getInboundBillProductId());
        vo.setSkuSnapshotId(row.getSkuSnapshotId());
        vo.setSkuPdId(row.getSkuPdId());
        vo.setPdId(row.getPdId());
        vo.setWarehouseType(row.getWarehouseType());
        vo.setSystemBatchNo(row.getSystemBatchNo());
        vo.setExternalBatchNo(row.getExternalBatchNo());
        vo.setInboundQty(row.getInboundQty());
        vo.setReturnedQty(row.getReturnedQty());
        vo.setReturnableQty(row.getReturnableQty());
        vo.setReturnQty(row.getReturnQty());
        vo.setRemark(row.getRemark());
        return vo;
    }

    private BigDecimal defaultQty(BigDecimal quantity) {
        return quantity == null ? BigDecimal.ZERO : quantity;
    }

    private String normalizeRequiredBatchNo(String value) {
        if (value == null || value.isBlank()) {
            throw new ServiceException(BusinessCenterErrorCode.E39727, "");
        }
        return value.trim();
    }

    private String normalizeExternalBatchNo(String value) {
        return value == null ? "" : value.trim();
    }

    private void validateSupplyReturnType(Integer billType) {
        if (!Objects.equals(billType, BizSourceBillTypeEnum.PURCHASE_RETURN_ORDER.getValue())
                && !Objects.equals(billType, BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue())) {
            throw new ServiceException(BusinessCenterErrorCode.E39727, billType);
        }
    }

    private void validateWarehouseType(Integer billType, Integer warehouseType) {
        if (Objects.equals(billType, BizSourceBillTypeEnum.PRODUCTION_RETURN_ORDER.getValue())
                && warehouseType != null && !Objects.equals(warehouseType, 1)) {
            throw new ServiceException(BusinessCenterErrorCode.E39727, warehouseType);
        }
    }

    /**
     * 批次稳定键：入库单+品级+系统批次+外部批次
     *
     * @param inboundBillId        入库单 ID
     * @param inboundBillCode      入库单编号
     * @param inboundBillProductId 入库产品行 ID
     * @param warehouseType        品级/仓库类型
     * @param systemBatchNo        系统批次号
     * @param externalBatchNo      外部批次号
     */
    private record BatchKey(Long inboundBillId, String inboundBillCode, Long inboundBillProductId,
                            Integer warehouseType, String systemBatchNo, String externalBatchNo) {
        static BatchKey of(BizSupplyReturnBatch row) {
            return new BatchKey(row.getInboundBillId(), row.getInboundBillCode(),
                    row.getInboundBillProductId(), row.getWarehouseType(),
                    row.getSystemBatchNo(), row.getExternalBatchNo());
        }

        static BatchKey of(BizSupplyReturnBatchVo vo) {
            return new BatchKey(vo.getInboundBillId(), vo.getInboundBillCode(),
                    vo.getInboundBillProductId(), vo.getWarehouseType(),
                    vo.getSystemBatchNo(), vo.getExternalBatchNo());
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof BatchKey key)) {
                return false;
            }
            return Objects.equals(inboundBillId, key.inboundBillId)
                    && Objects.equals(inboundBillProductId, key.inboundBillProductId)
                    && Objects.equals(warehouseType, key.warehouseType)
                    && Objects.equals(normalize(systemBatchNo), normalize(key.systemBatchNo))
                    && Objects.equals(normalize(externalBatchNo), normalize(key.externalBatchNo));
        }

        @Override
        public int hashCode() {
            return Objects.hash(inboundBillId, inboundBillProductId, warehouseType,
                    normalize(systemBatchNo), normalize(externalBatchNo));
        }

        private static String normalize(String value) {
            return value == null ? "" : value.trim();
        }
    }
}
