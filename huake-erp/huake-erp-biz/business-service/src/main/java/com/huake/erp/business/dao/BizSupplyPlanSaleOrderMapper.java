package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.req.BizSaleOrderPageVo;
import com.huake.erp.business.vo.req.BizSupplyPlanSaleProductVo;
import com.huake.erp.business.vo.resp.BizSaleOrderPageRespVo;
import com.huake.erp.business.vo.resp.BizSupplyPlanQuantityProductRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 销售订单
 *
 * @author heyangyang
 * @version 1.0
 * @since 2023-05-30
 */
@Mapper
public interface BizSupplyPlanSaleOrderMapper {

    Page<BizSaleOrderPageRespVo> orderPage(@Param("page") Page<BizSaleOrderPageRespVo> page, @Param("sel") BizSaleOrderPageVo orderPage);

    List<BizSupplyPlanQuantityProductRespVo> productList(@Param("selVo") BizSupplyPlanSaleProductVo bizSaleOrderPageVo);
}
