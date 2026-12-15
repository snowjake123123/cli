package com.huake.erp.product.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.entity.PdInfoSku;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.vo.req.PdSupplierPriceReqVo;
import com.huake.erp.product.vo.req.PdSupplierReqVo;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.product.vo.resp.PdSupplierDetailVo;
import com.huake.erp.product.vo.resp.ProductPackageVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 产品供货商关联表(PdInfoSku)控制层
 *
 * @author kimi
 * @since 2023-02-06
 */
@RestController
@Api(tags = "产品sku")
@RequestMapping(ApiUrlConstant.PRODUCT + "sku")
public class PdInfoSkuController {
    @Resource
    private PdInfoSkuService pdInfoSkuService;

    /**
     * 通过ID查询单条数据
     *
     * @param id 主键
     * @return 实例对象
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "详情")
    public BaseResult<PdSupplierDetailVo> getPdSupplierById(@PathVariable Long id) {
        return pdInfoSkuService.getPdSkuById(id);
    }

    /**
     * sku列表查询
     *
     * @param pdSupplier 筛选条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "sku列表查询")
    public BaseResult<List<PdSkuPageVo>> getPdSupplierList(@RequestBody PdSupplierReqVo pdSupplier) {
        return pdInfoSkuService.getPdSkuList(pdSupplier);
    }


    /**
     * 通过pdId和supplierId查询sku列表
     *
     * @param pdSupplier 筛选条件
     * @return 查询结果
     */
    @PostMapping("list/pd/supplier")
    @ApiOperation(value = "通过pdId和supplierId查询sku列表")
    public BaseResult<List<PdSkuPageVo>> listPdSupplierList(@RequestBody PdSupplierReqVo pdSupplier) {
        return BaseResult.ofSuccess(pdInfoSkuService.listPdSupplierList(pdSupplier));
    }


    /**
     * 供应商新增指导价
     *
     * @param priceReqVo 产品供应商指导价信息
     * @return 更新返回数据
     */
    @ApiOperation("供应商新增指导价")
    @PostMapping("/add/price")
    @SysLog(value = "供应商新增指导价", logType = LogEnumType.INSERT)
    public BaseResult<Object> saveSkuPrice(@Validated @RequestBody PdSupplierPriceReqVo priceReqVo) {
        pdInfoSkuService.saveSkuPrice(priceReqVo);
        return BaseResult.ofSuccess();
    }

    /**
     * 根据id获取产品其他数据
     *
     * @param id 产品id
     * @return 产品信息
     */
    @ApiOperation("根据id获取产品包装信息")
    @GetMapping("/packages/{id}")
    public BaseResult<List<ProductPackageVo>> getProductPackageById(@PathVariable("id") Long id) {
        return pdInfoSkuService.getProductPackageById(id);
    }


    @ApiOperation("根据产品id集合获取产品列表")
    @PostMapping("/info/batch/query")
    public BaseResult<List<PdInfoSku>> getPdInfoSkuList(@RequestBody List<Long> skuPdIds) {
        return pdInfoSkuService.getPdInfoSkuList(skuPdIds);
    }
}
