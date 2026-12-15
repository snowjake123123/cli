package com.huake.erp.agent.field;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 产品写操作字段清单，与网页「产品管理 → 产品档案 → 新增」页面一致；字段配置单据为「产品档案」（PRODUCT_ARCHIVES）
 *
 * <p>包装信息、货源（供货商）各支持一行，键分别以 pack、supplier 开头；指导价不在本清单内。</p>
 *
 * @author kian
 * @since 2026-10-30
 */
@Component
@RequiredArgsConstructor
public class AgentProductFieldSets {

    public static final String BILL_PRODUCT = "PRODUCT_ARCHIVES";

    /** 包装字段键前缀 */
    public static final String PACK_PREFIX = "pack";

    /** 货源字段键前缀 */
    public static final String SUPPLIER_PREFIX = "supplier";

    /** 主营行业最多个数（网页 5 个选择框） */
    public static final int INDUSTRY_LIMIT = 5;

    /** 检验方式：抽检（需填抽检比例） */
    public static final String INSPECT_PART = "1";

    /** 立方厘米换算立方米 */
    private static final BigDecimal CM3_PER_M3 = new BigDecimal("1000000");

    private static final int VOLUME_SCALE = 6;

    private final AgentOptionSources sources;

    /**
     * 新建产品
     *
     * @param referenceCheck  系统参数「产品档案引用必填校验」是否开启；未开启时字段配置对详细信息与型号的必录不生效（同网页）
     * @param defaultCategory 默认分类名称（本组织系统初始化的「未分组」）
     * @return 字段清单
     */
    public AgentFieldSet productCreate(boolean referenceCheck, Supplier<String> defaultCategory) {
        boolean off = !referenceCheck;
        List<AgentFieldDef> f = new ArrayList<>();
        String b = "base.";
        String d = "detail.";
        String inv = "inventory.";
        f.add(AgentFieldDef.text("pdCnName", "产品中文名称", 50).required().config(b + "pdCnName"));
        f.add(AgentFieldDef.text("pdEnName", "产品英文名称", 100).required().config(b + "pdEnName"));
        f.add(AgentFieldDef.option("categories", "产品分类", sources.productCategories()).multiple().required()
                .config(b + "categoryIds", b + "categorys").defaultValue(r -> defaultCategory.get()));
        f.add(AgentFieldDef.text("pdCnModel", "中文型号", 100).config(b + "pdCnModel").configRequiredOff(off));
        f.add(AgentFieldDef.text("pdEnModel", "英文型号", 200).config(b + "pdEnModel").configRequiredOff(off));
        f.add(AgentFieldDef.text("specsCnName", "中文规格", 3000).config(b + "specsCnName"));
        f.add(AgentFieldDef.text("specsEnName", "英文规格", 3000).config(b + "specsEnName").hint("不能含中文"));
        f.add(AgentFieldDef.option("brand", "品牌", sources.brands()).config(b + "brandId"));
        f.add(AgentFieldDef.option("customsCode", "海关编码", sources.hsCodes()).config(d + "customsCode", d + "hsId").configRequiredOff(off)
                .hint("选定后海关中英文名、增值税率、退税率、计量单位按海关编码带出"));
        f.add(AgentFieldDef.text("customsCnName", "海关中文名称", 50).config(d + "customsCnName").configRequiredOff(off)
                .defaultValue(r -> hsExtra(r, AgentOptionSources.EXTRA_HS_CN_NAME)));
        f.add(AgentFieldDef.text("customsEnName", "海关英文名称", 100).config(d + "customsEnName").configRequiredOff(off)
                .defaultValue(r -> hsExtra(r, AgentOptionSources.EXTRA_HS_EN_NAME)));
        f.add(AgentFieldDef.number("valueAddedTax", "增值税率").config(d + "valueAddedTax").configRequiredOff(off)
                .defaultValue(r -> hsExtra(r, AgentOptionSources.EXTRA_HS_VAT)));
        f.add(AgentFieldDef.number("taxRefundRate", "退税率").config(d + "taxRefundRate").configRequiredOff(off)
                .defaultValue(r -> hsExtra(r, AgentOptionSources.EXTRA_HS_TAX_REFUND)));
        f.add(AgentFieldDef.option("country", "原产国家", sources.country()).config(d + "countryId").configRequiredOff(off));
        f.add(AgentFieldDef.text("placeOrigin", "原产地", 50).config(d + "placeOrigin").configRequiredOff(off));
        f.add(AgentFieldDef.option("meterUnit", "计量单位", sources.meteringUnits("计量单位")).required().config(d + "meterUnitName")
                .defaultValue(r -> hsExtra(r, AgentOptionSources.EXTRA_HS_UNIT)));
        f.add(AgentFieldDef.option("pdType", "产品状态", sources.fixed("产品状态", "0", "在售", "1", "下架")).config(b + "pdType"));
        f.add(AgentFieldDef.option("industries", "主营行业", sources.industries()).multiple().config(d + "industryIds").configRequiredOff(off)
                .hint("最多 " + INDUSTRY_LIMIT + " 个"));
        f.add(AgentFieldDef.text("remark", "备注", 200).config(d + "remark").configRequiredOff(off));

        f.add(AgentFieldDef.option("warehouse", "默认仓库", sources.warehouses()).config(inv + "warehouseId"));
        f.add(AgentFieldDef.number("minInventory", "最小库存").config(inv + "minInventory"));
        f.add(AgentFieldDef.number("maxInventory", "最大库存").config(inv + "maxInventory"));
        f.add(AgentFieldDef.number("sellByDate", "保质期（天）").config(inv + "sellByDate"));
        AgentOptionSource inspect = sources.fixed("检验方式", "0", "全检", INSPECT_PART, "抽检", "2", "免检");
        f.add(AgentFieldDef.option("inWarehouseType", "入库检验方式", inspect).config(inv + "inWarehouseType").defaultValue("2"));
        f.add(AgentFieldDef.number("inWarehouseProportion", "入库抽检比例（%）").dependsOn("inWarehouseType").config(inv + "inWarehouseProportion")
                .hint("入库检验方式为抽检时必填，1～99"));
        f.add(AgentFieldDef.option("outWarehouseType", "出库检验方式", inspect).config(inv + "outWarehouseType").defaultValue("2"));
        f.add(AgentFieldDef.number("outWarehouseProportion", "出库抽检比例（%）").dependsOn("outWarehouseType").config(inv + "outWarehouseProportion")
                .hint("出库检验方式为抽检时必填，1～99"));
        f.add(AgentFieldDef.bool("expiryEnabled", "是否启用效期").defaultValue("否"));

        f.addAll(packFields());
        f.addAll(supplierFields());
        return new AgentFieldSet("product.create", BILL_PRODUCT, f);
    }

    /** 一行包装信息（网页包装行的必录只有包装方式、内装数量、包装体积；字段配置的必录在网页不生效） */
    private List<AgentFieldDef> packFields() {
        List<AgentFieldDef> f = new ArrayList<>();
        String p = "pack.";
        AgentOptionSource weight = sources.meteringUnits("计量单位-重量", 1);
        f.add(AgentFieldDef.text("packModes", "包装方式", 200).required().config(p + "packageModes").hint("填写任一 pack 开头的字段即新增一行包装"));
        f.add(AgentFieldDef.text("packEnModes", "包装方式（英文）", 200).config(p + "packageEnModes"));
        f.add(AgentFieldDef.number("packNetWeight", "单个净重").config(p + "netWeight"));
        f.add(AgentFieldDef.option("packNetWeightUnit", "单个净重单位", weight).config(p + "netWeightUnit"));
        f.add(AgentFieldDef.number("packGrossWeight", "单个毛重").config(p + "grossWeight"));
        f.add(AgentFieldDef.option("packGrossWeightUnit", "单个毛重单位", weight).config(p + "grossWeightUnit"));
        f.add(AgentFieldDef.option("packUnit", "包装单位", sources.meteringUnits("计量单位-包装", 7)).config(p + "packageUnit"));
        f.add(AgentFieldDef.number("packCount", "内装数量").required().config(p + "packageCount"));
        f.add(AgentFieldDef.number("packTotalNetWeight", "包装净重").config(p + "packageNetWeight"));
        f.add(AgentFieldDef.option("packTotalNetWeightUnit", "包装净重单位", weight).config(p + "packageNetWeightUnit"));
        f.add(AgentFieldDef.number("packTotalGrossWeight", "包装毛重").config(p + "packageGrossWeight"));
        f.add(AgentFieldDef.option("packTotalGrossWeightUnit", "包装毛重单位", weight).config(p + "packageGrossWeightUnit"));
        f.add(AgentFieldDef.number("packLength", "包装长").config(p + "length"));
        f.add(AgentFieldDef.number("packWidth", "包装宽").config(p + "width"));
        f.add(AgentFieldDef.number("packHeight", "包装高").config(p + "height"));
        f.add(AgentFieldDef.option("packLengthUnit", "尺寸单位", sources.meteringUnits("计量单位-尺寸", 0)).config(p + "lengthUnitName"));
        f.add(AgentFieldDef.option("packVolumeUnit", "体积单位", sources.meteringUnits("计量单位-体积", 5)).config(p + "volumeUnitName"));
        f.add(AgentFieldDef.number("packVolume", "包装体积").required().config(p + "volumeUnitName")
                .defaultValue(AgentProductFieldSets::volumeOf).hint("不填时按长×宽×高计算（厘米→立方米自动换算）"));
        f.forEach(def -> def.configRequiredOff(true));
        return f;
    }

    /** 一行货源（网页「供货商」弹窗） */
    private List<AgentFieldDef> supplierFields() {
        List<AgentFieldDef> f = new ArrayList<>();
        String s = "supplier.";
        f.add(AgentFieldDef.option("supplier", "供货商", sources.suppliers()).required().config(s + "supplierName")
                .hint("填写任一 supplier 开头的字段即新增一行货源；按供货商名称或编号匹配"));
        f.add(AgentFieldDef.option("supplierType", "供货类型", sources.fixed("供货类型", "0", "采购", "2", "委外"))
                .config(s + "supplierType").defaultValue("0"));
        f.add(AgentFieldDef.text("supplierManufacturerNo", "厂家货号", 100).config(s + "manufacturerNo"));
        f.add(AgentFieldDef.number("supplierProductionCycle", "交货周期（天）").config(s + "productionCycle"));
        f.add(AgentFieldDef.option("supplierGrade", "供货等级", sources.fixed("供货等级", "1", "A", "2", "B", "3", "C", "4", "D"))
                .config(s + "supplyGrade").defaultValue("1"));
        f.add(AgentFieldDef.option("supplierEnabled", "货源状态", sources.fixed("货源状态", "0", "启用", "1", "停用"))
                .config(s + "isEnabled").defaultValue("0"));
        f.add(AgentFieldDef.text("supplierReplenishSpecs", "补充规格", 255).config(s + "replenishSpecs"));
        f.add(AgentFieldDef.text("supplierRemarks", "货源备注", 255).config(s + "remarks"));
        return f;
    }

    /** 按已选海关编码带出的信息（海关名称、计量单位、税率），未选海关编码返回 null */
    private static String hsExtra(Map<String, AgentFieldValue> resolved, String key) {
        AgentFieldValue hs = resolved.get("customsCode");
        if (hs == null || hs.option() == null) {
            return null;
        }
        Object v = hs.option().getExtra().get(key);
        return v == null ? null : (v instanceof BigDecimal n ? n.stripTrailingZeros().toPlainString() : String.valueOf(v));
    }

    /** 默认体积：长×宽×高，尺寸为厘米且体积单位为立方米时换算（同网页） */
    private static String volumeOf(Map<String, AgentFieldValue> resolved) {
        AgentFieldValue l = resolved.get("packLength");
        AgentFieldValue w = resolved.get("packWidth");
        AgentFieldValue h = resolved.get("packHeight");
        if (l == null || w == null || h == null) {
            return null;
        }
        BigDecimal v = l.decimalValue().multiply(w.decimalValue()).multiply(h.decimalValue());
        AgentFieldValue lu = resolved.get("packLengthUnit");
        AgentFieldValue vu = resolved.get("packVolumeUnit");
        if (lu != null && vu != null && "厘米".equals(lu.label()) && "立方米".equals(vu.label())) {
            v = v.divide(CM3_PER_M3, VOLUME_SCALE, RoundingMode.HALF_UP);
        }
        return v.stripTrailingZeros().toPlainString();
    }
}
