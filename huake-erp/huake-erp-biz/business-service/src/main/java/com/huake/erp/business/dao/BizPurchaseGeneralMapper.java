package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizPurchaseListGeneralReq;
import com.huake.erp.business.vo.resp.BizPurchaseListGeneralResp;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 采购订单
 *
 * @author wangkai
 * @since 2023-06-16
 */
@Mapper
public interface BizPurchaseGeneralMapper {
    /**
     * 分页获取采购订单数据
     *
     * @param req  查询条件
     * @param page 分页数据
     * @return 分页后的采购订单
     */
    @AccessControl
    Page<BizPurchaseListGeneralResp> pageAll(@Param("req") BizPurchaseListGeneralReq req,
                                             Page<BizPurchaseListGeneralResp> page);
}
