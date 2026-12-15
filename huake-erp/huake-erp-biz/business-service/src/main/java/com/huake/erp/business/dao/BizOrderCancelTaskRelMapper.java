package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.cancel.BizOrderCancelTaskRel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 订单作废任务关联表(BizOrderCancelFlow)表数据库访问层
 *
 * @author xiaokang
 * @since 2024-11-11
 */
@Mapper
public interface BizOrderCancelTaskRelMapper extends BaseMapper<BizOrderCancelTaskRel> {

    int insertBatch(@Param("list") List<BizOrderCancelTaskRel> taskRelList);

}

