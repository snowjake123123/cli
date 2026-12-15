package com.huake.erp.product.service.imports;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.google.common.collect.Lists;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.enums.BpStatusTypeEnum;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.business.service.BizOrderLockService;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.service.ImportMessageConverter;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.util.ImportText;
import com.huake.erp.model.base.constants.ImportConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.product.dao.PdInfoDetailMapper;
import com.huake.erp.product.dao.PdInfoSkuMapper;
import com.huake.erp.product.dao.PdInfoSpuMapper;
import com.huake.erp.product.dao.PdSkuBarcodeMapper;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdSkuBarcode;
import com.huake.erp.product.enums.SupplierTypeEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 产品导入查库识别：供货商、系统里已有的产品（DES-0005 6.2、6.4）。名称、编码都按数据库排序规则比对。
 *
 * @author kian
 * @since 2026-11-30
 */
@Component
public class PdImportResolver {

    /**
     * 产品状态：回收站
     */
    private static final int PD_TYPE_RECYCLE = 2;
    private static final int QUERY_BATCH = 1000;

    @Resource
    private BpSupplierArchivesService supplierService;
    @Resource
    private PdInfoSpuMapper pdInfoSpuMapper;
    @Resource
    private ImportMessageConverter importMessageConverter;
    @Resource
    private PdInfoSkuMapper pdInfoSkuMapper;
    @Resource
    private PdInfoDetailMapper pdInfoDetailMapper;
    @Resource
    private PdSkuBarcodeMapper pdSkuBarcodeMapper;

    /**
     * 解析每行的供货商：填了编码按编码，只填名称按名称；只认本组织启用的采购类供货商
     *
     * @param rows   行
     * @param user   当前用户
     * @param issues 错误
     */
    public void resolveSuppliers(List<PdImportRow> rows, SecurityUserInfo user, PdImportIssues issues) {
        List<String> codes = rows.stream().map(r -> r.get(PdImportColumn.SUPPLIER_CODE)).filter(Objects::nonNull)
                .distinct().toList();
        List<String> names = rows.stream().filter(r -> !r.has(PdImportColumn.SUPPLIER_CODE))
                .map(r -> r.get(PdImportColumn.SUPPLIER_NAME)).filter(Objects::nonNull).distinct().toList();
        Map<String, List<BpSupplierArchivesBase>> byCode = groupByKey(querySuppliers(codes, true, user),
                BpSupplierArchivesBase::getSupplierCode);
        Map<String, List<BpSupplierArchivesBase>> byName = groupByKey(querySuppliers(names, false, user),
                BpSupplierArchivesBase::getSupplierName);
        for (PdImportRow row : rows) {
            boolean byCodeInput = row.has(PdImportColumn.SUPPLIER_CODE);
            String input = byCodeInput ? row.get(PdImportColumn.SUPPLIER_CODE) : row.get(PdImportColumn.SUPPLIER_NAME);
            if (input == null) {
                continue;
            }
            List<BpSupplierArchivesBase> found = (byCodeInput ? byCode : byName).getOrDefault(ImportText.matchKey(input), List.of());
            if (found.isEmpty()) {
                issues.error(row.getRowNumber(), ImportConstants.PD_IMPORT_SUPPLIER_NOT_FOUND, input);
            } else if (found.size() > 1) {
                issues.error(row.getRowNumber(), ImportConstants.PD_IMPORT_SUPPLIER_NAME_AMBIGUOUS, input);
            } else {
                row.setSupplier(found.get(0));
            }
        }
    }

    private List<BpSupplierArchivesBase> querySuppliers(List<String> values, boolean byCode, SecurityUserInfo user) {
        List<BpSupplierArchivesBase> result = new ArrayList<>();
        for (List<String> batch : Lists.partition(values, QUERY_BATCH)) {
            result.addAll(supplierService.getBaseMapper().selectList(new LambdaQueryWrapper<BpSupplierArchivesBase>()
                    .in(byCode ? BpSupplierArchivesBase::getSupplierCode : BpSupplierArchivesBase::getSupplierName, batch)
                    .eq(BpSupplierArchivesBase::getOrgId, user.getOrgId())
                    .eq(BpSupplierArchivesBase::getTenantId, user.getTenantId())
                    .eq(BpSupplierArchivesBase::getStatus, BpStatusTypeEnum.ENABLE.getVal())
                    .eq(BpSupplierArchivesBase::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())
                    .eq(BpSupplierArchivesBase::getSupplierType, SupplierTypeEnum.PURCHASE.getType())));
        }
        return result;
    }

    /**
     * 找出系统里已有的产品，并剔除要跳过的产品：
     * 编码找到的已有产品名称、型号、规格与文件不一致时跳过；两个产品对到同一个已有产品时后一个跳过。
     *
     * @param products 合并后的产品（会被移除要跳过的）
     * @param user     当前用户
     * @param issues   错误与提醒
     */
    public void resolveExisting(List<PdImportProduct> products, SecurityUserInfo user, PdImportIssues issues) {
        Map<String, List<PdInfoSpu>> byCode = groupByKey(queryProducts(products, PdImportColumn.PD_CODE, user),
                PdInfoSpu::getPdCode);
        Map<String, List<PdInfoSpu>> byIdentity = queryProducts(products, PdImportColumn.PD_CN_NAME, user).stream()
                .filter(p -> p.getPdType() == null || p.getPdType() != PD_TYPE_RECYCLE)
                .collect(Collectors.groupingBy(PdImportResolver::identityKey));
        Map<Long, Integer> claimed = new HashMap<>();
        Locale locale = UserLocaleContextHolder.getLocale();
        for (Iterator<PdImportProduct> it = products.iterator(); it.hasNext(); ) {
            PdImportProduct product = it.next();
            Match match = findExisting(product, byCode, byIdentity, issues);
            if (match.rejected()) {
                // 已报错（编码在回收站、名称规格对上多个），整批不会导入，不再对它做必填等校验
                it.remove();
                continue;
            }
            PdInfoSpu existing = match.existing();
            if (existing == null) {
                continue;
            }
            Integer claimedRow = claimed.putIfAbsent(existing.getPdId(), product.getFirstRow());
            if (claimedRow != null) {
                issues.warn(product.getFirstRow(), ImportConstants.PD_IMPORT_SAME_EXISTING_SKIPPED, claimedRow);
                it.remove();
            } else if (identityDiffers(product, existing, issues)) {
                it.remove();
            } else {
                verifyOrderLock(product, existing, issues, locale);
                product.setExisting(existing);
            }
        }
    }

    private Match findExisting(PdImportProduct product, Map<String, List<PdInfoSpu>> byCode,
                               Map<String, List<PdInfoSpu>> byIdentity, PdImportIssues issues) {
        if (product.has(PdImportColumn.PD_CODE)) {
            List<PdInfoSpu> found = byCode.getOrDefault(ImportText.matchKey(product.get(PdImportColumn.PD_CODE)), List.of());
            if (found.isEmpty()) {
                return Match.NONE;
            }
            PdInfoSpu existing = found.get(0);
            if (existing.getPdType() != null && existing.getPdType() == PD_TYPE_RECYCLE) {
                issues.error(product.getFirstRow(), ImportConstants.PD_IMPORT_CODE_IN_RECYCLE, existing.getPdCode());
                return Match.REJECTED;
            }
            return new Match(existing, false);
        }
        List<PdInfoSpu> found = byIdentity.getOrDefault(PdImportMerger.identityKey(product.getValues()), List.of());
        if (found.size() > 1) {
            issues.error(product.getFirstRow(), ImportConstants.PD_IMPORT_PRODUCT_AMBIGUOUS);
            return Match.REJECTED;
        }
        return found.isEmpty() ? Match.NONE : new Match(found.get(0), false);
    }

    /**
     * 查找已有产品的结果
     *
     * @param existing 对上的已有产品，没有为 null
     * @param rejected 是否已报错
     */
    private record Match(PdInfoSpu existing, boolean rejected) {
        private static final Match NONE = new Match(null, false);
        private static final Match REJECTED = new Match(null, true);
    }

    /**
     * 编码对上了，但名称、型号、规格与文件里填的不一致：整个产品跳过
     */
    private static boolean identityDiffers(PdImportProduct product, PdInfoSpu existing, PdImportIssues issues) {
        for (PdImportColumn column : PdImportColumn.IDENTITY) {
            String dbValue = identityValue(existing, column);
            if (product.has(column) && !ImportText.matchKey(product.get(column)).equals(ImportText.matchKey(dbValue))) {
                issues.warn(product.getFirstRow(), ImportConstants.PD_IMPORT_EXISTING_IDENTITY_SKIPPED,
                        existing.getPdCode(), column.getHeader(), dbValue == null ? "" : dbValue);
                return true;
            }
        }
        return false;
    }

    private void verifyOrderLock(PdImportProduct product, PdInfoSpu existing, PdImportIssues issues, Locale locale) {
        try {
            BizOrderLockService.verifyLock(existing.getPdId(), existing.getCreateBy(), BizSourceBillTypeEnum.PRODUCT_ARCHIVES);
        } catch (ServiceException e) {
            issues.errorText(product.getFirstRow(), importMessageConverter.convertMessage(e.getResultCode(), locale));
        }
    }

    private List<PdInfoSpu> queryProducts(List<PdImportProduct> products, PdImportColumn column, SecurityUserInfo user) {
        List<String> values = products.stream()
                .filter(p -> column == PdImportColumn.PD_CODE || !p.has(PdImportColumn.PD_CODE))
                .map(p -> p.get(column)).filter(Objects::nonNull).distinct().toList();
        List<PdInfoSpu> result = new ArrayList<>();
        for (List<String> batch : Lists.partition(values, QUERY_BATCH)) {
            result.addAll(pdInfoSpuMapper.selectList(new LambdaQueryWrapper<PdInfoSpu>()
                    .in(column == PdImportColumn.PD_CODE ? PdInfoSpu::getPdCode : PdInfoSpu::getPdCnName, batch)
                    .eq(PdInfoSpu::getOrgId, user.getOrgId())
                    .eq(PdInfoSpu::getDeleteFlag, NormalDeleteEnum.NORMAL.getKey())));
        }
        return result;
    }

    /**
     * 补齐已有产品的计量单位（存在明细表）和现有 SKU（按供货商放进 {@link PdImportProduct#getExistingSkus()}）
     *
     * @param products 合并后的产品
     */
    public void loadExistingData(List<PdImportProduct> products) {
        Map<Long, PdImportProduct> byPdId = products.stream().filter(p -> !p.isNew())
                .collect(Collectors.toMap(p -> p.getExisting().getPdId(), Function.identity()));
        for (List<Long> batch : Lists.partition(new ArrayList<>(byPdId.keySet()), QUERY_BATCH)) {
            pdInfoDetailMapper.selectByIds(batch)
                    .forEach(d -> byPdId.get(d.getPdId()).getExisting().setMeterUnitName(d.getMeterUnitName()));
            pdInfoSkuMapper.selectList(new LambdaQueryWrapper<PdInfoSku>().in(PdInfoSku::getPdId, batch))
                    .forEach(sku -> byPdId.get(sku.getPdId()).getExistingSkus().putIfAbsent(sku.getSupplierId(), sku));
        }
    }

    /**
     * 条码校验并定下每个供货商要新挂的条码（DES-0005 6.7）：
     * 已挂在同一 SKU 上的跳过；被组织内其他 SKU 占用（含已停用）报错；文件里两个产品写了同一个条码报错；
     * 同一产品几个供货商写了同一个条码只挂第一个。
     *
     * @param products 合并后的产品（已解析已有产品和现有 SKU）
     * @param user     当前用户
     * @param issues   错误与提醒
     */
    public void planBarcodes(List<PdImportProduct> products, SecurityUserInfo user, PdImportIssues issues) {
        Map<String, PdSkuBarcode> used = queryBarcodes(products, user);
        Map<String, Integer> fileOwners = new HashMap<>();
        for (PdImportProduct product : products) {
            Map<String, Integer> productBarcodes = new HashMap<>();
            for (PdImportProduct.Supplier supplier : product.getSuppliers().values()) {
                PdInfoSku sku = product.getExistingSkus().get(supplier.getArchive().getSupplierId());
                for (String barcode : supplier.allBarcodes()) {
                    int row = supplier.getBarcodeRows().get(barcode);
                    Integer otherProductRow = fileOwners.putIfAbsent(barcode, product.getFirstRow());
                    PdSkuBarcode owner = used.get(barcode);
                    if (otherProductRow != null && otherProductRow != product.getFirstRow()) {
                        issues.error(row, ImportConstants.PD_IMPORT_BARCODE_DUPLICATE, barcode, otherProductRow);
                    } else if (owner != null && (sku == null || !sku.getSkuPdId().equals(owner.getSkuPdId()))) {
                        issues.error(row, ImportConstants.PD_IMPORT_BARCODE_USED, barcode);
                    } else if (productBarcodes.putIfAbsent(barcode, row) != null) {
                        issues.warn(row, ImportConstants.PD_IMPORT_BARCODE_ON_OTHER_SUPPLIER, barcode);
                    } else if (owner == null) {
                        supplier.getBarcodesToAttach().add(barcode);
                    } else if (barcode.equals(supplier.getMainBarcode())) {
                        supplier.setAttachedMain(owner);
                    }
                }
            }
        }
    }

    private Map<String, PdSkuBarcode> queryBarcodes(List<PdImportProduct> products, SecurityUserInfo user) {
        List<String> barcodes = products.stream().flatMap(p -> p.getSuppliers().values().stream())
                .flatMap(s -> s.allBarcodes().stream()).distinct().toList();
        Map<String, PdSkuBarcode> result = new HashMap<>();
        for (List<String> batch : Lists.partition(barcodes, QUERY_BATCH)) {
            pdSkuBarcodeMapper.selectList(new LambdaQueryWrapper<PdSkuBarcode>()
                    .in(PdSkuBarcode::getBarcode, batch).eq(PdSkuBarcode::getOrgId, user.getOrgId()))
                    .forEach(b -> result.put(b.getBarcode(), b));
        }
        return result;
    }

    private static String identityKey(PdInfoSpu spu) {
        Map<PdImportColumn, String> values = new EnumMap<>(PdImportColumn.class);
        PdImportColumn.IDENTITY.forEach(c -> values.put(c, identityValue(spu, c)));
        return PdImportMerger.identityKey(values);
    }

    private static String identityValue(PdInfoSpu spu, PdImportColumn column) {
        return switch (column) {
            case PD_CN_NAME -> spu.getPdCnName();
            case PD_CN_MODEL -> spu.getPdCnModel();
            case SPECS_CN -> spu.getSpecsCnName();
            default -> throw new IllegalArgumentException(column.name());
        };
    }

    private static <T> Map<String, List<T>> groupByKey(Collection<T> items, Function<T, String> key) {
        return items.stream().collect(Collectors.groupingBy(i -> ImportText.matchKey(key.apply(i))));
    }
}
