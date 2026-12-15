package com.huake.erp.product.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.system.vo.resp.DocCategoryAuthRespVo;
import com.huake.erp.product.entity.ProductCategory;
import com.huake.erp.product.service.ProductCategoryService;
import com.huake.erp.product.vo.req.PdCategoryReqVo;
import com.huake.erp.product.vo.req.ProductCategoryAddVo;
import com.huake.erp.product.vo.resp.ProductCategoryRespVo;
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
 * 产品分类  控制层
 *
 * @author jiangzc
 * @since 2023-02-02
 */
@RestController
@Api(tags = "产品分类")
@RequestMapping(ApiUrlConstant.PRODUCT + "category")
public class ProductCategoryController {

    @Resource
    private ProductCategoryService categoryService;

    /**
     * 查询产品分类树状列表
     *
     * @return 查询产品分类树状列表
     */
    @PostMapping("/tree")
    @ApiOperation("产品分类树状列表")
    public BaseResult<List<ProductCategory>> getProductCategoryTree(@RequestParam("settingUp") Integer settingUp) {
        return categoryService.getProductCategoryTree(settingUp);
    }

    /**
     * 查询产品分类子类信息列表
     *
     * @param reqVo 当前分类的Id
     * @return 查询产品分类子类信息列表
     */
    @PostMapping("/subclass")
    @ApiOperation("产品分类子类信息")
    public BaseResult<ProductCategoryRespVo> getSubclassProductCategory(
            @RequestBody PdCategoryReqVo reqVo) {
        return categoryService.getSubclassProductCategory(reqVo.getCategoryId(),
                reqVo.getPageNum(), reqVo.getPageSize(), reqVo.getUserIds());
    }

    /**
     * 查询产品分类子类信息列表（不分页）
     *
     * @param reqVo 当前分类的Id
     * @return 查询产品分类子类信息列表
     */
    @PostMapping("/subclass/list")
    @ApiOperation("产品分类子类信息-不分页")
    public BaseResult<List<ProductCategoryVo>> getSubclassProductCategoryList(
            @RequestBody PdCategoryReqVo reqVo) {
        return categoryService.getSubclassProductCategoryList(reqVo.getCategoryId(), reqVo.getUserIds());
    }

    /**
     * 根据id获取产品分类
     *
     * @param id 产品id
     * @return 产品分类详情
     */
    @ApiOperation("根据id获取产品信息")
    @GetMapping("{id}")
    public BaseResult<ProductCategoryVo> getCategoryDetailById(@PathVariable("id") Long id) {
        return categoryService.getCategoryDetailById(id);
    }

    /**
     * 新增产品分类
     *
     * @param productCategoryAddVo 产品分类信息
     * @return 新增产品分类的个数
     */
    @ApiOperation("新增产品分类")
    @PostMapping("insert")
    @SysLog(value = "新增产品分类", logType = LogEnumType.INSERT)
    public BaseResult<Integer> addProductCategory(@RequestBody @Validated ProductCategoryAddVo productCategoryAddVo) {
        return categoryService.addProductCategory(productCategoryAddVo);
    }

    /**
     * 更新产品分类
     *
     * @param productCategoryAddVo 需要更新产品分类
     * @return 更新的数量
     */
    @ApiOperation("更新产品分类")
    @PostMapping("update")
    @SysLog(value = "更新产品分类", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateProductCategory(
            @Validated(UpdateGroup.class) @RequestBody ProductCategoryAddVo productCategoryAddVo) {
        return categoryService.updateProductCategory(productCategoryAddVo);
    }

    /**
     * 删除产品分类
     *
     * @param idList 删除的分类id集合
     * @return 删除的数量
     */
    @ApiOperation("删除产品分类")
    @PostMapping("delete")
    @SysLog(value = "删除产品分类", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteProductCategory(@RequestBody List<Long> idList) {
        return categoryService.deleteProductCategory(idList);
    }

    /**
     * 产品分类-排序
     *
     * @param idList 产品分类排序
     * @return 是否正确
     */
    @ApiOperation("产品分类-排序")
    @PostMapping("/sort")
    @SysLog(value = "产品分类-排序", logType = LogEnumType.UPDATE)
    public BaseResult<Object> sort(@RequestBody @Validated List<CommonDataVo> idList) {
        return categoryService.sort(idList);
    }

    /**
     * 校验权限
     *
     * @param addVo 请求参数
     * @return 错误信息
     */
    @ApiOperation("校验权限")
    @PostMapping("/verify_auth")
    public BaseResult<Object> verifyAuth(@RequestBody @Validated ProductCategoryAddVo addVo) {
        return categoryService.verifyAuth(addVo);
    }

    /**
     * 下拉列表响应集合
     *
     * @param ids 分类id
     * @return 权限集合
     */
    @ApiOperation("下拉列表响应集合")
    @PostMapping("/drop_down")
    public BaseResult<DocCategoryAuthRespVo> dropDownList(@RequestBody List<Long> ids) {
        return categoryService.dropDownList(ids);
    }

}
