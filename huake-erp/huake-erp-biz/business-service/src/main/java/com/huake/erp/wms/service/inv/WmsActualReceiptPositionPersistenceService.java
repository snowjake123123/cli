package com.huake.erp.wms.service.inv;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingEntryPositionSel;
import com.huake.erp.pm.entity.PmOutsourcingEntryProduct;
import com.huake.erp.pm.entity.PmProductionEntry;
import com.huake.erp.pm.entity.PmProductionEntryPositionSel;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
import com.huake.erp.pm.service.PmOutsourcingEntryPositionSelService;
import com.huake.erp.pm.service.PmProductionEntryPositionSelService;
import com.huake.erp.wms.api.dto.ActualReceiptRespDto;
import com.huake.erp.wms.dao.WmsEntryPositionSelMapper;
import com.huake.erp.wms.dao.WmsOtherInPositionSelMapper;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryPositionSel;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.entity.WmsOtherInOrder;
import com.huake.erp.wms.entity.WmsOtherInPositionSel;
import com.huake.erp.wms.entity.WmsOtherInProduct;
import com.huake.erp.wms.vo.req.WmsActualReceiptPositionQueryReqVo;
import com.huake.erp.wms.vo.req.WmsActualReceiptProductLineReqVo;
import com.huake.erp.wms.vo.resp.WmsActualReceiptPositionRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * WMS 实际入库仓位批次持久化服务。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Slf4j
@Service
@Transactional(rollbackFor = Exception.class)
public class WmsActualReceiptPositionPersistenceService {

    @Resource
    private WmsActualReceiptPositionAssembler wmsActualReceiptPositionAssembler;
    @Resource
    private WmsEntryPositionSelMapper wmsEntryPositionSelMapper;
    @Resource
    private PmProductionEntryPositionSelService pmProductionEntryPositionSelService;
    @Resource
    private PmOutsourcingEntryPositionSelService pmOutsourcingEntryPositionSelService;
    @Resource
    private WmsOtherInPositionSelMapper wmsOtherInPositionSelMapper;

    /**
     * 覆盖采购入库仓位批次。
     *
     * @param entry 采购入库单基础信息
     * @param products 采购入库产品行
     */
    public void persistPurchase(WmsEntryBase entry, List<WmsEntryProduct> products) {
        persistPurchase(entry, products, null);
    }

    /**
     * 查询采购入库单的 WMS 实际入库明细原始行。
     *
     * <p>供完成回写链路一次取数：成本结转从原始行中按操作号过滤本次确认事实，
     * 仓位持久化复用同一份原始行聚合净仓位，避免两段流程各自发起一次远程查询。</p>
     *
     * @param entry 采购入库单基础信息
     * @param products 采购入库产品行
     * @return WMS 实际入库明细原始行；没有正入库数量产品行时返回空列表
     */
    public List<ActualReceiptRespDto> fetchPurchaseReceipts(WmsEntryBase entry,
                                                            List<WmsEntryProduct> products) {
        List<WmsEntryProduct> inboundProducts = purchaseInboundProducts(products);
        if (inboundProducts.isEmpty()) {
            return Collections.emptyList();
        }
        return wmsActualReceiptPositionAssembler.queryActualReceipts(wmsActualReceiptPositionAssembler
                .withFrozenOverLines(WmsActualReceiptPositionQueryReqVo.of(
                        entry.getOrgId(), BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), entry.getEntryId(),
                        entry.getBillCode(), entry.getPreparedBy(), inboundProducts.stream().map(product ->
                        line(product.getId(), product.getPdId(), product.getSkuPdId())).toList())));
    }

    /**
     * 使用指定 WMS 实收明细覆盖采购入库仓位批次。
     *
     * @param entry 采购入库单基础信息
     * @param products 采购入库产品行
     * @param receipts 已查询的 WMS 实际入库明细原始行；为 null 时内部发起远程查询
     */
    public void persistPurchase(WmsEntryBase entry, List<WmsEntryProduct> products,
                                List<ActualReceiptRespDto> receipts) {
        List<WmsEntryProduct> inboundProducts = purchaseInboundProducts(products);
        if (inboundProducts.isEmpty()) {
            return;
        }
        log.info("开始覆盖采购入库仓位批次，entryId：{}，lineCount：{}", entry.getEntryId(), inboundProducts.size());
        // 1. 查询并校验各产品行的 WMS 净仓位批次。
        Map<Long, List<WmsActualReceiptPositionRespVo>> result = receipts == null
                ? query(entry.getOrgId(), BizSourceBillTypeEnum.ENTRY_SHEET.getValue(), entry.getEntryId(),
                        entry.getBillCode(), entry.getPreparedBy(), inboundProducts.stream().map(product ->
                        line(product.getId(), product.getPdId(), product.getSkuPdId())).toList())
                : wmsActualReceiptPositionAssembler.netPositionsOf(receipts);
        validateProducts(inboundProducts.stream().map(WmsEntryProduct::getId).toList(), result);
        // 2. 覆盖式重建仓位批次明细：先删旧批次再批量插入。
        List<Long> productIds = inboundProducts.stream().map(WmsEntryProduct::getId).toList();
        wmsEntryPositionSelMapper.deleteByRelatedIds(productIds);
        List<WmsEntryPositionSel> positions = new ArrayList<>();
        inboundProducts.forEach(product -> result.get(product.getId()).forEach(actual -> {
            WmsEntryPositionSel position = new WmsEntryPositionSel();
            fill(position, actual);
            // 预生成仓位批次明细 ID：批量明细需在插入前与产品行建立关联
            position.setPositionSelId(IdWorker.getId());
            position.setOrderRelatedId(product.getId());
            position.setTenantId(product.getTenantId());
            positions.add(position);
        }));
        wmsEntryPositionSelMapper.insertAll(positions);
        log.info("覆盖采购入库仓位批次完成，entryId：{}，positionCount：{}", entry.getEntryId(), positions.size());
    }

    /**
     * 覆盖生产入库仓位批次。
     *
     * @param entry 生产入库单
     * @param products 生产入库产品行
     */
    public void persistProduction(PmProductionEntry entry, List<PmProductionEntryProduct> products) {
        List<PmProductionEntryProduct> inboundProducts = products.stream()
                .filter(product -> positive(product.getEntryCount())).toList();
        if (inboundProducts.isEmpty()) {
            return;
        }
        log.info("开始覆盖生产入库仓位批次，entryId：{}，lineCount：{}", entry.getEntryId(), inboundProducts.size());
        // 1. 查询并校验各产品行的 WMS 净仓位批次。
        Map<Long, List<WmsActualReceiptPositionRespVo>> result = query(entry.getOrgId(),
                BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(), entry.getEntryId(), entry.getBillCode(),
                entry.getPreparedBy(), inboundProducts.stream().map(product -> line(product.getId(), product.getPdId(),
                        product.getSkuPdId())).toList());
        validateProducts(inboundProducts.stream().map(PmProductionEntryProduct::getId).toList(), result);
        // 2. 覆盖式重建仓位批次明细：先删旧批次再批量插入。
        List<Long> productIds = inboundProducts.stream().map(PmProductionEntryProduct::getId).toList();
        pmProductionEntryPositionSelService.remove(new LambdaQueryWrapper<PmProductionEntryPositionSel>()
                .in(PmProductionEntryPositionSel::getPdRelatedId, productIds));
        List<PmProductionEntryPositionSel> positions = new ArrayList<>();
        inboundProducts.forEach(product -> result.get(product.getId()).forEach(actual -> {
            PmProductionEntryPositionSel position = new PmProductionEntryPositionSel();
            fill(position, actual);
            // 预生成仓位批次明细 ID：批量明细需在插入前与产品行建立关联
            position.setPositionSelId(IdWorker.getId());
            position.setPdRelatedId(product.getId());
            position.setOrderId(entry.getEntryId());
            position.setTenantId(product.getTenantId());
            positions.add(position);
        }));
        pmProductionEntryPositionSelService.saveBatch(positions);
        log.info("覆盖生产入库仓位批次完成，entryId：{}，positionCount：{}", entry.getEntryId(), positions.size());
    }

    /**
     * 覆盖委外入库仓位批次。
     *
     * @param entry 委外入库单
     * @param products 委外入库产品行
     */
    public void persistOutsourcing(PmOutsourcingEntry entry, List<PmOutsourcingEntryProduct> products) {
        List<PmOutsourcingEntryProduct> inboundProducts = products.stream()
                .filter(product -> positive(product.getEntryCount())).toList();
        if (inboundProducts.isEmpty()) {
            return;
        }
        log.info("开始覆盖委外入库仓位批次，entryId：{}，lineCount：{}", entry.getEntryId(), inboundProducts.size());
        // 1. 查询并校验各产品行的 WMS 净仓位批次。
        Map<Long, List<WmsActualReceiptPositionRespVo>> result = query(entry.getOrgId(),
                BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue(), entry.getEntryId(), entry.getBillCode(),
                entry.getPreparedBy(), inboundProducts.stream().map(product -> line(product.getId(), product.getPdId(),
                        product.getSkuPdId())).toList());
        validateProducts(inboundProducts.stream().map(PmOutsourcingEntryProduct::getId).toList(), result);
        // 2. 覆盖式重建仓位批次明细：先删旧批次再批量插入。
        List<Long> productIds = inboundProducts.stream().map(PmOutsourcingEntryProduct::getId).toList();
        pmOutsourcingEntryPositionSelService.remove(new LambdaQueryWrapper<PmOutsourcingEntryPositionSel>()
                .in(PmOutsourcingEntryPositionSel::getPdRelatedId, productIds));
        List<PmOutsourcingEntryPositionSel> positions = new ArrayList<>();
        inboundProducts.forEach(product -> result.get(product.getId()).forEach(actual -> {
            PmOutsourcingEntryPositionSel position = new PmOutsourcingEntryPositionSel();
            fill(position, actual);
            // 预生成仓位批次明细 ID：批量明细需在插入前与产品行建立关联
            position.setPositionSelId(IdWorker.getId());
            position.setPdRelatedId(product.getId());
            position.setOrderId(entry.getEntryId());
            position.setTenantId(product.getTenantId());
            positions.add(position);
        }));
        pmOutsourcingEntryPositionSelService.saveBatch(positions);
        log.info("覆盖委外入库仓位批次完成，entryId：{}，positionCount：{}", entry.getEntryId(), positions.size());
    }

    /**
     * 覆盖其它入库仓位批次。
     *
     * @param entry 其它入库单
     * @param products 其它入库产品行
     */
    public void persistOtherIn(WmsOtherInOrder entry, List<WmsOtherInProduct> products) {
        List<WmsOtherInProduct> inboundProducts = products.stream()
                .filter(product -> positive(product.getArrivalCount())).toList();
        if (inboundProducts.isEmpty()) {
            return;
        }
        log.info("开始覆盖其它入库仓位批次，otherId：{}，lineCount：{}", entry.getOtherId(), inboundProducts.size());
        // 1. 查询并校验各产品行的 WMS 净仓位批次。
        Map<Long, List<WmsActualReceiptPositionRespVo>> result = query(entry.getOrgId(),
                BizSourceBillTypeEnum.OTHER_ENTRY_ORDER.getValue(), entry.getOtherId(), entry.getBillCode(),
                entry.getPreparedBy(), inboundProducts.stream().map(product -> line(product.getId(), product.getPdId(),
                        product.getSkuPdId())).toList());
        validateProducts(inboundProducts.stream().map(WmsOtherInProduct::getId).toList(), result);
        // 2. 覆盖式重建仓位批次明细：先删旧批次再批量插入。
        List<Long> productIds = inboundProducts.stream().map(WmsOtherInProduct::getId).toList();
        wmsOtherInPositionSelMapper.deleteByProductIds(productIds);
        List<WmsOtherInPositionSel> positions = new ArrayList<>();
        inboundProducts.forEach(product -> result.get(product.getId()).forEach(actual -> {
            WmsOtherInPositionSel position = new WmsOtherInPositionSel();
            fill(position, actual);
            // 预生成仓位批次明细 ID：批量明细需在插入前与产品行建立关联
            position.setPositionSelId(IdWorker.getId());
            position.setOrderRelatedId(product.getId());
            position.setTenantId(product.getTenantId());
            positions.add(position);
        }));
        wmsOtherInPositionSelMapper.insertAll(positions);
        log.info("覆盖其它入库仓位批次完成，otherId：{}，positionCount：{}", entry.getOtherId(), positions.size());
    }

    private Map<Long, List<WmsActualReceiptPositionRespVo>> query(Long orgId, Integer billType, Long billId,
                                                                  String billCode, Long creatorId,
                                                                  List<WmsActualReceiptProductLineReqVo> lines) {
        return wmsActualReceiptPositionAssembler.queryNetPositionsWithFrozenOverLines(
                WmsActualReceiptPositionQueryReqVo.of(orgId, billType, billId, billCode, creatorId, lines));
    }

    private WmsActualReceiptProductLineReqVo line(Long productId, Long pdId, Long skuPdId) {
        return WmsActualReceiptProductLineReqVo.of(productId, pdId, skuPdId);
    }

    private List<WmsEntryProduct> purchaseInboundProducts(List<WmsEntryProduct> products) {
        return products.stream().filter(product -> positive(product.getWarehouseEntryCount())).toList();
    }

    private void validateProducts(List<Long> productIds,
                                  Map<Long, List<WmsActualReceiptPositionRespVo>> result) {
        // 产品行为空直接判无效；循环收集缺少净仓位批次明细的产品行 id，报错保留定位信息
        if (CollUtil.isEmpty(productIds)) {
            throw new ServiceException(WmsErrorCode.WMS_NET_POSITION_MISSING, Collections.emptyList());
        }
        List<Long> missingProductIds = new ArrayList<>();
        for (Long productId : productIds) {
            if (CollUtil.isEmpty(result.get(productId))) {
                missingProductIds.add(productId);
            }
        }
        if (CollUtil.isNotEmpty(missingProductIds)) {
            throw new ServiceException(WmsErrorCode.WMS_NET_POSITION_MISSING, missingProductIds);
        }
    }

    private boolean positive(BigDecimal quantity) {
        return Objects.nonNull(quantity) && quantity.compareTo(BigDecimal.ZERO) > 0;
    }

    private void fill(WmsEntryPositionSel target, WmsActualReceiptPositionRespVo source) {
        target.setPositionId(source.getPositionId());
        target.setSourceReceiptBatchKey(source.getReceiptBatchKey());
        target.setSystemBatchNo(source.getSystemBatchNo());
        target.setSystemBatchType(source.getSystemBatchType());
        target.setExternalBatchNo(source.getExternalBatchNo());
        target.setProductionDate(source.getProductionDate());
        target.setExpiryDate(source.getExpiryDate());
        target.setCount(source.getQuantity());
    }

    private void fill(PmProductionEntryPositionSel target, WmsActualReceiptPositionRespVo source) {
        target.setPositionId(source.getPositionId());
        target.setSourceReceiptBatchKey(source.getReceiptBatchKey());
        target.setSystemBatchNo(source.getSystemBatchNo());
        target.setSystemBatchType(source.getSystemBatchType());
        target.setExternalBatchNo(source.getExternalBatchNo());
        target.setProductionDate(source.getProductionDate());
        target.setExpiryDate(source.getExpiryDate());
        target.setCount(source.getQuantity());
    }

    private void fill(PmOutsourcingEntryPositionSel target, WmsActualReceiptPositionRespVo source) {
        target.setPositionId(source.getPositionId());
        target.setSourceReceiptBatchKey(source.getReceiptBatchKey());
        target.setSystemBatchNo(source.getSystemBatchNo());
        target.setSystemBatchType(source.getSystemBatchType());
        target.setExternalBatchNo(source.getExternalBatchNo());
        target.setProductionDate(source.getProductionDate());
        target.setExpiryDate(source.getExpiryDate());
        target.setCount(source.getQuantity());
    }

    private void fill(WmsOtherInPositionSel target, WmsActualReceiptPositionRespVo source) {
        target.setPositionId(source.getPositionId());
        target.setSystemBatchNo(source.getSystemBatchNo());
        target.setSystemBatchType(source.getSystemBatchType());
        target.setExternalBatchNo(source.getExternalBatchNo());
        target.setProductionDate(source.getProductionDate());
        target.setExpiryDate(source.getExpiryDate());
        target.setCount(source.getQuantity());
    }
}
