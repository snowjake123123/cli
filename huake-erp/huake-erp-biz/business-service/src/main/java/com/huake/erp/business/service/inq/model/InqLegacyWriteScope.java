package com.huake.erp.business.service.inq.model;

import com.huake.erp.business.vo.resp.BizGenerateInquiryQuotationVo;
import com.huake.erp.model.system.vo.req.BizFileReq;
import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * 既有入口解析的询价归属，仅用于锁前发现，锁后必须重验。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
public class InqLegacyWriteScope {

    /**
     * 采购头集合。
     */
    private final Set<Long> purchaseIds = new TreeSet<>();

    /**
     * 销售头集合。
     */
    private final Set<Long> saleIds = new TreeSet<>();

    /**
     * 普通卡集合。
     */
    private final Set<Long> productIds = new TreeSet<>();

    /**
     * 推荐卡集合。
     */
    private final Set<Long> recommendationIds = new TreeSet<>();

    /**
     * 报价集合。
     */
    private final Set<Long> quotationIds = new TreeSet<>();

    /**
     * 需求集合。
     */
    private final Set<Long> demandIds = new TreeSet<>();
    /**
     * 当前下游单据ID，锁前和锁后发现存续关系。
     */
    private final Set<Long> billIds = new TreeSet<>();
    /**
     * 本次销售文件实际变化涉及的普通卡。
     */
    private final Set<Long> salesFileProductIds = new TreeSet<>();
    /**
     * 本次实际采纳行，原请求引用身份必须在锁后验证。
     */
    private List<BizGenerateInquiryQuotationVo> adoptions = List.of();
    /**
     * 服务端固定的下游类型。
     */
    private int billType;
    /**
     * 文件写集，锁前发现与锁后校验共用。
     */
    private List<BizFileReq> files = List.of();

}
