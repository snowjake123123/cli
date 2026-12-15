package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.vo.req.pd.BizProductPackageSnapshotReqVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.enums.DocCategoryAuthTypeEnum;
import com.huake.erp.product.entity.PdBaseCategory;
import com.huake.erp.product.service.PdBaseCategoryService;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.service.ProductCategoryService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.DocCategoryAuthorizeService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.dao.WmsEntryBaseMapper;
import com.huake.erp.wms.dao.WmsEntryPositionSelMapper;
import com.huake.erp.wms.dao.WmsEntryProductMapper;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryPositionSel;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.vo.resp.WmsEntryProductRespVo;
import com.huake.erp.wms.vo.resp.trace.WmsEntryProductSourceOrderVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 出入库单产品信息
 *
 * @author kimi
 * @since 2023-04-26
 **/
@Service
@Slf4j
public class WmsEntryProductService extends ServiceImpl<WmsEntryProductMapper, WmsEntryProduct> {
    @Resource
    private WmsEntryBaseMapper entryBaseMapper;
    @Resource
    private WmsEntryPositionSelMapper entryPositionSelMapper;
    @Resource
    private SysWarehouseService warehouseService;
    @Resource
    private DocCategoryAuthorizeService authorizeService;
    @Resource
    private ProductCategoryService productCategoryService;
    @Resource
    private PdBaseCategoryService pdBaseCategoryService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;
    @Resource
    private BizProductPackSnapshotService productPackSnapshotService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;

    private static void buildPackageSnapshot(Long purchaseId,
                                             List<BizProductPackSnapshot> pdPackageSnapshots,
                                             WmsEntryProduct product) {
        BizProductPackSnapshot pdPackageSnapshot = new BizProductPackSnapshot();
        BeanUtil.copyProperties(product, pdPackageSnapshot);
        pdPackageSnapshot.setOrderId(purchaseId);
        pdPackageSnapshot.setOrderType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        pdPackageSnapshot.setPdPackageId(product.getPdPackageId());
        pdPackageSnapshot.setPdPackageSnapshotId(IdWorker.getId());
        pdPackageSnapshots.add(pdPackageSnapshot);

        product.setPackageSnapshotId(pdPackageSnapshot.getPdPackageSnapshotId());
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
                // 查询并删除快照产品快照信息
                List<WmsEntryProduct> wmsEntryProducts = baseMapper.selectByIds(removeIds);
                List<Long> spuSnapshotIds = wmsEntryProducts.stream()
                        .filter(e -> !e.getIsRelateSourceOrder())
                        .map(WmsEntryProduct::getSpuSnapshotId)
                        .collect(Collectors.toList());
                List<Long> skuSnapshotIds = wmsEntryProducts.stream()
                        .filter(e -> !e.getIsRelateSourceOrder())
                        .map(WmsEntryProduct::getSkuSnapshotId)
                        .collect(Collectors.toList());
                productSpuSnapshotService.deleteSnapshotByIds(spuSnapshotIds, skuSnapshotIds);
                // 删除入库单产品关联数据
                removeByIds(removeIds);
                entryPositionSelMapper.delete(new LambdaQueryWrapper<WmsEntryPositionSel>()
                        .in(WmsEntryPositionSel::getOrderRelatedId, removeIds));
            }
        }
    }


    /**
     * 批量更新货位信息
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateFreightSpaces(List<WmsEntryProduct> entryProducts) {
        log.info("Start to update the freight space information of the incoming order,orderId:{}", entryProducts);
        if (CollUtil.isEmpty(entryProducts)) {
            return;
        }
        Long tenantId = SecurityUtil.getUser().getTenantId();
        // 质检拆分单（次品/赠品）已不继承父实收批次（TX-097 下线），所有单据仓位行系统批次一律清空、由 WMS 收货生成
        entryProducts.forEach(p -> {
            List<WmsEntryPositionSel> positionList = normalizePositionList(p, tenantId);
            p.setFreightSpaceList(positionList);
        });
        // 转为一维列表；未启用仓位管理的产品也会生成 positionId=0 的记录
        List<WmsEntryPositionSel> freightSpaces = entryProducts.stream()
                .flatMap(p -> p.getFreightSpaceList().stream())
                .toList();
        // 获取 entryProducts 中的 ID 列表，并作为查询条件进行删除
        List<Long> delIds = entryProducts.stream().map(WmsEntryProduct::getId).toList();
        entryPositionSelMapper.delete(new LambdaQueryWrapper<WmsEntryPositionSel>()
                .in(WmsEntryPositionSel::getOrderRelatedId, delIds));
        // 如果 freightSpaces 不为空，则批量插入
        if (CollUtil.isNotEmpty(freightSpaces)) {
            entryPositionSelMapper.insertAll(freightSpaces);
        }
    }

    /**
     * 质检拆分单仓位行的继承批次恢复逻辑已于 2026-09-28 随 TX-097 契约下线删除：
     * 拆分单（次品/赠品）与普通入库一致，仓位系统批次由 WMS 收货时新建。
     */

    private List<WmsEntryPositionSel> normalizePositionList(WmsEntryProduct product, Long tenantId) {
        boolean positionManagementEnabled = isPositionManagementEnabled(product);
        List<WmsEntryPositionSel> positionList = product.getFreightSpaceList();
        if (!positionManagementEnabled && CollUtil.isEmpty(positionList)) {
            WmsEntryPositionSel defaultPosition = new WmsEntryPositionSel();
            defaultPosition.setPositionSelId(IdWorker.getId());
            defaultPosition.setOrderRelatedId(product.getId());
            defaultPosition.setPositionId(0L);
            defaultPosition.setExternalBatchNo("");
            // 系统批次号列 NOT NULL，批次关闭时归一为空字符串
            defaultPosition.setSystemBatchNo("");
            defaultPosition.setCount(Objects.requireNonNullElse(product.getWarehouseEntryCount(), BigDecimal.ZERO));
            defaultPosition.setTenantId(tenantId);
            return CollUtil.newArrayList(defaultPosition);
        }
        if (CollUtil.isEmpty(positionList)) {
            return CollUtil.newArrayList();
        }
        Map<String, WmsEntryPositionSel> positionMap = new LinkedHashMap<>();
        positionList.forEach(position -> {
            if (positionManagementEnabled && (Objects.isNull(position.getPositionId())
                    || position.getPositionId().compareTo(NumberConstants.LONG_ZERO) <= 0)) {
                // 启用仓位管理的仓库仓位id必填且大于0（覆盖新增链路未走 checkProduct 的场景）
                throw new ServiceException(WmsErrorCode.WAREHOUSE_ENABLED_POS_MANAGEMENT_ERROR);
            }
            if (!positionManagementEnabled) {
                // 未启用仓位管理时允许不传仓位id（仓库级外部批次），所有行都归属 0 仓位。
                position.setPositionId(0L);
                position.setPositionCode(null);
            }
            position.setPositionSelId(IdWorker.getId());
            position.setOrderRelatedId(product.getId());
            position.setTenantId(tenantId);
            position.setExternalBatchNo(Objects.toString(position.getExternalBatchNo(), "").trim());
            // 系统批次号由 WMS 收货生成（含质检拆分单），前端回传一律清空
            position.setSystemBatchNo("");
            position.setSystemBatchType(null);
            position.setSourceReceiptBatchKey(null);
            position.setCount(Objects.requireNonNullElse(position.getCount(), BigDecimal.ZERO));
            String key = position.getPositionId()
                    + "|" + position.getExternalBatchNo()
                    + "|" + position.getSystemBatchNo()
                    + "|" + Objects.toString(position.getProductionDate(), "")
                    + "|" + Objects.toString(position.getExpiryDate(), "");
            WmsEntryPositionSel old = positionMap.get(key);
            if (Objects.isNull(old)) {
                positionMap.put(key, position);
            } else {
                old.setCount(old.getCount().add(position.getCount()));
            }
        });
        return new ArrayList<>(positionMap.values());
    }

    /**
     * 自动提交前，将未启用仓位管理仓库的 0 仓位占位行数量与最终入库数量对齐。
     * <p>
     * 入库单创建时会为未启用仓位管理的仓库生成 count=0 的占位仓位行（创建时入库数量尚未确定），
     * 工厂直发等自动提交链路随后把入库数量覆写为发货数量，占位行数量若不同步刷新，
     * 仓位合计校验（45031）会因占位行合计与入库数量不等而误报。
     * 仅处理仓位行全部为占位行（仓位id=0、无外部批次、无生产/失效日期、无实收批次引用）
     * 且合计与入库数量不一致的产品；存在外部批次拆分等真实仓位数据时不做调整，交由校验逻辑如实报错。
     *
     * @param warehouseId 入库单当前仓库id
     * @param products    入库单产品（需已加载数据库中的仓位行）
     */
    public void refreshPlaceholderPositions(Long warehouseId, List<WmsEntryProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        SysWarehouse warehouse = warehouseService.getById(warehouseId);
        // 启用仓位管理的仓库由用户显式选择仓位，不存在占位行机制，不处理
        if (Objects.isNull(warehouse) || Objects.equals(EnableDisableEnum.ENABLE.getValue(), warehouse.getPositionManagement())) {
            return;
        }
        List<WmsEntryProduct> refreshList = new ArrayList<>();
        for (WmsEntryProduct product : products) {
            List<WmsEntryPositionSel> freightSpaceList = product.getFreightSpaceList();
            if (CollUtil.isEmpty(freightSpaceList)
                    || !freightSpaceList.stream().allMatch(this::isPlaceholderPosition)) {
                continue;
            }
            BigDecimal total = freightSpaceList.stream().map(WmsEntryPositionSel::getCount)
                    .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal entryCount = Objects.requireNonNullElse(product.getWarehouseEntryCount(), BigDecimal.ZERO);
            if (total.compareTo(entryCount) == 0) {
                continue;
            }
            // 清空后由 updateFreightSpaces 按最终入库数量重建 0 仓位占位行
            product.setFreightSpaceList(CollUtil.newArrayList());
            refreshList.add(product);
        }
        if (CollUtil.isNotEmpty(refreshList)) {
            updateFreightSpaces(refreshList);
        }
    }

    /**
     * 判断仓位行是否为未启用仓位管理仓库的占位行（无仓位、无外部批次、无效期、无实收批次引用）。
     *
     * @param position 仓位行
     * @return 是否占位行
     */
    private boolean isPlaceholderPosition(WmsEntryPositionSel position) {
        boolean noPosition = Objects.isNull(position.getPositionId())
                || position.getPositionId().compareTo(NumberConstants.LONG_ZERO) <= 0;
        return noPosition
                && StrUtil.isBlank(position.getExternalBatchNo())
                && Objects.isNull(position.getProductionDate())
                && Objects.isNull(position.getExpiryDate())
                && StrUtil.isBlank(position.getSourceReceiptBatchKey());
    }

    private boolean isPositionManagementEnabled(WmsEntryProduct product) {
        Long warehouseId = product.getWarehouseId();
        if (Objects.isNull(warehouseId) && Objects.nonNull(product.getOrderId())) {
            WmsEntryBase entryBase = entryBaseMapper.selectById(product.getOrderId());
            if (Objects.nonNull(entryBase)) {
                warehouseId = entryBase.getWarehouseId();
            }
        }
        if (Objects.isNull(warehouseId)) {
            return false;
        }
        SysWarehouse warehouse = warehouseService.getById(warehouseId);
        return Objects.nonNull(warehouse) && Objects.equals(warehouse.getPositionManagement(), 0);
    }

    /**
     * 根据入库单id查询产品信息
     *
     * @param id 入库单id
     * @return 产品信息分页列表
     */
    public List<WmsEntryProductRespVo> getProductPage(Long id) {
        log.info("Start to query the product information of the incoming order,orderId:{}", id);
        List<Long> userCategoryIds = authorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        List<WmsEntryProductRespVo> entryProducts = baseMapper.getProductListByOrderId(id);
        if (CollUtil.isEmpty(entryProducts)) {
            return entryProducts;
        }
        List<Long> pdIds = entryProducts.stream().map(WmsEntryProduct::getPdId).toList();
        List<PdBaseCategory> baseCategories = pdBaseCategoryService.list(new LambdaQueryWrapper<PdBaseCategory>().in(PdBaseCategory::getPdId, pdIds)
                .in(PdBaseCategory::getCategoryId, userCategoryIds));
        if (CollUtil.isEmpty(baseCategories)) {
            return entryProducts;
        }
        pdInfoSpuService.setCategoryName(pdIds,
                entryProducts,
                SecurityUtil.getUser().isOrgGeneralManager(),
                userCategoryIds,
                WmsEntryProductRespVo::getPdId,
                "categoryName");
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(entryProducts, WmsEntryProduct::getPdId, "pdMainPath");
        return entryProducts;
    }

    public Page<WmsEntryProductRespVo> getProductPage(Long id, Page<WmsEntryProductRespVo> page) {
        log.info("Start to page the product information of the incoming order,orderId:{}", id);
        Page<WmsEntryProductRespVo> resultPage = baseMapper.pageByOrderId(page, id);
        List<WmsEntryProductRespVo> entryProducts = resultPage.getRecords();
        if (CollUtil.isEmpty(entryProducts)) {
            return resultPage;
        }
        List<Long> userCategoryIds = authorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        List<Long> pdIds = entryProducts.stream().map(WmsEntryProduct::getPdId).toList();
        List<PdBaseCategory> baseCategories = pdBaseCategoryService.list(new LambdaQueryWrapper<PdBaseCategory>()
                .in(PdBaseCategory::getPdId, pdIds).in(PdBaseCategory::getCategoryId, userCategoryIds));
        if (CollUtil.isEmpty(baseCategories)) {
            return resultPage;
        }
        pdInfoSpuService.setCategoryName(pdIds, entryProducts, SecurityUtil.getUser().isOrgGeneralManager(),
                userCategoryIds, WmsEntryProductRespVo::getPdId, "categoryName");
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(entryProducts, WmsEntryProduct::getPdId, "pdMainPath");
        return resultPage;
    }

    public void fillPositions(List<WmsEntryProductRespVo> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        List<Long> productIds = products.stream().map(WmsEntryProductRespVo::getId).toList();
        Map<Long, List<WmsEntryPositionSel>> positionMap = entryPositionSelMapper
                .selectProductPagePositions(productIds).stream()
                .collect(Collectors.groupingBy(WmsEntryPositionSel::getOrderRelatedId));
        products.forEach(product -> product.setFreightSpaceList(
                positionMap.getOrDefault(product.getId(), new ArrayList<>())));
    }


    /**
     * 查询入库单产品基本信息
     *
     * @param entryIds 入库单id集合
     */
    public List<WmsEntryProductSourceOrderVo> getProductListByOrderIds(List<Long> entryIds) {
        if (CollUtil.isEmpty(entryIds)) {
            return new ArrayList<>();
        }
        return baseMapper.getProductListByOrderIds(entryIds);
    }

    public List<WmsEntryProduct> getProductByOrderId(Long id) {
        return getProductByOrderId(id, false);
    }

    /**
     * 工厂发货单写入前，在销售订单锁内读取入库单当前可直发数量；普通详情继续使用原查询方法。
     *
     * @param id 入库主键
     * @param currentRead 是否读取入库单最新数量；仅供已取得销售订单锁的写入操作使用
     * @return 含原SKU与仓位的产品行
     */
    public List<WmsEntryProduct> getProductByOrderId(Long id, boolean currentRead) {
        List<WmsEntryProduct> productByOrderId = currentRead ? baseMapper.getCurrentProductListByEntryIds(List.of(id))
                : baseMapper.getProductListByEntryIds(List.of(id));
        List<WmsEntryPositionSel> positionSels = entryPositionSelMapper.selectListByOrderIds(id);
        if (CollUtil.isNotEmpty(positionSels)) {
            Map<Object, List<WmsEntryPositionSel>> map =
                    positionSels.stream().collect(Collectors.groupingBy(WmsEntryPositionSel::getOrderRelatedId));
            productByOrderId.forEach(p -> p.setFreightSpaceList(map.get(p.getId())));
        }
        return productByOrderId;
    }

    /**
     * 根据单据id查询产品
     *
     * @param id 单据id
     * @return 查询结果
     */
    public List<WmsEntryProductRespVo> getProductRespByOrderId(Long id) {
        List<WmsEntryProductRespVo> entryProducts = baseMapper.getProductListByOrderId(id);
        if (CollUtil.isEmpty(entryProducts)) {
            return entryProducts;
        }
        //查询关联表
        List<Long> baseProductIdList = entryProducts.stream().map(WmsEntryProductRespVo::getId).collect(Collectors.toList());
        List<WmsEntryPositionSel> positionSels = entryPositionSelMapper.selectListWithAreaIdAndShelfIdByRelatedId(baseProductIdList);
        Map<Long, List<WmsEntryPositionSel>> positionSelMap = positionSels.stream().collect(Collectors.groupingBy(WmsEntryPositionSel::getOrderRelatedId));
        for (WmsEntryProductRespVo wmsEntryProduct : entryProducts) {
            if (positionSelMap.containsKey(wmsEntryProduct.getId())) {
                wmsEntryProduct.setFreightSpaceList(positionSelMap.get(wmsEntryProduct.getId()));
            }
        }
        pdInfoSpuService.setCategoryName(entryProducts.stream().map(WmsEntryProductRespVo::getPdId).toList(),
                entryProducts,
                SecurityUtil.getUser().isOrgGeneralManager(),
                authorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY),
                WmsEntryProductRespVo::getPdId,
                "categoryName");
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(entryProducts, WmsEntryProduct::getPdId, "pdMainPath");
        return entryProducts;
    }

    /**
     * 批量更新
     *
     * @param products 产品
     * @param orderId  单据id
     */
    @Transactional(rollbackFor = Exception.class)
    public void editProducts(List<WmsEntryProduct> products, Long orderId) {
        log.info("Start to update the product information of the incoming order,orderId:{}", orderId);
        List<Long> upIds = new ArrayList<>();
        List<WmsEntryProductRespVo> oldDatas = baseMapper.getProductListByOrderId(orderId);
        List<Long> oldIds = oldDatas.stream().map(WmsEntryProduct::getId).toList();
        List<Long> deletePackageSnapshotIds = new ArrayList<>();
        List<BizProductPackSnapshot> pdPackageSnapshots = new ArrayList<>();
        List<BizProductPackageSnapshotReqVo> updatePackageEntityList = new ArrayList<>();
        Map<Long, WmsEntryProduct> oldPdMap = new HashMap<>();
        if (CollUtil.isNotEmpty(oldDatas)) {
            oldPdMap.putAll(oldDatas.stream()
                    .collect(Collectors.toMap(WmsEntryProduct::getId, Function.identity())));
        }
        Map<Long, String> oldSystemBatchNoMap = oldDatas.stream().collect(Collectors.toMap(
                WmsEntryProduct::getId, p -> Objects.toString(p.getSystemBatchNo(), ""),
                (left, right) -> left));
        if (CollUtil.isNotEmpty(products)) {
            List<WmsEntryProduct> insertDatas = products.stream().filter(d -> Objects.isNull(d.getId())
                            || Objects.equals(d.getId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(insertDatas)) {
                this.saveEntryProductAndFreightSpaces(true, insertDatas, orderId);
            }
            List<WmsEntryProduct> updateDatas = products.stream().filter(d -> Objects.nonNull(d.getId())
                            && !Objects.equals(d.getId(), NumberConstants.LONG_ZERO))
                    .toList();
            if (CollUtil.isNotEmpty(updateDatas)) {
                // 产品行系统批次号以库内值为准（与委外/生产入库同口径），前端回传不落库
                updateDatas.forEach(u -> u.setSystemBatchNo(oldSystemBatchNoMap.getOrDefault(u.getId(), "")));
                updateDatas.forEach(product -> {
                    //修改产品包装快照处理
                    if (oldPdMap.containsKey(product.getId())) {
                        WmsEntryProduct oldPd = oldPdMap.get(product.getId());
                        // 新包装快照id为空,说明删除旧包装了
                        if (product.getPackageSnapshotId() == null) {
                            // 新包装不为空，说明有新包装，则生成包装快照
                            if (product.getPdPackageId() != null) {
                                buildPackageSnapshot(orderId, pdPackageSnapshots, product);
                            }
                            // 旧产品中包装快照ID不为空，且是快照所属订单，则删除旧包装快照
                            if (oldPd.getPackageSnapshotId() != null && oldPd.getIsSnapshotOrder()) {
                                deletePackageSnapshotIds.add(oldPd.getPackageSnapshotId());
                            }
                        } else {
                            BizProductPackageSnapshotReqVo productPackSnapshot = new BizProductPackageSnapshotReqVo();
                            productPackSnapshot.setPdPackageSnapshotId(product.getPackageSnapshotId());
                            productPackSnapshot.setPackageModes(product.getPackageModes());
                            updatePackageEntityList.add(productPackSnapshot);
                        }
                        // 旧产品中移除当前已处理产品（修改产品），剩余的产品为需要删除的
                        oldPdMap.remove(oldPd.getId());
                    }
                });
                updateBatchById(updateDatas);
                upIds = updateDatas.stream().map(WmsEntryProduct::getId).toList();
            }
        }
        //被删除产品的包装快照处理
        if (MapUtil.isNotEmpty(oldPdMap)) {
            oldPdMap.forEach((id, oldPd) -> {
                // 包装快照ID不为空，且是快照所属订单，则删除旧包装快照
                if (oldPd.getPackageSnapshotId() != null && oldPd.getIsSnapshotOrder()) {
                    deletePackageSnapshotIds.add(oldPd.getPackageSnapshotId());
                }
            });
        }
        if (CollUtil.isNotEmpty(deletePackageSnapshotIds)) {
            productPackSnapshotService.removeByIds(deletePackageSnapshotIds);
        }
        if (CollUtil.isNotEmpty(pdPackageSnapshots)) {
            productPackSnapshotService.addAndBuildPackageSnapshots(pdPackageSnapshots, SecurityUtil.getUser().getOrgId());
        }
        if (CollUtil.isNotEmpty(updatePackageEntityList)) {
            productPackSnapshotService.updatePackageSnapshots(updatePackageEntityList);
        }
        deleteDatas(CollUtil.isNotEmpty(oldIds), oldIds, upIds);

        updateFreightSpaces(products);

    }

    /**
     * 保存入库单关联产品&更新入库产品库存信息
     *
     * @param products 实体
     * @param entryId  入库单id
     */
    public void saveEntryProductAndFreightSpaces(boolean isCreate, List<WmsEntryProduct> products, Long entryId) {
        log.info("Start to insert the product information of the incoming order,orderId:{}", entryId);
        if (CollUtil.isEmpty(products)) {
            return;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<WmsEntryProduct> saveList = new ArrayList<>();
        List<BizProductPackSnapshot> pdPackageSnapshots = new ArrayList<>();
        products.forEach(p -> {
            p.setOrderId(entryId);
            p.setId(IdWorker.getId());
            p.setTenantId(user.getTenantId());
            // 系统批次号由 WMS 收货确认生成回写，新建产品行草稿期一律为空
            p.setSystemBatchNo("");
            if (isCreate) {
                // 设置产品快照ID
                p.setSpuSnapshotId(IdWorker.getId());
                p.setSkuSnapshotId(IdWorker.getId());
                saveList.add(p);
                // 包装快照处理
                //新增产品的包装快照处理，包装不为空，则需要加包装快照
                if (p.getPdPackageId() != null && p.getPackageSnapshotId() == null) {
                    buildPackageSnapshot(entryId, pdPackageSnapshots, p);
                }
            }
        });
        if (CollUtil.isNotEmpty(pdPackageSnapshots)) {
            productPackSnapshotService.addAndBuildPackageSnapshots(pdPackageSnapshots, user.getOrgId());
        }
        // 生成订单产品快照
        if (CollUtil.isNotEmpty(saveList)) {
            List<BizProductSpuSnapshot> spuSnapshots = BeanUtil.copyToList(saveList, BizProductSpuSnapshot.class);
            List<BizProductSkuSnapshot> skuSnapshots = BeanUtil.copyToList(saveList, BizProductSkuSnapshot.class);
            productSpuSnapshotService.generateSnapshotWithAll(spuSnapshots, skuSnapshots, entryId, BizSourceBillTypeEnum.ENTRY_SHEET.getValue());
        }
        baseMapper.insertBatch(products);
        updateFreightSpaces(products);
    }

    /**
     * 根据单据ids删除
     *
     * @param orderIds 单据ids
     * @return 结果
     */
    public BaseResult<Object> deleteByOrderIds(List<Long> orderIds) {
        log.info("Start to delete the product information of the incoming order,orderId:{}", orderIds);
        if (CollUtil.isEmpty(orderIds)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        LambdaQueryWrapper<WmsEntryProduct> lqw = new LambdaQueryWrapper<>();
        lqw.in(WmsEntryProduct::getOrderId, orderIds);
        List<WmsEntryProduct> products = list(lqw);
        List<Long> ids = products.stream().map(WmsEntryProduct::getId).toList();
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofSuccess();
        }
        entryPositionSelMapper.delete(new LambdaQueryWrapper<WmsEntryPositionSel>()
                .in(WmsEntryPositionSel::getOrderRelatedId, ids));
        return BaseResult.ofSuccess(baseMapper.deleteByIds(ids));
    }

    /**
     * 删除
     *
     * @param ids 主键
     * @return 结果
     */
    public BaseResult<Object> delete(List<Long> ids) {
        log.info("Start to delete the product information of the incoming order,orderId:{}", ids);
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        entryPositionSelMapper.delete(new LambdaQueryWrapper<WmsEntryPositionSel>()
                .in(WmsEntryPositionSel::getOrderRelatedId, ids));
        baseMapper.deleteByIds(ids);
        return BaseResult.ofSuccess();
    }


    public BaseResult<WmsEntryProduct> queryById(Long id) {
        WmsEntryProduct product = baseMapper.getById(id);
        if (Objects.isNull(product)) {
            return BaseResult.ofFail(WmsErrorCode.PRODUCT_INFORMATION_HAS_BEEN_DELETED);
        }
        List<WmsEntryPositionSel> wmsEntryPositionSels = entryPositionSelMapper.selectListByRelatedId(id);
        if (CollUtil.isNotEmpty(wmsEntryPositionSels)) {
            product.setFreightSpaceList(wmsEntryPositionSels);
        }
        return BaseResult.ofSuccess(product);
    }

    /**
     * 入库确认后批量回写系统批次号。
     *
     * <p>走显式列批量更新:实体 packageSnapshotId 配置了 ALWAYS 更新策略,
     * updateBatchById 会把轻量实体中未装载的包装快照 ID 强制刷成 NULL,
     * 导致已完成入库单详情的包装数据丢失。</p>
     *
     * @param products 仅装载行 ID 与系统批次号的产品行
     */
    public void updateSystemBatchNo(List<WmsEntryProduct> products) {
        if (CollUtil.isNotEmpty(products)) {
            baseMapper.updateSystemBatchNoBatch(products);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> editProduct(WmsEntryProduct p) {
        updateById(p);
        updateFreightSpaces(CollUtil.toList(p));
        return BaseResult.ofSuccess();

    }


    public List<WmsEntryProduct> selectFactoryDirectDeliveryByPdIds(Long saleOrderId, List<Long> pdIds) {
        if (Objects.isNull(saleOrderId) || CollUtil.isEmpty(pdIds)) {
            return CollUtil.newArrayList();
        }
        return baseMapper.selectFactoryDirectDeliveryByPdIds(saleOrderId, pdIds);
    }

    /**
     * 根据销售订单id和产品SKUid列表查询工厂直发产品
     *
     * @param saleId      � 销售订单id
     * @param skuPdIdList 产品SKUUid列表
     * @return 工厂直发产品列表
     */
    public List<WmsEntryProduct> selectFactoryDirectDeliveryBySkuPdIds(Long saleId, List<Long> skuPdIdList) {
        if (Objects.isNull(saleId) || CollUtil.isEmpty(skuPdIdList)) {
            return CollUtil.newArrayList();
        }
        return baseMapper.selectFactoryDirectDelivery(saleId, skuPdIdList);
    }

    public List<WmsEntryProduct> getProductListByEntryIds(List<Long> entryIds) {

        return baseMapper.getProductListByEntryIds(entryIds);
    }

    public Map<String, BigDecimal> getNewProductGiftInStorage(List<BizPurchaseOrderProduct> newProducts) {
        List<WmsEntryProduct> products = baseMapper.getNewProductGiftInStorage(newProducts);
        if (CollUtil.isEmpty(products)) {
            return new HashMap<>();
        }
        return products.stream().collect(Collectors.toMap(WmsEntryProduct::getPurchaseSkuPdId, WmsEntryProduct::getWarehouseEntryCount,
                AmountUtil::addSevenPlaces));
    }

    /**
     * 根据来源单据id查询已入库的产品列表
     *
     * @param sourceBillId 来源单据id（如采购订单id）
     * @return 已入库产品列表
     */
    public List<WmsEntryProduct> listAlreadyEntryProductsBySourceBillId(Long sourceBillId) {
        return baseMapper.listAlreadyEntryProductsBySourceBillId(sourceBillId);
    }
}
