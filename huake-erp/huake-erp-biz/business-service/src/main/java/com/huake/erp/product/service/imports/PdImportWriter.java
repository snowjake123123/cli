package com.huake.erp.product.service.imports;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrFormatter;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.util.ObjectAndFieldUtils;
import com.huake.erp.common.util.ImportText;
import com.huake.erp.file.service.ServerFileService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.FileBizTypeEnum;
import com.huake.erp.model.base.enums.FileMainImgEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.OperateTypeEnum;
import com.huake.erp.model.base.enums.TablePreFixEnum;
import com.huake.erp.model.base.enums.YesNoEnum;
import com.huake.erp.model.system.entity.SysEditRecord;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.util.DecimalToBase36;
import com.huake.erp.product.dao.PdSkuBarcodeMapper;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoInventory;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.entity.PdPriceSku;
import com.huake.erp.product.entity.PdSkuBarcode;
import com.huake.erp.product.enums.PdBarcodeSymbologyEnum;
import com.huake.erp.product.enums.PdSpuSkuEnum;
import com.huake.erp.product.service.PdBarcodeService;
import com.huake.erp.product.service.PdBaseCategoryService;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.product.service.PdInfoInventoryService;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.service.PdPackageService;
import com.huake.erp.product.service.PdPriceSkuService;
import com.huake.erp.product.service.wms.ProductSkuModifiedDispatchService;
import com.huake.erp.product.vo.req.ProductEditDataVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysEditRecordService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 产品导入写库（DES-0005 第 6、7、8 节），在一个事务里执行：新建产品、按字段更新已有产品、供货商、采购价、包装、条码、图片关联，
 * 最后写修改记录。已有产品只改文件里填了的内容，不删除任何已有数据。
 *
 * @author kian
 * @since 2026-11-30
 */
@Service
public class PdImportWriter {

    /**
     * 产品状态：在售 / 下架
     */
    private static final int PD_TYPE_ON_SALE = 0;
    private static final int PD_TYPE_OFF_SALE = 1;
    /**
     * 产品来源：导入
     */
    private static final int SOURCE_IMPORT = 1;
    /**
     * 出入库：免检
     */
    private static final int WAREHOUSE_EXEMPT = 2;
    /**
     * 指导价类型：样品价
     */
    private static final String PRICE_TYPE_SAMPLE = "0";
    private static final int PRODUCT_REMARK_MAX = 512;
    private static final int SUPPLIER_REMARK_MAX = 500;
    private static final int QUERY_BATCH = 1000;

    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private PdBaseCategoryService pdBaseCategoryService;
    @Resource
    private PdInfoInventoryService pdInfoInventoryService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private PdPriceSkuService pdPriceSkuService;
    @Resource
    private PdPackageService pdPackageService;
    @Resource
    private PdBarcodeService pdBarcodeService;
    @Resource
    private PdSkuBarcodeMapper pdSkuBarcodeMapper;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private ServerFileService serverFileService;
    @Resource
    private SysFileRelatedService sysFileRelatedService;
    @Resource
    private SysEditRecordService sysEditRecordService;
    @Resource
    private ProductSkuModifiedDispatchService productSkuModifiedDispatchService;
    @Resource
    private PdImportReferences pdImportReferences;

    /**
     * 写库，须在事务里调用
     *
     * @param products 合并、校验通过的产品
     * @param user     当前用户
     * @param issues   提醒
     * @return 写库结果
     */
    public Result write(List<PdImportProduct> products, SecurityUserInfo user, PdImportIssues issues) {
        PdImportReferences.Lookup lookup = pdImportReferences.prepare(products, user, issues);
        List<PdImportProduct> created = products.stream().filter(PdImportProduct::isNew).toList();
        List<PdImportProduct> updated = products.stream().filter(p -> !p.isNew()).toList();
        List<Long> updatedPdIds = updated.stream().map(p -> p.getExisting().getPdId()).toList();
        List<ProductEditDataVo> before = pdInfoSpuService.getEditData(updatedPdIds);

        List<PdInfoSpu> createdSpus = createProducts(created, lookup, user, issues);
        updated.forEach(p -> updateProduct(p, lookup, issues));
        writeSuppliers(products, user, issues);
        writePackages(products);
        attachBarcodes(products, user);
        relateImages(products, issues);

        writeEditRecords(before, pdInfoSpuService.getEditData(updatedPdIds), user);
        if (!updatedPdIds.isEmpty()) {
            productSkuModifiedDispatchService.dispatchSkuModifiedFields(user.getOrgId(), updatedPdIds);
        }
        Stream.concat(createdSpus.stream(), updated.stream().map(PdImportProduct::getExisting))
                .forEach(spu -> pdInfoSpuService.setPdPerfectionRate(spu, user));
        return new Result(created.size(), updated.size(), batchBillIds(created));
    }

    // ---------------------------------------------------------------- 产品

    private List<PdInfoSpu> createProducts(List<PdImportProduct> products, PdImportReferences.Lookup lookup,
                                           SecurityUserInfo user, PdImportIssues issues) {
        List<PdInfoSpu> spus = new ArrayList<>();
        List<PdInfoDetail> details = new ArrayList<>();
        List<PdInfoInventory> inventories = new ArrayList<>();
        Map<Long, List<Long>> categories = new LinkedHashMap<>();
        for (PdImportProduct product : products) {
            product.setPdId(IdWorker.getId());
            product.setPdCode(product.has(PdImportColumn.PD_CODE) ? product.get(PdImportColumn.PD_CODE)
                    : pdImportReferences.newProductCode(product.getPdId(), user));
            PdInfoSpu spu = new PdInfoSpu();
            spu.setPdId(product.getPdId());
            spu.setPdCode(product.getPdCode());
            spu.setOrgId(user.getOrgId());
            spu.setTenantId(user.getTenantId());
            spu.setCreateName(user.getRealName());
            spu.setSource(SOURCE_IMPORT);
            spu.setPdType(Objects.requireNonNullElse(pdType(product), PD_TYPE_ON_SALE));
            spu.setSkuNumRecord(product.getSuppliers().size());
            applyIdentity(spu, product);
            applySpu(spu, product, lookup);
            spus.add(spu);

            PdInfoDetail detail = new PdInfoDetail();
            detail.setPdId(product.getPdId());
            detail.setTenantId(user.getTenantId());
            detail.setCustomsUnitName(product.get(PdImportColumn.METER_UNIT));
            applyDetail(detail, product, lookup);
            detail.setRemark(appendRemark(null, productRemark(product, issues), product.getFirstRow(),
                    PdImportColumn.PD_REMARK, PRODUCT_REMARK_MAX, issues));
            details.add(detail);

            categories.put(product.getPdId(), lookup.categoryIds(product, issues));
            PdInfoInventory inventory = new PdInfoInventory();
            inventory.setPdId(product.getPdId());
            inventory.setInWarehouseType(WAREHOUSE_EXEMPT);
            inventory.setOutWarehouseType(WAREHOUSE_EXEMPT);
            inventory.setTenantId(user.getTenantId());
            inventories.add(inventory);
        }
        PdImportBatches.save(pdInfoSpuService, spus);
        PdImportBatches.save(pdInfoDetailService, details);
        pdBaseCategoryService.insertBatch(categories);
        PdImportBatches.save(pdInfoInventoryService, inventories);
        return spus;
    }

    private void updateProduct(PdImportProduct product, PdImportReferences.Lookup lookup, PdImportIssues issues) {
        PdInfoSpu existing = product.getExisting();
        product.setPdId(existing.getPdId());
        product.setPdCode(existing.getPdCode());
        PdInfoSpu spu = new PdInfoSpu();
        spu.setPdId(existing.getPdId());
        spu.setPdType(pdType(product));
        applySpu(spu, product, lookup);
        pdInfoSpuService.updateById(spu);

        PdInfoDetail current = pdInfoDetailService.getById(existing.getPdId());
        PdInfoDetail detail = new PdInfoDetail();
        detail.setPdId(existing.getPdId());
        applyDetail(detail, product, lookup);
        String remark = appendRemark(current == null ? null : current.getRemark(), productRemark(product, issues),
                product.getFirstRow(), PdImportColumn.PD_REMARK, PRODUCT_REMARK_MAX, issues);
        detail.setRemark(current == null || Objects.equals(remark, current.getRemark()) ? null : remark);
        // 明细表没有自动填充的更新时间，一列都没填时不能发空的 UPDATE
        if (BeanUtil.beanToMap(detail, false, true).size() > 1) {
            pdInfoDetailService.updateById(detail);
        }

        if (product.has(PdImportColumn.CATEGORY)) {
            pdBaseCategoryService.edit(existing.getPdId(), lookup.categoryIds(product, issues));
        }
    }

    /**
     * 名称、型号、规格只在新建时写：已有产品是按它们（或编码）对上的，规范化后本来就相同
     */
    private static void applyIdentity(PdInfoSpu spu, PdImportProduct product) {
        spu.setPdCnName(product.get(PdImportColumn.PD_CN_NAME));
        spu.setPdCnModel(product.get(PdImportColumn.PD_CN_MODEL));
        spu.setSpecsCnName(product.get(PdImportColumn.SPECS_CN));
    }

    /**
     * 产品基础信息：只写文件里填了的列，没填的留空（按字段更新时不改原值）
     */
    private static void applySpu(PdInfoSpu spu, PdImportProduct product, PdImportReferences.Lookup lookup) {
        spu.setPdEnName(product.get(PdImportColumn.PD_EN_NAME));
        spu.setPdEnModel(product.get(PdImportColumn.PD_EN_MODEL));
        spu.setSpecsEnName(product.get(PdImportColumn.SPECS_EN));
        spu.setMeterUnitName(product.get(PdImportColumn.METER_UNIT));
        spu.setBrandId(lookup.brandId(product.get(PdImportColumn.BRAND)));
    }

    private static void applyDetail(PdInfoDetail detail, PdImportProduct product, PdImportReferences.Lookup lookup) {
        detail.setCustomsCnName(product.get(PdImportColumn.CUSTOMS_CN_NAME));
        detail.setCustomsEnName(product.get(PdImportColumn.CUSTOMS_EN_NAME));
        detail.setCustomsCode(product.get(PdImportColumn.CUSTOMS_CODE));
        detail.setValueAddedTax(PdImportPackages.number(product.get(PdImportColumn.ADDED_TAX_RATE)));
        detail.setTaxRefundRate(PdImportPackages.number(product.get(PdImportColumn.TAX_REFUND_RATE)));
        detail.setPlaceOrigin(product.get(PdImportColumn.PLACE_ORIGIN));
        detail.setCountryId(lookup.countryId(product.get(PdImportColumn.COUNTRY)));
        String meterUnit = product.get(PdImportColumn.METER_UNIT);
        if (meterUnit != null) {
            detail.setMeterUnitName(meterUnit);
            lookup.unit(meterUnit).ifPresent(unit -> {
                detail.setMeterUnitId(unit.getUnitId());
                detail.setMeterUnitEnName(unit.getUnitNameEn());
                detail.setMeterUnitSymbol(unit.getUnitSymbol());
            });
        }
    }

    private static Integer pdType(PdImportProduct product) {
        String status = product.get(PdImportColumn.PD_STATUS);
        if ("下架".equals(status)) {
            return PD_TYPE_OFF_SALE;
        }
        return "在售".equals(status) ? PD_TYPE_ON_SALE : null;
    }

    /**
     * 产品备注：产品备注、最小起订量，以及没有供货商时的最小采购量，按换行拼接
     */
    private static String productRemark(PdImportProduct product, PdImportIssues issues) {
        return joinLines(product.get(PdImportColumn.PD_REMARK),
                labeled(issues, ImportConstants.PD_IMPORT_MIN_ORDER_QTY_TEXT, product.get(PdImportColumn.MIN_ORDER_QTY)),
                labeled(issues, ImportConstants.PD_IMPORT_MIN_PURCHASE_QTY_TEXT, product.getMinPurchaseQtyWithoutSupplier()));
    }

    // ---------------------------------------------------------------- 供货商与采购价

    private void writeSuppliers(List<PdImportProduct> products, SecurityUserInfo user, PdImportIssues issues) {
        List<PdInfoSku> newSkus = new ArrayList<>();
        List<PdImportProduct.Supplier> priced = new ArrayList<>();
        Date now = new Date();
        for (PdImportProduct product : products) {
            int skuNum = product.isNew() || product.getSuppliers().keySet().stream().allMatch(product.getExistingSkus()::containsKey)
                    ? 0 : pdInfoSkuService.getSkuMaxNum(product.getPdId());
            for (PdImportProduct.Supplier supplier : product.getSuppliers().values()) {
                PdInfoSku existing = product.getExistingSkus().get(supplier.getArchive().getSupplierId());
                String remark = supplierRemark(supplier, issues);
                if (existing == null) {
                    PdInfoSku sku = newSku(product, supplier, ++skuNum, user, now);
                    sku.setRemarks(appendRemark(null, remark, supplier.getFirstRow(), PdImportColumn.SUPPLIER_REMARK,
                            SUPPLIER_REMARK_MAX, issues));
                    newSkus.add(sku);
                    supplier.setSku(sku);
                } else {
                    updateSku(existing, supplier, remark, issues);
                    supplier.setSku(existing);
                }
                if (supplier.get(PdImportColumn.PURCHASE_PRICE) != null) {
                    priced.add(supplier);
                }
            }
        }
        if (!newSkus.isEmpty()) {
            PdImportBatches.save(pdInfoSkuService, newSkus);
        }
        writeSamplePrices(products, priced, user);
    }

    private static PdInfoSku newSku(PdImportProduct product, PdImportProduct.Supplier supplier, int skuNum,
                                    SecurityUserInfo user, Date now) {
        PdInfoSku sku = new PdInfoSku();
        sku.setSkuPdId(IdWorker.getId());
        sku.setSkuPdCode(product.getPdCode() + "-" + DecimalToBase36.fillWithZero(skuNum, 2));
        sku.setPdId(product.getPdId());
        sku.setSupplierId(supplier.getArchive().getSupplierId());
        sku.setSupplierName(supplier.getArchive().getSupplierName());
        sku.setSupplierType(supplier.getArchive().getSupplierType());
        sku.setManufacturerNo(supplier.get(PdImportColumn.MANUFACTURER_NO));
        sku.setProductionCycle(supplier.get(PdImportColumn.PRODUCTION_CYCLE));
        sku.setIsEnabled(EnableDisableEnum.ENABLE.getValue());
        sku.setOrgId(user.getOrgId());
        sku.setTenantId(user.getTenantId());
        sku.setCreateBy(user.getUserId());
        sku.setCreateTime(now);
        sku.setUpdateBy(user.getUserId());
        sku.setUpdateTime(now);
        return sku;
    }

    private void updateSku(PdInfoSku existing, PdImportProduct.Supplier supplier, String remark, PdImportIssues issues) {
        PdInfoSku update = new PdInfoSku();
        update.setSkuPdId(existing.getSkuPdId());
        update.setManufacturerNo(supplier.get(PdImportColumn.MANUFACTURER_NO));
        update.setProductionCycle(supplier.get(PdImportColumn.PRODUCTION_CYCLE));
        String merged = appendRemark(existing.getRemarks(), remark, supplier.getFirstRow(), PdImportColumn.SUPPLIER_REMARK,
                SUPPLIER_REMARK_MAX, issues);
        update.setRemarks(Objects.equals(merged, existing.getRemarks()) ? null : merged);
        if (Stream.of(update.getManufacturerNo(), update.getProductionCycle(), update.getRemarks()).anyMatch(Objects::nonNull)) {
            pdInfoSkuService.updateById(update);
        }
    }

    /**
     * 供应商备注：供应商备注、最小采购量，按换行拼接
     */
    private static String supplierRemark(PdImportProduct.Supplier supplier, PdImportIssues issues) {
        return joinLines(supplier.get(PdImportColumn.SUPPLIER_REMARK),
                labeled(issues, ImportConstants.PD_IMPORT_MIN_PURCHASE_QTY_TEXT, supplier.get(PdImportColumn.MIN_PURCHASE_QTY)));
    }

    /**
     * 采购价记为样品价：已有样品价的覆盖单价，其他价格类型不动
     */
    private void writeSamplePrices(List<PdImportProduct> products, List<PdImportProduct.Supplier> priced,
                                   SecurityUserInfo user) {
        if (priced.isEmpty()) {
            return;
        }
        Map<Long, String> meterUnits = new HashMap<>();
        products.forEach(p -> p.getSuppliers().values().forEach(s -> meterUnits.put(s.getSku().getSkuPdId(), p.meterUnit())));
        Map<Long, PdPriceSku> existing = new HashMap<>();
        List<Long> skuIds = priced.stream().map(s -> s.getSku().getSkuPdId()).toList();
        for (List<Long> batch : Lists.partition(skuIds, QUERY_BATCH)) {
            pdPriceSkuService.list(new LambdaQueryWrapper<PdPriceSku>().in(PdPriceSku::getSkuPdId, batch)
                            .eq(PdPriceSku::getPriceType, PRICE_TYPE_SAMPLE))
                    .forEach(price -> existing.putIfAbsent(price.getSkuPdId(), price));
        }
        List<PdPriceSku> inserts = new ArrayList<>();
        for (PdImportProduct.Supplier supplier : priced) {
            Long skuPdId = supplier.getSku().getSkuPdId();
            PdPriceSku price = existing.get(skuPdId);
            if (price == null) {
                price = new PdPriceSku();
                price.setSkuPdId(skuPdId);
                price.setPriceType(PRICE_TYPE_SAMPLE);
                price.setMeterUnitName(meterUnits.get(skuPdId));
                price.setTenantId(user.getTenantId());
                price.setCreateBy(user.getUserId());
                price.setCreateName(user.getRealName());
                price.setCreateTime(new Date());
                inserts.add(price);
            }
            price.setPurchaseUnitPrice(PdImportPackages.number(supplier.get(PdImportColumn.PURCHASE_PRICE)));
            if (price.getSkuPriceId() != null) {
                pdPriceSkuService.updateById(price);
            }
        }
        if (!inserts.isEmpty()) {
            PdImportBatches.save(pdPriceSkuService, inserts);
        }
    }

    // ---------------------------------------------------------------- 包装与条码

    /**
     * 产品层包装：新建产品全部新增；已有产品按包装单位对上，已有的覆盖填了的字段，没有的新增
     */
    private void writePackages(List<PdImportProduct> products) {
        Map<Long, List<PdPackage>> existingByPd = packagesOf(products.stream().filter(p -> !p.isNew())
                .map(PdImportProduct::getPdId).toList(), PdSpuSkuEnum.SPU.getType());
        List<PdPackage> inserts = new ArrayList<>();
        for (PdImportProduct product : products) {
            List<PdPackage> existing = existingByPd.getOrDefault(product.getPdId(), List.of());
            int sort = existing.size();
            for (PdPackage imported : PdImportPackages.productPackages(product)) {
                PdPackage match = existing.stream().filter(e -> PdImportPackages.sameUnit(e, imported)).findFirst().orElse(null);
                if (match == null) {
                    imported.setPackageId(IdWorker.getId());
                    imported.setPdId(product.getPdId());
                    imported.setRelatedType(PdSpuSkuEnum.SPU.getType());
                    imported.setSort(sort++);
                    inserts.add(imported);
                } else {
                    PdImportPackages.overlay(match, imported);
                    pdPackageService.updateById(match);
                }
            }
        }
        if (!inserts.isEmpty()) {
            PdImportBatches.save(pdPackageService, inserts);
        }
    }

    /**
     * 条码挂到 SKU 层的单件包装上（没有就建一条，D-1）。填了主条码的设为主码；只填了其他条码、SKU 又还没有主码的，第一个设为主码。
     */
    private void attachBarcodes(List<PdImportProduct> products, SecurityUserInfo user) {
        List<PdImportProduct.Supplier> withBarcodes = new ArrayList<>();
        Map<PdImportProduct.Supplier, PdImportProduct> productOf = new HashMap<>();
        products.forEach(p -> p.getSuppliers().values().stream()
                .filter(s -> !s.getBarcodesToAttach().isEmpty() || s.getAttachedMain() != null)
                .forEach(s -> {
                    withBarcodes.add(s);
                    productOf.put(s, p);
                }));
        if (withBarcodes.isEmpty()) {
            return;
        }
        Map<Long, List<PdPackage>> skuPackages = packagesOf(withBarcodes.stream().map(s -> s.getSku().getSkuPdId()).toList(),
                PdSpuSkuEnum.SKU.getType());
        List<PdPackage> newPackages = new ArrayList<>();
        List<PdSkuBarcode> barcodes = new ArrayList<>();
        for (PdImportProduct.Supplier supplier : withBarcodes) {
            PdImportProduct product = productOf.get(supplier);
            PdInfoSku sku = supplier.getSku();
            String primary = primaryBarcode(supplier, product, sku, user);
            if (supplier.getBarcodesToAttach().isEmpty()) {
                continue;
            }
            PdPackage unitPackage = PdImportPackages.unitPackage(product);
            PdPackage pack = skuPackages.getOrDefault(sku.getSkuPdId(), List.of()).stream()
                    .filter(p -> p.getPackageCount() != null && p.getPackageCount().compareTo(BigDecimal.ONE) == 0
                            && PdImportPackages.sameUnit(p, unitPackage))
                    .findFirst().orElse(null);
            if (pack == null) {
                pack = unitPackage;
                pack.setPackageId(IdWorker.getId());
                pack.setPdId(sku.getSkuPdId());
                pack.setRelatedType(PdSpuSkuEnum.SKU.getType());
                pack.setSort(0);
                newPackages.add(pack);
            }
            for (String barcode : supplier.getBarcodesToAttach()) {
                barcodes.add(pdBarcodeService.newManufacturerBarcode(sku, pack.getPackageId(), barcode,
                        PdBarcodeSymbologyEnum.infer(barcode).getValue(), barcode.equals(primary), user.getTenantId()));
            }
        }
        if (!newPackages.isEmpty()) {
            PdImportBatches.save(pdPackageService, newPackages);
        }
        PdImportBatches.save(pdBarcodeService, barcodes);
    }

    /**
     * 这次新挂的条码里要设为主码的那个，没有返回 null：
     * 填了主条码且是新挂的，设为主码（先清掉 SKU 原主码）；主条码已挂在本 SKU 上的，确保它是主码；
     * 没填主条码、SKU 又还没有主码的，第一个新挂的设为主码。
     */
    private String primaryBarcode(PdImportProduct.Supplier supplier, PdImportProduct product, PdInfoSku sku,
                                  SecurityUserInfo user) {
        boolean existingSku = product.getExistingSkus().containsValue(sku);
        String main = supplier.getMainBarcode();
        PdSkuBarcode attachedMain = supplier.getAttachedMain();
        if (attachedMain != null) {
            if (!Objects.equals(YesNoEnum.YES.getValue(), attachedMain.getIsPrimary())) {
                pdBarcodeService.makePrimary(attachedMain);
            }
            return null;
        }
        if (main != null && supplier.getBarcodesToAttach().contains(main)) {
            if (existingSku) {
                pdSkuBarcodeMapper.clearPrimary(sku.getSkuPdId(), user.getOrgId());
            }
            return main;
        }
        if (main == null && !supplier.getBarcodesToAttach().isEmpty()
                && (!existingSku || pdSkuBarcodeMapper.selectPrimary(sku.getSkuPdId(), user.getOrgId()) == null)) {
            return supplier.getBarcodesToAttach().get(0);
        }
        return null;
    }

    private Map<Long, List<PdPackage>> packagesOf(List<Long> ownerIds, Integer relatedType) {
        Map<Long, List<PdPackage>> result = new HashMap<>();
        for (List<Long> batch : Lists.partition(ownerIds, QUERY_BATCH)) {
            pdPackageService.list(new LambdaQueryWrapper<PdPackage>().in(PdPackage::getPdId, batch)
                            .eq(PdPackage::getRelatedType, relatedType).orderByAsc(PdPackage::getSort))
                    .forEach(p -> result.computeIfAbsent(p.getPdId(), k -> new ArrayList<>()).add(p));
        }
        return result;
    }

    // ---------------------------------------------------------------- 图片

    /**
     * 产品图片关联。同一产品同一文件只关联一次（文件存储标准第三节）：
     * <ul>
     *   <li>主图：已有产品先撤掉原主图（与页面换主图相同）；文件已经挂在产品上（例如原来的细节图）就把那一行标为主图，否则新关联；</li>
     *   <li>细节图：文件已经挂在产品上（含本次的主图）就跳过。</li>
     * </ul>
     * 存好的文件在写库前可能已被孤儿清理标记删除，先在事务里锁住、挑出有效的，失效的跳过并提醒，不让整批回滚。
     */
    private void relateImages(List<PdImportProduct> products, PdImportIssues issues) {
        List<PdImportProduct> withImages = products.stream().filter(p -> !p.getImages().isEmpty()).toList();
        if (withImages.isEmpty()) {
            return;
        }
        Set<Long> live = serverFileService.lockLive(withImages.stream().flatMap(p -> p.getImages().values().stream())
                .map(SysFile::getFileId).collect(Collectors.toSet()));
        pdImgAlbumRelationService.ensureRelations(withImages.stream().map(PdImportProduct::getPdId).toList());
        List<Long> replacingMain = withImages.stream().filter(p -> !p.isNew() && p.getImages().containsKey(PdImportColumn.MAIN_IMAGE))
                .map(PdImportProduct::getPdId).toList();
        if (!replacingMain.isEmpty()) {
            pdImgAlbumRelationService.deletePdMainImg(replacingMain);
        }
        Map<String, Long> related = relatedImages(withImages.stream().filter(p -> !p.isNew()).map(PdImportProduct::getPdId).toList());
        for (PdImportProduct product : withImages) {
            for (PdImportColumn column : List.of(PdImportColumn.MAIN_IMAGE, PdImportColumn.DETAIL_IMAGE)) {
                SysFile file = product.getImages().get(column);
                if (file == null) {
                    continue;
                }
                if (!live.contains(file.getFileId())) {
                    issues.warn(product.getSourceRows().get(column), ImportConstants.PD_IMPORT_IMAGE_FAILED, column.getHeader(),
                            issues.text(ImportConstants.PD_IMPORT_IMAGE_REASON_EXPIRED));
                    continue;
                }
                relateImage(product, column, file, related);
            }
        }
    }

    private void relateImage(PdImportProduct product, PdImportColumn column, SysFile file, Map<String, Long> related) {
        boolean main = column == PdImportColumn.MAIN_IMAGE;
        String key = product.getPdId() + ":" + file.getFileId();
        if (related.containsKey(key)) {
            Long relatedId = related.get(key);
            // 本次刚关联的（值为空）已经是对的用途；原有的关联改标为主图
            if (main && relatedId != null) {
                sysFileRelatedService.update(new LambdaUpdateWrapper<SysFileRelated>().eq(SysFileRelated::getRelatedId, relatedId)
                        .set(SysFileRelated::getIsMain, FileMainImgEnum.IS_FILE_MAIN.getValue()));
            }
            return;
        }
        // 文件名按产品区分，产品图片里看得出是哪个产品的哪张图；同一张图被多个产品复用时各自一个名字
        SysFile named = BeanUtil.copyProperties(file, SysFile.class);
        named.setFileRealName(product.getPdCode() + "-" + column.getHeader() + "." + file.getFileExt());
        serverFileService.relate(named, FileObjTypeEnum.PRODUCT_IMAGE.getObjType(), product.getPdId(),
                main ? FileBizTypeEnum.PRODUCT_PIC_ONESELF.getBizType() : FileBizTypeEnum.RELEVANT_FILE.getBizType(),
                main ? FileMainImgEnum.IS_FILE_MAIN.getValue() : FileMainImgEnum.NOT_FILE_MAIN.getValue());
        related.put(key, null);
    }

    /**
     * 已有产品现在挂着的图片：产品id:文件id → 关联id
     */
    private Map<String, Long> relatedImages(Collection<Long> pdIds) {
        Map<String, Long> keys = new HashMap<>();
        for (List<Long> batch : Lists.partition(new ArrayList<>(pdIds), QUERY_BATCH)) {
            sysFileRelatedService.list(new LambdaQueryWrapper<SysFileRelated>().in(SysFileRelated::getObjId, batch)
                            .eq(SysFileRelated::getObjType, FileObjTypeEnum.PRODUCT_IMAGE.getObjType()))
                    .forEach(r -> keys.putIfAbsent(r.getObjId() + ":" + r.getFileId(), r.getRelatedId()));
        }
        return keys;
    }

    // ---------------------------------------------------------------- 修改记录、期初批次

    /**
     * 按字段对比更新前后的产品，只记录实际变化的字段
     */
    private void writeEditRecords(List<ProductEditDataVo> before, List<ProductEditDataVo> after, SecurityUserInfo user) {
        if (before.isEmpty()) {
            return;
        }
        List<Field> fields = ObjectAndFieldUtils.getEditAllField(ProductEditDataVo.class, new ArrayList<>());
        Map<Long, ProductEditDataVo> afterById = after.stream().collect(Collectors.toMap(ProductEditDataVo::getPdId, Function.identity()));
        List<SysEditRecord> records = new ArrayList<>();
        for (ProductEditDataVo old : before) {
            ProductEditDataVo now = afterById.get(old.getPdId());
            if (now != null) {
                records.addAll(sysEditRecordService.buildEditRecordList(old, now, fields, OperateTypeEnum.EDIT, user, new ArrayList<>()));
            }
        }
        if (CollUtil.isNotEmpty(records)) {
            sysEditRecordService.save(records, TablePreFixEnum.PRODUCT);
        }
    }

    /**
     * 期初批次只记本次新建的产品：有供货商记 SKU id，没有供货商记产品 id；更新的已有产品不记，删除批次时不会删到它们
     */
    private static List<Long> batchBillIds(List<PdImportProduct> created) {
        List<Long> ids = new ArrayList<>();
        for (PdImportProduct product : created) {
            if (product.getSuppliers().isEmpty()) {
                ids.add(product.getPdId());
            } else {
                product.getSuppliers().values().forEach(s -> ids.add(s.getSku().getSkuPdId()));
            }
        }
        return ids;
    }

    // ---------------------------------------------------------------- 备注

    /**
     * 追加备注，超长截断并提醒（D-2）
     */
    private static String appendRemark(String current, String addition, int rowNumber, PdImportColumn column, int max,
                                       PdImportIssues issues) {
        String merged = ImportText.append(current, addition, max);
        if (addition != null && (merged == null || !merged.contains(addition))) {
            issues.warn(rowNumber, ImportConstants.PD_IMPORT_TEXT_TRUNCATED, column.getHeader(), max);
        }
        return merged;
    }

    private static String labeled(PdImportIssues issues, String key, String value) {
        return value == null ? null : StrFormatter.format(issues.text(key), value);
    }

    private static String joinLines(String... parts) {
        String text = Stream.of(parts).filter(Objects::nonNull).collect(Collectors.joining("\n"));
        return text.isEmpty() ? null : text;
    }

    /**
     * 写库结果
     *
     * @param createdCount 新建的产品数
     * @param updatedCount 更新的已有产品数
     * @param batchBillIds 记入期初批次的 id
     */
    public record Result(int createdCount, int updatedCount, List<Long> batchBillIds) {
    }
}
