package com.huake.erp.co.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoPublicDocCategory;
import com.huake.erp.co.service.CoPublicDocCategoryService;
import com.huake.erp.co.vo.req.CoPublicDocCategorySelVo;
import com.huake.erp.co.vo.resp.CoPublicDocCategoryDetailVo;
import com.huake.erp.co.vo.resp.CoPublicDocCategoryPageVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.system.vo.resp.DocCategoryAuthRespVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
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
 * 公共文档分类表(CoPublicDocCategory)表控制层
 *
 * @author kimi
 * @since 2023-11-21
 */
@RestController
@Api(tags = "公共文档分类管理")
@RequestMapping(ApiUrlConstant.CO + "/publicDocCategory")
public class CoPublicDocCategoryController {
    /**
     * 服务对象
     */
    @Resource
    private CoPublicDocCategoryService coPublicDocCategoryService;

    /**
     * 校验分类修改后子节点和下挂文档是否可见
     *
     * @param category 公共文档分类表
     */
    @PostMapping("/check")
    @ApiOperation(value = "校验分类修改后子节点和下挂文档是否可见")
    @SysLog(value = "校验分类修改后子节点和下挂文档是否可见", logType = LogEnumType.UPDATE)
    public BaseResult<Object> checkChildNode(@RequestBody @Valid CoPublicDocCategory category) {
        return coPublicDocCategoryService.checkChildNode(category);
    }

    /**
     * 查询分类真实权限
     */
    @PostMapping("/selectCategoryAuth")
    @ApiOperation(value = "查询分类真实权限")
    public BaseResult<DocCategoryAuthRespVo> selectCategoryAuth(@RequestBody List<Long> categoryIds) {
        return coPublicDocCategoryService.selectSpecificCategoryAuth(categoryIds);
    }

    /**
     * 创建人
     *
     * @return 创建人
     */
    @PostMapping("/creates")
    @ApiOperation(value = "创建人")
    public BaseResult<List<SysUserListVo>> creates() {
        return coPublicDocCategoryService.creates();
    }

    /**
     * 查询公共文档分类树形
     *
     * @return 查询结果
     */
    @PostMapping("/tree")
    @ApiOperation(value = "查询公共文档分类树形")
    public BaseResult<List<CoPublicDocCategory>> tree() {
        return coPublicDocCategoryService.tree();
    }

    /**
     * 分页查询
     *
     * @return 查询结果
     */
    @PostMapping("/page")
    @ApiOperation(value = "分页查询公共文档分类")
    public BaseResult<Page<CoPublicDocCategoryPageVo>> page(@RequestBody CoPublicDocCategorySelVo selVo) {
        return BaseResult.ofSuccess(coPublicDocCategoryService.page(selVo));
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("/detail/{id}")
    @ApiOperation(value = "查询公共文档分类表详情")
    public BaseResult<CoPublicDocCategoryDetailVo> getCategoryDetail(@PathVariable Long id) {
        return coPublicDocCategoryService.categoryDetail(id);
    }

    /**
     * 新增数据
     *
     * @return 新增结果
     */
    @PostMapping("/insert")
    @ApiOperation(value = "新增公共文档分类表")
    @SysLog(value = "新增公共文档分类表", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@Valid @RequestBody CoPublicDocCategory category) {
        return coPublicDocCategoryService.insert(category);
    }

    /**
     * 编辑数据
     *
     * @return 编辑结果
     */
    @PostMapping("/update")
    @ApiOperation(value = "修改公共文档分类表")
    @SysLog(value = "修改公共文档分类表", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@Validated({UpdateGroup.class}) @RequestBody CoPublicDocCategory category) {
        return coPublicDocCategoryService.update(category);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping("/delete")
    @ApiOperation(value = "删除公共文档分类表")
    @SysLog(value = "删除公共文档分类表", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return coPublicDocCategoryService.delete(idList);
    }

}

