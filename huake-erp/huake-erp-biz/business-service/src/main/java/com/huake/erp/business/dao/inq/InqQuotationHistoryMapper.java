package com.huake.erp.business.dao.inq;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.business.entity.inq.InqQuotationHistory;
import org.apache.ibatis.annotations.Mapper;

/**
 * 询价单报价历史记录表(InqQuotationHistory)表数据库访问层
 *
 * @author 杨海生
 * @since 2026-01-10
 */
@Mapper
public interface InqQuotationHistoryMapper extends JhBaseMapper<InqQuotationHistory> {

}
