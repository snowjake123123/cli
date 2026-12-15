package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.wms.dao.WmsOtherInOrderMapper;
import com.huake.erp.wms.dao.WmsOtherInPositionSelMapper;
import com.huake.erp.wms.dao.WmsOtherInProductMapper;
import com.huake.erp.wms.entity.WmsOtherInOrder;
import com.huake.erp.wms.entity.WmsOtherInPositionSel;
import com.huake.erp.wms.entity.WmsOtherInProduct;
import com.huake.erp.wms.enums.WmsOtherBusinessEnum;
import com.huake.erp.wms.util.WmsBatchDimensionValidator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Slf4j
public class WmsOtherInProductService extends ServiceImpl<WmsOtherInProductMapper, WmsOtherInProduct> {
    @Resource
    private WmsOtherInPositionSelMapper wmsOtherInPositionSelMapper;
    @Resource
    private WmsOtherInOrderMapper wmsOtherInOrderMapper;
    @Resource
    private SysWarehouseService warehouseService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private WmsBatchSwitchService batchSwitchService;

    public List<WmsOtherInProduct> getProductListByOrderId(Long orderId) {
        List<WmsOtherInProduct> products = baseMapper.selectByOrderId(orderId);
        if (CollUtil.isEmpty(products)) {
            return products;
        }
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(
                products, WmsOtherInProduct::getPdId, "pdMainPath");
        List<Long> productIds = products.stream().map(WmsOtherInProduct::getId).toList();
        Map<Long, List<WmsOtherInPositionSel>> positionMap = wmsOtherInPositionSelMapper.selectByProductIds(productIds).stream()
                .collect(Collectors.groupingBy(WmsOtherInPositionSel::getOrderRelatedId));
        WmsOtherInOrder order = wmsOtherInOrderMapper.selectOrder(orderId);
        products.forEach(product -> {
            List<WmsOtherInPositionSel> positions = positionMap.getOrDefault(product.getId(), List.of());
            product.setPositionSelList(positions);
            if (Objects.nonNull(order)) {
                product.setWarehouseId(order.getWarehouseId());
                product.setWarehouseName(order.getWarehouseName());
            }
        });
        return products;
    }

    public Page<WmsOtherInProduct> getProductPage(Long orderId, Page<WmsOtherInProduct> page) {
        Page<WmsOtherInProduct> resultPage = baseMapper.pageByOrderId(page, orderId);
        List<WmsOtherInProduct> products = resultPage.getRecords();
        if (CollUtil.isEmpty(products)) {
            return resultPage;
        }
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(
                products, WmsOtherInProduct::getPdId, "pdMainPath");
        WmsOtherInOrder order = wmsOtherInOrderMapper.selectOrder(orderId);
        products.forEach(product -> {
            if (Objects.nonNull(order)) {
                product.setWarehouseId(order.getWarehouseId());
                product.setWarehouseName(order.getWarehouseName());
            }
        });
        return resultPage;
    }

    public void fillPositions(List<WmsOtherInProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        List<Long> productIds = products.stream().map(WmsOtherInProduct::getId).toList();
        Map<Long, List<WmsOtherInPositionSel>> positionMap = wmsOtherInPositionSelMapper
                .selectByProductIds(productIds).stream()
                .collect(Collectors.groupingBy(WmsOtherInPositionSel::getOrderRelatedId));
        products.forEach(product -> product.setPositionSelList(
                positionMap.getOrDefault(product.getId(), List.of())));
    }

    public WmsOtherInProduct getProductById(Long id) {
        WmsOtherInProduct product = baseMapper.selectProduct(id);
        if (Objects.isNull(product)) {
            return null;
        }
        List<WmsOtherInPositionSel> positions = wmsOtherInPositionSelMapper.selectByProductIds(List.of(id));
        product.setPositionSelList(positions);
        WmsOtherInOrder order = wmsOtherInOrderMapper.selectOrder(product.getOrderId());
        if (Objects.nonNull(order)) {
            product.setWarehouseId(order.getWarehouseId());
            product.setWarehouseName(order.getWarehouseName());
        }
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(
                List.of(product), WmsOtherInProduct::getPdId, "pdMainPath");
        return product;
    }

    @Transactional(rollbackFor = Exception.class)
    public void insertProducts(List<WmsOtherInProduct> products, Long orderId) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        products.forEach(product -> {
            product.setId(IdWorker.getId());
            product.setOrderId(orderId);
            product.setTenantId(SecurityUtil.getUser().getTenantId());
            product.setSystemBatchNo("");
            fillBlankEntryCost(product);
        });
        baseMapper.insertBatch(products);
        savePositions(products, orderId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void editProducts(List<WmsOtherInProduct> products, Long orderId) {
        List<WmsOtherInProduct> oldProducts = getProductListByOrderId(orderId);
        Map<Long, String> oldBatchMap = oldProducts.stream().collect(Collectors.toMap(
                WmsOtherInProduct::getId,
                product -> Objects.toString(product.getSystemBatchNo(), ""),
                (left, right) -> left));
        List<Long> oldIds = oldProducts.stream().map(WmsOtherInProduct::getId).toList();
        if (CollUtil.isNotEmpty(oldIds)) {
            wmsOtherInPositionSelMapper.deleteByProductIds(oldIds);
            baseMapper.deleteByOrderId(orderId);
        }
        if (CollUtil.isNotEmpty(products)) {
            products.forEach(product -> {
                Long oldId = product.getId();
                product.setId(IdWorker.getId());
                product.setOrderId(orderId);
                product.setTenantId(SecurityUtil.getUser().getTenantId());
                product.setSystemBatchNo(oldBatchMap.getOrDefault(oldId, ""));
                fillBlankEntryCost(product);
            });
            baseMapper.insertBatch(products);
            savePositions(products, orderId);
        }
    }

    /**
     * 入库成本为空时按单价 × 数量兜底补算。
     *
     * <p>行成本正常由前端表单计算回传，存在漏传场景（QR-260912-001 成本结转 44936 卡单实证：
     * 单价 1.2、数量 3 均有值而行成本为 null，WMS 入库成功后完成步骤反复失败）。成本结转
     * 要求行成本非空，持久化前兜底补算；单价或数量缺失时不补，交由后续校验如实报错。</p>
     *
     * @param product 本次落库的其他入库产品行
     */
    private void fillBlankEntryCost(WmsOtherInProduct product) {
        if (Objects.nonNull(product.getEntryCost())
                || Objects.isNull(product.getEntryUnitPrice()) || Objects.isNull(product.getArrivalCount())) {
            return;
        }
        product.setEntryCost(product.getEntryUnitPrice().multiply(product.getArrivalCount())
                .setScale(6, RoundingMode.HALF_UP));
    }

    private void savePositions(List<WmsOtherInProduct> products, Long orderId) {
        WmsOtherInOrder order = wmsOtherInOrderMapper.selectOrder(orderId);
        if (Objects.isNull(order)) {
            throw new ServiceException(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        SysWarehouse warehouse = warehouseService.getById(order.getWarehouseId());
        if (Objects.isNull(warehouse) || Objects.equals(EnableDisableEnum.DISABLE.getValue(), warehouse.getWarehouseStatus())) {
            throw new ServiceException(WmsErrorCode.WAREHOUSE_DELETED_ERROR);
        }
        boolean positionEnabled = Objects.equals(EnableDisableEnum.ENABLE.getValue(), warehouse.getPositionManagement());
        // 仅盘盈单草稿期合法携带系统批次号（继承既有库存批次），其余其他入库仓位行一律清空
        boolean inheritSystemBatch = Objects.equals(order.getBusinessType(),
                WmsOtherBusinessEnum.INVENTORY_PROFIT_ENTRY.getOtherBusinessType());
        List<WmsOtherInPositionSel> positions = new ArrayList<>();
        for (WmsOtherInProduct product : products) {
            List<WmsOtherInPositionSel> normalized = normalize(product, positionEnabled, inheritSystemBatch);
            normalized.forEach(position -> {
                position.setPositionSelId(IdWorker.getId());
                position.setOrderRelatedId(product.getId());
                position.setTenantId(product.getTenantId());
            });
            product.setPositionSelList(normalized);
            positions.addAll(normalized);
        }
        if (CollUtil.isNotEmpty(positions)) {
            wmsOtherInPositionSelMapper.insertAll(positions);
        }
    }

    private List<WmsOtherInPositionSel> normalize(WmsOtherInProduct product, boolean positionEnabled,
                                                  boolean inheritSystemBatch) {
        List<WmsOtherInPositionSel> source = product.getPositionSelList();
        if (CollUtil.isEmpty(source)) {
            if (!positionEnabled) {
                WmsOtherInPositionSel position = new WmsOtherInPositionSel();
                position.setPositionId(0L);
                position.setSystemBatchNo("");
                position.setSystemBatchType(null);
                position.setExternalBatchNo("");
                position.setCount(Objects.requireNonNullElse(product.getArrivalCount(), BigDecimal.ZERO));
                return List.of(position);
            }
            if (Objects.requireNonNullElse(product.getArrivalCount(), BigDecimal.ZERO)
                    .compareTo(BigDecimal.ZERO) > 0) {
                throw new ServiceException(WmsErrorCode.WAREHOUSE_ENABLED_POS_MANAGEMENT_ERROR);
            }
            return List.of();
        }
        Map<String, WmsOtherInPositionSel> merged = new LinkedHashMap<>();
        source.forEach(position -> {
            if (positionEnabled && (Objects.isNull(position.getPositionId()) || position.getPositionId() <= 0)) {
                // 启用仓位管理的仓库仓位id必填且大于0；未启用时不传仓位id（仓库级外部批次）归属 0 仓位
                throw new ServiceException(WmsErrorCode.WAREHOUSE_ENABLED_POS_MANAGEMENT_ERROR);
            }
            if (!positionEnabled) {
                position.setPositionId(0L);
            }
            // 系统批次号仅盘盈单草稿期合法携带，其余单据由 WMS 收货生成，前端回传一律清空
            position.setSystemBatchNo(inheritSystemBatch ? Objects.toString(position.getSystemBatchNo(), "") : "");
            position.setExternalBatchNo(Objects.toString(position.getExternalBatchNo(), ""));
            position.setCount(Objects.requireNonNullElse(position.getCount(), BigDecimal.ZERO));
            String key = String.join("|", String.valueOf(position.getPositionId()), position.getSystemBatchNo(),
                    Objects.toString(position.getSystemBatchType(), ""),
                    position.getExternalBatchNo(),
                    String.valueOf(position.getProductionDate()), String.valueOf(position.getExpiryDate()));
            WmsOtherInPositionSel current = merged.get(key);
            if (Objects.isNull(current)) {
                merged.put(key, position);
            } else {
                current.setCount(current.getCount().add(position.getCount()));
            }
        });
        BigDecimal total = merged.values().stream().map(WmsOtherInPositionSel::getCount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (Objects.nonNull(product.getArrivalCount()) && product.getArrivalCount().compareTo(total) != 0) {
            throw new ServiceException(WmsErrorCode.PD_SELECT_POS_TOTAL_COUNT_ERROR, product.getSkuPdCode());
        }
        // 批次管理关闭时不管理批次，跳过同仓位外部批次查重与批次效期一致性校验（44950）；
        // 同一仓位（含未启用仓位管理的仓库级 0 仓位）不允许输入相同的外部批次号（44956），
        // 查重在 merge 之后执行：完全相同的仓位行（同仓位+同批次+同效期）已被上方合并，不再误拦；
        // 同仓位同外部批次不同效期的行不会被合并，由查重如实拦截
        if (batchSwitchService.enabled()) {
            WmsBatchDimensionValidator.checkPositionExternalBatchDuplicate(merged.values(),
                    WmsOtherInPositionSel::getPositionId, WmsOtherInPositionSel::getExternalBatchNo);
            WmsBatchDimensionValidator.checkExternalBatchExpiry(merged.values(),
                    WmsOtherInPositionSel::getSystemBatchNo, WmsOtherInPositionSel::getExternalBatchNo,
                    WmsOtherInPositionSel::getProductionDate, WmsOtherInPositionSel::getExpiryDate,
                    product.getSkuPdCode());
        }
        return new ArrayList<>(merged.values());
    }

}
