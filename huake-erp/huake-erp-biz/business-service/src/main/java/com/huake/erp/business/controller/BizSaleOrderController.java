package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.BizSaleOrderService;
import com.huake.erp.business.vo.req.BizSaleOrderPageVo;
import com.huake.erp.business.vo.req.BizSaleOrderTypeReqVo;
import com.huake.erp.business.vo.req.BizSaleProductHistoryReqVo;
import com.huake.erp.business.vo.resp.BizSaleOrderPageRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.vo.resp.SaleProductListResp;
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
@RequestMapping(ApiUrlConstant.BIZ + "sale/order")
public class BizSaleOrderController {

    @Resource
    private BizSaleOrderService bizSaleOrderService;

    /**
     * 销售订单(内销/外销)获取数据
     *
     * @param bizSaleOrderPageVo 查询条件
     * @return 分页后的销售订单数据
     */
    @ApiOperation("销售订单(内销/外销)获取数据")
    @PostMapping("/page")
    public BaseResult<Page<BizSaleOrderPageRespVo>> page(@RequestBody BizSaleOrderPageVo bizSaleOrderPageVo) {
        return bizSaleOrderService.page(bizSaleOrderPageVo);
    }

    @ApiOperation("校验执行中订单")
    @PostMapping("/check/order/execution")
    public BaseResult<Boolean> checkOrderInExecution() {
        return bizSaleOrderService.checkOrderInExecution();
    }

    @ApiOperation("查询复购产品信息")
    @PostMapping("/sale/history/pd")
    public BaseResult<Page<SaleProductListResp>> saleHistoryPd(@RequestBody BizSaleProductHistoryReqVo reqVo) {
        return bizSaleOrderService.saleHistoryPd(reqVo);
    }

    @ApiOperation("批量查询复购产品最新快照信息")
    @PostMapping("/sale/last/pdInfos")
    public BaseResult<List<SaleProductListResp>> saleLastPdInfos(@RequestBody BizSaleProductHistoryReqVo reqVo) {
        return bizSaleOrderService.saleLastPdInfos(reqVo);
    }

    @ApiOperation("获取销售类型")
    @PostMapping("/saleType")
    public BaseResult<Integer> getSaleType(@RequestBody BizSaleOrderTypeReqVo saleOrderTypeReqVo) {
        return bizSaleOrderService.getSaleType(saleOrderTypeReqVo);
    }

}
