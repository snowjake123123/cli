package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.cancel.BizOrderCancelFlowRel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 订单作废发起记录源单关联表(BizOrderCancelFlow)表数据库访问层
 *
 * @author xiaokang
 * @since 2024-11-11
 */
@Mapper
public interface BizOrderCancelFlowRelMapper extends BaseMapper<BizOrderCancelFlowRel> {


    int insertBatch(@Param("list") List<BizOrderCancelFlowRel> taskRelList);


}


