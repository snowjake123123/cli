package com.huake.erp.product.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.product.entity.PdPriceSpu;
import com.huake.erp.product.service.PdPriceSpuService;
import com.huake.erp.product.vo.req.PdGuidePriceReqVo;
import com.huake.erp.product.vo.req.PdPriceSpuVo;
import com.huake.erp.product.vo.resp.PdGuidePriceRespVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 产品指导价信息表(PdPriceSpu)表控制层
 *
 * @author kimi
 * @since 2023-02-08
 */
@RestController
@Api(tags = "产品指导价信息表管理")
@RequestMapping(ApiUrlConstant.PRODUCT + "/pdPrice")
public class PdPriceSpuController {
    /**
     * 服务对象
     */
    @Resource
    private PdPriceSpuService pdSpuPriceService;

    /**
     * 列表查询
     *
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "查询产品指导价信息表列表")
    public BaseResult<List<PdPriceSpu>> getPdPriceList(@RequestParam("pdId") Long pdId) {
        return pdSpuPriceService.getPdPriceListByPdId(pdId);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询产品指导价信息表详情")
    public BaseResult<PdPriceSpu> getPdPriceById(@PathVariable Long id) {
        return pdSpuPriceService.getPdPriceById(id);
    }

    /**
     * 新增数据
     *
     * @param pdPriceSpuVo 实体
     * @return 新增结果
     */
    @PostMapping("insert")
    @ApiOperation(value = "新增产品指导价信息表")
    @SysLog(value = "新增产品指导价信息表", logType = LogEnumType.INSERT)
    public BaseResult<PdPriceSpu> insert(@Valid @RequestBody PdPriceSpuVo pdPriceSpuVo) {
        return pdSpuPriceService.insert(pdPriceSpuVo);
    }

    /**
     * 编辑数据
     *
     * @param pdPriceSpuVo 实体
     * @return 编辑结果
     */
    @PostMapping("update")
    @ApiOperation(value = "修改产品指导价信息表")
    @SysLog(value = "修改产品指导价信息表", logType = LogEnumType.UPDATE)
    public BaseResult<PdPriceSpu> update(@Validated({UpdateGroup.class}) @RequestBody PdPriceSpuVo pdPriceSpuVo) {
        return pdSpuPriceService.update(pdPriceSpuVo);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping("delete")
    @ApiOperation(value = "删除产品指导价信息表")
    @SysLog(value = "删除产品指导价信息表", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return pdSpuPriceService.delete(idList);
    }

    /**
     * 单据获取产品档案单价信息
     */
    @ApiOperation("单据获取产品档案指导价信息")
    @PostMapping("/guide/price")
    public BaseResult<Object> getPdGuidePriceById(@RequestBody @Valid PdGuidePriceReqVo pdGuidePriceReqVo) {
        return pdSpuPriceService.getPdGuidePriceById(pdGuidePriceReqVo);
    }

    /**
     * 单据获取产品档案供货商指导价信息
     */
    @ApiOperation("单据获取产品档案供货商指导价信息")
    @PostMapping("/supplier/guide/price")
    public BaseResult<PdGuidePriceRespVo> getSupplierSuggestedPrice(@RequestBody @Valid PdGuidePriceReqVo pdGuidePriceReqVo) {
        PdGuidePriceRespVo supplierSuggestedPrice = pdSpuPriceService.getSupplierSuggestedPrice(pdGuidePriceReqVo);
        return BaseResult.ofSuccess(supplierSuggestedPrice);
    }

}

