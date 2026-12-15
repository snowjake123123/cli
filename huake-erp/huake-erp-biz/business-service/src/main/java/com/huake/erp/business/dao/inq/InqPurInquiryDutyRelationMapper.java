package com.huake.erp.business.dao.inq;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.inq.InqPurInquiryDutyRelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 采购负责人关联表(InqPurInquiryDutyRelation)表数据库访问层
 *
 * @author kimi
 * @since 2026-01-08
 */
@Mapper
public interface InqPurInquiryDutyRelationMapper extends BaseMapper<InqPurInquiryDutyRelation> {

    List<InqPurInquiryDutyRelation> responsibleListByInquiryId(@Param("purInquiryId") Long purInquiryId,
                                                               boolean isFilterInvalid);

    List<InqPurInquiryDutyRelation> responsibleListByPdInfoId(@Param("pdInfoIds") List<Long> pdInfoIds);

    List<InqPurInquiryDutyRelation> purDutyRelationsByPurInquiryIds(@Param("purInquiryIds") List<Long> purInquiryIds);
}
