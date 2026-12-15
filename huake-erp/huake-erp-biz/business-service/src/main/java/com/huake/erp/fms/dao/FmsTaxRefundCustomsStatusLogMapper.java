package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.customs.entity.FmsTaxRefundCustomsStatusLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 电子报关单状态审计数据访问层。
 */
@Mapper
public interface FmsTaxRefundCustomsStatusLogMapper extends BaseMapper<FmsTaxRefundCustomsStatusLog> {
}
