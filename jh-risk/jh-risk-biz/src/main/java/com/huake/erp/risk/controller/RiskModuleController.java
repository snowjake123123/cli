package com.huake.erp.risk.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.risk.model.entity.RiskModule;
import com.huake.erp.risk.model.vo.req.RiskModuleReqVo;
import com.huake.erp.risk.model.vo.resp.RiskModuleRespVo;
import com.huake.erp.risk.service.RiskModuleService;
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
 * 风控-受控模块管理控制层
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "risk/module")
@Api(tags = "数据泄露风控-受控模块管理")
public class RiskModuleController {

    @Resource
    private RiskModuleService riskModuleService;

    /**
     * 分页查询受控模块
     *
     * @param reqVo 筛选条件
     * @return 分页结果
     */
    @PostMapping("page")
    @ApiOperation(value = "分页查询受控模块", notes = "pageNum|pageSize|keyword|enabled")
    public BaseResult<Page<RiskModuleRespVo>> page(@RequestBody RiskModuleReqVo reqVo) {
        return riskModuleService.pageModule(reqVo);
    }

    /**
     * 受控模块列表（下拉、使用量矩阵列头）
     *
     * @param reqVo 筛选条件
     * @return 列表
     */
    @PostMapping("list")
    @ApiOperation(value = "受控模块列表", notes = "enabled|moduleIds")
    public BaseResult<List<RiskModuleRespVo>> list(@RequestBody RiskModuleReqVo reqVo) {
        return riskModuleService.listModule(reqVo);
    }

    /**
     * 查询受控模块详情
     *
     * @param moduleId 模块ID
     * @return 详情
     */
    @GetMapping("detail/{moduleId}")
    @ApiOperation(value = "查询受控模块详情", notes = "moduleId")
    public BaseResult<RiskModuleRespVo> detail(@PathVariable("moduleId") Long moduleId) {
        return riskModuleService.detail(moduleId);
    }

    /**
     * 新增受控模块
     *
     * @param module 模块信息
     * @return 影响行数
     */
    @PostMapping("insert")
    @ApiOperation(value = "新增受控模块", notes = "menuId|moduleName|defaultLimit|detailPaths")
    public BaseResult<Integer> insert(@Valid @RequestBody RiskModule module) {
        return riskModuleService.insert(module);
    }

    /**
     * 修改受控模块
     *
     * @param module 模块信息
     * @return 影响行数
     */
    @PostMapping("update")
    @ApiOperation(value = "修改受控模块", notes = "moduleId|menuId|moduleName|defaultLimit")
    public BaseResult<Integer> update(@Validated({UpdateGroup.class}) @RequestBody RiskModule module) {
        return riskModuleService.update(module);
    }

    /**
     * 批量删除受控模块
     *
     * @param idList 模块ID集合
     * @return 影响行数
     */
    @PostMapping("delete")
    @ApiOperation(value = "批量删除受控模块", notes = "idList")
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return riskModuleService.delete(idList);
    }

    /**
     * 启用/停用受控模块
     *
     * @param reqVo 启停参数
     * @return 影响行数
     */
    @PostMapping("enableOrDisable")
    @ApiOperation(value = "启用/停用受控模块", notes = "idList|status")
    public BaseResult<Integer> enableOrDisable(@Valid @RequestBody EnableOrDisableReqVo reqVo) {
        return riskModuleService.enableOrDisable(reqVo);
    }

}
