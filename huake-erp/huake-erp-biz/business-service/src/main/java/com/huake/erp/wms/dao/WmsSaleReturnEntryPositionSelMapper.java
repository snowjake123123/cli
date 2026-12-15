package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsSaleReturnEntryPositionSel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 入库单和产品的关联--入库单仓位选择表
 *
 * @author kimi
 * @since 2023-04-03
 */
@Mapper
public interface WmsSaleReturnEntryPositionSelMapper extends BaseMapper<WmsSaleReturnEntryPositionSel> {

    /**
     * 批量新增
     *
     * @param positionSelList 仓位设置集合
     * @return 是否成功
     */
    int insertAll(@Param("positionSelList") List<WmsSaleReturnEntryPositionSel> positionSelList);

    List<WmsSaleReturnEntryPositionSel> selectListByRelatedId(@Param("orderRelatedId") Long orderRelatedId);

    List<WmsSaleReturnEntryPositionSel> selectListByOrderIds(@Param("orderId") Long orderId);


    List<WmsSaleReturnEntryPositionSel> selectListWithAreaIdAndShelfIdByRelatedId(@Param("baseProdIds") List<Long> baseProductIdList);

    List<WmsSaleReturnEntryPositionSel> selectProductPagePositions(@Param("productIds") List<Long> productIds);


    int deleteByIds(@Param("ids") Set<Long> ids);
}

