package com.huake.erp.wms.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.enums.DocCategoryAuthTypeEnum;
import com.huake.erp.product.entity.PdBaseCategory;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.product.service.PdBaseCategoryService;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.ProductCategoryService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.DocCategoryAuthorizeService;
import com.huake.erp.system.service.SysWarehouseService;
import com.huake.erp.wms.dao.WmsSaleReturnEntryMapper;
import com.huake.erp.wms.dao.WmsSaleReturnEntryPositionSelMapper;
import com.huake.erp.wms.dao.WmsSaleReturnEntryProductMapper;
import com.huake.erp.wms.entity.WmsSaleReturnEntry;
import com.huake.erp.wms.entity.WmsSaleReturnEntryPositionSel;
import com.huake.erp.wms.entity.WmsSaleReturnEntryProduct;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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
public class WmsSaleReturnEntryProductService extends ServiceImpl<WmsSaleReturnEntryProductMapper, WmsSaleReturnEntryProduct> {
    @Resource
    private WmsSaleReturnEntryPositionSelMapper entryPositionSelMapper;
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
    private WmsBatchSwitchService batchSwitchService;
    @Resource
    private WmsSaleReturnEntryMapper saleReturnEntryMapper;
    @Resource
    private SysWarehouseService warehouseService;


    /**
     * 批量更新货位信息
     *
     * @param entryProducts 产品行（含仓位行）
     * @param orderId       单据id，统一回填仓位行 order_id
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateFreightSpaces(List<WmsSaleReturnEntryProduct> entryProducts, Long orderId) {
        log.info("Start to update the freight space information of the incoming order,orderId:{}", entryProducts);
        if (CollUtil.isEmpty(entryProducts)) {
            return;
        }
        Long tenantId = SecurityUtil.getUser().getTenantId();
        entryProducts.forEach(p -> {
            List<WmsSaleReturnEntryPositionSel> positionSelList = p.getPositionSelList();
            if (CollUtil.isNotEmpty(positionSelList)) {
                positionSelList.forEach(fs -> {
                    fs.setPositionSelId(IdWorker.getId());
                    fs.setPdRelatedId(p.getId());
                    fs.setTenantId(tenantId);
                    // order_id 建表 NOT NULL：关批次重拆（distributePositionSel 新建行）与前端新增行均不自带
                    // 单据id，历史依赖 DB 回读行自带导致重拆链路插入报 Column 'order_id' cannot be null，须统一回填
                    fs.setOrderId(orderId);
                    // system_batch_no / external_batch_no 建表为 NOT NULL DEFAULT ''，实体显式 set null 会绕过列默认值导致插入失败，须兜底空串
                    fs.setSystemBatchNo(CharSequenceUtil.nullToEmpty(p.getSourceSystemBatchNo()));
                    fs.setSystemBatchType(p.getSourceSystemBatchType());
                    fs.setExternalBatchNo(CharSequenceUtil.nullToEmpty(p.getSourceExternalBatchNo()));
                    fs.setProductionDate(p.getSourceProductionDate());
                    fs.setExpiryDate(p.getSourceExpiryDate());
                });
                p.setPositionSelList(positionSelList);
            }
        });
        // 过滤掉空列表，转为一维列表
        List<WmsSaleReturnEntryPositionSel> freightSpaces = entryProducts.stream()
                .filter(p -> CollUtil.isNotEmpty(p.getPositionSelList()))
                .flatMap(p -> p.getPositionSelList().stream())
                .toList();
        // 获取 entryProducts 中的 ID 列表，并作为查询条件进行删除
        List<Long> delIds = entryProducts.stream().map(WmsSaleReturnEntryProduct::getId).toList();
        entryPositionSelMapper.delete(new LambdaQueryWrapper<WmsSaleReturnEntryPositionSel>()
                .in(WmsSaleReturnEntryPositionSel::getPdRelatedId, delIds));
        // 如果 freightSpaces 不为空，则批量插入
        if (CollUtil.isNotEmpty(freightSpaces)) {
            entryPositionSelMapper.insertAll(freightSpaces);
        }
    }

    /**
     * 与采购入库占位行机制同口径：未启用仓位管理的仓库，产品行仓位为空且入库数量大于 0 时，
     * 按入库数量生成 positionId=0 的占位仓位行，避免提交后组装 WMS 入库请求时报
     * 缺少目标仓位明细。启用仓位管理的仓库仓位由用户显式选择，缺失时由提交校验（45030）
     * 返回业务提示，不生成占位行。
     *
     * @param orderId  单据id
     * @param products 待落库的产品行
     */
    private void fillPlaceholderPositions(Long orderId, List<WmsSaleReturnEntryProduct> products) {
        // 新增链路单头可能尚未落库（前端行自带仓位语义由仓库配置决定），无单头时不处理
        WmsSaleReturnEntry entry = saleReturnEntryMapper.selectById(orderId);
        if (Objects.isNull(entry)) {
            return;
        }
        SysWarehouse warehouse = warehouseService.getById(entry.getWarehouseId());
        // 仅未启用仓位管理的仓库需要占位行兜底
        if (Objects.isNull(warehouse)
                || Objects.equals(EnableDisableEnum.ENABLE.getValue(), warehouse.getPositionManagement())) {
            return;
        }
        for (WmsSaleReturnEntryProduct product : products) {
            if (CollUtil.isNotEmpty(product.getPositionSelList())
                    || Objects.isNull(product.getWarehouseEntryCount())
                    || product.getWarehouseEntryCount().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            // 占位仓位行：仓位id=0、无批次字段，count=该行入库数量，orderId 必填供落位查询关联
            WmsSaleReturnEntryPositionSel placeholder = new WmsSaleReturnEntryPositionSel();
            placeholder.setPositionId(0L);
            placeholder.setCount(product.getWarehouseEntryCount());
            placeholder.setSystemBatchNo("");
            placeholder.setExternalBatchNo("");
            placeholder.setOrderId(orderId);
            placeholder.setTenantId(entry.getTenantId());
            product.setPositionSelList(CollUtil.newArrayList(placeholder));
        }
    }

    /**
     * 根据入库单id查询产品信息
     *
     * @param id 入库单id
     * @return 产品信息分页列表
     */
    public List<WmsSaleReturnEntryProduct> getProductPage(Long id) {
        log.info("Start to query the product information of the incoming order,orderId:{}", id);
        List<Long> userCategoryIds = authorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        List<WmsSaleReturnEntryProduct> entryProducts = baseMapper.getProductByOrderId(id);
        if (CollUtil.isEmpty(entryProducts)) {
            return entryProducts;
        }
        List<Long> pdIds = entryProducts.stream().map(WmsSaleReturnEntryProduct::getPdId).toList();
        List<PdBaseCategory> baseCategories = pdBaseCategoryService.list(new LambdaQueryWrapper<PdBaseCategory>().in(PdBaseCategory::getPdId, pdIds)
                .in(PdBaseCategory::getCategoryId, userCategoryIds));
        if (CollUtil.isEmpty(baseCategories)) {
            return entryProducts;
        }
        setCategoryName(entryProducts);
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(entryProducts, WmsSaleReturnEntryProduct::getPdId, "pdMainPath");
        return entryProducts;
    }

    public Page<WmsSaleReturnEntryProduct> getProductPage(Long id, Page<WmsSaleReturnEntryProduct> page,
                                                          boolean batchEnabled) {
        log.info("Start to page the product information of the incoming order,orderId:{}", id);
        Page<WmsSaleReturnEntryProduct> resultPage = baseMapper.pageByOrderId(page, id, batchEnabled);
        List<WmsSaleReturnEntryProduct> entryProducts = resultPage.getRecords();
        if (CollUtil.isEmpty(entryProducts)) {
            return resultPage;
        }
        List<Long> userCategoryIds = authorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        List<Long> pdIds = entryProducts.stream().map(WmsSaleReturnEntryProduct::getPdId).toList();
        List<PdBaseCategory> baseCategories = pdBaseCategoryService.list(new LambdaQueryWrapper<PdBaseCategory>()
                .in(PdBaseCategory::getPdId, pdIds).in(PdBaseCategory::getCategoryId, userCategoryIds));
        if (CollUtil.isEmpty(baseCategories)) {
            return resultPage;
        }
        setCategoryName(entryProducts);
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(
                entryProducts, WmsSaleReturnEntryProduct::getPdId, "pdMainPath");
        return resultPage;
    }

    /**
     * 按真实产品行批量读取已选仓位。
     *
     * @param products 真实入库产品行
     */
    public void fillPositions(List<WmsSaleReturnEntryProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        List<Long> productIds = products.stream().map(WmsSaleReturnEntryProduct::getId).toList();
        Map<Long, List<WmsSaleReturnEntryPositionSel>> positionMap = entryPositionSelMapper
                .selectProductPagePositions(productIds).stream()
                .collect(Collectors.groupingBy(WmsSaleReturnEntryPositionSel::getPdRelatedId));
        products.forEach(product -> product.setPositionSelList(
                positionMap.getOrDefault(product.getId(), new ArrayList<>())));
    }

    /**
     * 关批次模式：查询按产品和 SKU聚合的仓位并挂到合并行，合并行 id 即分组最小产品行 id。
     *
     * @param orderId  单据id
     * @param products SKU 级合并行
     */
    public void fillSkuAggPositions(Long orderId, List<WmsSaleReturnEntryProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        // 1. 批量读取真实来源行及其仓位，避免仅有仓位的行改变汇总锚点。
        log.debug("读取退货入库汇总仓位，orderId={}，groups={}", orderId, products.size());
        List<WmsSaleReturnEntryProduct> sourceRows = baseMapper.getProductByOrderId(orderId);
        fillPositions(sourceRows);
        Map<String, List<WmsSaleReturnEntryProduct>> groups = sourceRows.stream()
                .collect(Collectors.groupingBy(WmsSaleReturnEntryProduct::groupPdSkuPd));
        // 2. 按业务组挂载一次仓位，隐藏批次不影响真实来源。
        products.forEach(product -> {
            Map<Long, WmsSaleReturnEntryPositionSel> positions = new LinkedHashMap<>();
            for (WmsSaleReturnEntryProduct row : groups.getOrDefault(product.groupPdSkuPd(), List.of())) {
                if (CollUtil.isEmpty(row.getPositionSelList())) {
                    continue;
                }
                for (WmsSaleReturnEntryPositionSel source : row.getPositionSelList()) {
                    WmsSaleReturnEntryPositionSel target = positions.get(source.getPositionId());
                    if (target == null) {
                        target = BeanUtil.copyProperties(source, WmsSaleReturnEntryPositionSel.class);
                        target.setPdRelatedId(product.getId());
                        target.setSystemBatchNo("");
                        target.setExternalBatchNo("");
                        target.setSystemBatchType(null);
                        target.setProductionDate(null);
                        target.setExpiryDate(null);
                        positions.put(target.getPositionId(), target);
                    } else {
                        target.setCount(nvl(target.getCount()).add(nvl(source.getCount())));
                    }
                }
            }
            product.setPositionSelList(new ArrayList<>(positions.values()));
        });
        log.debug("退货入库汇总仓位读取完成，orderId={}，groups={}", orderId, products.size());
    }


    /**
     * 查询入库单产品基本信息
     *
     * @param entryIds 入库单id集合
     * @return #{@value WmsSaleReturnEntryProduct}
     */
    public List<WmsSaleReturnEntryProduct> getProductListByOrderIds(List<Long> entryIds) {
        if (CollUtil.isEmpty(entryIds)) {
            return new ArrayList<>();
        }
        return baseMapper.getProductListByOrderIds(entryIds);
    }

    public List<WmsSaleReturnEntryProduct> getProductByOrderId(Long id) {
        List<WmsSaleReturnEntryProduct> productByOrderId = baseMapper.getProductByOrderId(id);
        List<WmsSaleReturnEntryPositionSel> positionSels = entryPositionSelMapper.selectListByOrderIds(id);
        if (CollUtil.isNotEmpty(positionSels)) {
            Map<Object, List<WmsSaleReturnEntryPositionSel>> map =
                    positionSels.stream().collect(Collectors.groupingBy(WmsSaleReturnEntryPositionSel::getPdRelatedId));
            productByOrderId.forEach(p -> p.setPositionSelList(map.get(p.getId())));
        }
        return productByOrderId;
    }

    /**
     * 根据单据id查询产品
     *
     * @param id 单据id
     * @return 查询结果
     */
    public List<WmsSaleReturnEntryProduct> getProductRespByOrderId(Long id) {
        List<WmsSaleReturnEntryProduct> entryProducts = baseMapper.getProductByOrderId(id);
        if (CollUtil.isEmpty(entryProducts)) {
            return entryProducts;
        }
        //查询关联表
        List<Long> baseProductIdList = entryProducts.stream().map(WmsSaleReturnEntryProduct::getId).collect(Collectors.toList());
        List<WmsSaleReturnEntryPositionSel> positionSels = entryPositionSelMapper.selectListWithAreaIdAndShelfIdByRelatedId(baseProductIdList);
        Map<Long, List<WmsSaleReturnEntryPositionSel>> positionSelMap = positionSels.stream().collect(Collectors.groupingBy(WmsSaleReturnEntryPositionSel::getPdRelatedId));
        for (WmsSaleReturnEntryProduct wmsEntryProduct : entryProducts) {
            if (positionSelMap.containsKey(wmsEntryProduct.getId())) {
                wmsEntryProduct.setPositionSelList(positionSelMap.get(wmsEntryProduct.getId()));
            }
        }
        setCategoryName(entryProducts);
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(entryProducts, WmsSaleReturnEntryProduct::getPdId, "pdMainPath");
        return entryProducts;
    }

    public void setCategoryName(List<WmsSaleReturnEntryProduct> entryProducts) {
        if (CollUtil.isEmpty(entryProducts)) {
            return;
        }
        List<Long> userCategoryIds = authorizeService.getUserCategoryIds(DocCategoryAuthTypeEnum.PRODUCT_CATEGORY);
        List<Long> pdIds = entryProducts.stream().map(WmsSaleReturnEntryProduct::getPdId).toList();
        List<PdBaseCategory> baseCategories = pdBaseCategoryService.list(new LambdaQueryWrapper<PdBaseCategory>().in(PdBaseCategory::getPdId, pdIds)
                .in(PdBaseCategory::getCategoryId, userCategoryIds));
        if (CollUtil.isEmpty(baseCategories)) {
            return;
        }
        Map<Long, List<PdBaseCategory>> pdCategoryMap = baseCategories.stream().collect(Collectors.groupingBy(PdBaseCategory::getPdId));
        List<ProductCategory> categories = productCategoryService.listByIds(userCategoryIds);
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
                                            && categoryList.stream().noneMatch(ca ->
                                            categories.stream().filter(caa ->
                                                    caa.getParentId().equals(c)).map(ProductCategory::getCategoryId).toList().contains(ca.getParentId())))) {
                        return true;
                    }
                    return false;
                }).toList();
                ArrayList<String> leafNameMap = MapUtil.valuesOfKeys(categoryNameMap, leafIds.stream().iterator());
                r.setCategoryName(CharSequenceUtil.join(",", leafNameMap));
            }
        });
    }

    /**
     * 批量更新
     *
     * @param products 产品
     * @param orderId  单据id
     */
    @Transactional(rollbackFor = Exception.class)
    public void editProducts(List<WmsSaleReturnEntryProduct> products, Long orderId) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        // 1. 本次编辑只读一次当前展示模式，旧页面行结构不兼容时拒绝覆盖。
        boolean batchEnabled = batchSwitchService.enabled();
        log.info("销售退货入库保存产品，orderId={}，batchEnabled={}", orderId, batchEnabled);
        if (batchEnabled) {
            // 开启模式必须提交真实行全集；旧关闭模式页面不能静默覆盖部分真实行。
            List<WmsSaleReturnEntryProduct> existing = baseMapper.getProductByOrderId(orderId);
            if (existing.size() != products.size()) {
                throw new ServiceException(WmsErrorCode.SALE_RETURN_ENTRY_SOURCE_CHANGED);
            }
            saveSourceProducts(products, orderId);
            return;
        }
        List<WmsSaleReturnEntryProduct> updates = redistributeSkuRows(products, orderId);
        // 2. 恢复不可变来源后统一保存，重拆仓位仍保留原批次。
        restoreImmutableSourceFields(updates, orderId);
        updateBatchById(updates);
        fillPlaceholderPositions(orderId, updates);
        updateFreightSpaces(updates, orderId);
        log.info("销售退货入库汇总行保存完成，orderId={}，sourceRows={}", orderId, updates.size());
    }

    /**
     * 按真实来源行保存产品和仓位，供检验回填使用，不受当前批次开关影响。
     *
     * @param products 真实来源行集合
     * @param orderId 退货入库单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveSourceProducts(List<WmsSaleReturnEntryProduct> products, Long orderId) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        log.info("销售退货入库真实行保存，orderId={}，sourceRows={}", orderId, products.size());
        restoreImmutableSourceFields(products, orderId);
        updateBatchById(products);
        fillPlaceholderPositions(orderId, products);
        updateFreightSpaces(products, orderId);
    }

    /**
     * 关批次模式：合并行按产品和 SKU匹配单据隐藏批次行并重拆为更新实体。
     *
     * @param skuRows SKU 级合并行
     * @param orderId 单据id
     * @return 隐藏批次行更新实体
     */
    private List<WmsSaleReturnEntryProduct> redistributeSkuRows(List<WmsSaleReturnEntryProduct> skuRows,
                                                                Long orderId) {
        // pdId/skuPdId 为快照关联字段（exist=false），产品表不落库；须经 getProductByOrderId
        // 联查快照填充分组键，直接 list() 查表时分组键恒为 nullnull，SKU 合并行永远匹配不到隐藏批次行
        List<WmsSaleReturnEntryProduct> existingRows = baseMapper.getProductByOrderId(orderId);
        existingRows.sort(Comparator.comparing(WmsSaleReturnEntryProduct::getId));
        Map<Long, WmsSaleReturnEntryProduct> existingById = existingRows.stream()
                .collect(Collectors.toMap(WmsSaleReturnEntryProduct::getId, Function.identity()));
        Map<String, List<WmsSaleReturnEntryProduct>> existingBySku = existingRows.stream()
                .collect(Collectors.groupingBy(WmsSaleReturnEntryProduct::groupPdSkuPd,
                        LinkedHashMap::new, Collectors.toList()));
        if (skuRows.size() != existingBySku.size()) {
            throw new ServiceException(WmsErrorCode.SALE_RETURN_ENTRY_SOURCE_CHANGED);
        }
        WmsSaleReturnEntry entry = saleReturnEntryMapper.selectById(orderId);
        boolean qualifiedCapacity = entry == null
                || !Objects.equals(entry.getEntryType(), WmsEntryTypeEnum.INFERIOR.getEntryType());
        Set<String> visited = new HashSet<>();
        List<WmsSaleReturnEntryProduct> updates = new ArrayList<>();
        for (WmsSaleReturnEntryProduct skuRow : skuRows) {
            WmsSaleReturnEntryProduct anchor = existingById.get(skuRow.getId());
            if (anchor == null) {
                throw new ServiceException(WmsErrorCode.SALE_RETURN_ENTRY_PRODUCT_NOT_EXIST);
            }
            String groupKey = anchor.groupPdSkuPd();
            List<WmsSaleReturnEntryProduct> group = existingBySku.get(groupKey);
            if (!visited.add(groupKey) || !Objects.equals(skuRow.getId(), group.get(0).getId())) {
                throw new ServiceException(WmsErrorCode.SALE_RETURN_ENTRY_SOURCE_CHANGED);
            }
            // 组身份以服务端真实来源为准，不允许客户端伪造 SKU 串组。
            updates.addAll(redistributeGroup(skuRow, group, qualifiedCapacity));
        }
        return updates;
    }

    /**
     * 关批次模式：按行序将 SKU 行的入库数、合格数拆到隐藏批次行，仓位按各行入库分摊量切分归属。
     */
    private List<WmsSaleReturnEntryProduct> redistributeGroup(WmsSaleReturnEntryProduct skuRow,
                                                              List<WmsSaleReturnEntryProduct> group,
                                                              boolean qualifiedCapacity) {
        List<BigDecimal> entryParts = splitByCapacity(group, nvl(skuRow.getWarehouseEntryCount()), qualifiedCapacity);
        List<BigDecimal> arrivalParts = splitByCapacity(group, nvl(skuRow.getArrivalCount()), false);
        BigDecimal qualifiedRemain = nvl(skuRow.getQualifiedNum());
        List<WmsSaleReturnEntryProduct> updates = new ArrayList<>(group.size());
        for (int i = 0; i < group.size(); i++) {
            WmsSaleReturnEntryProduct update = new WmsSaleReturnEntryProduct();
            update.setId(group.get(i).getId());
            update.setWarehouseEntryCount(entryParts.get(i));
            update.setArrivalCount(hasInspectionResult(group.get(i)) ? group.get(i).getArrivalCount() : arrivalParts.get(i));
            BigDecimal qualifiedPart = qualifiedRemain.min(entryParts.get(i));
            qualifiedRemain = qualifiedRemain.subtract(qualifiedPart);
            update.setQualifiedNum(hasInspectionResult(group.get(i)) ? group.get(i).getQualifiedNum() : qualifiedPart);
            copyPriceFields(skuRow, update);
            updates.add(update);
        }
        distributePositionSel(skuRow, updates, entryParts);
        return updates;
    }

    /**
     * 按行序先进先出将总量拆到各行，容量为行订单数量，最后一行兜底承接剩余。
     */
    private List<BigDecimal> splitByCapacity(List<WmsSaleReturnEntryProduct> group, BigDecimal total,
                                            boolean limitByQualified) {
        if (total.signum() < 0) {
            throw new ServiceException(WmsErrorCode.SALE_RETURN_ENTRY_SOURCE_CHANGED);
        }
        List<BigDecimal> parts = new ArrayList<>(group.size());
        BigDecimal remain = total;
        for (int i = 0; i < group.size(); i++) {
            WmsSaleReturnEntryProduct source = group.get(i);
            boolean inspected = limitByQualified && hasInspectionResult(source);
            BigDecimal capacity = inspected ? nvl(source.getQualifiedNum()) : source.getOrderNum();
            BigDecimal part = capacity == null || (i == group.size() - 1 && !inspected)
                    ? remain : remain.min(capacity);
            parts.add(part);
            remain = remain.subtract(part);
        }
        if (remain.signum() > 0) {
            throw new ServiceException(WmsErrorCode.SALE_RETURN_ENTRY_SOURCE_CHANGED);
        }
        return parts;
    }

    /**
     * 关批次模式：仓位按行序与各行入库分摊量切分归属，仓位总量超出入库分摊量时抛出数量不一致异常。
     */
    private void distributePositionSel(WmsSaleReturnEntryProduct skuRow,
                                       List<WmsSaleReturnEntryProduct> updates,
                                       List<BigDecimal> entryParts) {
        List<WmsSaleReturnEntryPositionSel> positions = skuRow.getPositionSelList();
        if (CollUtil.isEmpty(positions)) {
            return;
        }
        int rowIndex = 0;
        BigDecimal freeOnRow = entryParts.get(0);
        for (WmsSaleReturnEntryPositionSel sel : positions) {
            BigDecimal remain = nvl(sel.getCount());
            while (remain.signum() > 0) {
                if (rowIndex >= updates.size()) {
                    throw new ServiceException(WmsErrorCode.PD_SELECT_POS_TOTAL_COUNT_ERROR, skuRow.getPdCode());
                }
                if (freeOnRow.signum() <= 0) {
                    rowIndex++;
                    if (rowIndex < updates.size()) {
                        freeOnRow = entryParts.get(rowIndex);
                    }
                    continue;
                }
                BigDecimal taken = remain.min(freeOnRow);
                WmsSaleReturnEntryPositionSel part = new WmsSaleReturnEntryPositionSel();
                part.setPositionId(sel.getPositionId());
                part.setCount(taken);
                WmsSaleReturnEntryProduct rowUpdate = updates.get(rowIndex);
                if (rowUpdate.getPositionSelList() == null) {
                    rowUpdate.setPositionSelList(new ArrayList<>());
                }
                rowUpdate.getPositionSelList().add(part);
                remain = remain.subtract(taken);
                freeOnRow = freeOnRow.subtract(taken);
            }
        }
    }

    private boolean hasInspectionResult(WmsSaleReturnEntryProduct product) {
        return product.getInspectionResult() != null && product.getInspectionResult() > 0;
    }

    private void copyPriceFields(WmsSaleReturnEntryProduct skuRow, WmsSaleReturnEntryProduct update) {
        if (skuRow.getEntryUnitPrice() != null) {
            update.setEntryUnitPrice(skuRow.getEntryUnitPrice());
        }
        if (skuRow.getEntryCost() != null) {
            update.setEntryCost(skuRow.getEntryCost());
        }
        if (skuRow.getCurrencyId() != null) {
            update.setCurrencyId(skuRow.getCurrencyId());
        }
        if (skuRow.getCurrencyName() != null) {
            update.setCurrencyName(skuRow.getCurrencyName());
        }
    }

    private BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private void restoreImmutableSourceFields(List<WmsSaleReturnEntryProduct> products, Long orderId) {
        List<Long> ids = products.stream().map(WmsSaleReturnEntryProduct::getId)
                .filter(Objects::nonNull).toList();
        if (ids.isEmpty()) {
            throw new ServiceException(WmsErrorCode.SALE_RETURN_ENTRY_PRODUCT_REQUIRED);
        }
        // pdId/skuPdId 为快照关联字段（exist=false），直查产品表恒为 null，回填会把入参产品身份
        // 覆盖丢失（送检链路 editProducts 后再取 pdId 即为 null）；须联查快照，与 redistributeSkuRows 同口径
        Set<Long> idSet = new HashSet<>(ids);
        Map<Long, WmsSaleReturnEntryProduct> existingById = baseMapper.getProductByOrderId(orderId).stream()
                .filter(row -> idSet.contains(row.getId()))
                .collect(Collectors.toMap(WmsSaleReturnEntryProduct::getId, Function.identity()));
        if (ids.size() != products.size() || new HashSet<>(ids).size() != ids.size()
                || existingById.size() != ids.size()) {
            throw new ServiceException(WmsErrorCode.SALE_RETURN_ENTRY_PRODUCT_NOT_EXIST);
        }
        products.forEach(product -> {
            WmsSaleReturnEntryProduct existing = existingById.get(product.getId());
            product.setOrderId(existing.getOrderId());
            product.setPdId(existing.getPdId());
            product.setSkuPdId(existing.getSkuPdId());
            product.setSpuSnapshotId(existing.getSpuSnapshotId());
            product.setSkuSnapshotId(existing.getSkuSnapshotId());
            product.setOrderNum(existing.getOrderNum());
            product.setUnEntryCount(existing.getUnEntryCount());
            if (hasInspectionResult(existing)) {
                product.setArrivalCount(existing.getArrivalCount());
            }
            product.setSourceSaleReturnProductBatchId(existing.getSourceSaleReturnProductBatchId());
            product.setSourceReturnableBatchKey(existing.getSourceReturnableBatchKey());
            product.setSourceOutboundBillType(existing.getSourceOutboundBillType());
            product.setSourceOutboundBillId(existing.getSourceOutboundBillId());
            product.setSourceOutboundBillCode(existing.getSourceOutboundBillCode());
            product.setSourceOutboundLineId(existing.getSourceOutboundLineId());
            product.setSourceSystemBatchNo(existing.getSourceSystemBatchNo());
            product.setSourceSystemBatchType(existing.getSourceSystemBatchType());
            product.setSourceExternalBatchNo(existing.getSourceExternalBatchNo());
            product.setSourceProductionDate(existing.getSourceProductionDate());
            product.setSourceExpiryDate(existing.getSourceExpiryDate());
        });
    }

    /**
     * 保存入库单关联产品&更新入库产品库存信息
     *
     * @param products 实体
     * @param entryId  入库单id
     */
    public void saveEntryProductAndFreightSpaces(List<WmsSaleReturnEntryProduct> products, Long entryId) {
        log.info("Start to insert the product information of the incoming order,orderId:{}", entryId);
        if (CollUtil.isEmpty(products)) {
            return;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        List<WmsSaleReturnEntryProduct> saveList = new ArrayList<>();
        List<BizProductPackSnapshot> pdPackageSnapshots = new ArrayList<>();
        products.forEach(p -> {
            p.setOrderId(entryId);
            p.setId(IdWorker.getId());
            p.setTenantId(user.getTenantId());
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
        saveBatch(products);
        updateFreightSpaces(products, entryId);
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
        LambdaQueryWrapper<WmsSaleReturnEntryProduct> lqw = new LambdaQueryWrapper<>();
        lqw.in(WmsSaleReturnEntryProduct::getOrderId, orderIds);
        List<WmsSaleReturnEntryProduct> products = list(lqw);
        List<Long> ids = products.stream().map(WmsSaleReturnEntryProduct::getId).toList();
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
        baseMapper.deleteByIds(ids);
        return BaseResult.ofSuccess();
    }


    public BaseResult<WmsSaleReturnEntryProduct> queryById(Long id) {
        WmsSaleReturnEntryProduct product = baseMapper.getById(id);
        if (Objects.isNull(product)) {
            return BaseResult.ofFail(WmsErrorCode.PRODUCT_INFORMATION_HAS_BEEN_DELETED);
        }
        List<WmsSaleReturnEntryPositionSel> wmsEntryPositionSels = entryPositionSelMapper.selectListByRelatedId(id);
        if (CollUtil.isNotEmpty(wmsEntryPositionSels)) {
            product.setPositionSelList(wmsEntryPositionSels);
        }
        return BaseResult.ofSuccess(product);
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> editProduct(WmsSaleReturnEntryProduct p) {
        updateById(p);
        updateFreightSpaces(CollUtil.toList(p), p.getOrderId());
        return BaseResult.ofSuccess();

    }
}
