package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizDomesticOrderTrade;
import org.apache.ibatis.annotations.Mapper;

/**
 * 内销订单交易信息表;(biz_domestic_order_trade)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-03-06
 */
@Mapper
public interface BizDomesticOrderTradeMapper extends BaseMapper<BizDomesticOrderTrade> {
}
