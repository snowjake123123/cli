package com.huake.erp.risk.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.risk.model.entity.RiskGlobalTier;
import org.apache.ibatis.annotations.Mapper;

/**
 * 风控-全局统一梯次基线表(RiskGlobalTier)数据库访问层
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Mapper
public interface RiskGlobalTierMapper extends JhBaseMapper<RiskGlobalTier> {

}
