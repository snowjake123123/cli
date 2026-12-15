package com.huake.erp.business.dao.inq;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.vo.req.inq.InqPurInquiryMergeCandidatePageReqVo;
import com.huake.erp.business.vo.req.inq.InqPurInquiryMergedRecommendPageReqVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryMergeCandidateRespVo;
import com.huake.erp.business.vo.resp.inq.InqPurInquiryMergedRecommendCandidateRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 合并与转推荐的数据库分页及单位排序权重，避免内存分页和近似字符比较。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Mapper
public interface InqInquiryCandidateMapper {

    /**
     * 双单组合和双方权限均由数据库筛选。
     *
     * @param page      数据库分页
     * @param query     查询条件
     * @param head      当前有权操作的采购头
     * @param userIds   本人及下级
     * @param allFormal 当前组织公司总经理的合并候选权限
     * @return 候选分页
     */
    Page<InqPurInquiryMergeCandidateRespVo> mergeCandidates(Page<InqPurInquiryMergeCandidateRespVo> page,
                                                            @Param("query") InqPurInquiryMergeCandidatePageReqVo query, @Param("head") InqPurInquirySheet head,
                                                            @Param("userIds") Collection<Long> userIds, @Param("allFormal") boolean allFormal);

    /**
     * 批量查询当前候选页的人员摘要素材，不逐单查询或截断姓名。
     *
     * @param ids 已通过候选权限过滤的采购单ID
     * @return 单据、人员类型（1参与人、2负责人）及姓名
     */
    List<Map<String, Object>> candidatePeople(@Param("ids") Collection<Long> ids);

    /**
     * 仅筛普通源卡自身的下游占用，不阻断原推荐子卡的平移。
     *
     * @param page  数据库分页
     * @param query 当前单和母卡
     * @return 合并普通卡候选
     */
    Page<InqPurInquiryMergedRecommendCandidateRespVo> recommendCandidates(Page<InqPurInquiryMergedRecommendCandidateRespVo> page,
                                                                          @Param("query") InqPurInquiryMergedRecommendPageReqVo query);

    /**
     * 使用数据库原生排序权重匹配单位，完全跟随 utf8mb4_0900_ai_ci。
     *
     * @param rows 全部参与匹配的报价
     * @return 报价主键和单位排序权重
     */
    List<Map<String, Object>> unitWeights(@Param("rows") Collection<InqPurInquiryProductQuotation> rows);
}
