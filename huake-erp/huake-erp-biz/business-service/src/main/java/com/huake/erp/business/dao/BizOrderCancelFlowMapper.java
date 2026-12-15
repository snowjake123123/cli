package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.cancel.BizOrderCancelFlow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 订单作废发起记录表(BizOrderCancelFlow)表数据库访问层
 *
 * @author xiaokang
 * @since 2024-11-11
 */
@Mapper
public interface BizOrderCancelFlowMapper extends BaseMapper<BizOrderCancelFlow> {


    /**
     * 通过作废单据ID查询作废流程任务
     *
     * @param sourceOrderIds 作废单据ID
     * @return 作废流程对象
     */
    List<BizOrderCancelFlow> getFlowBySourceOrderId(@Param("sourceOrderIds") List<Long> sourceOrderIds);

    List<BizOrderCancelFlow> getFlowBySourceIdAndType(@Param("sourceOrderIds") List<Long> sourceOrderIds,
                                                      @Param("flowType") Integer flowType,
                                                      @Param("flowStatus") Integer flowStatus,
                                                      @Param("isMasterOrder") Boolean isMasterOrder);
}


