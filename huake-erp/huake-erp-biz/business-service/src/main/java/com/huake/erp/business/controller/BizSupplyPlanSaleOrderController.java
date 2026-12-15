package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.BizSupplyPlanSaleOrderService;
import com.huake.erp.business.vo.req.BizSaleOrderPageVo;
import com.huake.erp.business.vo.req.BizSupplyPlanSaleProductVo;
import com.huake.erp.business.vo.resp.BizSaleOrderPageRespVo;
import com.huake.erp.business.vo.resp.BizSupplyPlanQuantityProductRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 销售订单处理类
 *
 * @author heyangyang
 * @since 2023-05-30
 */
@Api(tags = "销售订单处理类")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "supply/sale/order")
public class BizSupplyPlanSaleOrderController {

    @Resource
    private BizSupplyPlanSaleOrderService bizSupplyPlanSaleOrderService;

    @ApiOperation("销售订单(内销/外销)获取数据")
    @PostMapping("/page")
    public BaseResult<Page<BizSaleOrderPageRespVo>> orderPage(@RequestBody BizSaleOrderPageVo bizSaleOrderPageVo) {
        return bizSupplyPlanSaleOrderService.orderPage(bizSaleOrderPageVo);
    }

    @ApiOperation("销售订单(内销/外销)获取数据")
    @PostMapping("/product/list")
    public BaseResult<List<BizSupplyPlanQuantityProductRespVo>> productList(@RequestBody BizSupplyPlanSaleProductVo bizSaleOrderPageVo) {
        return bizSupplyPlanSaleOrderService.productListResp(bizSaleOrderPageVo);
    }

}
