package com.huake.erp.business.service.inq.model;

import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import lombok.Getter;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 一次询价聚合写事务持有的头和变更集合，由最外层服务显式传递。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
public class InqInquiryWriteContext {

    /**
     * 已按销售主键顺序锁定的销售头。
     */
    private final Map<Long, InqSaleInquiry> saleHeads = new LinkedHashMap<>();

    /**
     * 已按采购主键顺序锁定的当前采购头。
     */
    private final Map<Long, InqPurInquirySheet> purchaseHeads = new LinkedHashMap<>();

    /**
     * 本次事务中发生业务变化的采购单。
     */
    private final Set<Long> changedInquiryIds = new LinkedHashSet<>();

    /**
     * 当前事务将物理删除的采购单。
     */
    private final Set<Long> deletedInquiryIds = new LinkedHashSet<>();

    /**
     * 已持销售头锁后本事务首次生成的采购头。
     */
    private final Set<Long> newInquiryIds = new LinkedHashSet<>();
    /**
     * 销售文件写入涉及的普通产品，最终态实际变化才记干预。
     */
    private final Set<Long> salesFileProductIds = new LinkedHashSet<>();
}
