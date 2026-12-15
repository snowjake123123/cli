package com.huake.erp.business.dao.inq;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryProductQuotation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 采购询价单产品报价信息表(InqPurInquiryProductQuotation)表实体类(InqPurInquiryProductQuotation)表数据库访问层
 *
 * @author kimi
 * @since 2026-01-07
 */
@Mapper
public interface InqPurInquiryProductQuotationMapper extends JhBaseMapper<InqPurInquiryProductQuotation> {


    /**
     * 仅更新updateQuotationList非空的字段
     *
     * @param updateQuotationList 更新数据
     * @return 影响行数
     */
    int updateInfoColumnsBatch(@Param("updateQuotationList") List<InqPurInquiryProductQuotation> updateQuotationList);

    /**
     * 根据询价单ID统计报价信息
     *
     * @param inquiryId 采购询价单ID
     * @return 报价信息数量
     */
    long countQuotationByInquiryId(@Param("inquiryId") Long inquiryId);

}

