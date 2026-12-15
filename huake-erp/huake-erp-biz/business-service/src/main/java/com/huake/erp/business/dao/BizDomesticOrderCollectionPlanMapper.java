package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizDomesticOrderCollectionPlan;
import org.apache.ibatis.annotations.Mapper;

/**
 * 内销订单收款计划表;(biz_domestic_order_collection_plan)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-03-06
 */
@Mapper
public interface BizDomesticOrderCollectionPlanMapper extends BaseMapper<BizDomesticOrderCollectionPlan> {
}
