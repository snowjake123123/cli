package com.huake.erp.product.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.product.entity.PdBom;
import com.huake.erp.product.service.PdBomService;
import com.huake.erp.product.vo.req.PdBomPageReqVo;
import com.huake.erp.product.vo.req.PdBomProductPageReqVo;
import com.huake.erp.product.vo.req.PdBomReqVo;
import com.huake.erp.product.vo.req.PdBomUpdateBatchVo;
import com.huake.erp.product.vo.resp.PdBomInfoRespVo;
import com.huake.erp.product.vo.resp.PdBomPageVo;
import com.huake.erp.product.vo.resp.PdBomProductPageVo;
import com.huake.erp.user.entity.SysUser;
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
import javax.validation.Valid;
import java.util.List;

/**
 * bom基本信息表 服务类
 *
 * @author heyangyang
 * @since 2025-06-30
 */
@Api(tags = "BOM清单")
@RestController
@RequestMapping(ApiUrlConstant.BOM)
public class PdBomController {

    @Resource
    private PdBomService pdBomService;

    @ApiOperation("分页查询BOM清单")
    @PostMapping("/page")
    public BaseResult<Page<PdBomPageVo>> page(@RequestBody PdBomPageReqVo page) {
        return pdBomService.page(page);
    }

    @ApiOperation("产品获取BOM分页信息")
    @PostMapping("/product/page")
    public BaseResult<Page<PdBomProductPageVo>> productPage(@RequestBody PdBomProductPageReqVo reqVo) {
        return pdBomService.productPage(reqVo);
    }

    /**
     * 添加BOM清单
     *
     * @param bomReqVo 新增BOM清单参数
     * @return BaseResult
     */
    @ApiOperation("添加BOM清单")
    @PostMapping("/add")
    @SysLog(value = "添加BOM清单", logType = LogEnumType.INSERT)
    public BaseResult<Object> add(@RequestBody @Validated PdBomReqVo bomReqVo) {
        return pdBomService.add(bomReqVo);
    }

    @ApiOperation("查询BOM清单")
    @PostMapping("/get/{bomId}")
    public BaseResult<PdBomInfoRespVo> detail(@PathVariable("bomId") Long bomId) {
        return pdBomService.detail(bomId);
    }

    @ApiOperation("修改BOM清单")
    @PostMapping("/edit")
    @SysLog(value = "修改BOM清单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@RequestBody @Validated PdBomReqVo bomReqVo) {
        return pdBomService.edit(bomReqVo);
    }

    @ApiOperation("删除BOM清单")
    @PostMapping("/del")
    @SysLog(value = "删除BOM清单", logType = LogEnumType.DEL)
    public BaseResult<Object> del(@RequestBody List<Long> bomIdList) {
        return pdBomService.del(bomIdList);
    }


    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "批量操作BOM清单|启用或禁用", notes = "EnableOrDisableReqVo")
    @SysLog(value = "BOM清单启用/禁用", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return pdBomService.enableOrDisable(reqVo);
    }

    @ApiOperation("根据产品id获取启用的BOM编码信息")
    @GetMapping("/enable/{skuPdId}")
    public BaseResult<List<PdBom>> getEnableBomCodeByPdId(@PathVariable("skuPdId") Long skuPdId) {
        return pdBomService.getEnableBomCodeBySkuPdId(skuPdId);
    }

    @ApiOperation("批量修改BOM清单")
    @PostMapping("/update/batch")
    @SysLog(value = "批量修改BOM清单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatch(@RequestBody PdBomUpdateBatchVo updateBatchVo) {
        return pdBomService.updateBatch(updateBatchVo);
    }

    @ApiOperation("漏斗创建人")
    @PostMapping("/funnel/creator")
    public BaseResult<List<SysUser>> funnelCreator(@RequestBody PdBomPageReqVo reqVo) {
        return pdBomService.funnelCreator(reqVo);
    }


    @ApiOperation("产品漏斗创建人")
    @PostMapping("/funnel/product/creator")
    public BaseResult<List<SysUser>> funnelProductCreator(@RequestBody PdBomProductPageReqVo reqVo) {
        return pdBomService.funnelProductCreator(reqVo);
    }

}
