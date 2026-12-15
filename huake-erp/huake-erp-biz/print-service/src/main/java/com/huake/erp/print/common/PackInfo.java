package com.huake.erp.print.common;

import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * 明细的包装信息（用户 2026-12-10，云效 GGXM-7426）：与单据详情页点开的「包装信息」一致，取自明细的包装快照，
 * 都是一件产品或一个包装的值，单位单独给出（例如毛重 0.44、单位「千克」），模板里可以用计算式换算（*1000 换成克）。
 * 整行合计（总毛重、总体积等 = 包装件数 × 包装的值）仍在明细自己的字段里。
 * 在明细里的路径是「列表.pack.字段」，字段栏里和明细其他字段列在一起。
 *
 * @param grossWeight              单位毛重（一件产品）
 * @param grossWeightUnit          单位毛重的单位
 * @param grossWeightUnitEn        单位毛重的单位（英文）
 * @param netWeight                单位净重（一件产品）
 * @param netWeightUnit            单位净重的单位
 * @param netWeightUnitEn          单位净重的单位（英文）
 * @param packageGrossWeight       包装毛重（一个包装）
 * @param packageGrossWeightUnit   包装毛重的单位
 * @param packageGrossWeightUnitEn 包装毛重的单位（英文）
 * @param packageNetWeight         包装净重（一个包装）
 * @param packageNetWeightUnit     包装净重的单位
 * @param packageNetWeightUnitEn   包装净重的单位（英文）
 * @param volume                   单位体积（一个包装）
 * @param volumeUnit               体积单位
 * @param volumeUnitEn             体积单位（英文）
 * @param lengthUnit               长度单位（箱长、箱宽、箱高的单位）
 * @param lengthUnitEn             长度单位（英文）
 * @author kian
 * @since 2026-12-10
 */
public record PackInfo(
        @PrintField(name = "单位毛重", nameEn = "Unit G.W.", type = FieldType.NUMBER) BigDecimal grossWeight,
        @PrintField(name = "单位毛重的单位", nameEn = "Unit G.W. UOM", en = true) String grossWeightUnit,
        String grossWeightUnitEn,
        @PrintField(name = "单位净重", nameEn = "Unit N.W.", type = FieldType.NUMBER) BigDecimal netWeight,
        @PrintField(name = "单位净重的单位", nameEn = "Unit N.W. UOM", en = true) String netWeightUnit,
        String netWeightUnitEn,
        @PrintField(name = "包装毛重", nameEn = "G.W./CTN", type = FieldType.NUMBER) BigDecimal packageGrossWeight,
        @PrintField(name = "包装毛重的单位", nameEn = "G.W./CTN UOM", en = true) String packageGrossWeightUnit,
        String packageGrossWeightUnitEn,
        @PrintField(name = "包装净重", nameEn = "N.W./CTN", type = FieldType.NUMBER) BigDecimal packageNetWeight,
        @PrintField(name = "包装净重的单位", nameEn = "N.W./CTN UOM", en = true) String packageNetWeightUnit,
        String packageNetWeightUnitEn,
        @PrintField(name = "单位体积", nameEn = "Volume/CTN", type = FieldType.NUMBER) BigDecimal volume,
        @PrintField(name = "体积单位", nameEn = "Volume UOM", en = true) String volumeUnit,
        String volumeUnitEn,
        @PrintField(name = "长度单位", nameEn = "Length UOM", en = true) String lengthUnit,
        String lengthUnitEn) {

    /**
     * 包装快照 → 包装信息
     *
     * @param ps      明细的包装快照，可为空
     * @param unitsEn 单位英文名（中文名 → 英文名，见 {@link #unitNames}），没有的用中文
     * @return 包装信息；没有快照时为空
     */
    public static PackInfo of(BizProductPackSnapshot ps, Map<String, String> unitsEn) {
        if (ps == null) {
            return null;
        }
        return new PackInfo(
                ps.getGrossWeight(), ps.getGrossWeightUnit(), en(ps.getGrossWeightUnit(), unitsEn),
                ps.getNetWeight(), ps.getNetWeightUnit(), en(ps.getNetWeightUnit(), unitsEn),
                ps.getPackageGrossWeight(), ps.getPackageGrossWeightUnit(), en(ps.getPackageGrossWeightUnit(), unitsEn),
                ps.getPackageNetWeight(), ps.getPackageNetWeightUnit(), en(ps.getPackageNetWeightUnit(), unitsEn),
                ps.getVolume(), ps.getVolumeUnitName(), en(ps.getVolumeUnitName(), unitsEn),
                ps.getLengthUnitName(), en(ps.getLengthUnitName(), unitsEn));
    }

    /**
     * 包装快照里用到的单位名称（拿去查英文名）
     *
     * @param snapshots 包装快照
     * @return 单位中文名，可能有重复和空值（查英文名时会去掉）
     */
    public static Stream<String> unitNames(Collection<BizProductPackSnapshot> snapshots) {
        return snapshots.stream().filter(Objects::nonNull).flatMap(ps -> Stream.of(ps.getGrossWeightUnit(), ps.getNetWeightUnit(),
                ps.getPackageGrossWeightUnit(), ps.getPackageNetWeightUnit(), ps.getVolumeUnitName(), ps.getLengthUnitName()));
    }

    private static String en(String cn, Map<String, String> unitsEn) {
        return cn == null ? null : PrintText.en(cn, unitsEn.get(cn));
    }
}
