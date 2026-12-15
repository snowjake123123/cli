package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.pm.dao.PmOutsourcingEntryMapper;
import com.huake.erp.pm.dao.PmOutsourcingEntryProductMapper;
import com.huake.erp.pm.entity.PmOutsourcingEntry;
import com.huake.erp.pm.entity.PmOutsourcingEntryPositionSel;
import com.huake.erp.pm.entity.PmOutsourcingEntryProduct;
import com.huake.erp.product.entity.PdBaseCategory;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.product.service.PdBaseCategoryService;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.ProductCategoryService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.wms.service.wms.WmsEntryInheritBatchService;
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
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 委外入库单和产品的关联表(PmOutsourcingEntryProduct)表服务实现类
 *
 * @author kimi
 * @since 2025-07-10
 */
@Service
@Slf4j
public class PmOutsourcingEntryProductService extends ServiceImpl<PmOutsourcingEntryProductMapper, PmOutsourcingEntryProduct> implements IService<PmOutsourcingEntryProduct> {
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;
    @Resource
    private PmOutsourcingEntryMapper outsourcingEntryMapper;
    @Resource
    private PmOutsourcingEntryPositionSelService entryPositionSelService;
    @Resource
    private ProductCategoryService productCategoryService;
    @Resource
    private PdBaseCategoryService pdBaseCategoryService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private SysWarehouseService warehouseService;
    @Resource
    private WmsEntryInheritBatchService entryInheritBatchService;

    public void setCategoryName(List<PmOutsourcingEntryProduct> entryProducts) {
        if (CollUtil.isEmpty(entryProducts)) {
            return;
        }
        List<Long> pdIds = entryProducts.stream().map(PmOutsourcingEntryProduct::getPdId).toList();
        List<PdBaseCategory> baseCategories = pdBaseCategoryService.list(new LambdaQueryWrapper<PdBaseCategory>().in(PdBaseCategory::getPdId, pdIds));
        if (CollUtil.isEmpty(baseCategories)) {
            return;
        }
        Map<Long, List<PdBaseCategory>> pdCategoryMap = baseCategories.stream().collect(Collectors.groupingBy(PdBaseCategory::getPdId));
        List<ProductCategory> categories = productCategoryService.listByIds(baseCategories.stream().map(PdBaseCategory::getCategoryId).collect(Collectors.toSet()));
        Set<Long> categoryParentIds = categories.stream().map(ProductCategory::getParentId).collect(Collectors.toSet());
        Map<Long, String> categoryNameMap = categories.stream().collect(Collectors.toMap(ProductCategory::getCategoryId, ProductCategory::getCategoryCnName));
        entryProducts.forEach(r -> {
            // 本产品的分类
            List<PdBaseCategory> pdBaseCategories = pdCategoryMap.get(r.getPdId());
            if (CollUtil.isNotEmpty(pdBaseCategories)) {
                //本产品的分类id
                List<Long> pdCategoryIds = pdBaseCategories.stream().map(PdBaseCategory::getCategoryId).toList();
                //本产品分类
                List<ProductCategory> categoryList = categories.stream().filter(c -> pdCategoryIds.contains(c.getCategoryId())).toList();
                //本产品分类id的父节点
                Set<Long> parentIds = categoryList.stream().map(ProductCategory::getParentId).collect(Collectors.toSet());
                // 获取叶子节点
                List<Long> leafIds = pdCategoryIds.stream().filter(c -> {
                    // 子节点直接跳出
                    if (!categoryParentIds.contains(c)) {
                        return true;
                    }

                    // 为父节点
                    if (
                        //在本产品的分类中不做父节点
                            !parentIds.contains(c)
                                    //并且
                                    &&
                                    //本产品分类中不包含你的子节点
                                    (categoryList.stream().noneMatch(ca -> ca.getParentId().equals(c))
                                            //也不包含你的子节点的子节点
                                            && categoryList.stream().noneMatch(ca -> categories.stream().filter(caa -> caa.getParentId().equals(c))
                                            .map(ProductCategory::getCategoryId).toList().contains(ca.getParentId())))) {
                        return true;
                    }
                    return false;
                }).toList();
                ArrayList<String> leafNameMap = MapUtil.valuesOfKeys(categoryNameMap, leafIds.stream().iterator());
                r.setCategoryName(CharSequenceUtil.join(",", leafNameMap));
            }
        });
    }

    public List<PmOutsourcingEntryProduct> getPdList(Long id) {
        log.info("Start to query the product information of the incoming order,orderId:{}", id);
        List<PmOutsourcingEntryProduct> entryProducts = baseMapper.getProductListByOrderId(id);
        if (CollUtil.isEmpty(entryProducts)) {
            return entryProducts;
        }

        List<PmOutsourcingEntryPositionSel> productPosByOrderId = entryPositionSelService.getProductPosByOrderId(id);
        Map<Long, List<PmOutsourcingEntryPositionSel>> productPosMap = productPosByOrderId.stream().collect(Collectors.groupingBy(PmOutsourcingEntryPositionSel::getPdRelatedId));
        entryProducts.forEach(p -> {
            // 获取本产品的仓位信息
            List<PmOutsourcingEntryPositionSel> productPos = productPosMap.get(p.getId());
            p.setPositionSelList(productPos);
            if (Objects.isNull(p.getEntryCount())) {
                p.setEntryCount(BigDecimal.ZERO);
            }
        });
        setCategoryName(entryProducts);
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(entryProducts, PmOutsourcingEntryProduct::getPdId, "pdMainPath");
        return entryProducts;
    }

    public Page<PmOutsourcingEntryProduct> getPdPage(Long id, Page<PmOutsourcingEntryProduct> page) {
        log.info("Start to page the product information of the incoming order,orderId:{}", id);
        Page<PmOutsourcingEntryProduct> resultPage = baseMapper.pageByOrderId(page, id);
        List<PmOutsourcingEntryProduct> entryProducts = resultPage.getRecords();
        if (CollUtil.isEmpty(entryProducts)) {
            return resultPage;
        }
        entryProducts.forEach(product -> {
            if (Objects.isNull(product.getEntryCount())) {
                product.setEntryCount(BigDecimal.ZERO);
            }
        });
        setCategoryName(entryProducts);
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(
                entryProducts, PmOutsourcingEntryProduct::getPdId, "pdMainPath");
        return resultPage;
    }

    public void fillPositions(List<PmOutsourcingEntryProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        List<Long> productIds = products.stream().map(PmOutsourcingEntryProduct::getId).toList();
        Map<Long, List<PmOutsourcingEntryPositionSel>> positionMap = entryPositionSelService
                .getProductPosByProductIds(productIds).stream()
                .collect(Collectors.groupingBy(PmOutsourcingEntryPositionSel::getPdRelatedId));
        products.forEach(product -> product.setPositionSelList(
                positionMap.getOrDefault(product.getId(), new ArrayList<>())));
    }

    @Transactional(rollbackFor = Exception.class)
    public void editProducts(List<PmOutsourcingEntryProduct> products, Long orderId) {
        log.info("Start to update the product information of the incoming order,orderId:{}", orderId);
        List<Long> upIds = new ArrayList<>();
        List<PmOutsourcingEntryProduct> oldDatas = baseMapper.getProductListByOrderId(orderId);
        List<Long> oldIds = oldDatas.stream().map(PmOutsourcingEntryProduct::getId).toList();
        Map<Long, String> oldSystemBatchNoMap = oldDatas.stream().collect(Collectors.toMap(
                PmOutsourcingEntryProduct::getId,
                p -> Objects.toString(p.getSystemBatchNo(), ""),
                (left, right) -> left));
        if (CollUtil.isNotEmpty(products)) {
            List<PmOutsourcingEntryProduct> insertDatas = products.stream().filter(d -> Objects.isNull(d.getId()) || Objects.equals(d.getId(), NumberConstants.LONG_ZERO)).toList();
            if (CollUtil.isNotEmpty(insertDatas)) {
                this.saveEntryProductAndFreightSpaces(true, insertDatas, orderId);
            }
            List<PmOutsourcingEntryProduct> updateDatas = products.stream().filter(d -> Objects.nonNull(d.getId()) && !Objects.equals(d.getId(), NumberConstants.LONG_ZERO)).toList();
            if (CollUtil.isNotEmpty(updateDatas)) {
                updateDatas.forEach(u -> {
                    u.setSystemBatchNo(oldSystemBatchNoMap.getOrDefault(u.getId(), ""));
                    updateById(u);
                    upIds.add(u.getId());
                });

            }
        }
        deleteDatas(CollUtil.isNotEmpty(oldIds), oldIds, upIds);

        updateFreightSpaces(products);
    }

    private void deleteDatas(boolean oldExist, List<Long> oldIds, List<Long> upIds) {
        log.info("Start to delete the product information of the incoming order,orderId:{}", oldIds);
        // 存在需要操作的数据
        if (oldExist) {
            // 删除数据
            List<Long> removeIds =
                    // 在被保留模块的联系人信息集合中筛选掉未删除的联系人信息id，剩余的是已删除的
                    oldIds.stream().filter(o -> !upIds.contains(o)).toList();
            if (CollUtil.isNotEmpty(removeIds)) {
                // 删除入库单产品关联数据
                removeByIds(removeIds);
                entryPositionSelService.remove(new LambdaQueryWrapper<PmOutsourcingEntryPositionSel>()
                        .in(PmOutsourcingEntryPositionSel::getPdRelatedId, removeIds));
            }
        }
    }

    /**
     * 保存入库单关联产品&更新入库产品库存信息
     *
     * @param products 实体
     * @param entryId  入库单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveEntryProductAndFreightSpaces(boolean isCreate, List<PmOutsourcingEntryProduct> products, Long entryId) {
        log.info("Start to insert the product information of the incoming order,orderId:{}", entryId);
        if (CollUtil.isEmpty(products)) {
            return;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<PmOutsourcingEntryProduct> saveList = new ArrayList<>();
        products.forEach(p -> {
            p.setOrderId(entryId);
            p.setId(IdWorker.getId());
            p.setTenantId(user.getTenantId());
            p.setSystemBatchNo("");
//            if (isCreate) {
//                // 设置产品快照ID
//                p.setSpuSnapshotId(IdWorker.getId());
//                p.setSkuSnapshotId(IdWorker.getId());
//                saveList.add(p);
//            }
        });
//        // 生成订单产品快照
//        if (CollUtil.isNotEmpty(saveList)) {
//            List<BizProductSpuSnapshot> spuSnapshots = BeanUtil.copyToList(saveList, BizProductSpuSnapshot.class);
//            List<BizProductSkuSnapshot> skuSnapshots = BeanUtil.copyToList(saveList, BizProductSkuSnapshot.class);
//            productSpuSnapshotService.generateSnapshotWithAll(spuSnapshots, skuSnapshots, entryId, BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
//        }
        saveBatch(products);
        updateFreightSpaces(products);
    }

    /**
     * 批量更新货位信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateFreightSpaces(List<PmOutsourcingEntryProduct> entryProducts) {
        log.info("Start to update the freight space information of the incoming order,orderId:{}", entryProducts);
        if (CollUtil.isEmpty(entryProducts)) {
            return;
        }
        PmOutsourcingEntry entry = outsourcingEntryMapper.selectById(entryProducts.get(0).getOrderId());
        boolean positionManagementEnabled = isPositionManagementEnabled(entry);
        Long tenantId = SecurityUtil.getUser().getTenantId();
        // 质检拆分单（次品/赠品）已不继承父实收批次（TX-097 下线），仓位行系统批次一律清空、由 WMS 收货生成
        entryProducts.forEach(p -> {
            List<PmOutsourcingEntryPositionSel> freightSpaceList = normalizePositionList(p, positionManagementEnabled);
            freightSpaceList.forEach(fs -> {
                fs.setPositionSelId(IdWorker.getId());
                fs.setPdRelatedId(p.getId());
                fs.setTenantId(tenantId);
                fs.setOrderId(p.getOrderId());
            });
            p.setPositionSelList(freightSpaceList);
        });
        List<Long> delIds = entryProducts.stream().map(PmOutsourcingEntryProduct::getId).toList();
        entryPositionSelService.remove(new LambdaQueryWrapper<PmOutsourcingEntryPositionSel>().in(PmOutsourcingEntryPositionSel::getPdRelatedId, delIds));
        List<PmOutsourcingEntryPositionSel> freightSpaces = entryProducts.stream()
                .flatMap(p -> p.getPositionSelList().stream())
                .toList();
        if (CollUtil.isNotEmpty(freightSpaces)) {
            entryPositionSelService.saveBatch(freightSpaces);
        }
    }

    /**
     * 质检拆分单仓位行的继承批次恢复逻辑已于 2026-09-28 随 TX-097 契约下线删除：
     * 拆分单（次品/赠品）与普通入库一致，仓位系统批次由 WMS 收货时新建。
     */

    private boolean isPositionManagementEnabled(PmOutsourcingEntry entry) {
        if (Objects.isNull(entry)) {
            throw new ServiceException(WmsErrorCode.ENTRY_NOT_EXIST);
        }
        // 质检拆分草稿（次品/赠品）设计上不带仓库，由用户补选仓库后保存/提交时再校验；未选仓库按未启用仓位管理处理
        if (Objects.isNull(entry.getWarehouseId())
                && entryInheritBatchService.isQualitySplitEntry(entry.getSourceEntryId(), entry.getSplitReason())) {
            return false;
        }
        SysWarehouse warehouse = warehouseService.getById(entry.getWarehouseId());
        if (Objects.isNull(warehouse) || Objects.equals(EnableDisableEnum.DISABLE.getValue(), warehouse.getWarehouseStatus())) {
            throw new ServiceException(WmsErrorCode.WAREHOUSE_DELETED_ERROR);
        }
        return Objects.equals(EnableDisableEnum.ENABLE.getValue(), warehouse.getPositionManagement());
    }

    private List<PmOutsourcingEntryPositionSel> normalizePositionList(PmOutsourcingEntryProduct product,
                                                                        boolean positionManagementEnabled) {
        List<PmOutsourcingEntryPositionSel> source = product.getPositionSelList();
        if (CollUtil.isEmpty(source)) {
            if (!positionManagementEnabled) {
                PmOutsourcingEntryPositionSel defaultPosition = new PmOutsourcingEntryPositionSel();
                defaultPosition.setPositionId(0L);
                defaultPosition.setExternalBatchNo("");
                // 系统批次号列 NOT NULL，批次关闭时归一为空字符串
                defaultPosition.setSystemBatchNo("");
                defaultPosition.setCount(Objects.requireNonNullElse(product.getEntryCount(), BigDecimal.ZERO));
                return List.of(defaultPosition);
            }
            return List.of();
        }
        Map<String, PmOutsourcingEntryPositionSel> merged = new LinkedHashMap<>();
        source.forEach(position -> {
            if (positionManagementEnabled && (Objects.isNull(position.getPositionId())
                    || position.getPositionId() <= 0)) {
                // 启用仓位管理的仓库仓位id必填且大于0；未启用时不传仓位id（仓库级外部批次）归属 0 仓位
                throw new ServiceException(WmsErrorCode.WAREHOUSE_ENABLED_POS_MANAGEMENT_ERROR);
            }
            if (!positionManagementEnabled) {
                position.setPositionId(0L);
            }
            position.setExternalBatchNo(Objects.toString(position.getExternalBatchNo(), ""));
            // 系统批次号由 WMS 收货生成（含质检拆分单），前端回传一律清空
            position.setSystemBatchNo("");
            position.setSystemBatchType(null);
            position.setSourceReceiptBatchKey(null);
            position.setCount(Objects.requireNonNullElse(position.getCount(), BigDecimal.ZERO));
            String key = String.join("|",
                    String.valueOf(position.getPositionId()),
                    position.getExternalBatchNo(),
                    position.getSystemBatchNo(),
                    String.valueOf(position.getProductionDate()),
                    String.valueOf(position.getExpiryDate()));
            PmOutsourcingEntryPositionSel current = merged.get(key);
            if (Objects.isNull(current)) {
                merged.put(key, position);
            } else {
                current.setCount(current.getCount().add(position.getCount()));
            }
        });
        return new ArrayList<>(merged.values());
    }

    public List<PmOutsourcingEntryProduct> listAlreadyEntryProductsBySourceBillId(Long sourceBillId) {
        return baseMapper.listAlreadyEntryProductsBySourceBillId(sourceBillId);
    }
}
