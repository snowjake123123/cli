package com.huake.erp.business.dao;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizFactoryInvoiceParcelGroupRelation;
import org.apache.ibatis.annotations.Mapper;

/**
 * 工厂发货单包裹信息关联
 *
 * @author kimi
 * @since 2024-07-02
 **/

@Mapper
public interface BizFactoryInvoiceParcelRelationMapper extends BaseMapper<BizFactoryInvoiceParcelGroupRelation> {

}
