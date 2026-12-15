package com.huake.erp.product.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.entity.SysBrand;
import com.huake.erp.product.service.ProductMainIndustryService;
import com.huake.erp.product.vo.req.MainIndustryAddVo;
import com.huake.erp.product.vo.req.MainIndustryEditReqVo;
import com.huake.erp.product.vo.req.ProductIndustryPageVo;
import com.huake.erp.product.vo.resp.ProductIndustryDetailRespVo;
import com.huake.erp.product.vo.resp.ProductIndustryDownListVo;
import com.huake.erp.product.vo.resp.ProductIndustryPageRespVo;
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
 * 主营行业表  控制层
 *
 * @author jiangzc
 * @since 2023-02-14
 */
@RestController
@Api(tags = "主营行业")
@RequestMapping(ApiUrlConstant.PRODUCT + "/industry")
public class ProductMainIndustryController {


    @Resource
    private ProductMainIndustryService industryService;


    /**
     * 主营行业分页
     *
     * @return 返回主营行业分页数据
     */
    @ApiOperation("主营行业分页数据")
    @PostMapping("/page")
    public BaseResult<Page<ProductIndustryPageRespVo>> pageIndustry(@RequestBody
                                                                    ProductIndustryPageVo industryPageVo) {
        return industryService.pageIndustry(industryPageVo);
    }

    @ApiOperation("主营行业分页数据")
    @PostMapping("/page/category/funnel")
    public BaseResult<List<DownListVo>> pageCategoryFunnel(@RequestParam("categoryId") Long categoryId) {
        return industryService.pageCategoryFunnel(categoryId);
    }

    /**
     * 所有可用的主营行业列表
     *
     * @return 返回主营行业列表
     */
    @ApiOperation("所有可用的主营行业列表")
    @PostMapping("/list")
    public BaseResult<List<ProductIndustryPageRespVo>> industries() {
        return industryService.industries();
    }

    /**
     * 所有可用的主营行业列表
     *
     * @return 返回主营行业列表
     */
    @ApiOperation("主营行业下拉列表")
    @PostMapping("down/list")
    public BaseResult<List<ProductIndustryDownListVo>> downList(@RequestParam(value = "brandId", required = false) Long brandId) {
        return industryService.downList(brandId);
    }

    @ApiOperation("主营行业品牌漏斗下拉列表")
    @PostMapping("down/brand/list")
    public BaseResult<List<SysBrand>> brandDownList(@RequestBody ProductIndustryPageVo industryPageVo) {
        return industryService.brandDownList(industryPageVo);
    }

    /**
     * 根据id获取行业信息
     *
     * @param id 行业分类id
     * @return 行业信息详情
     */
    @ApiOperation("根据id获取行业信息")
    @GetMapping("{id}")
    public BaseResult<ProductIndustryDetailRespVo> getIndustryDetailById(@PathVariable("id") Long id) {
        return industryService.getIndustryDetailById(id);
    }

    /**
     * 新增行业分类
     *
     * @param addVo 行业分类信息
     * @return 新增新增行业分类的个数
     */
    @ApiOperation("新增主营行业")
    @PostMapping("/insert")
    @SysLog(value = "新增主营行业", logType = LogEnumType.INSERT)
    public BaseResult<Object> addIndustry(@Validated @RequestBody MainIndustryAddVo addVo) {
        return industryService.addIndustry(addVo);
    }

    /**
     * 修改主营行业
     *
     * @param addVo 实体
     * @return 编辑结果
     */
    @PostMapping(value = "update")
    @ApiOperation(value = "修改主营行业", notes = "bankAccountVo")
    @SysLog(value = "修改主营行业", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@Validated({UpdateGroup.class}) @RequestBody MainIndustryEditReqVo addVo) {
        return industryService.updateIndustry(addVo, addVo.getMainIndustryEditDataVo());
    }


    /**
     * 批量删除主营行业
     *
     * @param idList 主键集合
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "批量删除主营行业", notes = "idList")
    @SysLog(value = "批量删除主营行业", logType = LogEnumType.DEL)
    public BaseResult<Integer> batchDeleteByIds(@RequestBody List<Long> idList) {
        return industryService.batchDeleteByIds(idList);
    }


    /**
     * 启用和禁用
     *
     * @return 操作是否成功
     */
    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "启用或禁用主营行业", notes = "reqVo")
    @SysLog(value = "启用或禁用主营行业", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return industryService.enableOrDisable(reqVo);
    }


}
