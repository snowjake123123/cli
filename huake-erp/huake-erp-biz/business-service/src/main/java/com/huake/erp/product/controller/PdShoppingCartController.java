package com.huake.erp.product.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.service.PdShoppingCartService;
import com.huake.erp.product.vo.req.PdShoppingCartAddReqVo;
import com.huake.erp.product.vo.req.PdShoppingCartPageReqVo;
import com.huake.erp.product.vo.req.PdShoppingCartQuantityReqVo;
import com.huake.erp.product.vo.req.PdShoppingCartRemarkReqVo;
import com.huake.erp.product.vo.resp.PdShoppingCartCountRespVo;
import com.huake.erp.product.vo.resp.PdShoppingCartRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 扫码购物车 Controller
 *
 * @author erp
 * @since 2024-03-09
 */
@Slf4j
@RestController
@RequestMapping("/pd/shopping-cart")
@Api(tags = "扫码购物车管理")
public class PdShoppingCartController {

    @Resource
    private PdShoppingCartService pdShoppingCartService;

    /**
     * 扫码添加商品到购物车
     *
     * @param reqVo 扫码内容
     * @return 购物车数量
     */
    @ApiOperation("扫码添加商品到购物车")
    @PostMapping("/add-by-scan")
    public BaseResult<PdShoppingCartCountRespVo> addByScanCode(@Validated @RequestBody PdShoppingCartAddReqVo reqVo) {
        return BaseResult.ofSuccess(pdShoppingCartService.addByScanCode(reqVo));
    }

    /**
     * 获取购物车列表
     *
     * @return 购物车列表
     */
    @ApiOperation("获取购物车列表")
    @GetMapping("/list")
    public BaseResult<List<PdShoppingCartRespVo>> getCartList() {
        return BaseResult.ofSuccess(pdShoppingCartService.getCartList());
    }

    /**
     * 分页获取购物车列表
     *
     * @param pageReqVo 分页请求参数
     * @return 分页的购物车数据
     */
    @ApiOperation("分页获取购物车列表")
    @PostMapping("/page")
    public BaseResult<Page<PdShoppingCartRespVo>> page(@RequestBody PdShoppingCartPageReqVo pageReqVo) {
        return pdShoppingCartService.page(pageReqVo);
    }

    /**
     * 获取购物车商品数量
     *
     * @return 购物车数量
     */
    @ApiOperation("获取购物车商品数量")
    @GetMapping("/count")
    public BaseResult<PdShoppingCartCountRespVo> getCartCount() {
        return BaseResult.ofSuccess(pdShoppingCartService.getCartCount());
    }

    /**
     * 编辑购物车商品备注
     *
     * @param reqVo 备注编辑请求
     * @return 是否成功
     */
    @ApiOperation("编辑购物车商品备注")
    @PostMapping("/update-remark")
    public BaseResult<Boolean> updateRemark(@Validated @RequestBody PdShoppingCartRemarkReqVo reqVo) {
        return BaseResult.ofSuccess(pdShoppingCartService.updateRemark(reqVo));
    }

    /**
     * 编辑购物车商品数量
     *
     * @param reqVo 数量编辑请求
     * @return 是否成功
     */
    @ApiOperation("编辑购物车商品数量")
    @PostMapping("/update-quantity")
    public BaseResult<Boolean> updateQuantity(@Validated @RequestBody PdShoppingCartQuantityReqVo reqVo) {
        return BaseResult.ofSuccess(pdShoppingCartService.updateQuantity(reqVo));
    }

    /**
     * 删除购物车商品
     *
     * @param cartId 购物车ID
     * @return 是否成功
     */
    @ApiOperation("删除购物车商品")
    @DeleteMapping("/remove/{cartId}")
    public BaseResult<Boolean> removeCartItem(
            @ApiParam(value = "购物车ID", required = true)
            @PathVariable Long cartId) {
        return BaseResult.ofSuccess(pdShoppingCartService.removeCartItem(cartId));
    }

    /**
     * 清空购物车
     *
     * @return 是否成功
     */
    @ApiOperation("清空购物车")
    @DeleteMapping("/clear")
    public BaseResult<Boolean> clearCart() {
        return BaseResult.ofSuccess(pdShoppingCartService.clearCart());
    }

}
