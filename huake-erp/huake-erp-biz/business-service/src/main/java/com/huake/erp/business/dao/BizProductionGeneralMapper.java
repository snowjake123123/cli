package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizProductionListGeneralReq;
import com.huake.erp.business.vo.resp.BizProductionListGeneralResp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 生产订单
 *
 * @author wangkai
 * @since 2023-06-16
 */
@Mapper
public interface BizProductionGeneralMapper {
    /**
     * 分页获取生产订单数据
     *
     * @param req  查询条件
     * @param page 分页数据
     * @return 分页后的生产订单
     */
    Page<BizProductionListGeneralResp> pageAll(@Param("req") BizProductionListGeneralReq req,
                                               Page<BizProductionListGeneralResp> page);
}
