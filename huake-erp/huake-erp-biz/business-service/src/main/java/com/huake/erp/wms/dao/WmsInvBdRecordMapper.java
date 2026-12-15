package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsInvBdRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 库存-绑定记录(WmsInvBdRecord)表数据库访问层
 *
 * @author wangkai
 * @since 2023-09-19
 */
@Mapper
public interface WmsInvBdRecordMapper extends BaseMapper<WmsInvBdRecord> {

    /**
     * 查询订单的绑定记录
     *
     * @param orderId 订单ID
     * @return entity list
     */
    List<WmsInvBdRecord> queryBind(@Param("orderId") Long orderId);

    /**
     * 查询订单的绑定记录 - 含上游的绑定
     *
     * @param orderIdList 订单ID
     * @return entity list
     */
    List<WmsInvBdRecord> queryBinds(@Param("orderIdList") Collection<Long> orderIdList);
}

