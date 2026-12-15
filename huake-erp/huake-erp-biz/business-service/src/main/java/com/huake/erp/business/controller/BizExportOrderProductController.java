package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.vo.req.BizExportOrderProductPageVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 出口订单产品信息 服务类
 *
 * @author heyangyang
 * @since 2023-03-10
 */
@Api(tags = "出口订单-产品信息")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "export/order/product")
public class BizExportOrderProductController {

    @Resource
    private BizExportOrderProductService bizExportOrderProductService;

    /**
     * 根据订单id获取产品信息
     *
     * @return 订单对应的产品信息
     */
    @ApiOperation("出口订单-获取列表分页数据数据")
    @PostMapping("page")
    public BaseResult<Page<BizExportOrderProduct>> getProductByExportOdId(
            @RequestBody BizExportOrderProductPageVo productPageVo) {
        return bizExportOrderProductService.getProductByExportOdId(productPageVo);
    }

}
