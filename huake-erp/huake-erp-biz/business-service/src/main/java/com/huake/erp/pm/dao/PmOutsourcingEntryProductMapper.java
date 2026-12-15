package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.pm.entity.PmOutsourcingEntryProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 委外入库单和产品的关联表(PmOutsourcingEntryProduct)表数据库访问层
 *
 * @author kimi
 * @since 2025-08-01
 */
@Mapper
public interface PmOutsourcingEntryProductMapper extends BaseMapper<PmOutsourcingEntryProduct> {

    List<PmOutsourcingEntryProduct> getProductListByOrderId(@Param("orderId") Long id);

    Page<PmOutsourcingEntryProduct> pageByOrderId(Page<PmOutsourcingEntryProduct> page,
                                                  @Param("orderId") Long orderId);

    List<PmOutsourcingEntryProduct> listAlreadyEntryProductsBySourceBillId(@Param("sourceBillId") Long sourceBillId);
}

