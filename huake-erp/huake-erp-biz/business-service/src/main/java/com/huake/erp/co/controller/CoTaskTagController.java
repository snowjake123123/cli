package com.huake.erp.co.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoTaskTag;
import com.huake.erp.co.service.CoTaskTagService;
import com.huake.erp.co.vo.req.task.CoTaskTagSearchVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.base.vo.KeywordVo;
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
 * 任务标签管理表控制层
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@RestController
@RequestMapping(ApiUrlConstant.CO + "task/tag")
@Api(tags = "任务标签管理")
public class CoTaskTagController {

    @Resource
    private CoTaskTagService coTaskTagService;


    /**
     * 查询标签列表
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "getList")
    @ApiOperation(value = "查询标签列表")
    public BaseResult<List<CoTaskTag>> getList(@RequestBody KeywordVo searchVo) {
        return BaseResult.ofSuccess(coTaskTagService.getList(searchVo));
    }


    /**
     * 查询标签分页列表
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "getPage")
    @ApiOperation(value = "查询标签分页列表")
    public BaseResult<Page<CoTaskTag>> getPage(@RequestBody CoTaskTagSearchVo searchVo) {
        return BaseResult.ofSuccess(coTaskTagService.getPage(searchVo));
    }


    /**
     * 标签排序
     *
     * @param sortVo 筛选条件
     * @return 查询结果
     */
    @PostMapping(value = "sort")
    @ApiOperation(value = "标签排序")
    public BaseResult<Boolean> sort(@RequestBody List<CoTaskTag> sortVo) {
        return BaseResult.ofSuccess(coTaskTagService.sort(sortVo));
    }


    /**
     * 查询标签详情
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询标签详情")
    public BaseResult<CoTaskTag> queryById(@PathVariable("id") Long id) {
        return coTaskTagService.queryById(id);
    }

    /**
     * 新增标签
     *
     * @param coTaskTag 实体
     * @return 新增结果
     */
    @PostMapping(value = "add")
    @ApiOperation(value = "新增标签")
    @SysLog(value = "新增标签", logType = LogEnumType.INSERT)
    public BaseResult<CoTaskTag> add(@Validated @RequestBody CoTaskTag coTaskTag) {
        return coTaskTagService.insert(coTaskTag);
    }

    /**
     * 编辑标签
     *
     * @param coTaskTag 实体
     * @return 编辑结果
     */
    @PostMapping(value = "edit")
    @ApiOperation(value = "编辑标签")
    @SysLog(value = "编辑标签", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> edit(@Validated({UpdateGroup.class}) @RequestBody CoTaskTag coTaskTag) {
        return coTaskTagService.edit(coTaskTag);
    }

    /**
     * 删除标签
     *
     * @param ids 主键
     * @return 删除是否成功
     */
    @PostMapping(value = "delete")
    @ApiOperation(value = "删除标签")
    @SysLog(value = "删除标签", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteByIds(@RequestBody List<Long> ids) {
        return coTaskTagService.deleteByIds(ids);
    }

    /**
     * 标签启用|停用
     *
     * @param reqVo 启用禁用参数
     * @return int
     */
    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "标签|启用或禁用", notes = "EnableOrDisableReqVo")
    @SysLog(value = "标签|启用或禁用", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return coTaskTagService.enableOrDisable(reqVo);
    }


}


