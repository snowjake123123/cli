package com.huake.erp.product.controller.app;

import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.vo.resp.ProductInfoAppRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 移动端--产品管理
 *
 * @author kimi
 * @since 2024-04-02
 **/
@RestController
@Api(tags = "移动端--产品管理")
@RequestMapping(ApiUrlConstant.PRODUCT_APP)
public class PdAppInfoBaseController {

    /**
     * 产品分页
     */
    @Resource
    private PdInfoSpuService pdInfoSpuService;

    /**
     * 根据id获取产品数据
     *
     * @param id 产品id
     * @return 产品信息
     */
    @ApiOperation("根据id获取产品信息")
    @GetMapping("/detail/{id}")
    public BaseResult<ProductInfoAppRespVo> getProductById(@PathVariable("id") Long id) {
        return pdInfoSpuService.getAppProductById(id);
    }
}
