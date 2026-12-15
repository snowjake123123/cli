package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsEntryPositionSel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 入库单和产品的关联--入库单仓位选择表
 *
 * @author kimi
 * @since 2023-04-03
 */
@Mapper
public interface WmsEntryPositionSelMapper extends BaseMapper<WmsEntryPositionSel> {

    /**
     * 批量新增
     *
     * @param freightSpaceList 仓位设置集合
     * @return 是否成功
     */
    int insertAll(@Param("freightSpaceList") List<WmsEntryPositionSel> freightSpaceList);

    List<WmsEntryPositionSel> selectListByRelatedId(@Param("orderRelatedId") Long orderRelatedId);

    List<WmsEntryPositionSel> selectListByOrderIds(@Param("orderId") Long orderId);


    List<WmsEntryPositionSel> selectListWithAreaIdAndShelfIdByRelatedId(@Param("baseProdIds") List<Long> baseProductIdList);

    List<WmsEntryPositionSel> selectProductPagePositions(@Param("productIds") List<Long> productIds);

    int deleteByRelatedIds(@Param("ids") List<Long> ids);
}

