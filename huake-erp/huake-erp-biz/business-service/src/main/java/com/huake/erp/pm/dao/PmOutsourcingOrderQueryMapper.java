package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.vo.resp.trace.PmOutsourcingEntryTraceVo;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 委外订单-基础信息 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Mapper
public interface PmOutsourcingOrderQueryMapper extends BaseMapper<PmOutsourcingOrder> {

    /**
     * 获取委外订单的委外单子项
     *
     * @param sourceOrderIds 来源单据 ID 集合
     * @return 委外单子项
     */
    List<PmOutsourcingEntryTraceVo> getOutsourcingEntriesBySourceOrderIds(@Param("sourceOrderIds") List<Long> sourceOrderIds);
}
