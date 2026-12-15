package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizSaleQuotationProduct;
import com.huake.erp.business.service.BizSaleQuotationProductService;
import com.huake.erp.business.vo.req.BizProductHistoricalPriceReqVo;
import com.huake.erp.business.vo.resp.BizProductHistoricalPriceRespExt;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 报价单相关产品信息接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-10
 */
@Api(tags = "报价单相关产品信息接口")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "quotation/product")
public class BizSaleQuotationProductController {

    @Resource
    private BizSaleQuotationProductService productService;

    /**
     * 根据报价单id查询相关产品列表
     *
     * @param id 报价单id
     * @return 产品列表
     */
    @ApiOperation("根据报价单id查询相关产品列表")
    @PostMapping("/list/{id}")
    public BaseResult<Page<BizSaleQuotationProduct>> findListByQuotationId(@PathVariable("id") Long id,
                                                                           @RequestBody PageVO page) {
        return productService.findListByQuotationId(id, page);
    }

    /**
     * 历史价查询
     *
     * @param reqVo 参数对象
     * @return 产品历史价列表
     */
    @ApiOperation("历史价查询")
    @PostMapping("/historical")
    public BaseResult<BizProductHistoricalPriceRespExt> queryHistoricalPrice(
            @RequestBody BizProductHistoricalPriceReqVo reqVo) {
        return productService.queryHistoricalPrice(reqVo);
    }

    @ApiOperation("校验权限")
    @PostMapping("/check/permission/{createBy}")
    public BaseResult<Boolean> checkPermission(@PathVariable("createBy") Long createBy) {
        return productService.checkPermission(createBy);
    }

    @ApiOperation("漏斗-制单人")
    @PostMapping("/funnel/createBy/{pdId}")
    public BaseResult<List<SysUser>> funnelCreateBy(@PathVariable("pdId") Long pdId) {
        return productService.funnelCreateBy(pdId);
    }

    /**
     * 根据报价单id的集合获取报价单产品信息集合
     *
     * @param ids 报价单id集合
     * @return 报价单产品信息集合
     */
    @ApiOperation("根据报价单id的集合获取报价单产品信息集合")
    @PostMapping("/get/list")
    public BaseResult<List<BizSaleQuotationProduct>> findByQuotationIds(@RequestBody List<Long> ids) {
        return productService.findByQuotationIds(ids);
    }

}
