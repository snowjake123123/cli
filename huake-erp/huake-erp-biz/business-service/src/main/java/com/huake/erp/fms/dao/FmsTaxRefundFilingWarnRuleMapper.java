package com.huake.erp.fms.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.fms.filing.entity.FmsTaxRefundFilingWarnRule;
import org.apache.ibatis.annotations.Mapper;

/**
 * 退税备案库预警规则数据访问层。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Mapper
public interface FmsTaxRefundFilingWarnRuleMapper extends JhBaseMapper<FmsTaxRefundFilingWarnRule> {
}
