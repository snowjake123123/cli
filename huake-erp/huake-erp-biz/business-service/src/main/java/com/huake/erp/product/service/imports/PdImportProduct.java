package com.huake.erp.product.service.imports;

import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdSkuBarcode;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 合并后的一个产品：文件里同一产品的多行合成一份产品层信息，供货商层按供货商归并。
 *
 * @author kian
 * @since 2026-11-30
 */
@Getter
public class PdImportProduct {

    /**
     * 本产品在文件里第一次出现的行号，产品层的错误和提醒写在这一行
     */
    private final int firstRow;
    private final Map<PdImportColumn, String> values = new EnumMap<>(PdImportColumn.class);
    /**
     * 每列取值来自哪一行（图片按这一行和列定位）
     */
    private final Map<PdImportColumn, Integer> sourceRows = new EnumMap<>(PdImportColumn.class);
    private final Map<Long, Supplier> suppliers = new LinkedHashMap<>();
    /**
     * 已存好的产品图片：主图、细节图
     */
    private final Map<PdImportColumn, SysFile> images = new EnumMap<>(PdImportColumn.class);
    /**
     * 没有供货商的行填的最小采购量，记入产品备注
     */
    @Setter
    private String minPurchaseQtyWithoutSupplier;
    /**
     * 系统里已有的产品；为空表示新建
     */
    @Setter
    private PdInfoSpu existing;
    /**
     * 已有产品现有的 SKU：供货商 id → SKU
     */
    private final Map<Long, PdInfoSku> existingSkus = new HashMap<>();
    /**
     * 导入后的产品 id（新建时预先分配）
     */
    @Setter
    private Long pdId;
    @Setter
    private String pdCode;

    public PdImportProduct(int firstRow) {
        this.firstRow = firstRow;
    }

    public String get(PdImportColumn column) {
        return values.get(column);
    }

    public boolean has(PdImportColumn column) {
        return values.containsKey(column);
    }

    public boolean isNew() {
        return existing == null;
    }

    /**
     * 计量单位：文件里填了用文件的，没填用已有产品的
     *
     * @return 计量单位
     */
    public String meterUnit() {
        return has(PdImportColumn.METER_UNIT) || isNew() ? get(PdImportColumn.METER_UNIT) : existing.getMeterUnitName();
    }

    /**
     * 产品的一个供货商：同一供货商的多行合并
     */
    @Getter
    public static class Supplier {
        private final BpSupplierArchivesBase archive;
        private final int firstRow;
        private final Map<PdImportColumn, String> values = new EnumMap<>(PdImportColumn.class);
        private final Map<PdImportColumn, Integer> sourceRows = new EnumMap<>(PdImportColumn.class);
        /**
         * 主条码，取最后一个非空值
         */
        @Setter
        private String mainBarcode;
        /**
         * 其他条码，各行取并集
         */
        private final Set<String> otherBarcodes = new LinkedHashSet<>();
        /**
         * 每个条码来自哪一行
         */
        private final Map<String, Integer> barcodeRows = new LinkedHashMap<>();
        /**
         * 校验后要新挂的条码（已挂在本 SKU 上的、本产品其他供货商已挂的不在内）
         */
        private final List<String> barcodesToAttach = new ArrayList<>();
        /**
         * 主条码已经挂在本 SKU 上时的那条记录（要确保它是主码）
         */
        @Setter
        private PdSkuBarcode attachedMain;
        /**
         * 写库后对应的 SKU（新建的或已有的）
         */
        @Setter
        private PdInfoSku sku;

        public Supplier(BpSupplierArchivesBase archive, int firstRow) {
            this.archive = archive;
            this.firstRow = firstRow;
        }

        public String get(PdImportColumn column) {
            return values.get(column);
        }

        /**
         * 本供货商要挂的全部条码，主条码在前
         *
         * @return 条码
         */
        public List<String> allBarcodes() {
            List<String> all = new ArrayList<>();
            if (mainBarcode != null) {
                all.add(mainBarcode);
            }
            otherBarcodes.stream().filter(b -> !b.equals(mainBarcode)).forEach(all::add);
            return all;
        }
    }
}
