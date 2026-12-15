package com.huake.erp.product.controller;

import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.entity.PdBomCategory;
import com.huake.erp.product.service.PdBomCategoryService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
* bom分类表 服务类
*
* @author heyangyang
* @since 2025-06-30
*/
@Api(tags = "BOM分类")
@RestController
@RequestMapping(ApiUrlConstant.BOM + "category")
public class PdBomCategoryController {

    @Resource
    private PdBomCategoryService pdBomCategoryService;

    /**
     * 获取BOM分类信息
     *
     * @return 指标分类信息
     */
    @GetMapping("/list")
    @ApiOperation("获取BOM分类信息 不包含初始化的数据")
    public BaseResult<List<PdBomCategory>> getCategory() {
        return pdBomCategoryService.getCategory(true);
    }

    @GetMapping("/all")
    @ApiOperation("获取BOM分类信息 包含初始化数据")
    public BaseResult<List<PdBomCategory>> allCategory() {
        return pdBomCategoryService.getCategory(false);
    }


    /**
     * 添加BOM分类信息
     *
     * @param category 分类信息
     * @return 是否成功
     */
    @PostMapping("/add")
    @ApiOperation("添加BOM分类信息")
    @SysLog(value = "添加BOM分类信息", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> addCategory(@RequestBody PdBomCategory category) {
        return pdBomCategoryService.addCategory(category);
    }

    /**
     * 更新BOM分类信息
     *
     * @param category 分类信息
     * @return 是否成功
     */
    @PostMapping("/update")
    @ApiOperation("更新BOM分类信息")
    @SysLog(value = "更新BOM分类信息", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> updateCategory(@RequestBody PdBomCategory category) {
        return pdBomCategoryService.updateCategory(category);
    }

    /**
     * 删除BOM分类信息
     *
     * @param idList 分类id列表
     * @return 是否成功
     */
    @PostMapping("/delete")
    @ApiOperation("删除BOM分类信息")
    @SysLog(value = "删除BOM分类信息", logType = LogEnumType.DEL)
    public BaseResult<Boolean> deleteCategory(@RequestBody List<Long> idList) {
        return pdBomCategoryService.deleteCategory(idList);
    }

}
