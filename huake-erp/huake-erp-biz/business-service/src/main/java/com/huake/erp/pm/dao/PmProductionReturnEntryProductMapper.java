package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.pm.entity.PmProductionReturnEntryProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 生产退料入库单产品Mapper
 *
 * @author xiaokang
 * @since 2025-07-18 16:30:34
 */
@Mapper
public interface PmProductionReturnEntryProductMapper extends BaseMapper<PmProductionReturnEntryProduct> {

    List<PmProductionReturnEntryProduct> getProductListByOrderId(@Param("orderId") Long orderId);
}

