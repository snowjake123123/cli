package com.huake.erp.product.service.wms;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.product.dao.PdInfoSpuMapper;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoInventory;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.product.service.PdInfoInventoryService;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.wms.api.dto.InventorySkuSnapshotItemDto;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * ERP 产品主数据到 WMS 库存 SKU 快照的统一组装入口。
 *
 * <p>采购、生产、委外、调拨等库存写操作均应复用本类，避免各业务分别维护字段映射。</p>
 *
 * @author kimi0614
 * @since 2026-10-21
 */
@Service
public class InventorySkuSnapshotAssembler {

    private static final int ERP_ENABLED = 0;
    private static final int ERP_DISABLED = 1;
    private static final int WMS_ENABLED = 0;
    private static final int WMS_DISABLED = 1;
    @Resource
    private PdInfoSpuMapper pdInfoSpuMapper;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private PdInfoInventoryService pdInfoInventoryService;

    /**
     * 批量组装库存操作所需的 SKU 快照，并校验 SKU 与业务组织的归属关系。
     *
     * @param orgId 业务组织 ID
     * @param skuPdIds SKU 产品 ID 集合
     * @return 与入参顺序一致的 SKU 快照
     */
    public List<InventorySkuSnapshotItemDto> assemble(Long orgId, Collection<Long> skuPdIds) {
        if (orgId == null || CollUtil.isEmpty(skuPdIds)) {
            throw invalidSnapshot("业务组织或 SKU 产品不能为空");
        }
        List<Long> distinctSkuPdIds = new ArrayList<>(new LinkedHashSet<>(skuPdIds));
        if (distinctSkuPdIds.stream().anyMatch(Objects::isNull)) {
            throw invalidSnapshot("SKU 产品不能为空");
        }

        Map<Long, PdInfoSku> skuById = pdInfoSkuService.list(new LambdaQueryWrapper<PdInfoSku>()
                        .in(PdInfoSku::getSkuPdId, distinctSkuPdIds))
                .stream().collect(Collectors.toMap(PdInfoSku::getSkuPdId, item -> item));
        assertAllPresent(distinctSkuPdIds, skuById, "SKU 产品不存在");
        for (PdInfoSku sku : skuById.values()) {
            if (!Objects.equals(orgId, sku.getOrgId())) {
                throw invalidSnapshot("SKU 产品不属于当前业务组织: " + sku.getSkuPdId());
            }
        }

        Set<Long> pdIds = skuById.values().stream().map(PdInfoSku::getPdId).collect(Collectors.toSet());
        Map<Long, PdInfoSpu> spuById = pdInfoSpuMapper.selectBatchIds(pdIds).stream()
                .collect(Collectors.toMap(PdInfoSpu::getPdId, item -> item));
        Map<Long, PdInfoDetail> detailByPdId = pdInfoDetailService.getPdInfoDetailByPdIds(new ArrayList<>(pdIds))
                .stream().collect(Collectors.toMap(PdInfoDetail::getPdId, item -> item));
        Map<Long, PdInfoInventory> inventoryByPdId = pdInfoInventoryService.getInventoryByPdIds(new ArrayList<>(pdIds))
                .stream().collect(Collectors.toMap(PdInfoInventory::getPdId, item -> item));

        List<InventorySkuSnapshotItemDto> snapshots = new ArrayList<>(distinctSkuPdIds.size());
        for (Long skuPdId : distinctSkuPdIds) {
            PdInfoSku sku = skuById.get(skuPdId);
            PdInfoSpu spu = require(spuById.get(sku.getPdId()), "产品不存在: " + sku.getPdId());
            PdInfoDetail detail = require(detailByPdId.get(sku.getPdId()), "产品明细不存在: " + sku.getPdId());
            PdInfoInventory inventory = require(inventoryByPdId.get(sku.getPdId()), "产品库存设置不存在: " + sku.getPdId());
            snapshots.add(toSnapshot(spu, sku, detail, inventory));
        }
        return snapshots;
    }

    /**
     * 查询产品下的全部 SKU，用于产品档案变更后同步已有 WMS 快照。
     */
    public List<Long> listSkuPdIds(Long orgId, Collection<Long> pdIds) {
        if (orgId == null || CollUtil.isEmpty(pdIds)) {
            throw invalidSnapshot("业务组织或产品不能为空");
        }
        List<Long> distinctPdIds = pdIds.stream().filter(Objects::nonNull).distinct().toList();
        if (distinctPdIds.isEmpty()) {
            throw invalidSnapshot("产品不能为空");
        }
        return pdInfoSkuService.list(new LambdaQueryWrapper<PdInfoSku>()
                        .eq(PdInfoSku::getOrgId, orgId)
                        .in(PdInfoSku::getPdId, distinctPdIds))
                .stream().map(PdInfoSku::getSkuPdId).collect(Collectors.toList());
    }

    private InventorySkuSnapshotItemDto toSnapshot(PdInfoSpu spu, PdInfoSku sku, PdInfoDetail detail,
                                                    PdInfoInventory inventory) {
        InventorySkuSnapshotItemDto target = new InventorySkuSnapshotItemDto();
        target.setSkuPdId(sku.getSkuPdId());
        target.setSourceVersion(sku.getWmsSyncVersion());
        target.setPdId(spu.getPdId());
        target.setSkuCode(requiredText(sku.getSkuPdCode(), "SKU 编码不能为空: " + sku.getSkuPdId()));
        target.setProductCode(spu.getPdCode());
        target.setProductName(spu.getPdCnName());
        target.setProductModel(spu.getPdCnModel());
        target.setProductSpecification(spu.getSpecsCnName());
        target.setSkuName(spu.getPdCnName());
        target.setSpecification(spu.getSpecsCnName());
        target.setReplenishSpecs(sku.getReplenishSpecs());
        target.setMeterUnitId(detail.getMeterUnitId());
        target.setMeterUnitNameCn(requiredText(detail.getMeterUnitName(), "产品计量单位名称未维护: " + sku.getSkuPdId()));
        target.setMeterUnitNameEn(detail.getMeterUnitEnName());
        target.setMeterUnitSymbol(detail.getMeterUnitSymbol());
        target.setDefaultWarehouseId(inventory.getWarehouseId());
        target.setInboundInspectionType(inventory.getInWarehouseType());
        target.setInboundInspectionRatio(inventory.getInWarehouseProportion());
        target.setOutboundInspectionType(inventory.getOutWarehouseType());
        target.setOutboundInspectionRatio(inventory.getOutWarehouseProportion());
        target.setOutboundInspectionDays(inventory.getOutWarehouseDay());
        target.setExpiryEnabled(require(inventory.getExpiryEnabled(), "效期管理状态未维护: " + sku.getSkuPdId()));
        target.setShelfLifeDays(inventory.getSellByDate());
        target.setStatus(toWmsSkuStatus(sku.getIsEnabled(), sku.getSkuPdId()));

        return target;
    }

    private Integer toWmsSkuStatus(Integer erpStatus, Long skuPdId) {
        if (erpStatus == null || (erpStatus != ERP_ENABLED && erpStatus != ERP_DISABLED)) {
            throw invalidSnapshot("SKU 启用状态非法: " + skuPdId);
        }
        return erpStatus == ERP_ENABLED ? WMS_ENABLED : WMS_DISABLED;
    }

    private <T> T require(T value, String message) {
        if (value == null) {
            throw invalidSnapshot(message);
        }
        return value;
    }

    private String requiredText(String value, String message) {
        if (StrUtil.isBlank(value)) {
            throw invalidSnapshot(message);
        }
        return value;
    }

    private void assertAllPresent(List<Long> ids, Map<Long, PdInfoSku> itemById, String message) {
        if (ids.stream().anyMatch(id -> !itemById.containsKey(id))) {
            throw invalidSnapshot(message);
        }
    }

    private ServiceException invalidSnapshot(String message) {
        return new ServiceException(new ErrorCodeModel(500, "WMS SKU 快照组装失败: " + message));
    }
}
