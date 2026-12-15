package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.BizPurchaseOrderProductService;
import com.huake.erp.business.vo.req.BizPurchaseProductHistorySelVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderProductRespVo;
import com.huake.erp.business.vo.resp.BizPurchaseProductHistoryRespVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 采购订单相关产品信息接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-21
 */
@Api(tags = "采购订单相关产品信息接口")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "purchase/product")
public class BizPurchaseOrderProductController {

    @Resource
    BizPurchaseOrderProductService productService;


    /**
     * 根据采购订单id获取相关产品信息列表
     *
     * @param id     采购订单id
     * @param pageVO 分页参数
     * @return 产品信息列表
     */
    @ApiOperation("根据采购订单id获取相关产品信息列表")
    @PostMapping("/list/{id}")
    public BaseResult<Page<BizPurchaseOrderProductRespVo>> findProductByOrderId(@PathVariable("id") Long id,
                                                                                @RequestBody PageVO pageVO) {
        return productService.findProductByOrderId(id, pageVO);
    }

    /**
     * 历史价查询
     *
     * @param selVo 筛选条件
     * @return 产品历史价列表
     */
    @ApiOperation("历史价查询")
    @PostMapping("/history")
    public BaseResult<Page<BizPurchaseProductHistoryRespVo>> findHistoryPrice(@RequestBody BizPurchaseProductHistorySelVo selVo) {
        return productService.findHistoryPrice(selVo);
    }

}
