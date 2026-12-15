package com.huake.erp.product.service.imports;

import lombok.Getter;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 产品导入模板的列定义，唯一一处：表头名、所属层级、长度上限、是否数字。按表头名称读取，列的位置和顺序不影响导入。
 *
 * @author kian
 * @since 2026-11-30
 */
@Getter
public enum PdImportColumn {
    MAIN_IMAGE("产品主图", Level.IMAGE, 0, false),
    DETAIL_IMAGE("细节图", Level.IMAGE, 0, false),
    PD_CODE("产品编码", Level.PRODUCT, 64, false),
    SUPPLIER_CODE("供货商编码", Level.SUPPLIER, 0, false),
    PD_CN_NAME("中文名称", Level.PRODUCT, 255, false),
    PD_EN_NAME("英文名称", Level.PRODUCT, 255, false),
    CATEGORY("产品分类", Level.PRODUCT, 0, false),
    PD_CN_MODEL("中文型号", Level.PRODUCT, 255, false),
    PD_EN_MODEL("英文型号", Level.PRODUCT, 255, false),
    SPECS_CN("中文规格", Level.PRODUCT, 3000, false),
    SPECS_EN("英文规格", Level.PRODUCT, 3000, false),
    BRAND("品牌名称", Level.PRODUCT, 64, false),
    CUSTOMS_CN_NAME("海关中文名", Level.PRODUCT, 255, false),
    ADDED_TAX_RATE("增值税", Level.PRODUCT, 0, true),
    CUSTOMS_CODE("海关编码", Level.PRODUCT, 255, false),
    CUSTOMS_EN_NAME("海关英文名", Level.PRODUCT, 255, false),
    TAX_REFUND_RATE("退税率", Level.PRODUCT, 0, true),
    COUNTRY("原产国家", Level.PRODUCT, 0, false),
    PLACE_ORIGIN("产品产地", Level.PRODUCT, 255, false),
    METER_UNIT("计量单位", Level.PRODUCT, 32, false),
    PD_STATUS("产品状态", Level.PRODUCT, 0, false),
    MANUFACTURER_NO("厂家货号", Level.SUPPLIER, 255, false),
    PRODUCTION_CYCLE("生产周期", Level.SUPPLIER, 255, false),
    SUPPLIER_NAME("供货商名称", Level.SUPPLIER, 0, false),
    PURCHASE_PRICE("采购价(CNY)", Level.SUPPLIER, 0, true),
    MIN_PURCHASE_QTY("最小采购量", Level.SUPPLIER, 0, false),
    SUPPLIER_REMARK("供应商备注", Level.SUPPLIER, 0, false),
    MAIN_BARCODE("主条码", Level.SUPPLIER, 0, false),
    OTHER_BARCODES("其他条码", Level.SUPPLIER, 0, false),
    PD_REMARK("产品备注", Level.PRODUCT, 0, false),
    MIN_ORDER_QTY("最小起订量", Level.PRODUCT, 0, false),
    UNIT_LENGTH("单件长(cm)", Level.PRODUCT, 0, true),
    UNIT_WIDTH("单件宽(cm)", Level.PRODUCT, 0, true),
    UNIT_HEIGHT("单件高(cm)", Level.PRODUCT, 0, true),
    UNIT_NET_WEIGHT("单件净重", Level.PRODUCT, 0, true),
    UNIT_GROSS_WEIGHT("单件毛重", Level.PRODUCT, 0, true),
    WEIGHT_UNIT("重量单位", Level.PRODUCT, 0, false),
    PACK1_UNIT("包装单位1", Level.PRODUCT, 32, false),
    PACK1_COUNT("内装数量1", Level.PRODUCT, 0, true),
    PACK1_LENGTH("包装长1(cm)", Level.PRODUCT, 0, true),
    PACK1_WIDTH("包装宽1(cm)", Level.PRODUCT, 0, true),
    PACK1_HEIGHT("包装高1(cm)", Level.PRODUCT, 0, true),
    PACK1_GROSS_WEIGHT("包装毛重1(kg)", Level.PRODUCT, 0, true),
    PACK2_UNIT("包装单位2", Level.PRODUCT, 32, false),
    PACK2_COUNT("内装数量2", Level.PRODUCT, 0, true),
    PACK2_LENGTH("包装长2(cm)", Level.PRODUCT, 0, true),
    PACK2_WIDTH("包装宽2(cm)", Level.PRODUCT, 0, true),
    PACK2_HEIGHT("包装高2(cm)", Level.PRODUCT, 0, true),
    PACK2_GROSS_WEIGHT("包装毛重2(kg)", Level.PRODUCT, 0, true),
    PACK3_UNIT("包装单位3", Level.PRODUCT, 32, false),
    PACK3_COUNT("内装数量3", Level.PRODUCT, 0, true),
    PACK3_LENGTH("包装长3(cm)", Level.PRODUCT, 0, true),
    PACK3_WIDTH("包装宽3(cm)", Level.PRODUCT, 0, true),
    PACK3_HEIGHT("包装高3(cm)", Level.PRODUCT, 0, true),
    PACK3_GROSS_WEIGHT("包装毛重3(kg)", Level.PRODUCT, 0, true);

    /**
     * 必填列：模板里缺了这些列就是拿错了模板；新产品合并后这些列不能为空
     */
    public static final Set<PdImportColumn> REQUIRED = EnumSet.of(PD_CN_NAME, SPECS_CN, METER_UNIT);
    /**
     * 识别同一产品的身份列：编码相同时这几列必须一致
     */
    public static final Set<PdImportColumn> IDENTITY = EnumSet.of(PD_CN_NAME, PD_CN_MODEL, SPECS_CN);
    /**
     * 按百分数填的列：单元格设成百分比格式时读出来是「13%」，存的是 13
     */
    public static final Set<PdImportColumn> PERCENT = EnumSet.of(ADDED_TAX_RATE, TAX_REFUND_RATE);
    /**
     * 旧写法里可以用「|」分隔多个供货商的列
     */
    public static final Set<PdImportColumn> PIPE_SPLIT = EnumSet.of(SUPPLIER_CODE, MANUFACTURER_NO, PRODUCTION_CYCLE);
    /**
     * 没有供货商时无处可写、不导入的列（最小采购量改记产品备注，不在此列）
     */
    public static final Set<PdImportColumn> SUPPLIER_ONLY = EnumSet.of(PURCHASE_PRICE, MAIN_BARCODE, OTHER_BARCODES,
            MANUFACTURER_NO, PRODUCTION_CYCLE, SUPPLIER_REMARK);

    private static final Map<String, PdImportColumn> BY_HEADER = Arrays.stream(values())
            .collect(Collectors.toMap(c -> normalizeHeader(c.header), Function.identity()));

    private final String header;
    private final Level level;
    /**
     * 文本长度上限，0 表示不在读取时限制（备注类追加后截断，数字列按数字校验）
     */
    private final int maxLength;
    private final boolean numeric;

    PdImportColumn(String header, Level level, int maxLength, boolean numeric) {
        this.header = header;
        this.level = level;
        this.maxLength = maxLength;
        this.numeric = numeric;
    }

    /**
     * 按表头文字找列：去首尾空格、去末尾的 *、全角括号转半角后比对，旧模板「供货商编码*」「英文规格*」也认。
     *
     * @param header 表头文字
     * @return 列，不认识的表头返回 null
     */
    public static PdImportColumn ofHeader(String header) {
        return header == null ? null : BY_HEADER.get(normalizeHeader(header));
    }

    private static String normalizeHeader(String header) {
        String text = header.strip().replace('（', '(').replace('）', ')');
        while (text.endsWith("*")) {
            text = text.substring(0, text.length() - 1).strip();
        }
        return text.toLowerCase();
    }

    /**
     * 列所属层级
     */
    public enum Level {
        /**
         * 产品图片
         */
        IMAGE,
        /**
         * 产品层：同一产品的多行合并
         */
        PRODUCT,
        /**
         * 供货商层：跟着本行的供货商
         */
        SUPPLIER
    }
}
