package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.wms.entity.WmsOrderRemarkLog;
import com.huake.erp.wms.vo.req.WmsOrderRemarkLogPageReq;
import com.huake.erp.wms.vo.resp.WmsOrderRemarkLogPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


/**
 * 业务-订单备注传递记录表(WmsOrderRemark) 数据库访问层
 *
 * @author zhangfan
 * @since 2024-04-15
 */
@Mapper
public interface WmsOrderRemarkLogMapper extends BaseMapper<WmsOrderRemarkLog> {


    /**
     * 分页查询备注传递执行记录
     *
     * @param page
     * @param req
     * @return
     */
    Page<WmsOrderRemarkLogPageVo> queryPageRemarkLog(@Param("page") Page<WmsOrderRemarkLogPageVo> page,
                                                     @Param("req") WmsOrderRemarkLogPageReq req);
}

