package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizAfterSalesSelectProductReq;
import com.huake.erp.business.vo.resp.BizSaleReturnSourceProductResp;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 销售退货源出库产品查询。
 *
 * @author kimi
 * @since 2026-08-14
 */
@Mapper
public interface BizSaleReturnSourceProductMapper {

    Page<BizSaleReturnSourceProductResp> pageForSelect(
            @Param("req") BizAfterSalesSelectProductReq req,
            Page<BizSaleReturnSourceProductResp> page);
}
