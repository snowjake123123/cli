package com.huake.erp.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.model.system.vo.req.SysWarehousePositionPageSelVo;
import com.huake.erp.model.system.vo.req.SysWarehousePositionUpsertBatchVo;
import com.huake.erp.model.system.vo.resp.SysWarehousePositionHierarchyVo;
import com.huake.erp.model.system.vo.resp.SysWarehousePositionOrderHierarchyVo;
import com.huake.erp.model.system.vo.resp.SysWarehousePositionPageVo;
import com.huake.erp.system.service.SysWarehousePositionService;
import com.huake.erp.system.service.WmsWarehousePositionSyncService;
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
 * 仓位控制器
 *
 * @author heyangyang
 * @since 2022-11-24
 */
@RestController
@RequestMapping(ApiUrlConstant.SYSTEM + "warehouse/position")
@Api(tags = "仓位管理")
public class SysWarehousePositionController {

    @Resource
    private SysWarehousePositionService sysWarehousePositionService;

    @Resource
    private WmsWarehousePositionSyncService wmsWarehousePositionSyncService;

    /**
     * 分页查询仓位信息
     *
     * @param sysWarehousePositionSel 搜索条件
     * @return 分页的仓位数据
     */
    @PostMapping("/page")
    @ApiOperation(value = "仓位分页列表数据")
    public BaseResult<Page<SysWarehousePositionPageVo>> page(
            @RequestBody SysWarehousePositionPageSelVo sysWarehousePositionSel) {
        return sysWarehousePositionService.pageWarehousePosition(sysWarehousePositionSel);
    }

    /**
     * 根据仓库货架id获取仓位信息
     *
     * @param id 仓库货架id
     * @return 仓位信息
     */
    @GetMapping("/shelf/{id}")
    @ApiOperation(value = "根据货架id获取仓位信息")
    public BaseResult<List<SysWarehousePositionHierarchyVo>> getSysWarehousePositionByShelfId(
            @PathVariable("id") Long id) {
        return sysWarehousePositionService.getSysWarehousePositionByShelfId(id);
    }

    /**
     * 根据仓库货架id获取启用的仓位信息
     *
     * @param id 仓库货架id
     * @return 仓位信息
     */
    @GetMapping("/enable/shelf/{id}")
    @ApiOperation(value = "根据仓库货架id获取启用的仓位信息")
    public BaseResult<List<SysWarehousePositionOrderHierarchyVo>> getEnableSysWarehousePositionByShelfId(
            @PathVariable("id") Long id) {
        return sysWarehousePositionService.getEnableSysWarehousePositionByShelfId(id);
    }

    /**
     * 批量新增仓位信息
     *
     * @param warehousePositionUpsertBatchVo 批量新增仓位参数
     * @return 仓位信息
     */
    @PostMapping("/batch/insert")
    @ApiOperation(value = "批量新增仓位信息")
    @SysLog(value = "批量新增仓位信息", logType = LogEnumType.INSERT)
    public BaseResult<List<SysWarehousePositionHierarchyVo>> batchInsert(
            @RequestBody @Validated SysWarehousePositionUpsertBatchVo warehousePositionUpsertBatchVo) {
        return sysWarehousePositionService.batchInsert(warehousePositionUpsertBatchVo);
    }

    /**
     * 根据id获取仓位信息
     *
     * @param id 主键id
     * @return 仓位信息数据
     */
    @GetMapping("/detail/{id}")
    @ApiOperation(value = "根据id获取仓位信息")
    public BaseResult<SysWarehousePositionPageVo> getSysWarehousePositionById(@PathVariable Long id) {
        return sysWarehousePositionService.getSysWarehousePositionById(id);
    }

    /**
     * 仓位的启用/禁用
     *
     * @param enableOrDisableReqVo 需要更改状态的仓位数据
     * @return 更改仓位状态的数量
     */
    @PostMapping("/available/status")
    @ApiOperation(value = "更改仓位启用/availableStatus")
    @SysLog(value = "更改仓位启用/停用状态", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> availableStatus(@Validated @RequestBody EnableOrDisableReqVo enableOrDisableReqVo) {
        return sysWarehousePositionService.availableStatus(enableOrDisableReqVo);
    }

    /**
     * 一次性同步全组织历史仓库和仓位快照到 WMS。
     *
     * @return 已提交到 WMS 的仓位明细数量
     */
    @PostMapping("/temporary/sync-history")
    @ApiOperation(value = "一次性同步全组织历史仓库仓位到 WMS")
    @SysLog(value = "一次性同步全组织历史仓库仓位到 WMS", logType = LogEnumType.UPSERT)
    public BaseResult<Integer> syncHistory() {
        return BaseResult.ofSuccess(wmsWarehousePositionSyncService.syncHistory());
    }
}
