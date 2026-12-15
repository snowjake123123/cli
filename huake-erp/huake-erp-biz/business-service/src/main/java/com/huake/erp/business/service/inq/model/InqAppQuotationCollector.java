package com.huake.erp.business.service.inq.model;

import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.vo.req.inq.InqPurInquiryAppProductQuotationSaveVo;
import lombok.Getter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * APP询价保存内部阶段数据，禁止作为接口载荷。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
public class InqAppQuotationCollector {
    /**
     * 新增报价收集器
     */
    private final List<InqPurInquiryProductQuotation> addQuotations = new ArrayList<>();
    /**
     * 更新报价收集器
     */
    private final List<InqPurInquiryProductQuotation> updateQuotations = new ArrayList<>();
    /**
     * 删除报价ID收集器
     */
    private final List<Long> deleteQuotationIds = new ArrayList<>();
    /**
     * 阶梯价收集器：报价id -> 带阶梯价列表的报价VO（ladderList非null才收集）
     */
    private final Map<Long, InqPurInquiryAppProductQuotationSaveVo> quotationLadderMap = new HashMap<>();
    /**
     * 包装信息收集器：报价id -> 带包装列表的报价VO（packageList非null才收集）
     */
    private final Map<Long, InqPurInquiryAppProductQuotationSaveVo> quotationPackageMap = new HashMap<>();
    /**
     * 受影响的询价产品ID收集器
     */
    private final Set<Long> affectedProductIds = new HashSet<>();

    /**
     * 更新供货商后需删除并重建的报价ID。
     */
    private final Set<Long> changedSupplierQuotationIds = new HashSet<>();

    /**
     * 有报价内容变化的产品名称。
     */
    private final Set<String> quotationNames = new HashSet<>();

    /**
     * 有产品内容变化的产品名称。
     */
    private final Set<String> productNames = new HashSet<>();
}
