package com.huake.erp.business.dao.inq;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.business.entity.inq.InqSaleInquiryRelation;
import org.apache.ibatis.annotations.Mapper;

/**
 * 销售询价单关联下游单据表(InqSaleInquiryRelation)表数据库访问层
 *
 * @author kimi
 * @since 2026-01-08
 */
@Mapper
public interface InqSaleInquiryRelationMapper extends JhBaseMapper<InqSaleInquiryRelation> {

}
