package com.huake.erp.pm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.pm.dao.PmProductionReturnEntryProductMapper;
import com.huake.erp.pm.entity.PmProductionReturnEntryPositionSel;
import com.huake.erp.pm.entity.PmProductionReturnEntryProduct;
import com.huake.erp.pm.service.wms.PmProductionReturnEntryReturnableBatchService;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysWarehouseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 生产退料入库单产品服务
 *
 * @author xiaokang
 * @since 2025-07-18
 */
@Slf4j
@Service
public class PmProductionReturnEntryProductService extends ServiceImpl<PmProductionReturnEntryProductMapper, PmProductionReturnEntryProduct> {

    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;

    @Resource
    private PmProductionReturnEntryPositionSelService entryPositionSelService;

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    @Resource
    private PmProductionReturnEntryReturnableBatchService returnableBatchService;

    @Resource
    private SysWarehouseService sysWarehouseService;


    /**
     * 保存入库单关联产品&更新入库产品库存信息
     *
     * @param products 实体
     * @param entryId  入库单id
     * @param entry    退料入库单主体，用于仓库与批次快照复核
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveEntryProductAndFreightSpaces(List<PmProductionReturnEntryProduct> products, Long entryId,
                                                 com.huake.erp.pm.entity.PmProductionReturnEntry entry) {
        log.info("saveEntryProductAndFreightSpaces entryId:{}", entryId);
        if (CollUtil.isEmpty(products)) {
            return;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<PmProductionReturnEntryProduct> saveList = new ArrayList<>();
        // 预生成产品行与快照主键：仓位行按产品行 ID 关联落库，须在 saveBatch 前引用新主键
        products.forEach(p -> {
            p.setId(IdWorker.getId());
            p.setOrderId(entryId);
            p.setTenantId(user.getTenantId());
            // 设置产品快照ID
            p.setSpuSnapshotId(IdWorker.getId());
            p.setSkuSnapshotId(IdWorker.getId());
            saveList.add(p);
        });
        normalizeAndRefresh(entry, products);
        // 生成订单产品快照
        if (CollUtil.isNotEmpty(saveList)) {
            List<BizProductSpuSnapshot> spuSnapshots = BeanUtil.copyToList(saveList, BizProductSpuSnapshot.class);
            List<BizProductSkuSnapshot> skuSnapshots = BeanUtil.copyToList(saveList, BizProductSkuSnapshot.class);
            productSpuSnapshotService.generateSnapshotWithAll(spuSnapshots, skuSnapshots, entryId,
                    BizSourceBillTypeEnum.PRODUCTION_RETURN_ENTRY_SHEET.getValue());
        }
        saveBatch(products);
        updateFreightSpaces(products);
    }

    /**
     * 批量更新货位信息
     *
     * @param entryProducts 产品行集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateFreightSpaces(List<PmProductionReturnEntryProduct> entryProducts) {
        log.info("updateFreightSpaces entryProducts:{}", entryProducts);
        if (CollUtil.isEmpty(entryProducts)) {
            return;
        }
        Long tenantId = SecurityUtil.getUser().getTenantId();
        List<PmProductionReturnEntryPositionSel> freightSpaces = new ArrayList<>();
        for (PmProductionReturnEntryProduct p : entryProducts) {
            List<PmProductionReturnEntryPositionSel> rows = p.getFreightSpaceList();
            if (CollUtil.isEmpty(rows)) {
                // 空列表同样参与旧仓位删除，避免编辑后遗留历史批次落位。
                continue;
            }
            // 先删后插重建仓位行，预生成新主键供 WMS 确认载荷 detailKey 引用
            rows.forEach(row -> {
                row.setPositionSelId(IdWorker.getId());
                row.setPdRelatedId(p.getId());
                row.setTenantId(tenantId);
                row.setOrderId(p.getOrderId());
            });
            freightSpaces.addAll(rows);
        }
        // 获取 entryProducts 中的 ID 列表，并作为查询条件进行删除
        List<Long> delIds = entryProducts.stream().map(PmProductionReturnEntryProduct::getId).toList();
        entryPositionSelService.remove(new LambdaQueryWrapper<PmProductionReturnEntryPositionSel>()
                .in(PmProductionReturnEntryPositionSel::getPdRelatedId, delIds));
        // 如果 freightSpaces 不为空，则批量插入
        if (CollUtil.isNotEmpty(freightSpaces)) {
            entryPositionSelService.saveBatch(freightSpaces);
        }
    }

    /**
     * 编辑产品行：新增行走新增链路，更新行先复核批次快照再整体重建落位，被移除的旧行连同快照与落位清理。
     *
     * @param products 前端提交的产品行集合
     * @param orderId  入库单id
     * @param entry    退料入库单主体，用于仓库与批次快照复核
     */
    @Transactional(rollbackFor = Exception.class)
    public void editProducts(List<PmProductionReturnEntryProduct> products, Long orderId,
                             com.huake.erp.pm.entity.PmProductionReturnEntry entry) {
        log.info("editProducts products:{}, orderId:{}", products, orderId);
        List<Long> upIds = new ArrayList<>();
        List<PmProductionReturnEntryProduct> oldDatas = baseMapper.getProductListByOrderId(orderId);
        List<Long> oldIds = oldDatas.stream().map(PmProductionReturnEntryProduct::getId).toList();
        if (CollUtil.isNotEmpty(products)) {
            List<PmProductionReturnEntryProduct> insertDatas = products.stream()
                    .filter(d -> Objects.isNull(d.getId()) || Objects.equals(d.getId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(insertDatas)) {
                this.saveEntryProductAndFreightSpaces(insertDatas, orderId, entry);
            }
            products.stream().filter(d -> Objects.nonNull(d.getId())
                            && !Objects.equals(d.getId(), NumberConstants.LONG_ZERO))
                    .forEach(product -> upIds.add(product.getId()));
        }
        deleteDatas(oldIds, upIds);

        List<PmProductionReturnEntryProduct> updateProducts = products.stream()
                .filter(product -> product.getId() != null
                        && !Objects.equals(product.getId(), NumberConstants.LONG_ZERO))
                .collect(Collectors.toList());
        if (CollUtil.isNotEmpty(updateProducts)) {
            normalizeAndRefresh(entry, updateProducts);
            updateProducts.forEach(this::updateById);
            updateFreightSpaces(updateProducts);
        }
    }

    private void deleteDatas(List<Long> oldIds, List<Long> upIds) {
        log.info("deleteDatas oldIds:{},upIds:{}", oldIds, upIds);
        // 在被保留模块的联系人信息集合中筛选掉未删除的联系人信息id，剩余的是已删除的
        List<Long> removeIds = oldIds.stream().filter(o -> !upIds.contains(o)).toList();
        if (CollUtil.isNotEmpty(removeIds)) {
            // 查询并删除快照产品快照信息
            List<PmProductionReturnEntryProduct> wmsEntryProducts = baseMapper.selectByIds(removeIds);
            List<Long> spuSnapshotIds = wmsEntryProducts.stream().map(PmProductionReturnEntryProduct::getSpuSnapshotId).collect(Collectors.toList());
            List<Long> skuSnapshotIds = wmsEntryProducts.stream().map(PmProductionReturnEntryProduct::getSkuSnapshotId).collect(Collectors.toList());
            productSpuSnapshotService.deleteSnapshotByIds(spuSnapshotIds, skuSnapshotIds);
            // 产品行删除前显式删除批次/仓位落位，避免依赖数据库外键或遗留孤儿明细。
            entryPositionSelService.remove(new LambdaQueryWrapper<PmProductionReturnEntryPositionSel>()
                    .in(PmProductionReturnEntryPositionSel::getPdRelatedId, removeIds));
            // 删除入库单产品关联数据
            removeByIds(removeIds);
        }
    }


    /**
     * 查询入库单产品行并装载“批次 + 仓位”仓位行。
     *
     * @param entryId 入库单id
     * @return 产品行集合，每行携带 freightSpaceList
     */
    public List<PmProductionReturnEntryProduct> getEntryProductList(Long entryId) {
        List<PmProductionReturnEntryProduct> entryProducts = baseMapper.getProductListByOrderId(entryId);
        if (CollUtil.isNotEmpty(entryProducts)) {
            List<PmProductionReturnEntryPositionSel> positionSels = entryPositionSelService.getProductPosByOrderId(entryId);
            Map<Long, List<PmProductionReturnEntryPositionSel>> productPosMap = positionSels.stream()
                    .collect(Collectors.groupingBy(PmProductionReturnEntryPositionSel::getPdRelatedId));
            entryProducts.forEach(p -> p.setFreightSpaceList(productPosMap.getOrDefault(p.getId(), new ArrayList<>())));
        }
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(entryProducts, PmProductionReturnEntryProduct::getPdId, "pdMainPath");
        return entryProducts;
    }

    /**
     * 后端依据真实仓库配置归一化目标仓位，再覆盖来源批次的实时数量快照。
     */
    private void normalizeAndRefresh(com.huake.erp.pm.entity.PmProductionReturnEntry entry,
                                     List<PmProductionReturnEntryProduct> products) {
        SysWarehouse warehouse = sysWarehouseService.getById(entry.getWarehouseId());
        if (warehouse == null || Objects.equals(EnableDisableEnum.DISABLE.getValue(), warehouse.getWarehouseStatus())) {
            throw new ServiceException(PmErrorCode.RETURN_ENTRY_WAREHOUSE_INVALID);
        }
        boolean positionEnabled = Objects.equals(EnableDisableEnum.ENABLE.getValue(), warehouse.getPositionManagement());
        for (PmProductionReturnEntryProduct product : products) {
            List<PmProductionReturnEntryPositionSel> positions = product.getFreightSpaceList();
            if (CollUtil.isEmpty(positions)) {
                throw new ServiceException(PmErrorCode.RETURN_ENTRY_PRODUCT_BATCH_REQUIRED);
            }
            LinkedHashMap<String, PmProductionReturnEntryPositionSel> merged = new LinkedHashMap<>();
            for (PmProductionReturnEntryPositionSel position : positions) {
                if (position.getCount() == null || position.getCount().signum() <= 0) {
                    throw new ServiceException(PmErrorCode.RETURN_ENTRY_QUANTITY_NOT_POSITIVE);
                }
                if (!positionEnabled) {
                    position.setPositionId(0L);
                    position.setPositionCode(null);
                } else if (position.getPositionId() == null || position.getPositionId() <= 0) {
                    throw new ServiceException(PmErrorCode.RETURN_ENTRY_POSITION_REQUIRED);
                }
                String batchKey = position.getSourceReturnableBatchKey();
                if (batchKey == null || batchKey.isBlank()) {
                    throw new ServiceException(PmErrorCode.RETURN_ENTRY_SOURCE_BATCH_KEY_REQUIRED);
                }
                String key = batchKey + ":" + position.getPositionId();
                PmProductionReturnEntryPositionSel existing = merged.putIfAbsent(key, position);
                if (existing != null) {
                    existing.setCount(existing.getCount().add(position.getCount()));
                }
            }
            product.setFreightSpaceList(new ArrayList<>(merged.values()));
        }
        returnableBatchService.refreshAndValidate(entry, products);
    }

}
