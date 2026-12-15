package com.huake.erp.product.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.product.entity.ProductIndustryCategory;
import com.huake.erp.product.service.ProductIndustryCategoryService;
import com.huake.erp.product.vo.req.ProductCategoryAddVo;
import com.huake.erp.product.vo.resp.ProductCategoryVo;
import com.huake.erp.user.vo.req.CommonDataVo;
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
import java.util.List;

/**
 * 行业分类表 控制层
 *
 * @author jiangzc
 * @since 2023-02-13
 */
@RestController
@Api(tags = "行业分类")
@RequestMapping(ApiUrlConstant.PRODUCT + "industry/category")
public class ProductIndustryCategoryController {
    @Resource
    private ProductIndustryCategoryService industryCategoryService;


    /**
     * 查询行业分类树状列表
     *
     * @param settingUp 0-完全不显示未分组（分类设置）
     *                  1-有数据时显示，没数据时不显示（档案列表右侧树结构）
     * @return 行业分类树状列表
     */
    @PostMapping("/tree")
    @ApiOperation("行业分类树状列表")
    public BaseResult<List<ProductIndustryCategory>> getProductIndustryCategoryTree(
            @RequestParam("settingUp") Integer settingUp) {
        return industryCategoryService.getProductIndustryCategoryTree(settingUp);
    }

    /**
     * 查询行业分类子类信息列表
     *
     * @param categoryId 当前分类的Id
     * @return 查询行业分类子类信息列表
     */
    @PostMapping("/subclass")
    @ApiOperation("行业分类子类信息")
    public BaseResult<Page<ProductIndustryCategory>> getSubclassProductIndustryCategory(
            @RequestParam("categoryId") Long categoryId, @RequestBody PageVO pageVO) {
        return industryCategoryService.getSubclassProductIndustryCategory(categoryId, pageVO);
    }

    /**
     * 根据id获取行业分类
     *
     * @param id 行业分类id
     * @return 行业分类详情
     */
    @ApiOperation("根据id获取行业分类")
    @GetMapping("{id}")
    public BaseResult<ProductCategoryVo> getCategoryDetailById(@PathVariable("id") Long id) {
        return industryCategoryService.getCategoryDetailById(id);
    }


    /**
     * 新增行业分类
     *
     * @param addVo 行业分类信息
     * @return 新增新增行业分类的个数
     */
    @ApiOperation("新增行业分类")
    @PostMapping("/insert")
    @SysLog(value = "新增行业分类", logType = LogEnumType.INSERT)
    public BaseResult<Integer> addProductIndustryCategory(@RequestBody @Validated ProductCategoryAddVo addVo) {
        return industryCategoryService.addProductIndustryCategory(addVo);
    }

    /**
     * 更新行业分类
     *
     * @param productCategoryAddVo 需要更新产品分类
     * @return 更新的数量
     */
    @ApiOperation("更新行业分类")
    @PostMapping("/update")
    @SysLog(value = "更新行业分类", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateProductIndustryCategory(
            @Validated(UpdateGroup.class) @RequestBody ProductCategoryAddVo productCategoryAddVo) {
        return industryCategoryService.updateProductIndustryCategory(productCategoryAddVo);
    }


    /**
     * 删除行业分类
     *
     * @param idList 删除的分类id集合
     * @return 删除的数量
     */
    @ApiOperation("删除行业分类")
    @PostMapping("/delete")
    @SysLog(value = "删除行业分类", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteProductIndustryCategory(@RequestBody List<Long> idList) {
        return industryCategoryService.deleteProductIndustryCategory(idList);
    }

    /**
     * 主营行业分类-排序
     *
     * @param idList 主营行业分类-排序
     * @return 是否正确
     */
    @ApiOperation("主营行业分类-排序")
    @PostMapping("/sort")
    @SysLog(value = "主营行业分类-排序", logType = LogEnumType.UPDATE)
    public BaseResult<Object> sort(@RequestBody @Validated List<CommonDataVo> idList) {
        return industryCategoryService.sort(idList);
    }

}
