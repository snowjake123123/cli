package com.huake.erp.risk.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.risk.model.entity.RiskGlobalTierItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 风控-全局梯次明细表(RiskGlobalTierItem)数据库访问层
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Mapper
public interface RiskGlobalTierItemMapper extends JhBaseMapper<RiskGlobalTierItem> {

    /**
     * 按梯次基线ID查询明细（按 sort_no 升序）
     *
     * @param tierId 梯次基线ID
     * @return 梯次明细
     */
    List<RiskGlobalTierItem> selectByTierId(@Param("tierId") Long tierId);

    /**
     * 按梯次基线ID逻辑删除全部明细（整体保存前置动作）
     *
     * @param tierId   梯次基线ID
     * @param updateBy 操作人
     * @return 影响行数
     */
    int deleteByTierId(@Param("tierId") Long tierId, @Param("updateBy") Long updateBy);

}
