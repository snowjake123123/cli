package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.vo.req.ContractCategoryReqVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.ContractCategoryTreeSortVo;
import com.huake.erp.model.system.vo.req.SysContractOperationReqVo;
import com.huake.erp.model.system.vo.resp.ContractCategoryRespVo;
import com.huake.erp.system.service.SysContractCategoryService;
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
 * 合同分类控制器
 *
 * @author xiaokang
 * @since 2026-05-14
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "contract/category")
@Api(value = "SysContractCategoryController", tags = "合同分类管理")
public class SysContractCategoryController {

    @Resource
    private SysContractCategoryService sysContractCategoryService;

    /**
     * 启用可维护分类。
     */
    @PostMapping("/enable")
    @ApiOperation("启用合同分类")
    @SysLog(value = "启用合同分类", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> enable(@Validated @RequestBody SysContractOperationReqVo reqVo) {
        return sysContractCategoryService.setEnabled(reqVo.getIdList(), true);
    }

    /**
     * 停用不影响历史合同展示。
     */
    @PostMapping("/disable")
    @ApiOperation("停用合同分类")
    @SysLog(value = "停用合同分类", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> disable(@Validated @RequestBody SysContractOperationReqVo reqVo) {
        return sysContractCategoryService.setEnabled(reqVo.getIdList(), false);
    }

    @GetMapping("/tree")
    @ApiOperation("查询分类树状列表")
    public BaseResult<List<ContractCategoryRespVo>> getCategoryTree(@RequestParam("contractType") Integer contractType, @RequestParam("settingUp") Integer settingUp) {
        return sysContractCategoryService.getCategoryTree(contractType, settingUp);
    }

    @PostMapping("/page")
    @ApiOperation("查询分类分页列表")
    public BaseResult<Page<ContractCategoryRespVo>> getCategoryPage(@RequestBody ContractCategoryReqVo reqVo) {
        return sysContractCategoryService.getCategoryPage(reqVo);
    }

    @GetMapping("/detail/{id}")
    @ApiOperation("查询分类详情")
    public BaseResult<ContractCategoryRespVo> getCategoryDetail(@PathVariable Long id) {
        return sysContractCategoryService.getCategoryDetail(id);
    }

    @PostMapping("/add")
    @ApiOperation("新增分类")
    @SysLog(value = "新增分类", logType = LogEnumType.INSERT)
    public BaseResult<Integer> addCategory(@Validated @RequestBody ContractCategoryReqVo reqVo) {
        return sysContractCategoryService.addCategory(reqVo);
    }

    @PostMapping("/update")
    @ApiOperation("更新分类")
    @SysLog(value = "更新分类", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> updateCategory(@Validated @RequestBody ContractCategoryReqVo reqVo) {
        return sysContractCategoryService.updateCategory(reqVo);
    }

    @PostMapping("/delete")
    @ApiOperation("删除分类")
    @SysLog(value = "删除分类", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteCategory(@RequestBody List<Long> idList) {
        return sysContractCategoryService.deleteCategory(idList);
    }

    @PostMapping("/delete/check")
    @ApiOperation("检查删除分类是否可以删除")
    @SysLog(value = "检查删除分类是否可以删除", logType = LogEnumType.DEL)
    public BaseResult<Integer> deleteCategoryCheck(@RequestBody List<Long> idList) {
        return sysContractCategoryService.deleteCategoryCheck(idList);
    }

    @PostMapping("/sort")
    @ApiOperation("合同分类排序")
    public BaseResult<Object> sort(@RequestBody @Validated ContractCategoryTreeSortVo treeSort) {
        return sysContractCategoryService.sort(treeSort);
    }
}
