package com.huake.erp.business.service.inq.model;

import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.product.entity.PdInfoDetail;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.entity.PdInfoSpu;
import lombok.Getter;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 按固定表顺序锁定后的档案快照。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
public class InqInquiryArchives {

    /**
     * 当前有效 SPU。
     */
    private final Map<Long, PdInfoSpu> products = new LinkedHashMap<>();

    /**
     * SPU 单位快照。
     */
    private final Map<Long, PdInfoDetail> units = new LinkedHashMap<>();

    /**
     * 当前启用供货商。
     */
    private final Map<Long, BpSupplierArchivesBase> suppliers = new LinkedHashMap<>();

    /**
     * SKU 与产品、供货商的真实归属。
     */
    private final Map<Long, PdInfoSku> skus = new LinkedHashMap<>();
}
