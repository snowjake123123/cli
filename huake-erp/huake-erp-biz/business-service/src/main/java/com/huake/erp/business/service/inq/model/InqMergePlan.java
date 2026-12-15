package com.huake.erp.business.service.inq.model;

import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.enums.InqMergeActionEnum;
import com.huake.erp.business.vo.resp.inq.InqMergeSummaryRespVo;
import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 合并预览和执行共用的确定性计划；不含运行时主键、时间或文件临时 URL。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
public class InqMergePlan {

    /**
     * 目标全部普通卡最终态，新增卡以负源主键表示。
     */
    private final Map<Long, InqSaleInquiryProductSpu> products = new LinkedHashMap<>();
    /**
     * 目标全部推荐最终态。
     */
    private final Map<Long, InqPurInquiryProductSpuRecommend> recommendations = new LinkedHashMap<>();
    /**
     * 目标全部报价最终态，新增行以负源主键表示。
     */
    private final Map<Long, InqPurInquiryProductQuotation> quotations = new LinkedHashMap<>();
    /**
     * 每个源卡的迁入目标与处理类型。
     */
    private final Map<Long, InqMergeProductTarget> productMappings = new LinkedHashMap<>();
    /**
     * 每个源产品对应的处理动作。
     */
    private final Map<Long, InqMergeActionEnum> productActions = new LinkedHashMap<>();
    /**
     * 每个源报价对应的目标报价主键。
     */
    private final Map<Long, Long> quotationMappings = new LinkedHashMap<>();
    /**
     * 每个源报价对应的处理动作。
     */
    private final Map<Long, InqMergeActionEnum> quotationActions = new LinkedHashMap<>();
    /**
     * 合并共享字段后需要持久化的既有报价主键。
     */
    private final Set<Long> changedQuotationIds = new LinkedHashSet<>();
    /**
     * 已发布且变更后需要通知的报价主键。
     */
    private final Set<Long> publishedQuotationIds = new LinkedHashSet<>();
    /**
     * 变化数量供预览和执行共同返回。
     */
    private final InqMergeSummaryRespVo summary = new InqMergeSummaryRespVo();
    /**
     * 本次合并迁入的手动新增单。
     */
    private InqPurInquirySheet source;
    /**
     * 本次合并保留的目标单。
     */
    private InqPurInquirySheet target;
    /**
     * 计划构建时读取的双单资料快照。
     */
    private InqInquirySnapshot data;
}
