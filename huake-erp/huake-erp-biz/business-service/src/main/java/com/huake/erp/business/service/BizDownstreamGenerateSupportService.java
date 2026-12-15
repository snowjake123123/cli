package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.bp.vo.resp.BpSupplierArchivesExtRespVo;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import com.huake.erp.business.vo.resp.BizProductionMaterialRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.service.PmOutsourcingOrderMaterialService;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderProductUpsertVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOrderMaterialDetailRespVo;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 生产、委外下游生成的共享源单和辅料处理。
 *
 * @author sunxk
 * @since 2026-08-25
 */
@Service
@Slf4j
public class BizDownstreamGenerateSupportService {

    @Resource
    private BizProductionOrderBaseService productionOrderService;
    @Resource
    private BizProductionMaterialService productionMaterialService;
    @Resource
    private PmOutsourcingOrderService outsourcingOrderService;
    @Resource
    private PmOutsourcingOrderMaterialService outsourcingMaterialService;
    @Resource
    private PdInfoSkuService skuService;
    @Resource
    private BpSupplierArchivesService supplierArchivesService;
    @Resource
    private BizDownstreamOrderGuardService guardService;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 校验源单是否存在可生成指定目标类型的产品。
     *
     * @param sourceType 源单类型
     * @param sourceId   源单主键
     * @param targetType 目标单据类型
     * @return 校验错误，校验通过返回 {@code null}
     */
    public ErrorCodeModel validateForTarget(Integer sourceType, Long sourceId, Integer targetType) {
        BaseResult<BizDownstreamGenerateContext> result = prepareMaterialContext(sourceType, sourceId, targetType);
        if (!result.isSuccess()) {
            return result.errorCode();
        }
        BizDownstreamGenerateContext context = result.getData();
        return context.getMaterialGroups().isEmpty()
                ? BusinessCenterErrorCode.BIZ_DOWNSTREAM_MATERIAL_NOT_EXISTS : null;
    }

    /**
     * 准备生产订单生成采购订单所需的辅料数据。
     *
     * @param sourceId 源单主键
     * @return 按供货商分组的辅料采购数据
     */
    public BaseResult<BizDownstreamGenerateContext> prepareProductionPurchase(Long sourceId) {
        return prepareMaterialContext(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), sourceId,
                BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
    }

    /**
     * 准备委外订单生成采购订单所需的辅料数据。
     *
     * @param sourceId 源单主键
     * @return 按供货商分组的辅料采购数据
     */
    public BaseResult<BizDownstreamGenerateContext> prepareOutsourcingPurchase(Long sourceId) {
        return prepareMaterialContext(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), sourceId,
                BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
    }

    /**
     * 准备生产或委外订单生成委外订单所需的辅料数据。
     *
     * @param sourceType 源单类型
     * @param sourceId   源单主键
     * @return 按供货商分组的委外数据
     */
    public BaseResult<BizDownstreamGenerateContext> prepareOutsourcing(Integer sourceType, Long sourceId) {
        return prepareMaterialContext(sourceType, sourceId, BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
    }

    /**
     * 加载、校验并过滤源单辅料，形成供应商分组。
     *
     * @param sourceType 源单类型
     * @param sourceId   源单主键
     * @return 下游生成上下文
     */
    private BaseResult<BizDownstreamGenerateContext> prepareMaterialContext(Integer sourceType, Long sourceId,
                                                                            Integer targetSupplierType) {
        BizDownstreamSourceData source = loadSource(sourceType, sourceId);
        if (source == null) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        ErrorCodeModel validationError = validateSource(source);
        if (validationError != null) {
            return BaseResult.ofFail(validationError);
        }
        loadMaterials(source);
        List<BizDownstreamMaterialData> sourceMaterials = source.getMaterials();
        Map<Long, PdSkuPageVo> skuMap = loadSkuMap(sourceMaterials);
        enrichMaterials(source, skuMap);
        ErrorCodeModel materialError = validateMaterialSkus(source);
        if (materialError != null) {
            return BaseResult.ofFail(materialError);
        }
        if (sourceMaterials.isEmpty()) {
            return BaseResult.ofSuccess(new BizDownstreamGenerateContext(source, new LinkedHashMap<>()));
        }
        if (sourceMaterials.stream()
                .filter(material -> Objects.equals(material.getConvertSupplierType(), targetSupplierType))
                .toList().isEmpty()) {
            log.warn("[下游生成类型过滤] 无匹配产品，源单类型={}, 源单ID={}, 目标供货商类型={}", sourceType, sourceId, targetSupplierType);
            Locale locale = UserLocaleContextHolder.getLocale();
            String orderName = i18nConverter.convertConstant(targetSupplierType, locale);
            throw new ServiceException(BusinessCenterErrorCode.BIZ_DOWNSTREAM_PRODUCT_TYPE_NOT_MATCH, orderName);
        }
        List<BizDownstreamMaterialData> materials = filterMaterials(sourceMaterials);
        if (materials.isEmpty()) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_DOWNSTREAM_MATERIAL_STOCK_SUFFICIENT);
        }
        int eligibleCount = materials.size();
        materials = materials.stream()
                .filter(material -> Objects.equals(material.getConvertSupplierType(), targetSupplierType))
                .toList();
        log.info("[下游生成类型过滤] 源单类型={}, 源单ID={}, 目标供货商类型={}, 过滤前数量={}, 匹配数量={}, 过滤数量={}",
                sourceType, sourceId, targetSupplierType, eligibleCount, materials.size(),
                eligibleCount - materials.size());
        if (materials.isEmpty()) {
            log.warn("[下游生成类型过滤] 无匹配产品，源单类型={}, 源单ID={}, 目标供货商类型={}", sourceType, sourceId, targetSupplierType);
            Locale locale = UserLocaleContextHolder.getLocale();
            String orderName = i18nConverter.convertConstant(targetSupplierType, locale);
            throw new ServiceException(BusinessCenterErrorCode.BIZ_DOWNSTREAM_PRODUCT_TYPE_NOT_MATCH, orderName);
        }
        ErrorCodeModel supplierError = validateMaterialSuppliers(materials);
        if (supplierError != null) {
            return BaseResult.ofFail(supplierError);
        }
        return BaseResult.ofSuccess(new BizDownstreamGenerateContext(source, groupMaterials(materials)));
    }

    private ErrorCodeModel validateSource(BizDownstreamSourceData source) {
        return guardService.validate(source.getStatus(), source.getFrozen(), source.getPreparedBy(),
                source.getFlowStatus(), source.getId());
    }

    private void enrichMaterials(BizDownstreamSourceData source, Map<Long, PdSkuPageVo> skuMap) {
        source.getMaterials().forEach(material -> {
            material.setSku(skuMap.get(material.getSkuPdId()));
            material.setSupplierId(material.getSku() == null ? null : material.getSku().getSupplierId());
            material.setStock(source.getMaterialStocks().get(material.getSkuPdId()));
        });
    }

    private ErrorCodeModel validateMaterialSkus(BizDownstreamSourceData source) {
        if (source.getMaterials().stream().anyMatch(material ->
                !JHLongUtil.isNotNullOrZero(material.getSkuPdId()) || material.getSku() == null)) {
            return BusinessCenterErrorCode.BIZ_DOWNSTREAM_SUPPLIER_NOT_EXIST;
        }
        return null;
    }

    private ErrorCodeModel validateMaterialSuppliers(List<BizDownstreamMaterialData> materials) {
        if (materials.stream().anyMatch(material -> !JHLongUtil.isNotNullOrZero(material.getSupplierId()))) {
            return BusinessCenterErrorCode.BIZ_DOWNSTREAM_SUPPLIER_NOT_EXIST;
        }
        return null;
    }

    /**
     * 根据分组数据解析供应商档案。
     *
     * @param supplierId 供应商主键
     * @param source     源单快照
     * @param materials  辅料数据
     * @return 供应商档案
     */
    public PdSkuPageVo supplier(Long supplierId, BizDownstreamSourceData source,
                                List<BizDownstreamMaterialData> materials) {
        PdSkuPageVo supplier = materials.stream()
                .filter(item -> Objects.equals(item.getSupplierId(), supplierId))
                .map(BizDownstreamMaterialData::getSku)
                .filter(Objects::nonNull)
                .findFirst().orElse(null);
        if (supplier == null && Objects.equals(source.getSupplierId(), supplierId)) {
            supplier = supplierFromArchive(supplierId);
        }
        if (supplier != null && (!Objects.equals(supplier.getSupplierId(), supplierId)
                || CharSequenceUtil.isBlank(supplier.getSupplierCode())
                || CharSequenceUtil.isBlank(supplier.getSupplierName()))) {
            supplier = supplierFromArchive(supplierId);
        }
        if (supplier == null || CharSequenceUtil.isBlank(supplier.getSupplierCode())
                || CharSequenceUtil.isBlank(supplier.getSupplierName())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_DOWNSTREAM_SUPPLIER_NOT_EXIST);
        }
        return supplier;
    }

    /**
     * 从供应商档案获取生成下游所需的供应商信息。
     *
     * @param supplierId 供应商主键
     * @return 供应商信息，不存在时返回 {@code null}
     */
    private PdSkuPageVo supplierFromArchive(Long supplierId) {
        BaseResult<BpSupplierArchivesExtRespVo> archiveResult = supplierArchivesService.getById(supplierId);
        if (!archiveResult.isSuccess() || archiveResult.getData() == null) {
            return null;
        }
        BpSupplierArchivesBase archive = archiveResult.getData();
        PdSkuPageVo supplier = new PdSkuPageVo();
        supplier.setSupplierId(archive.getSupplierId());
        supplier.setSupplierCode(archive.getSupplierCode());
        supplier.setSupplierName(archive.getSupplierName());
        return supplier;
    }

    /**
     * 将辅料快照转换为采购产品，并清空由目标单重新生成的标识。
     */
    public BizPurchaseOrderProduct toPurchaseProduct(BizDownstreamMaterialData data) {
        BizPurchaseOrderProduct product = new BizPurchaseOrderProduct();
        BeanUtil.copyProperties(data.getEntity(), product);
        product.setId(null);
        product.setPurchaseId(null);
        product.setSpuSnapshotId(null);
        product.setSkuSnapshotId(null);
        product.setPackageSnapshotId(null);
        product.setPurchaseNum(null);
        product.setSupplierId(data.getSupplierId());
        product.setSupplierCode(data.getSku().getSupplierCode());
        product.setSupplierName(data.getSku().getSupplierName());
        product.setSaleNum(BigDecimal.ZERO);
        product.setUnitPrice(BigDecimal.ZERO);
        product.setOrderPrice(BigDecimal.ZERO);
        return product;
    }

    /**
     * 将辅料快照转换为委外订单产品，并清空由目标单重新生成的标识。
     */
    public PmOutsourcingOrderProductUpsertVo toOutsourcingProduct(BizDownstreamMaterialData data) {
        PmOutsourcingOrderProductUpsertVo product = new PmOutsourcingOrderProductUpsertVo();
        BeanUtil.copyProperties(data.getEntity(), product);
        product.setProductId(null);
        product.setOrderId(null);
        product.setSpuSnapshotId(null);
        product.setSkuSnapshotId(null);
        product.setProductionNum(null);
        product.setSupplierId(data.getSupplierId());
        product.setSupplierCode(data.getSku().getSupplierCode());
        product.setSupplierName(data.getSku().getSupplierName());
        product.setSaleNum(null);
        product.setReplenishmentQuantity(null);
        return product;
    }

    /**
     * 加载生产或委外源单基础信息。
     *
     * @param type 源单类型
     * @param id   源单主键
     * @return 源单快照，不存在或类型不支持时返回 {@code null}
     */
    private BizDownstreamSourceData loadSource(Integer type, Long id) {
        if (BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue().equals(type)) {
            BizProductionOrderBase order = productionOrderService.getById(id);
            if (order == null) {
                return null;
            }
            return new BizDownstreamSourceData(type, id, order.getOrderCode(),
                    order.getOrderStatus(), order.getDeptId(), order.getDeptName(),
                    order.getEstimatedDeliveryDate(), order.getOrderFreezeStatus(), order.getPreparedBy(),
                    order.getFlowStatus(), null, null);
        }
        if (BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue().equals(type)) {
            PmOutsourcingOrder order = outsourcingOrderService.getById(id);
            if (order == null) {
                return null;
            }
            return new BizDownstreamSourceData(type, id, order.getBillCode(),
                    order.getBillStatus(), order.getOutsourcingDeptId(),
                    order.getOutsourcingDeptName(), order.getEstimatedDeliveryDate(), order.getOrderFreezeStatus(),
                    order.getPreparedBy(), order.getFlowStatus(), order.getSupplierId(), order.getSupplierName());
        }
        return null;
    }

    /**
     * 加载源单辅料及其可用库存。
     *
     * @param source 源单快照
     */
    private void loadMaterials(BizDownstreamSourceData source) {
        if (BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue().equals(source.getType())) {
            source.setMaterials(productionMaterialService.getBizProductionMaterialByOrderId(source.getId()).stream().map(BizDownstreamMaterialData::new).toList());
            source.setMaterialStocks(productionMaterialService.getBizProductionMaterialStockPriceByOrderId(source.getId()).stream()
                    .collect(Collectors.toMap(BizProductionMaterialRespVo::getSkuPdId,
                            BizProductionMaterialRespVo::getAvailableStock, (first, second) -> first)));
            return;
        }
        if (BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue().equals(source.getType())) {
            source.setMaterials(outsourcingMaterialService.getPmOutsourcingMaterialByOrderId(source.getId()).stream().map(BizDownstreamMaterialData::new).toList());
            source.setMaterialStocks(outsourcingMaterialService.getPmOutsourcingMaterialStockPriceByOrderId(source.getId()).stream()
                    .collect(Collectors.toMap(BizCommonSkuSnapshotVo::getSkuPdId,
                            PmOutsourcingOrderMaterialDetailRespVo::getAvailableStock, (first, second) -> first)));
        }
    }

    /**
     * 批量加载辅料 SKU 档案。
     *
     * @param materials 辅料列表
     * @return SKU 档案映射
     */
    private Map<Long, PdSkuPageVo> loadSkuMap(List<BizDownstreamMaterialData> materials) {
        List<Long> ids = new ArrayList<>(materials.stream().map(BizDownstreamMaterialData::getSkuPdId)
                .filter(JHLongUtil::isNotNullOrZero).toList());
        if (ids.isEmpty()) {
            return new LinkedHashMap<>();
        }
        return skuService.getSkuInfoBySkuIds(ids.stream().distinct().toList()).stream()
                .collect(Collectors.toMap(PdSkuPageVo::getSkuPdId, Function.identity(), (first, second) -> first));
    }

    /**
     * 按 SKU+BOM 汇总建议数量并过滤库存，同时按 SKU 保留首次符合条件的辅料。
     *
     * @param materials 辅料列表
     * @return 可生成下游的辅料列表
     */
    private List<BizDownstreamMaterialData> filterMaterials(List<BizDownstreamMaterialData> materials) {
        Map<String, BigDecimal> suggestedBySkuBom = new LinkedHashMap<>();
        for (BizDownstreamMaterialData material : materials) {
            if (!JHLongUtil.isNotNullOrZero(material.getSkuPdId())) {
                continue;
            }
            BigDecimal suggested = material.getSuggested() == null ? BigDecimal.ZERO : material.getSuggested();
            suggestedBySkuBom.merge(materialKey(material), suggested, BigDecimal::add);
        }
        Map<Long, BizDownstreamMaterialData> firstEligibleBySku = new LinkedHashMap<>();
        for (BizDownstreamMaterialData material : materials) {
            if (!JHLongUtil.isNotNullOrZero(material.getSkuPdId())) {
                continue;
            }
            BigDecimal suggested = suggestedBySkuBom.getOrDefault(materialKey(material), BigDecimal.ZERO);
            BigDecimal stock = material.getStock() == null ? BigDecimal.ZERO : material.getStock();
            // 建议领料数量大于可用库存时 才生成下游
            if (suggested.compareTo(stock) > 0) {
                firstEligibleBySku.putIfAbsent(material.getSkuPdId(), material);
            }
        }
        return new ArrayList<>(firstEligibleBySku.values());
    }

    /**
     * 按 SKU 和 BOM 形成库存判断键。
     *
     * @param material 辅料数据
     * @return 库存判断键
     */
    private String materialKey(BizDownstreamMaterialData material) {
        return String.valueOf(material.getSkuPdId()) + ":" + String.valueOf(material.getBomId());
    }

    /**
     * 按辅料 SKU 档案中的供应商分组。
     *
     * @param materials 辅料列表
     * @return 供应商辅料分组
     */
    private Map<Long, List<BizDownstreamMaterialData>> groupMaterials(List<BizDownstreamMaterialData> materials) {
        return materials.stream().collect(Collectors.groupingBy(BizDownstreamMaterialData::getSupplierId,
                LinkedHashMap::new, Collectors.toList()));
    }

}
