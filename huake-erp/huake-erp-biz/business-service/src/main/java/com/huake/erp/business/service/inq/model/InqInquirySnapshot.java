package com.huake.erp.business.service.inq.model;

import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquiryProductSpuRecommend;
import com.huake.erp.business.entity.inq.InqSaleInquiryPdCount;
import com.huake.erp.business.entity.inq.InqSaleInquiryProductSpu;
import com.huake.erp.business.entity.inq.InqSaleInquiryRelation;
import com.huake.erp.model.system.entity.SysFileRelated;
import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 已持有聚合头锁后批量读取的询价资料，不承担权限授予。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Getter
@Setter
public class InqInquirySnapshot {

    /**
     * 按普通产品卡主键索引。
     */
    private Map<Long, InqSaleInquiryProductSpu> products = new LinkedHashMap<>();

    /**
     * 按报价行主键索引，普通及推荐分支均包含。
     */
    private Map<Long, InqPurInquiryProductQuotation> quotations = new LinkedHashMap<>();

    /**
     * 按推荐子卡主键索引。
     */
    private Map<Long, InqPurInquiryProductSpuRecommend> recommendations = new LinkedHashMap<>();

    /**
     * 严格按头、产品和报价对象类型裁剪后的文件关联。
     */
    private Map<Long, SysFileRelated> files = new LinkedHashMap<>();

    /**
     * 正式销售需求数量，与报价数量分离。
     */
    private List<InqSaleInquiryPdCount> demands = List.of();

    /**
     * 真实存续关系当前占用的报价主键。
     */
    private List<Long> adoptedQuotationIds = List.of();
    /**
     * 完整存续关系身份，用于识别同一报价重复生成不同下游的聚合变化。
     */
    private List<InqSaleInquiryRelation> relations = List.of();
}
