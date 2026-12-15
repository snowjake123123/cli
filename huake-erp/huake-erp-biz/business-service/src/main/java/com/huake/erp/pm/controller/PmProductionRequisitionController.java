package com.huake.erp.pm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.pm.service.PmProductionRequisitionFunnelService;
import com.huake.erp.pm.service.PmProductionRequisitionProcessService;
import com.huake.erp.pm.service.PmProductionRequisitionService;
import com.huake.erp.pm.vo.req.PmProductionRequisitionCoordinatorReqVo;
import com.huake.erp.pm.vo.req.PmProductionRequisitionLastVo;
import com.huake.erp.pm.vo.req.PmProductionRequisitionReqVo;
import com.huake.erp.pm.vo.req.PmProductionRequisitionWarehouseReqVo;
import com.huake.erp.pm.vo.req.PmRequisitionUpsertReqVo;
import com.huake.erp.pm.vo.resp.PMProductionRequisitionDetailRespVo;
import com.huake.erp.pm.vo.resp.PmProductionRequisitionPageRespVo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryWarehouseRespVo;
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
 * 生产领料单基础信息表 服务类
 *
 * @author heyangyang
 * @since 2025-07-21
 */
@RestController
@Api(tags = "生产领料单管理")
@RequestMapping(ApiUrlConstant.PM + "requisition")
public class PmProductionRequisitionController {

    @Resource
    private PmProductionRequisitionService pmProductionRequisitionService;
    @Resource
    private PmProductionRequisitionFunnelService pmProductionRequisitionFunnelService;
    @Resource
    private PmProductionRequisitionProcessService pmProductionRequisitionProcessService;

    @ApiOperation("分页查询生产领料单列表")
    @PostMapping("/page")
    public BaseResult<Page<PmProductionRequisitionPageRespVo>> page(@RequestBody PmProductionRequisitionReqVo reqVo) {
        return pmProductionRequisitionService.page(reqVo);
    }

    @ApiOperation("新增生产领料单详情")
    @PostMapping("/insert")
    @SysLog(value = "新增生产领料单详情", logType = LogEnumType.INSERT)
    public BaseResult<Integer> insert(@Validated @RequestBody PmRequisitionUpsertReqVo reqVo) {
        return pmProductionRequisitionService.insert(reqVo);
    }

    @ApiOperation("查询领料单详情")
    @PostMapping("/detail/{requisitionId}")
    public BaseResult<PMProductionRequisitionDetailRespVo> detail(@PathVariable("requisitionId") Long requisitionId) {
        return pmProductionRequisitionService.detail(requisitionId);
    }

    @ApiOperation("修改生产领料单详情")
    @PostMapping("/edit")
    @SysLog(value = "修改生产领料单详情", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> edit(@Validated({UpdateGroup.class}) @RequestBody PmRequisitionUpsertReqVo reqVo) {
        return pmProductionRequisitionService.edit(reqVo);
    }

    @ApiOperation("删除生产领料单")
    @PostMapping("/delete")
    @SysLog(value = "删除生产领料单", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return pmProductionRequisitionService.delete(ids);
    }


    @ApiOperation("提交生产领料单")
    @PostMapping("/submit")
    @SysLog(value = "提交生产领料单", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> submit(@Validated @RequestBody PmRequisitionUpsertReqVo reqVo) {
        return pmProductionRequisitionProcessService.submit(reqVo);
    }

    @ApiOperation("取消生产领料单")
    @PostMapping("/cancel/{requisitionId}")
    @SysLog(value = "取消生产领料单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("requisitionId") Long requisitionId) {
        return pmProductionRequisitionProcessService.cancelSubmit(requisitionId);
    }

    @ApiOperation("生产领料单协作人调整")
    @PostMapping("/update/coordinator")
    @SysLog(value = "生产领料单协作人调整", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody PmProductionRequisitionCoordinatorReqVo reqVo) {
        return pmProductionRequisitionService.updateBatchCoordinator(reqVo);
    }

    /**
     * 查看产品仓库仓位信息
     *
     * <p>返参为"外层产品信息 + SKU 页签"结构（对齐拣配包装 allocation/detail），
     * 每页签 `allocationItems` 承载该 SKU 的明细行。</p>
     *
     * @param reqVo 查询条件（领料单 ID + 物料行 ID）
     * @return 仓库仓位信息
     */
    @ApiOperation("查看产品仓库仓位信息")
    @PostMapping("warehouse")
    public BaseResult<WmsAllocatedInventoryWarehouseRespVo> queryPdInfoFromPosition(
            @Validated @RequestBody PmProductionRequisitionWarehouseReqVo reqVo) {
        return pmProductionRequisitionService.queryPdInfoFromPosition(reqVo.getRequisitionId(), reqVo.getMaterialId());
    }

    @ApiOperation("制单人漏斗筛选")
    @PostMapping("/funnel/prepared")
    public BaseResult<List<SysUser>> funnelPrepared(@RequestBody PmProductionRequisitionReqVo reqVo) {
        return pmProductionRequisitionFunnelService.funnelPrepared(reqVo);
    }

    @ApiOperation("生产员漏斗筛选")
    @PostMapping("/funnel/source/prepared")
    public BaseResult<List<SysUser>> funnelSourcePrepared(@RequestBody PmProductionRequisitionReqVo reqVo) {
        return pmProductionRequisitionFunnelService.funnelSourcePrepared(reqVo);
    }

    @ApiOperation("领料部门漏斗筛选")
    @PostMapping("/funnel/picker/department")
    public BaseResult<List<SysDept>> funnelPickerByDepartment(@RequestBody PmProductionRequisitionReqVo reqVo) {
        return pmProductionRequisitionFunnelService.funnelPickerDept(reqVo);
    }

    @ApiOperation("领料员漏斗筛选")
    @PostMapping("/funnel/picker")
    public BaseResult<List<SysUser>> funnelPicker(@RequestBody PmProductionRequisitionReqVo reqVo) {
        return pmProductionRequisitionFunnelService.funnelPicker(reqVo);
    }

    @ApiOperation("协作人漏斗")
    @PostMapping("/funnel/cooperation")
    public BaseResult<List<SysUser>> funnelCooperation(@RequestBody PmProductionRequisitionReqVo reqVo) {
        return pmProductionRequisitionFunnelService.funnelCooperation(reqVo);
    }

    @ApiOperation("创建人漏斗筛选")
    @PostMapping("/funnel/creator")
    public BaseResult<List<SysUser>> funnelCreator(@RequestBody PmProductionRequisitionReqVo reqVo) {
        return pmProductionRequisitionFunnelService.funnelCreator(reqVo);
    }

    @ApiOperation(value = "查询最后一次领料人和领料部门")
    @GetMapping("/last/{orderId}")
    public BaseResult<PmProductionRequisitionLastVo> getLastRequisition(@PathVariable("orderId") Long orderId) {
        return BaseResult.ofSuccess(pmProductionRequisitionService.getLastRequisition(orderId));
    }
}
