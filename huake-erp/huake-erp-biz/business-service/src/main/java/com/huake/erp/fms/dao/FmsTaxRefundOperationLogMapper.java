package com.huake.erp.fms.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.fms.workbench.entity.FmsTaxRefundOperationLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 退税操作记录数据访问层。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Mapper
public interface FmsTaxRefundOperationLogMapper extends JhBaseMapper<FmsTaxRefundOperationLog> {
}
