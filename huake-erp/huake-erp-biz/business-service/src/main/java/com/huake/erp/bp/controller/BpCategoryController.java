package com.huake.erp.bp.controller;

import com.huake.erp.bp.entity.BpCategory;
import com.huake.erp.bp.service.BpCategoryService;
import com.huake.erp.bp.vo.req.BpCategoryVo;
import com.huake.erp.bp.vo.resp.BpCategoryRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.vo.req.CommonPartnerTreeSortVo;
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
 * 业务伙伴分类信息控制层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-12
 */
@Api(tags = "业务伙伴分类信息控制层")
@RestController
@RequestMapping(ApiUrlConstant.BP + "category")
public class BpCategoryController {

    @Resource
    private BpCategoryService bpCategoryService;

    /**
     * 新增 供货商/承运商/服务商 分类信息
     *
     * @param bpCategoryVo 业务伙伴分类实体
     * @return 是否成功
     */
    @ApiOperation("新增 供货商/承运商/服务商 分类信息")
    @PostMapping("/insert")
    @SysLog(value = "新增 供货商/承运商/服务商 分类信息", logType = LogEnumType.INSERT)
    public BaseResult<String> insert(@Validated @RequestBody BpCategoryVo bpCategoryVo) {
        return bpCategoryService.save(bpCategoryVo);
    }

    /**
     * 批量删除 供货商/承运商/服务商 分类信息（逻辑删除）
     *
     * @param ids 供货商/承运商/服务商 id集合
     * @return 是否成功
     */
    @ApiOperation("批量删除 供货商/承运商/服务商 分类信息（逻辑删除）")
    @PostMapping("/delete")
    @SysLog(value = "批量删除 供货商/承运商/服务商 分类信息（逻辑删除）", logType = LogEnumType.DEL)
    public BaseResult<String> delete(@RequestBody List<Long> ids) {
        return bpCategoryService.remove(ids);
    }

    /**
     * 修改 供货商/承运商/服务商 分类信息
     *
     * @param id           供货商/承运商/服务商 分类id
     * @param bpCategoryVo 修改参数对象
     * @return 是否成功
     */
    @ApiOperation("修改 供货商/承运商/服务商 分类信息")
    @PostMapping("/edit/{id}")
    @SysLog(value = "修改 供货商/承运商/服务商 分类信息", logType = LogEnumType.UPDATE)
    public BaseResult<String> update(@PathVariable("id") Long id,
                                     @RequestBody BpCategoryVo bpCategoryVo) {
        return bpCategoryService.edit(id, bpCategoryVo);
    }

    /**
     * 查询 供货商/承运商/服务商 分类信息
     *
     * @param bpCategoryVo 查询参数实体类
     * @return 供货商/承运商/服务商 分类信息
     */
    @ApiOperation("查询 供货商/承运商/服务商 分类信息")
    @PostMapping("/all")
    public BaseResult<List<BpCategory>> findAll(@RequestBody BpCategoryVo bpCategoryVo) {
        return bpCategoryService.findAll(bpCategoryVo);
    }

    /**
     * 查询单个 供货商/承运商/服务商 父类目下的所有子类目
     *
     * @param id 供货商分类id
     * @return 子类目集合
     */
    @ApiOperation("查询单个 供货商/承运商/服务商 父类目下的所有子类目")
    @GetMapping("/list/{id}")
    public BaseResult<List<BpCategory>> findList(@PathVariable("id") Long id,
                                                 @RequestParam("objType") Integer objType) {
        return bpCategoryService.findList(id, objType);
    }

    /**
     * 根据id查询分类信息
     *
     * @param id 分类信息id
     * @return 分类信息
     */
    @ApiOperation("根据id查询分类信息")
    @GetMapping("/get/{id}")
    public BaseResult<BpCategoryRespVo> findById(@PathVariable("id") Long id) {
        return bpCategoryService.getById(id);
    }

    /**
     * 业务伙伴排序
     *
     * @param partnerTreeSort 业务伙伴排序数据
     * @return 是否正确
     */
    @ApiOperation("业务伙伴排序")
    @PostMapping("/sort")
    public BaseResult<Object> sort(@RequestBody @Validated CommonPartnerTreeSortVo partnerTreeSort) {
        return bpCategoryService.sort(partnerTreeSort);
    }
}
