package com.huake.erp.common.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.common.entity.BizLabelRelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 标签关联数据层
 *
 * @author kimi
 * @since 2025-10-28
 **/
@Mapper
public interface BizLabelRelationMapper extends BaseMapper<BizLabelRelation> {

    List<BizLabelRelation> selectLabelByObjIds(@Param("objIds") List<Long> objIds,
                                               @Param("objType") Integer objType);
}
