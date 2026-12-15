package com.huake.erp.business.dao.sale;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.sale.version.BizDomesticOrderCollectionPlanVersion;
import org.apache.ibatis.annotations.Mapper;

/**
 * 历史版本-内销订单收款计划信息 Mapper 接口
 *
 * @author xiaokang
 * @since 2026-03-10
 */
@Mapper
public interface BizDomesticOrderCollectionPlanVersionMapper extends BaseMapper<BizDomesticOrderCollectionPlanVersion> {
}
