package com.huake.erp.wms.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.wms.dao.WmsOtherOutOrderMapper;
import com.huake.erp.wms.dao.WmsOtherOutPositionSelMapper;
import com.huake.erp.wms.dao.WmsOtherOutProductMapper;
import com.huake.erp.wms.entity.WmsOtherOutOrder;
import com.huake.erp.wms.entity.WmsOtherOutPositionSel;
import com.huake.erp.wms.entity.WmsOtherOutProduct;
import lombok.extern.slf4j.Slf4j;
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

/**
 * 其他出库单产品行与仓位明细的保存、查询服务。
 *
 * @author 杨海生
 * @since 2026-08-10
 */
@Service
@Slf4j
public class WmsOtherOutProductService extends ServiceImpl<WmsOtherOutProductMapper, WmsOtherOutProduct> {
    @Resource
    private WmsOtherOutPositionSelMapper positionMapper;
    @Resource
    private WmsOtherOutOrderMapper wmsOtherOutOrderMapper;
    @Resource
    private SysWarehouseService warehouseService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    public List<WmsOtherOutProduct> getProductListByOrderId(Long orderId) {
        List<WmsOtherOutProduct> products = baseMapper.selectByOrderId(orderId);
        if (CollUtil.isEmpty(products)) {
            return products;
        }
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(
                products, WmsOtherOutProduct::getPdId, "pdMainPath");
        Map<Long, List<WmsOtherOutPositionSel>> positionMap = positionMapper.selectByProductIds(
                products.stream().map(WmsOtherOutProduct::getId).toList()).stream()
                .collect(Collectors.groupingBy(WmsOtherOutPositionSel::getOrderRelatedId));
        WmsOtherOutOrder order = wmsOtherOutOrderMapper.selectOrder(orderId);
        products.forEach(product -> {
            List<WmsOtherOutPositionSel> positions = positionMap.getOrDefault(product.getId(), List.of());
            product.setPositionSelList(positions);
            if (Objects.nonNull(order)) {
                product.setWarehouseId(order.getWarehouseId());
                product.setWarehouseName(order.getWarehouseName());
            }
        });
        return products;
    }

    public WmsOtherOutProduct getProductById(Long id) {
        WmsOtherOutProduct product = baseMapper.selectProduct(id);
        if (Objects.isNull(product)) {
            return null;
        }
        List<WmsOtherOutPositionSel> positions = positionMapper.selectByProductIds(List.of(id));
        product.setPositionSelList(positions);
        WmsOtherOutOrder order = wmsOtherOutOrderMapper.selectOrder(product.getOrderId());
        if (Objects.nonNull(order)) {
            product.setWarehouseId(order.getWarehouseId());
            product.setWarehouseName(order.getWarehouseName());
        }
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(
                List.of(product), WmsOtherOutProduct::getPdId, "pdMainPath");
        return product;
    }

    /**
     * 新增保存其他出库单产品行及其仓位明细。
     * 落库前预生成产品行 ID，供仓位明细建立 orderRelatedId 父子关联。
     *
     * @param products 产品行列表
     * @param orderId  其他出库单 id
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertProducts(List<WmsOtherOutProduct> products, Long orderId) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        products.forEach(product -> {
            product.setId(IdWorker.getId());
            product.setOrderId(orderId);
            product.setTenantId(SecurityUtil.getUser().getTenantId());
        });
        baseMapper.insertBatch(products);
        savePositions(products, orderId);
    }

    /**
     * 整体替换保存其他出库单产品行及其仓位明细：先删旧行再按入参重建。
     * 落库前预生成产品行 ID，供仓位明细建立 orderRelatedId 父子关联。
     *
     * @param products 产品行列表
     * @param orderId  其他出库单 id
     */
    @Transactional(rollbackFor = Exception.class)
    public void editProducts(List<WmsOtherOutProduct> products, Long orderId) {
        List<WmsOtherOutProduct> oldProducts = getProductListByOrderId(orderId);
        List<Long> oldIds = oldProducts.stream().map(WmsOtherOutProduct::getId).toList();
        if (CollUtil.isNotEmpty(oldIds)) {
            positionMapper.deleteByProductIds(oldIds);
            baseMapper.deleteByOrderId(orderId);
        }
        if (CollUtil.isEmpty(products)) {
            return;
        }
        products.forEach(product -> {
            product.setId(IdWorker.getId());
            product.setOrderId(orderId);
            product.setTenantId(SecurityUtil.getUser().getTenantId());
        });
        baseMapper.insertBatch(products);
        savePositions(products, orderId);
    }

    private void savePositions(List<WmsOtherOutProduct> products, Long orderId) {
        WmsOtherOutOrder order = wmsOtherOutOrderMapper.selectOrder(orderId);
        if (Objects.isNull(order)) {
            throw new ServiceException(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        SysWarehouse warehouse = warehouseService.getById(order.getWarehouseId());
        if (Objects.isNull(warehouse) || Objects.equals(EnableDisableEnum.DISABLE.getValue(), warehouse.getWarehouseStatus())) {
            throw new ServiceException(WmsErrorCode.WAREHOUSE_DELETED_ERROR);
        }
        boolean positionEnabled = Objects.equals(EnableDisableEnum.ENABLE.getValue(), warehouse.getPositionManagement());
        List<WmsOtherOutPositionSel> positions = new ArrayList<>();
        for (WmsOtherOutProduct product : products) {
            List<WmsOtherOutPositionSel> normalized = normalize(product, positionEnabled);
            normalized.forEach(position -> {
                position.setPositionSelId(IdWorker.getId());
                position.setOrderRelatedId(product.getId());
                position.setTenantId(product.getTenantId());
            });
            product.setPositionSelList(normalized);
            positions.addAll(normalized);
        }
        if (CollUtil.isNotEmpty(positions)) {
            positionMapper.insertAll(positions);
        }
    }

    private List<WmsOtherOutPositionSel> normalize(WmsOtherOutProduct product, boolean positionEnabled) {
        List<WmsOtherOutPositionSel> source = product.getPositionSelList();
        if (CollUtil.isEmpty(source)) {
            if (!positionEnabled) {
                return buildWarehouseMirrorPosition(product);
            }
            if (Objects.requireNonNullElse(product.getOutCount(), BigDecimal.ZERO)
                    .compareTo(BigDecimal.ZERO) > 0) {
                throw new ServiceException(WmsErrorCode.WAREHOUSE_ENABLED_POS_MANAGEMENT_ERROR);
            }
            return List.of();
        }
        Map<String, WmsOtherOutPositionSel> merged = new LinkedHashMap<>();
        source.forEach(position -> {
            if (Objects.isNull(position.getPositionId()) || (positionEnabled && position.getPositionId() <= 0)) {
                throw new ServiceException(WmsErrorCode.WAREHOUSE_ENABLED_POS_MANAGEMENT_ERROR);
            }
            if (!positionEnabled) {
                position.setPositionId(0L);
            }
            position.setSystemBatchNo(Objects.requireNonNullElse(position.getSystemBatchNo(), ""));
            position.setSystemBatchType(Objects.requireNonNullElse(position.getSystemBatchType(), 0));
            position.setExternalBatchNo(Objects.requireNonNullElse(position.getExternalBatchNo(), ""));
            position.setCount(Objects.requireNonNullElse(position.getCount(), BigDecimal.ZERO));
            String key = position.getPositionId() + "|" + Objects.requireNonNullElse(position.getSystemBatchNo(), "")
                    + "|" + Objects.requireNonNullElse(position.getSystemBatchType(), 0)
                    + "|" + Objects.requireNonNullElse(position.getExternalBatchNo(), "");
            WmsOtherOutPositionSel current = merged.get(key);
            if (Objects.isNull(current)) {
                merged.put(key, position);
            } else {
                current.setCount(current.getCount().add(position.getCount()));
            }
        });
        // 未启用仓位管理且明细不带批次信息时，仓位行只是整仓出库数量的落库镜像：编辑回显会把保存时的
        // 镜像行原样带回，用户仅修改行出库数量直接保存/提交时按最新数量同步镜像，不做合计校验拦截
        if (!positionEnabled && merged.values().stream().noneMatch(WmsOtherOutProductService::hasBatchSelection)) {
            return buildWarehouseMirrorPosition(product);
        }
        BigDecimal total = merged.values().stream().map(WmsOtherOutPositionSel::getCount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (Objects.nonNull(product.getOutCount()) && product.getOutCount().compareTo(total) != 0) {
            // 出库单不能复用入库文案 45031（"与入库数量不相等"），对齐库存校验链路的出库版 44365
            throw new ServiceException(WmsErrorCode.E44365, product.getSkuPdCode());
        }
        return new ArrayList<>(merged.values());
    }

    /**
     * 构建未启用仓位管理仓库的整仓镜像仓位行：仓位与批次列落兜底空值，数量取产品行出库数量。
     *
     * @param product 产品行
     * @return 整仓镜像仓位行
     */
    private static List<WmsOtherOutPositionSel> buildWarehouseMirrorPosition(WmsOtherOutProduct product) {
        WmsOtherOutPositionSel position = new WmsOtherOutPositionSel();
        position.setPositionId(0L);
        // 出库表三列均 NOT NULL，空批次时落空串/0，与非空明细分支兜底口径一致
        position.setSystemBatchNo("");
        position.setSystemBatchType(0);
        position.setExternalBatchNo("");
        position.setCount(Objects.requireNonNullElse(product.getOutCount(), BigDecimal.ZERO));
        return List.of(position);
    }

    /**
     * 判断仓位行是否携带批次选择（系统批次号、批次来源类型或外部批次号任一有效）。
     * 未启用仓位管理的仓库在批次管理开启时仍可按批次拆行，携带批次信息的明细有独立业务含义，不能按镜像合并。
     *
     * @param position 仓位行
     * @return true 表示携带批次信息
     */
    private static boolean hasBatchSelection(WmsOtherOutPositionSel position) {
        return (position.getSystemBatchNo() != null && !position.getSystemBatchNo().isBlank())
                || (position.getExternalBatchNo() != null && !position.getExternalBatchNo().isBlank())
                || (position.getSystemBatchType() != null && position.getSystemBatchType() != 0);
    }

}
