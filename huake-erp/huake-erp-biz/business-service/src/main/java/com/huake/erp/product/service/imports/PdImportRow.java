package com.huake.erp.product.service.imports;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import lombok.Getter;
import lombok.Setter;

import java.util.EnumMap;
import java.util.Map;

/**
 * 导入文件里的一行：按列存放去掉首尾空格后的文本，空单元格不存。
 *
 * @author kian
 * @since 2026-11-30
 */
@Getter
public class PdImportRow {

    /**
     * Excel 行号（从 1 开始，与用户看到的一致）
     */
    private final int rowNumber;
    private final Map<PdImportColumn, String> values;
    /**
     * 本行的供货商（按编码或名称解析后），没填供货商为 null
     */
    @Setter
    private BpSupplierArchivesBase supplier;

    public PdImportRow(int rowNumber) {
        this(rowNumber, new EnumMap<>(PdImportColumn.class));
    }

    private PdImportRow(int rowNumber, Map<PdImportColumn, String> values) {
        this.rowNumber = rowNumber;
        this.values = values;
    }

    /**
     * 取单元格文本
     *
     * @param column 列
     * @return 文本，空单元格为 null
     */
    public String get(PdImportColumn column) {
        return values.get(column);
    }

    /**
     * 写单元格文本，空白视为没填
     *
     * @param column 列
     * @param value  文本
     */
    public void set(PdImportColumn column, String value) {
        if (CharSequenceUtil.isBlank(value)) {
            values.remove(column);
        } else {
            values.put(column, value.strip());
        }
    }

    /**
     * 是否填了
     *
     * @param column 列
     * @return 是否填了
     */
    public boolean has(PdImportColumn column) {
        return values.containsKey(column);
    }

    /**
     * 是否填了供货商（编码或名称）
     *
     * @return 是否填了供货商
     */
    public boolean hasSupplierInput() {
        return has(PdImportColumn.SUPPLIER_CODE) || has(PdImportColumn.SUPPLIER_NAME);
    }

    /**
     * 复制一行，用于把旧写法「A|B」的一行拆成多行
     *
     * @return 副本（行号相同）
     */
    public PdImportRow copy() {
        PdImportRow copy = new PdImportRow(rowNumber, new EnumMap<>(values));
        copy.supplier = supplier;
        return copy;
    }
}
