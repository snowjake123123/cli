package com.huake.erp.product.service.imports;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import com.huake.erp.common.util.ImportText;
import com.huake.erp.product.entity.PdPackage;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * 由导入的尺寸重量生成包装（DES-0005 6.6）：
 * <ul>
 *   <li>单件包装：内装数量 1，包装单位即计量单位，单件尺寸重量写在这一条；</li>
 *   <li>包装 1～3：包装单位与内装数量成对，内装数量按计量单位计算；</li>
 *   <li>长度单位厘米，体积 = 长×宽×高 ÷ 1,000,000 立方米，保留 6 位小数；重量单位按模板 kg / g。</li>
 * </ul>
 *
 * @author kian
 * @since 2026-11-30
 */
public final class PdImportPackages {

    static final String UNIT_KG = "千克";
    static final String UNIT_G = "克";
    static final String UNIT_CM = "厘米";
    static final String UNIT_CBM = "立方米";
    private static final BigDecimal CM3_PER_CBM = BigDecimal.valueOf(1_000_000);
    private static final int SCALE = 6;

    /**
     * 包装 1～3 的列
     */
    static final List<PackColumns> PACKS = List.of(
            new PackColumns(1, PdImportColumn.PACK1_UNIT, PdImportColumn.PACK1_COUNT, PdImportColumn.PACK1_LENGTH,
                    PdImportColumn.PACK1_WIDTH, PdImportColumn.PACK1_HEIGHT, PdImportColumn.PACK1_GROSS_WEIGHT),
            new PackColumns(2, PdImportColumn.PACK2_UNIT, PdImportColumn.PACK2_COUNT, PdImportColumn.PACK2_LENGTH,
                    PdImportColumn.PACK2_WIDTH, PdImportColumn.PACK2_HEIGHT, PdImportColumn.PACK2_GROSS_WEIGHT),
            new PackColumns(3, PdImportColumn.PACK3_UNIT, PdImportColumn.PACK3_COUNT, PdImportColumn.PACK3_LENGTH,
                    PdImportColumn.PACK3_WIDTH, PdImportColumn.PACK3_HEIGHT, PdImportColumn.PACK3_GROSS_WEIGHT));

    private static final List<PdImportColumn> UNIT_COLUMNS = List.of(PdImportColumn.UNIT_LENGTH, PdImportColumn.UNIT_WIDTH,
            PdImportColumn.UNIT_HEIGHT, PdImportColumn.UNIT_NET_WEIGHT, PdImportColumn.UNIT_GROSS_WEIGHT);

    private PdImportPackages() {
    }

    /**
     * 重量单位文字（kg / g，不区分大小写）转成系统存的中文单位
     *
     * @param text 模板里的重量单位，空按 kg
     * @return 千克 / 克；不认识返回空
     */
    static Optional<String> weightUnit(String text) {
        if (text == null || "kg".equalsIgnoreCase(text)) {
            return Optional.of(UNIT_KG);
        }
        return "g".equalsIgnoreCase(text) ? Optional.of(UNIT_G) : Optional.empty();
    }

    /**
     * 是否填了单件尺寸或重量
     *
     * @param product 合并后的产品
     * @return 是否填了
     */
    static boolean hasUnitSize(PdImportProduct product) {
        return UNIT_COLUMNS.stream().anyMatch(product::has);
    }

    /**
     * 产品层要写的包装：填了单件尺寸重量时有单件包装，再加填了的包装 1～3
     *
     * @param product 合并后的产品（已校验）
     * @return 未入库的包装（不含产品 id）
     */
    static List<PdPackage> productPackages(PdImportProduct product) {
        List<PdPackage> packages = new ArrayList<>();
        if (hasUnitSize(product)) {
            packages.add(unitPackage(product));
        }
        PACKS.stream().filter(p -> product.has(p.unit())).forEach(p -> packages.add(outerPackage(product, p)));
        for (int i = 0; i < packages.size(); i++) {
            packages.get(i).setSort(i);
        }
        return packages;
    }

    /**
     * 单件包装：包装单位为计量单位、内装数量 1。供货商层挂条码时也用它。
     *
     * @param product 合并后的产品（已校验）
     * @return 未入库的包装
     */
    static PdPackage unitPackage(PdImportProduct product) {
        String meterUnit = product.meterUnit();
        PdPackage pack = basePackage(product, meterUnit, BigDecimal.ONE);
        pack.setPackageModes("1" + meterUnit);
        pack.setPackageGrossWeight(pack.getGrossWeight());
        pack.setPackageGrossWeightUnit(pack.getGrossWeightUnit());
        setSize(pack, product.get(PdImportColumn.UNIT_LENGTH), product.get(PdImportColumn.UNIT_WIDTH),
                product.get(PdImportColumn.UNIT_HEIGHT));
        return pack;
    }

    private static PdPackage outerPackage(PdImportProduct product, PackColumns columns) {
        String meterUnit = product.meterUnit();
        BigDecimal count = number(product.get(columns.count()));
        PdPackage pack = basePackage(product, product.get(columns.unit()), count);
        pack.setPackageModes("1" + pack.getPackageUnit() + count.stripTrailingZeros().toPlainString() + meterUnit);
        pack.setPackageGrossWeight(number(product.get(columns.grossWeight())));
        pack.setPackageGrossWeightUnit(pack.getPackageGrossWeight() == null ? null : UNIT_KG);
        setSize(pack, product.get(columns.length()), product.get(columns.width()), product.get(columns.height()));
        return pack;
    }

    private static PdPackage basePackage(PdImportProduct product, String packageUnit, BigDecimal count) {
        String weightUnit = weightUnit(product.get(PdImportColumn.WEIGHT_UNIT)).orElse(UNIT_KG);
        PdPackage pack = new PdPackage();
        pack.setPackageUnit(packageUnit);
        pack.setPackageCount(count);
        pack.setMeterUnitName(product.meterUnit());
        pack.setNetWeight(number(product.get(PdImportColumn.UNIT_NET_WEIGHT)));
        pack.setNetWeightUnit(pack.getNetWeight() == null ? null : weightUnit);
        pack.setGrossWeight(number(product.get(PdImportColumn.UNIT_GROSS_WEIGHT)));
        pack.setGrossWeightUnit(pack.getGrossWeight() == null ? null : weightUnit);
        return pack;
    }

    private static void setSize(PdPackage pack, String length, String width, String height) {
        pack.setLength(number(length));
        pack.setWidth(number(width));
        pack.setHeight(number(height));
        if (Stream.of(pack.getLength(), pack.getWidth(), pack.getHeight()).anyMatch(Objects::nonNull)) {
            pack.setLengthUnitName(UNIT_CM);
        }
        if (pack.getLength() != null && pack.getWidth() != null && pack.getHeight() != null) {
            pack.setVolume(pack.getLength().multiply(pack.getWidth()).multiply(pack.getHeight())
                    .divide(CM3_PER_CBM, SCALE, RoundingMode.HALF_UP));
            pack.setVolumeUnitName(UNIT_CBM);
        }
    }

    /**
     * 已有包装和导入包装是否同一条：包装单位规范化后相同
     *
     * @param existing 已有包装
     * @param imported 导入包装
     * @return 是否同一条
     */
    static boolean sameUnit(PdPackage existing, PdPackage imported) {
        return ImportText.matchKey(existing.getPackageUnit()).equals(ImportText.matchKey(imported.getPackageUnit()));
    }

    /**
     * 导入值覆盖到已有包装：只覆盖导入里有值的字段，包装方式文字保留原来的（可能是人工写的说明）
     *
     * @param existing 已有包装（会被修改）
     * @param imported 导入包装
     */
    static void overlay(PdPackage existing, PdPackage imported) {
        String packageModes = existing.getPackageModes();
        BeanUtil.copyProperties(imported, existing, CopyOptions.create().ignoreNullValue()
                .setIgnoreProperties("packageId", "pdId", "relatedType", "sort"));
        if (packageModes != null) {
            existing.setPackageModes(packageModes);
        }
    }

    /**
     * 已校验过的数字文本转成数字
     *
     * @param text 数字文本
     * @return 数字，空返回 null
     */
    static BigDecimal number(String text) {
        return text == null ? null : new BigDecimal(text.strip());
    }

    /**
     * 包装 n 的列
     *
     * @param index       序号 1～3
     * @param unit        包装单位
     * @param count       内装数量
     * @param length      长
     * @param width       宽
     * @param height      高
     * @param grossWeight 毛重（kg）
     */
    record PackColumns(int index, PdImportColumn unit, PdImportColumn count, PdImportColumn length,
                       PdImportColumn width, PdImportColumn height, PdImportColumn grossWeight) {
    }
}
