package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizDomesticOrderFinancialInfo;
import org.apache.ibatis.annotations.Mapper;

/**
 * 内销订单财务信息表;(biz_domestic_order_financial_info)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-03-06
 */
@Mapper
public interface BizDomesticOrderFinancialInfoMapper extends BaseMapper<BizDomesticOrderFinancialInfo> {
}
