package com.huake.erp.hr.controller;

import com.huake.erp.hr.entity.PerfIndicatorCategory;
import com.huake.erp.hr.service.PerfIndicatorCategoryService;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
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
 * 绩效指标分类信息表 服务类
 *
 * @author heyangyang
 * @since 2024-07-23
 */
@Api(tags = "绩效指标分类控制层")
@RestController
@RequestMapping(ApiUrlConstant.HR + "/perf/indicator/category")
public class PerfIndicatorCategoryController {

    @Resource
    private PerfIndicatorCategoryService perfIndicatorCategoryService;

    /**
     * 获取绩效指标分类信息
     *
     * @return 指标分类信息
     */
    @GetMapping("/list")
    @ApiOperation("获取绩效指标分类信息")
    public BaseResult<List<PerfIndicatorCategory>> getCategory() {
        return perfIndicatorCategoryService.getCategory();
    }


    /**
     * 添加绩效指标分类信息
     *
     * @param category 分类信息
     * @return 是否成功
     */
    @PostMapping("/add")
    @ApiOperation("添加绩效指标分类信息")
    @SysLog(value = "添加绩效指标分类信息", logType = LogEnumType.INSERT)
    public BaseResult<Boolean> addCategory(@RequestBody PerfIndicatorCategory category) {
        return perfIndicatorCategoryService.addCategory(category);
    }

    /**
     * 更新绩效指标分类信息
     *
     * @param category 分类信息
     * @return 是否成功
     */
    @PostMapping("/update")
    @ApiOperation("更新绩效指标分类信息")
    @SysLog(value = "更新绩效指标分类信息", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> updateCategory(@RequestBody PerfIndicatorCategory category) {
        return perfIndicatorCategoryService.updateCategory(category);
    }

    /**
     * 删除绩效指标分类信息
     *
     * @param idList 分类id列表
     * @return 是否成功
     */
    @PostMapping("/delete")
    @ApiOperation("删除绩效指标分类信息")
    @SysLog(value = "删除绩效指标分类信息", logType = LogEnumType.DEL)
    public BaseResult<Boolean> deleteCategory(@RequestBody List<Long> idList) {
        return perfIndicatorCategoryService.deleteCategory(idList);
    }

    /**
     * 删除绩效指标分类信息
     *
     * @param idList 分类id列表
     * @return 是否成功
     */
    @PostMapping("/delete/check")
    @ApiOperation("删除绩效指标分类信息")
    @SysLog(value = "删除绩效指标分类信息", logType = LogEnumType.DEL)
    public BaseResult<Boolean> deleteCheckCategory(@RequestBody List<Long> idList) {
        return perfIndicatorCategoryService.deleteCheckCategory(idList);
    }
}
