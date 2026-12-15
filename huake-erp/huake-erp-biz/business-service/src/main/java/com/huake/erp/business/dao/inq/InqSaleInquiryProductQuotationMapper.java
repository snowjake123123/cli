package com.huake.erp.business.dao.inq;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import com.huake.erp.business.vo.resp.inq.InqSaleInquiryProductQuotationRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 询价结果表(InqSaleInquiryProductQuotation)表数据库访问层
 *
 * @author kimi
 * @since 2026-01-08
 */
@Mapper
public interface InqSaleInquiryProductQuotationMapper extends BaseMapper<InqPurInquiryProductQuotation> {

    /**
     * 根据询价产品ID列表查询询价结果
     *
     * @param inquiryProductIdList 询价产品ID列表
     * @param spuPdType            产品类型
     * @return 询价结果
     */
    List<InqSaleInquiryProductQuotationRespVo> getProductQuotationByInquiryProductIdList(
            @Param("inquiryProductIdList") List<Long> inquiryProductIdList, @Param("spuPdType") Integer spuPdType);

    /**
     * 根据询价产品ID列表查询推荐询价结果
     *
     * @param inquiryProductIdList 询价产品ID列表
     * @param spuPdType            产品类型
     * @return 推荐询价结果
     */
    List<InqSaleInquiryProductQuotationRespVo> getProductQuotationRecommendByInquiryProductIdList(
            @Param("inquiryProductIdList") List<Long> inquiryProductIdList, @Param("spuPdType") Integer spuPdType);
}
