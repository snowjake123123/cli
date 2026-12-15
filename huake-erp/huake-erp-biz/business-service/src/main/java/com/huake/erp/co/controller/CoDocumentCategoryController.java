package com.huake.erp.co.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoDocumentCategory;
import com.huake.erp.co.service.CoDocumentCategoryService;
import com.huake.erp.co.vo.req.CoDocumentCategoryPageReqVo;
import com.huake.erp.co.vo.resp.CoDocumentCategoryPageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.user.vo.req.CommonDataVo;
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
 * 文档分类表 服务类
 *
 * @author heyangyang
 * @since 2023-06-29
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "document/category")
@Api(tags = "文档分类")
public class CoDocumentCategoryController {

    @Resource
    private CoDocumentCategoryService coDocumentCategoryService;

    /**
     * 文档分类-获取分类数据
     *
     * @param settingUp 不传值 显示所有(新增档案))
     *                  1、"未分组"分类下有 档案 显示"未分组"分类 无档案不显示"未分组"分类
     *                  0、不显示未分组信息 (档案分类)
     * @return 分类数据
     */
    @ApiOperation("文档分类-获取分类数据")
    @PostMapping("/tree")
    public BaseResult<List<CoDocumentCategory>> tree(Integer settingUp) {
        return coDocumentCategoryService.tree(settingUp);
    }

    /**
     * 文档分类-获取子分类
     *
     * @param pageReqVo 请求参数
     * @return 获取子分类
     */
    @ApiOperation("文档分类-获取子分类")
    @PostMapping("page")
    public BaseResult<Page<CoDocumentCategoryPageVo>> page(@RequestBody CoDocumentCategoryPageReqVo pageReqVo) {
        return coDocumentCategoryService.page(pageReqVo);
    }

    /**
     * 文档分类-新增分类
     *
     * @param category 文档分类
     * @return 是否有错
     */
    @ApiOperation("文档分类-新增分类")
    @PostMapping("/insert")
    @SysLog(value = "文档分类-新增分类", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@RequestBody @Validated CoDocumentCategory category) {
        return coDocumentCategoryService.insert(category);
    }

    /**
     * 文档分类-获取分类信息
     *
     * @param categoryId 分类id
     * @return 分类信息
     */
    @ApiOperation("文档分类-获取分类信息")
    @GetMapping("/detail/{categoryId}")
    public BaseResult<CoDocumentCategoryPageVo> detail(@PathVariable("categoryId") Long categoryId) {
        return coDocumentCategoryService.detail(categoryId);
    }

    /**
     * 文档分类-编辑文档分类信息
     *
     * @param category 文档分类信息
     * @return 是否编辑成功
     */
    @ApiOperation("文档分类-编辑文档分类信息")
    @PostMapping("/edit")
    @SysLog(value = "文档分类-编辑文档分类信息", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@RequestBody @Validated({UpdateGroup.class}) CoDocumentCategory category) {
        return coDocumentCategoryService.edit(category);
    }

    /**
     * 文档分类-批量删除
     *
     * @param categoryIds 类目id集合
     * @return 是否正确
     */
    @ApiOperation("文档分类-批量删除分类信息")
    @PostMapping("/delete")
    @SysLog(value = "文档分类-批量删除分类信息", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> categoryIds) {
        return coDocumentCategoryService.delete(categoryIds);
    }

    /**
     * 文档分类-排序
     *
     * @param idList 文档分类排序
     * @return 是否正确
     */
    @ApiOperation("文档分类-排序")
    @PostMapping("/sort")
    @SysLog(value = "文档分类-排序", logType = LogEnumType.UPDATE)
    public BaseResult<Object> sort(@RequestBody @Validated List<CommonDataVo> idList) {
        return coDocumentCategoryService.sort(idList);
    }

    /**
     * 历史数据处理及初始化
     */
    @ApiOperation("文档分类-数据初始化")
    @GetMapping("init")
    @SysLog(value = "文档分类-数据初始化", logType = LogEnumType.UPDATE)
    public BaseResult<Object> init() {
        return coDocumentCategoryService.init();
    }

}
