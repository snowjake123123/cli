package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.service.WmsReturnOutboundDeliveryService;
import com.huake.erp.wms.vo.req.WmsReturnOutboundCoordinatorReqVo;
import com.huake.erp.wms.vo.req.WmsReturnOutboundDeliveryPageVo;
import com.huake.erp.wms.vo.req.WmsReturnOutboundPdInfoReqVo;
import com.huake.erp.wms.vo.resp.WmsAllocatedInventoryWarehouseRespVo;
import com.huake.erp.wms.vo.resp.WmsReturnOutboundDeliveryPageRespVo;
import com.huake.erp.wms.vo.resp.WmsReturnOutboundDeliveryVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping(ApiUrlConstant.WMS + "return/outbound")
@Api(tags = "退货出库单-基础信息管理")
public class WmsReturnOutboundDeliveryController {

    @Resource
    private WmsReturnOutboundDeliveryService returnOutboundDeliveryService;

    /**
     * 查询退货出库产品已分配的仓库、仓位和批次明细。
     *
     * <p>弹窗结构为"顶部产品信息 + SKU 页签明细"（对齐拣配包装 allocation/detail）：
     * 返参单对象承载顶部字段（产品编码、产品名称、供货商名称、订单数量、退货总数量
     * 与分配合计），`skuTabs` 承载 SKU 页签，每页签 `allocationItems` 为明细行；
     * 退货出库产品行为 SKU 级，页签仅含当前行一个 SKU。</p>
     *
     * @param reqVo 查询请求，包含退货出库单 ID 和退货出库产品行 ID
     * @return SKU 分配仓库仓位批次明细
     */
    @ApiOperation("查看产品仓库仓位信息")
    @PostMapping("pdInfo")
    public BaseResult<WmsAllocatedInventoryWarehouseRespVo> queryPdInfoFromPosition(
            @RequestBody WmsReturnOutboundPdInfoReqVo reqVo) {
        return returnOutboundDeliveryService.queryPdInfoFromPosition(reqVo.getBillId(), reqVo.getOutboundProductId());
    }

    /**
     * 编辑出库单
     *
     * @param billId 出库单id
     * @param editVo 出库单编辑VO
     * @return 查询结果
     */
    @PostMapping("update/{billId}")
    @ApiOperation(value = "编辑退货出库单")
    @SysLog(value = "编辑退货出库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateOutboundDelivery(@PathVariable("billId") Long billId,
                                                     @RequestBody WmsReturnOutboundDeliveryVo editVo) {
        return returnOutboundDeliveryService.updateOutboundDelivery(billId, editVo);
    }

    /**
     * 出库单提交审核
     *
     * @param billId 出库单id
     * @param editVo 出库单编辑VO
     * @return 编辑结果
     */
    @PostMapping(value = "submit/{billId}")
    @ApiOperation(value = "出库单提交审核")
    @SysLog(value = "出库单提交审核", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@PathVariable("billId") Long billId, @RequestBody WmsReturnOutboundDeliveryVo editVo) {
        return returnOutboundDeliveryService.submit(billId, editVo);
    }


    /**
     * 出库单取消提交(只能单个取消)
     *
     * @param billId 出库单id
     * @return 取消提交结果
     */
    @ApiOperation("出库单取消提交")
    @PostMapping("/cancel/submit/{billId}")
    @SysLog(value = "出库单取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("billId") Long billId) {
        return returnOutboundDeliveryService.cancelSubmit(billId);
    }

    /**
     * 查询出库单详情
     *
     * @param billId 出库单id
     * @return 单条数据
     */
    @GetMapping("detail/{billId}")
    @ApiOperation(value = "查询出库单详情")
    public BaseResult<WmsReturnOutboundDeliveryVo> getOutboundDetail(@PathVariable("billId") Long billId) {
        return returnOutboundDeliveryService.getOutboundDetail(billId);
    }

    @PostMapping("pageNoPermission")
    @ApiOperation(value = "出库单无权限分页列表查询")
    public BaseResult<Page<WmsReturnOutboundDeliveryPageRespVo>> getPageNoPermission(@RequestBody WmsReturnOutboundDeliveryPageVo reqVo) {
        return returnOutboundDeliveryService.getPageNoPermission(reqVo);
    }

    /**
     * 出库单分页列表查询
     *
     * @param reqVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "出库单分页列表查询")
    public BaseResult<Page<WmsReturnOutboundDeliveryPageRespVo>> getPage(@RequestBody WmsReturnOutboundDeliveryPageVo reqVo) {
        return returnOutboundDeliveryService.getOutboundPage(reqVo);
    }

    @ApiOperation("业务类型漏斗筛选")
    @PostMapping("/funnel/businessType")
    public BaseResult<List<DownListVo>> funnelBusinessType(@RequestBody WmsReturnOutboundDeliveryPageVo reqVo) {
        return returnOutboundDeliveryService.funnelBusinessType(reqVo);
    }

    @ApiOperation("制单人漏斗筛选")
    @PostMapping("/funnel/prepared")
    public BaseResult<Page<SysUser>> funnelPrepared(@RequestBody WmsReturnOutboundDeliveryPageVo reqVo) {
        return returnOutboundDeliveryService.funnelPrepared(reqVo);
    }

    @ApiOperation("协作人漏斗")
    @PostMapping("/funnel/cooperation")
    public BaseResult<Page<SysUser>> funnelCooperation(@RequestBody WmsReturnOutboundDeliveryPageVo reqVo) {
        return returnOutboundDeliveryService.funnelCooperation(reqVo);
    }

    @ApiOperation("销售制单人漏斗")
    @PostMapping("/funnel/sale/prepared")
    public BaseResult<Page<SysUser>> funnelSalePrepared(@RequestBody WmsReturnOutboundDeliveryPageVo reqVo) {
        return returnOutboundDeliveryService.funnelSalePrepared(reqVo);
    }

    @ApiOperation("创建人漏斗")
    @PostMapping("/funnel/creator")
    public BaseResult<Page<SysUser>> funnelCreator(@RequestBody WmsReturnOutboundDeliveryPageVo reqVo) {
        return returnOutboundDeliveryService.funnelCreator(reqVo);
    }

    @ApiOperation("变更协作人")
    @PostMapping("/update/coordinator")
    @SysLog(value = "变更协作人", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody WmsReturnOutboundCoordinatorReqVo reqVo) {
        return returnOutboundDeliveryService.updateBatchCoordinator(reqVo);
    }
}
