package com.huake.erp.business.service.inq.model;

import com.huake.erp.security.model.SecurityUserInfo;
import lombok.Getter;

/**
 * APP询价保存内部阶段数据，禁止作为接口载荷。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
public class InqAppProductQuotationContext {
    /**
     * 采购询价单ID
     */
    private final Long inquiryId;
    /**
     * 产品/推荐产品ID
     */
    private final Long pdInfoId;
    /**
     * 0=询价产品, 1=推荐产品
     */
    private final int spuPdType;
    /**
     * 当前用户
     */
    private final SecurityUserInfo user;
    /**
     * 报价操作收集器
     */
    private final InqAppQuotationCollector collector;

    public InqAppProductQuotationContext(Long inquiryId, Long pdInfoId, int spuPdType,
                                         SecurityUserInfo user, InqAppQuotationCollector collector) {
        this.inquiryId = inquiryId;
        this.pdInfoId = pdInfoId;
        this.spuPdType = spuPdType;
        this.user = user;
        this.collector = collector;
    }
}
