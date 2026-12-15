package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysWarehouse;
import com.huake.erp.model.system.vo.req.SysWarehouseAddVo;
import com.huake.erp.model.system.vo.req.SysWarehouseEditVo;
import com.huake.erp.model.system.vo.req.SysWarehouseReqVo;
import com.huake.erp.model.system.vo.resp.SysWarehouseExternalVo;
import com.huake.erp.model.system.vo.resp.SysWarehousePageVo;
import com.huake.erp.system.service.SysWarehouseService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 仓库信息表(SysWarehouse)表控制层
 *
 * @author code-y
 * @version 1.0
 * @since 2022-11-23
 */
@Api(tags = "仓库信息管理")
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "warehouse")
public class SysWarehouseController {

    @Resource
    private SysWarehouseService sysWarehouseService;

    /**
     * 新增仓库
     *
     * @param sysWarehouseAddVo 新增参数对象
     * @return 是否成功
     */
    @ApiOperation(value = "新增仓库")
    @PostMapping("/insert")
    @SysLog(value = "新增仓库", logType = LogEnumType.INSERT)
    public BaseResult<SysWarehouse> insert(@Valid @RequestBody SysWarehouseAddVo sysWarehouseAddVo) {
        return sysWarehouseService.save(sysWarehouseAddVo);
    }

    @ApiOperation(value = "判断仓库是否可操作")
    @PostMapping("/isOperating")
    public BaseResult<Object> isOperating(@RequestParam("warehouseId") Long warehouseId) {
        return sysWarehouseService.isWarehouseOperating(warehouseId);
    }

    /**
     * 批量删除仓库
     *
     * @param idList 仓库id集合
     * @return 是否成功
     */
    @ApiOperation(value = "批量删除仓库")
    @PostMapping("/delete")
    @SysLog(value = "批量删除仓库", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return sysWarehouseService.deleteSysWarehouse(idList);
    }

    /**
     * 仓库是否存在可用产品
     *
     * @param warehouseId 仓库id
     * @return 是否存在可用产品
     */
    @ApiOperation(value = "仓库是否存在可用产品")
    @GetMapping("/available/product/{warhouseId}")
    public BaseResult<Boolean> availableProduct(@PathVariable("warhouseId") Long warehouseId) {
        return sysWarehouseService.availableProduct(warehouseId);
    }

    /**
     * 修改仓库信息
     *
     * @param id                 仓库id
     * @param sysWarehouseEditVo 修改参数对象
     * @return 修改完成后的仓库信息
     */
    @ApiOperation(value = "修改仓库信息")
    @PostMapping("/edit/{id}")
    @SysLog(value = "修改仓库信息", logType = LogEnumType.UPDATE)
    public BaseResult<SysWarehouse> update(@PathVariable("id") Long id, @RequestBody SysWarehouseEditVo sysWarehouseEditVo) {
        return sysWarehouseService.updateSysWarehouse(id, sysWarehouseEditVo);
    }

    /**
     * 查询当前组织
     *
     * @param sysWarehouseReqVo 查询参数
     * @return 仓库信息列表
     */
    @ApiOperation(value = "查询仓库信息列表")
    @PostMapping("/list")
    public BaseResult<Page<SysWarehousePageVo>> findAll(@RequestBody SysWarehouseReqVo sysWarehouseReqVo) {
        return sysWarehouseService.findAll(sysWarehouseReqVo);
    }

    /**
     * 查询当前组织下的所有仓库
     *
     * @return 仓库信息列表
     */
    @ApiOperation(value = "查询当前组织下的所有仓库")
    @GetMapping("/all")
    public BaseResult<List<SysWarehouse>> list() {
        return sysWarehouseService.getAll();
    }

    /**
     * 查询仓库信息列表
     *
     * @return 仓库信息列表
     */
    @ApiOperation(value = "查询仓库信息列表(仓位使用左侧列表使用)")
    @GetMapping("/external/all")
    public BaseResult<List<SysWarehouseExternalVo>> listAll() {
        return sysWarehouseService.listAll();
    }

    /**
     * 订单查询可以使用的仓库信息 (启用仓位管理：是  仓库状态：启用)
     *
     * @return 仓库信息列表
     */
    @ApiOperation(value = "订单查询可以使用的仓库信息")
    @GetMapping("/external/order/all")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "warehouseType", value = "仓库类型 1-标准 2-赠品 3-次品 4-直发仓库", dataTypeClass = Integer.class),
            @ApiImplicitParam(name = "excludingFactoryDirect", value = "不包含工厂直发 默认： 否  ture-是 false-否", dataTypeClass = Boolean.class)
    })
    public BaseResult<List<SysWarehouse>> externalOrderAll(
            @RequestParam(value = "warehouseType", required = false) Integer warehouseType,
            @RequestParam(value = "excludingFactoryDirect", required = false, defaultValue = "true") Boolean excludingFactoryDirect) {
        return sysWarehouseService.externalOrderAll(warehouseType, excludingFactoryDirect);
    }

    /**
     * 查询单条仓库信息
     *
     * @param warehouseId 仓库id
     * @return 仓库信息
     */
    @ApiOperation(value = "查询单条仓库信息")
    @GetMapping("/get/{warehouseId}")
    public BaseResult<SysWarehousePageVo> findById(@PathVariable("warehouseId") Long warehouseId) {
        return sysWarehouseService.findById(warehouseId);
    }

    /**
     * 批量操作仓库启用或禁用
     *
     * @param idList          主键集合
     * @param warehouseStatus 操作状态
     * @return 操作是否成功
     */
    @PostMapping(value = "enableOrDisable")
    @ApiOperation(value = "批量操作仓库启用或禁用")
    @SysLog(value = "批量操作仓库启用或禁用", logType = LogEnumType.UPDATE)
    public BaseResult<String> enableOrDisable(@RequestBody List<String> idList, @RequestParam("warehouseStatus") Integer warehouseStatus) {
        return sysWarehouseService.enableOrDisable(idList, warehouseStatus);
    }

    /**
     * 初始化历史仓库信息
     *
     * @return 初始化数据
     */
    @GetMapping("init")
    @ApiOperation(value = "初始化直发仓库数据")
    public BaseResult<Object> init() {
        return sysWarehouseService.init();
    }

}
