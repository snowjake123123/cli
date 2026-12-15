package com.huake.erp.pm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.service.BizOutsourcingDownstreamGenerateService;
import com.huake.erp.business.service.BizPurchaseDownstreamGenerateService;
import com.huake.erp.business.vo.req.BizOrderTransPlanEditVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.service.PmOutsourcingOrderFunnelService;
import com.huake.erp.pm.service.PmOutsourcingOrderGenerateService;
import com.huake.erp.pm.service.PmOutsourcingOrderProcessService;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.pm.vo.req.PmOutsourcingGenerateReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderCoordinatorReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderPageReqVo;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderUpsertVo;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderWarehouseReqVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOrderBaseRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOrderPageRespVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingWarehouseRespVo;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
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
 * 委外订单-基础信息 服务类
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@RestController
@Api(tags = "委外订单控制层")
@RequestMapping(ApiUrlConstant.PM + "outsourcing/order")
public class PmOutsourcingOrderController {

    @Resource
    private PmOutsourcingOrderService pmOutsourcingOrderService;
    @Resource
    private PmOutsourcingOrderProcessService pmOutsourcingOrderProcessService;
    @Resource
    private PmOutsourcingOrderFunnelService pmOutsourcingOrderFunnelService;
    @Resource
    private PmOutsourcingOrderGenerateService pmOutsourcingOrderGenerateService;
    @Resource
    private BizPurchaseDownstreamGenerateService purchaseDownstreamGenerateService;
    @Resource
    private BizOutsourcingDownstreamGenerateService outsourcingDownstreamGenerateService;

    @ApiOperation("委外订单-分页数据获取")
    @PostMapping("page")
    public BaseResult<Page<PmOutsourcingOrderPageRespVo>> page(@RequestBody PmOutsourcingOrderPageReqVo reqVo) {
        return pmOutsourcingOrderService.page(reqVo);
    }

    @ApiOperation("委外订单-新增")
    @PostMapping("add")
    @SysLog(value = "委外订单新增", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@RequestBody @Validated PmOutsourcingOrderUpsertVo reqVo) {
        return pmOutsourcingOrderService.insert(reqVo);
    }

    /**
     * 获取详情
     */
    @ApiOperation("委外订单-详情")
    @GetMapping("detail/{orderId}")
    public BaseResult<PmOutsourcingOrderBaseRespVo> detail(@PathVariable("orderId") Long orderId) {
        return pmOutsourcingOrderService.detail(orderId);
    }

    /**
     * 修改
     */
    @ApiOperation("委外订单-修改")
    @PostMapping("edit")
    @SysLog(value = "委外订单-修改", logType = LogEnumType.UPDATE)
    public BaseResult<PmOutsourcingOrderBaseRespVo> edit(@RequestBody @Validated PmOutsourcingOrderUpsertVo reqVo) {
        return pmOutsourcingOrderService.edit(reqVo);
    }

    /**
     * 删除
     */
    @ApiOperation("委外订单-删除")
    @PostMapping("del")
    @SysLog(value = "委外订单-删除", logType = LogEnumType.DEL)
    public BaseResult<Boolean> del(@RequestBody List<Long> orderIds) {
        return pmOutsourcingOrderService.del(orderIds);
    }

    /**
     * 提交
     */
    @ApiOperation("委外订单-提交")
    @PostMapping("submit")
    @SysLog(value = "委外订单-提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@RequestBody PmOutsourcingOrderUpsertVo reqVo) {
        return pmOutsourcingOrderProcessService.submit(reqVo);
    }


    /**
     * 取消提交
     */
    @ApiOperation("委外订单-取消提交")
    @PostMapping("/cancel/{orderId}")
    @SysLog(value = "委外订单-取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@PathVariable Long orderId) {
        return pmOutsourcingOrderProcessService.cancel(orderId);
    }

    /**
     * 委外订单 根据订单id运输方案信息
     *
     * @param orderId 主键id
     * @return 运输方案
     */
    @ApiOperation("委外订单-根据id获取运输方案信息")
    @GetMapping("/detail/trans/plan/{orderId}")
    public BaseResult<List<BizOrderTransPlanCard>> getTransPlanById(@PathVariable("orderId") Long orderId) {
        return pmOutsourcingOrderService.getTransPlanById(orderId);
    }

    /**
     * 委外订单 - 委外订单运输信息更新
     *
     * @param transPlanEditVo 委外订单运输方案
     * @return 是否更新成功
     */
    @ApiOperation("委外订单-修改运输方案信息")
    @PostMapping("/edit/trans/plan")
    public BaseResult<Object> editTransPlan(@RequestBody @Validated BizOrderTransPlanEditVo transPlanEditVo) {
        return pmOutsourcingOrderService.editTransPlan(transPlanEditVo);
    }

    /**
     * 变更协作人
     */
    @ApiOperation("委外订单-变更协作人")
    @PostMapping("/update/coordinator")
    @SysLog(value = "委外订单-变更协作人", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody PmOutsourcingOrderCoordinatorReqVo reqVo) {
        return pmOutsourcingOrderService.updateBatchCoordinator(reqVo);
    }

    /**
     * 查看产品仓库仓位信息
     *
     * <p>返参为"外层产品信息 + SKU 页签"结构（对齐拣配包装 allocation/detail），
     * 每页签 `allocationItems` 承载该 SKU 的明细行。</p>
     *
     * @param reqVo 查询条件（委外订单 ID + 物料行 ID）
     * @return 仓库仓位信息
     */
    @ApiOperation("查看产品仓库仓位信息")
    @PostMapping("warehouse")
    public BaseResult<PmOutsourcingWarehouseRespVo> queryPdInfoFromPosition(
            @Validated @RequestBody PmOutsourcingOrderWarehouseReqVo reqVo) {
        return pmOutsourcingOrderService.queryPdInfoFromPosition(reqVo.getOrderId(), reqVo.getMaterialId());
    }

    /*
      制单人漏斗筛选
     */
    @ApiOperation("制单人漏斗筛选")
    @PostMapping("/funnel/prepared")
    public BaseResult<List<SysUser>> funnelPrepared(@RequestBody PmOutsourcingOrderPageReqVo reqVo) {
        return pmOutsourcingOrderFunnelService.funnelPrepared(reqVo);
    }

    /**
     * 协作人漏斗筛选
     */
    @ApiOperation("协作人漏斗筛选")
    @PostMapping("/funnel/coordinator")
    public BaseResult<List<SysUser>> funnelCoordinator(@RequestBody PmOutsourcingOrderPageReqVo reqVo) {
        return pmOutsourcingOrderFunnelService.funnelCoordinator(reqVo);
    }

    /**
     * 委外部门漏斗筛选
     */
    @ApiOperation("委外部门漏斗筛选")
    @PostMapping("/funnel/outsourcing/department")
    public BaseResult<List<SysDept>> funnelOutsourcingDepartment(@RequestBody PmOutsourcingOrderPageReqVo reqVo) {
        return pmOutsourcingOrderFunnelService.funnelOutsourcingDepartment(reqVo);
    }

    /**
     * 委外单位漏斗筛选
     */
    @ApiOperation("委外单位漏斗筛选")
    @PostMapping("/funnel/outsourcing/supplier")
    public BaseResult<List<BpSupplierArchivesBase>> funnelOutsourcingSupplier(@RequestBody PmOutsourcingOrderPageReqVo reqVo) {
        return pmOutsourcingOrderFunnelService.funnelOutsourcingSupplier(reqVo);
    }

    /**
     * 源单类型
     */
    @ApiOperation("源单类型")
    @GetMapping("/funnel/source/type")
    public BaseResult<List<DownListVo>> funnelSourceType(@RequestBody PmOutsourcingOrderPageReqVo reqVo) {
        return pmOutsourcingOrderFunnelService.funnelSourceType(reqVo);
    }

    @ApiOperation("委外订单-源制单人漏斗筛选")
    @PostMapping("/funnel/source/prepared")
    public BaseResult<List<SysUser>> funnelSourcePrepared(@RequestBody PmOutsourcingOrderPageReqVo reqVo) {
        return pmOutsourcingOrderFunnelService.funnelSourcePrepared(reqVo);
    }

    @ApiOperation("委外订单-创建人漏斗筛选")
    @PostMapping("/funnel/creator")
    public BaseResult<List<SysUser>> funnelCreator(@RequestBody PmOutsourcingOrderPageReqVo reqVo) {
        return pmOutsourcingOrderFunnelService.funnelCreator(reqVo);
    }

    /**
     * 选单
     *
     * @return 选单列表
     */
    @PostMapping("/order")
    @ApiOperation("选单")
    public BaseResult<Page<PmOutsourcingOrder>> order(@RequestBody PageVO pageVO) {
        return pmOutsourcingOrderService.selectOrder(pageVO);
    }


    @ApiOperation(value = "委外订单-是否满足生成委外发料单")
    @PostMapping("/generate/issue")
    public BaseResult<PmOutsourcingOrderBaseRespVo> generateIssue(@RequestBody PmOutsourcingGenerateReqVo reqVo) {
        return pmOutsourcingOrderGenerateService.generateIssue(reqVo);
    }

    @ApiOperation(value = "委外订单-是否满足生成退料入库单")
    @PostMapping("/generate/return/{orderId}")
    public BaseResult<Object> generateReturn(@PathVariable("orderId") Long orderId) {
        return pmOutsourcingOrderGenerateService.checkGenerateReturn(orderId);
    }

    @ApiOperation(value = "委外订单是否可以生成采购订单")
    @PostMapping("/check/generate/purchase/{orderId}")
    public BaseResult<Boolean> checkGeneratePurchase(@PathVariable("orderId") Long orderId) {
        return purchaseDownstreamGenerateService.checkFromOutsourcing(orderId);
    }

    @ApiOperation(value = "委外订单是否可以生成委外订单")
    @PostMapping("/check/generate/outsourcing/{orderId}")
    public BaseResult<Boolean> checkGenerateOutsourcing(@PathVariable("orderId") Long orderId) {
        return outsourcingDownstreamGenerateService.checkFromOutsourcing(orderId);
    }

    @ApiOperation(value = "委外订单生成采购订单")
    @PostMapping("/generate/purchase/{orderId}")
    @SysLog(value = "委外订单生成采购订单", logType = LogEnumType.INSERT)
    public BaseResult<List<Long>> generatePurchase(@PathVariable("orderId") Long orderId) {
        return purchaseDownstreamGenerateService.generateFromOutsourcing(orderId);
    }

    @ApiOperation(value = "委外订单生成委外订单")
    @PostMapping("/generate/outsourcing/{orderId}")
    @SysLog(value = "委外订单生成委外订单", logType = LogEnumType.INSERT)
    public BaseResult<List<Long>> generateOutsourcing(@PathVariable("orderId") Long orderId) {
        return outsourcingDownstreamGenerateService.generateFromOutsourcing(orderId);
    }

}
