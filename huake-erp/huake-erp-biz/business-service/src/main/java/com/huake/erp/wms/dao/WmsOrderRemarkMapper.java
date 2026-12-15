package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsOrderRemark;
import com.huake.erp.wms.vo.resp.WmsOrderRemarkListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 业务-订单备注传递表(WmsOrderRemark) 数据库访问层
 *
 * @author zhangfan
 * @since 2024-04-15
 */
@Mapper
public interface WmsOrderRemarkMapper extends BaseMapper<WmsOrderRemark> {


    /**
     * 分页查询备注列表
     *
     * @param checkIds
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WmsOrderRemarkListVo> queryRemark(@Param("checkIds") List<Long> checkIds);
}

