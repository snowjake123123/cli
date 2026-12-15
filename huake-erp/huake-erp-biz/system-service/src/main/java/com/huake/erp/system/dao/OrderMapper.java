package com.huake.erp.system.dao;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 订单相关信息
 *
 * @author heyangyang
 * @since 2023-04-06
 **/
@Mapper
public interface OrderMapper {

    /**
     * 判断仓库是否被入库单引用
     *
     * @param warehouseIds 仓库id集合
     * @return 被引用的个数
     */
    Integer countWarehouse(@Param("warehouseIds") List<Long> warehouseIds);

    /**
     * 判断仓库是否被其他出入库单引用
     *
     * @param warehouseIds 仓库id集合
     * @return 被引用的个数
     */
    Integer warehouseOtherQuote(@Param("warehouseIds") List<Long> warehouseIds);

    /**
     * 判断仓库是否被生产入库库单引用
     *
     * @param warehouseIds 仓库id
     * @return 被引用的个数
     */
    Integer warehouseProductionQuote(@Param("warehouseIds") List<Long> warehouseIds);

    /**
     * 判断仓库是否被委外入库库单引用
     *
     * @param warehouseIds 仓库id集合
     * @return 被引用的个数
     */
    Integer warehousePmQuote(@Param("warehouseIds") List<Long> warehouseIds);
}
