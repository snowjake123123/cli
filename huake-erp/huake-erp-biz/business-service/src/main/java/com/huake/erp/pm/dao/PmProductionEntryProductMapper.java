package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 生产入库单和产品的关联表(PmProductionEntryProduct)表数据库访问层
 *
 * @author kimi
 * @since 2025-07-10
 */
@Mapper
public interface PmProductionEntryProductMapper extends BaseMapper<PmProductionEntryProduct> {

    List<PmProductionEntryProduct> getProductListByOrderId(@Param("orderId") Long id);

    Page<PmProductionEntryProduct> pageByOrderId(Page<PmProductionEntryProduct> page,
                                                 @Param("orderId") Long orderId);

    List<PmProductionEntryProduct> listAlreadyEntryProductsBySourceBillId(@Param("sourceBillId") Long sourceBillId);
}

