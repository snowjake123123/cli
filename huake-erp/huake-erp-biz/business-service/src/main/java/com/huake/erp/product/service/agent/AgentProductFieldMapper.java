package com.huake.erp.product.service.agent;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.agent.field.AgentFieldInput;
import com.huake.erp.agent.field.AgentFieldResult;
import com.huake.erp.agent.field.AgentOption;
import com.huake.erp.agent.field.AgentOptionSources;
import com.huake.erp.agent.field.AgentProductFieldSets;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.vo.agent.AgentProductCreateReqVo;
import com.huake.erp.product.vo.req.PdInfoInventoryUpsertVo;
import com.huake.erp.product.vo.req.PdSkuUpsertVo;
import com.huake.erp.product.vo.req.ProductBaseUpsertVo;
import com.huake.erp.product.vo.req.ProductDetailUpsertVo;
import com.huake.erp.product.vo.req.ProductUpsertVo;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 新建产品：网页保存时的联动校验（包装、货源、抽检比例、取值范围）与提交数据组装
 *
 * @author kian
 * @since 2026-10-30
 */
@Component
public class AgentProductFieldMapper {

    private static final BigDecimal PROPORTION_MAX = new BigDecimal("99");

    private static final BigDecimal INVENTORY_MAX = new BigDecimal("9999999");

    private static final BigDecimal SELL_BY_DATE_MAX = new BigDecimal("999");

    private static final BigDecimal PACK_COUNT_MAX = new BigDecimal("999999");

    private static final BigDecimal PRODUCTION_CYCLE_MAX = new BigDecimal("9999");

    /** 效期：启用 / 不启用 */
    private static final int EXPIRY_ENABLED = 1;
    private static final int EXPIRY_DISABLED = 0;

    /** 包装行排序：只有一行 */
    private static final int FIRST_SORT = 1;

    /**
     * 字段输入：fields 优先，旧版 CLI 的独立参数作为补充
     */
    public Map<String, String> input(AgentProductCreateReqVo reqVo) {
        String categories = CollUtil.isEmpty(reqVo.getCategoryIds()) ? null
                : reqVo.getCategoryIds().stream().map(String::valueOf).collect(Collectors.joining(","));
        return new AgentFieldInput()
                .put("pdCnName", reqVo.getPdCnName())
                .put("specsCnName", reqVo.getSpecsCnName())
                .put("pdCnModel", reqVo.getPdCnModel())
                .put("meterUnit", reqVo.getMeterUnitName())
                .put("remark", reqVo.getRemark())
                .put("categories", categories)
                .with(reqVo.getFields());
    }

    /**
     * 网页保存时的联动校验，问题追加到解析结果
     */
    public void check(AgentFieldResult r) {
        // 包装、货源都是可选的一行：没填就不校验其必填
        if (!r.provided(AgentProductFieldSets.PACK_PREFIX)) {
            r.drop(AgentProductFieldSets.PACK_PREFIX);
        }
        if (!r.provided(AgentProductFieldSets.SUPPLIER_PREFIX)) {
            r.drop(AgentProductFieldSets.SUPPLIER_PREFIX);
        }
        String specsEn = r.text("specsEnName");
        if (specsEn != null && specsEn.codePoints().anyMatch(c -> Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN)) {
            r.invalid("specsEnName", "英文规格不能含中文");
        }
        if (r.longValues("industries").size() > AgentProductFieldSets.INDUSTRY_LIMIT) {
            r.invalid("industries", "主营行业最多 " + AgentProductFieldSets.INDUSTRY_LIMIT + " 个");
        }
        checkProportion(r, "inWarehouseType", "inWarehouseProportion");
        checkProportion(r, "outWarehouseType", "outWarehouseProportion");
        r.range("minInventory", BigDecimal.ZERO, INVENTORY_MAX, true);
        r.range("maxInventory", BigDecimal.ZERO, INVENTORY_MAX, true);
        r.range("sellByDate", BigDecimal.ZERO, SELL_BY_DATE_MAX, true);
        r.range("packCount", BigDecimal.ZERO, PACK_COUNT_MAX, false);
        r.range("supplierProductionCycle", BigDecimal.ZERO, PRODUCTION_CYCLE_MAX, true);
    }

    /** 检验方式为抽检时显示抽检比例且必填（1～99） */
    private static void checkProportion(AgentFieldResult r, String typeKey, String proportionKey) {
        boolean part = AgentProductFieldSets.INSPECT_PART.equals(r.value(typeKey));
        r.requireWhen(proportionKey, part, r.getLabels().get(typeKey) + "为抽检");
        if (part) {
            r.range(proportionKey, BigDecimal.ONE, PROPORTION_MAX, true);
        }
    }

    /**
     * 组装与网页「保存」一致的产品数据（指导价为空）
     *
     * @param r 已通过校验的解析结果
     * @return 提交数据
     */
    public ProductUpsertVo toProduct(AgentFieldResult r) {
        AgentOption unit = r.get("meterUnit").option();
        ProductUpsertVo product = new ProductUpsertVo();
        product.setBase(toBase(r));
        product.setDetail(toDetail(r, unit));
        product.setInventory(toInventory(r));
        product.setPacks(r.has("packModes") ? List.of(toPack(r, unit.getLabel())) : List.of());
        product.setSupplierList(r.has("supplier") ? List.of(toSku(r)) : List.of());
        product.setPriceList(List.of());
        product.setFileReq(List.of());
        return product;
    }

    private static ProductBaseUpsertVo toBase(AgentFieldResult r) {
        ProductBaseUpsertVo base = new ProductBaseUpsertVo();
        base.setPdCnName(r.text("pdCnName"));
        base.setPdEnName(r.text("pdEnName"));
        base.setCategoryIds(r.longValues("categories"));
        base.setPdCnModel(r.text("pdCnModel"));
        base.setPdEnModel(r.text("pdEnModel"));
        base.setSpecsCnName(r.text("specsCnName"));
        base.setSpecsEnName(r.text("specsEnName"));
        base.setBrandId(r.longValue("brand"));
        base.setPdType(r.intValue("pdType"));
        return base;
    }

    private static ProductDetailUpsertVo toDetail(AgentFieldResult r, AgentOption unit) {
        ProductDetailUpsertVo detail = new ProductDetailUpsertVo();
        detail.setHsId(r.longValue("customsCode"));
        detail.setCustomsCode(r.label("customsCode"));
        detail.setCustomsCnName(r.text("customsCnName"));
        detail.setCustomsEnName(r.text("customsEnName"));
        detail.setValueAddedTax(r.decimal("valueAddedTax"));
        detail.setTaxRefundRate(r.decimal("taxRefundRate"));
        detail.setCountryId(r.longValue("country"));
        detail.setPlaceOrigin(r.text("placeOrigin"));
        detail.setMeterUnitId(unit.longValue());
        detail.setMeterUnitName(unit.getLabel());
        detail.setMeterUnitEnName(unit.getLabelEn());
        detail.setMeterUnitSymbol(unit.extraText(AgentOptionSources.EXTRA_SYMBOL));
        // 网页选计量单位时海关计量单位同步为计量单位
        detail.setCustomsUnitName(unit.getLabel());
        detail.setIndustryIds(r.longValues("industries"));
        detail.setRemark(r.text("remark"));
        return detail;
    }

    private static PdInfoInventoryUpsertVo toInventory(AgentFieldResult r) {
        PdInfoInventoryUpsertVo inventory = new PdInfoInventoryUpsertVo();
        inventory.setWarehouseId(r.longValue("warehouse"));
        inventory.setMinInventory(r.intValue("minInventory"));
        inventory.setMaxInventory(r.intValue("maxInventory"));
        inventory.setSellByDate(r.intValue("sellByDate"));
        inventory.setInWarehouseType(r.intValue("inWarehouseType"));
        inventory.setInWarehouseProportion(r.decimal("inWarehouseProportion"));
        inventory.setOutWarehouseType(r.intValue("outWarehouseType"));
        inventory.setOutWarehouseProportion(r.decimal("outWarehouseProportion"));
        inventory.setExpiryEnabled(Boolean.parseBoolean(r.value("expiryEnabled")) ? EXPIRY_ENABLED : EXPIRY_DISABLED);
        return inventory;
    }

    private static PdPackage toPack(AgentFieldResult r, String meterUnitName) {
        PdPackage pack = new PdPackage();
        pack.setPackageModes(r.text("packModes"));
        pack.setPackageEnModes(r.text("packEnModes"));
        pack.setNetWeight(r.decimal("packNetWeight"));
        pack.setNetWeightUnit(r.label("packNetWeightUnit"));
        pack.setGrossWeight(r.decimal("packGrossWeight"));
        pack.setGrossWeightUnit(r.label("packGrossWeightUnit"));
        pack.setPackageUnit(r.label("packUnit"));
        pack.setPackageCount(r.decimal("packCount"));
        pack.setMeterUnitName(meterUnitName);
        pack.setPackageNetWeight(r.decimal("packTotalNetWeight"));
        pack.setPackageNetWeightUnit(r.label("packTotalNetWeightUnit"));
        pack.setPackageGrossWeight(r.decimal("packTotalGrossWeight"));
        pack.setPackageGrossWeightUnit(r.label("packTotalGrossWeightUnit"));
        pack.setLength(r.decimal("packLength"));
        pack.setWidth(r.decimal("packWidth"));
        pack.setHeight(r.decimal("packHeight"));
        pack.setLengthUnitName(r.label("packLengthUnit"));
        pack.setVolume(r.decimal("packVolume"));
        pack.setVolumeUnitName(r.label("packVolumeUnit"));
        pack.setSort(FIRST_SORT);
        return pack;
    }

    private static PdSkuUpsertVo toSku(AgentFieldResult r) {
        AgentOption supplier = r.get("supplier").option();
        PdSkuUpsertVo sku = new PdSkuUpsertVo();
        sku.setSupplierId(supplier.longValue());
        sku.setSupplierName(supplier.getLabel());
        sku.setSupplierCode(supplier.extraText(AgentOptionSources.EXTRA_CODE));
        sku.setSupplierType(r.intValue("supplierType"));
        sku.setManufacturerNo(r.text("supplierManufacturerNo"));
        Integer cycle = r.intValue("supplierProductionCycle");
        sku.setProductionCycle(cycle == null ? null : String.valueOf(cycle));
        sku.setSupplyGrade(r.intValue("supplierGrade"));
        sku.setIsEnabled(r.intValue("supplierEnabled"));
        sku.setReplenishSpecs(r.text("supplierReplenishSpecs"));
        sku.setRemarks(r.text("supplierRemarks"));
        return sku;
    }
}
