package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.wms.entity.WmsTransferInOrder;
import com.huake.erp.wms.entity.WmsTransferInProductDetail;
import com.huake.erp.wms.service.WmsTransferInOrderService;
import com.huake.erp.wms.vo.req.WmsTransferInPlacementSaveReqVo;
import com.huake.erp.wms.vo.req.WmsTransferInProductPageReqVo;
import com.huake.erp.wms.vo.resp.WmsTransferInBatchOptionRespVo;
import com.huake.erp.wms.vo.resp.WmsTransferInPlacementDetailRespVo;
import com.huake.erp.wms.vo.resp.WmsTransferInPlacementSaveRespVo;
import com.huake.erp.wms.vo.resp.WmsTransferInProductRespVo;
import com.huake.erp.wms.vo.resp.WmsTransferInSubmitRespVo;
import com.huake.erp.wms.vo.search.WmsTransferOrderSearchVo;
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
 * 库存调拨入库单(WmsTransferInOrder)表控制层
 *
 * @author sunxk
 * @since 2023-05-24
 */
@RestController
@RequestMapping(ApiUrlConstant.WMS + "transfer/in")
@Api(tags = "库存调拨入库单")
public class WmsTransferInOrderController {

    @Resource
    private WmsTransferInOrderService transferInOrderService;

    /**
     * 分页查询库存调拨入库单
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "分页查询库存调拨入库单")
    public BaseResult<Page<WmsTransferInOrder>> getPage(@RequestBody WmsTransferOrderSearchVo searchVo) {
        return transferInOrderService.getPage(searchVo);
    }

    /**
     * 查询库存调拨入库详情
     *
     * @param orderId 库存调拨入库单id
     * @return 单条数据
     */
    @GetMapping("detail/{orderId}")
    @ApiOperation(value = "查询库存调拨入库详情")
    public BaseResult<WmsTransferInOrder> queryById(@PathVariable("orderId") Long orderId) {
        return transferInOrderService.queryById(orderId);
    }

    /**
     * 分页查询库存调拨入库单产品详情：按调拨出库实际货源明细拆行
     *
     * @param orderId 库存调拨入库单id
     * @param page    分页入参
     * @return 产品分页
     */
    @PostMapping("product/{orderId}")
    @ApiOperation(value = "分页查询库存调拨入库单产品详情")
    public BaseResult<Page<WmsTransferInProductRespVo>> queryInOrderPrdDetail(@PathVariable("orderId") Long orderId,
                                                                               @RequestBody WmsTransferInProductPageReqVo page) {
        return transferInOrderService.queryInOrderPrdDetail(orderId, page);
    }


    /**
     * 编辑数据
     *
     * @param wmsTransferInOrder 实体
     * @return 编辑结果
     */
    @PostMapping(value = "edit")
    @ApiOperation(value = "编辑库存调拨入库单")
    @SysLog(value = "编辑库存调拨入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@RequestBody WmsTransferInOrder wmsTransferInOrder) {
        return transferInOrderService.update(wmsTransferInOrder);
    }


    /**
     * 完整集合覆盖保存一个来源批次的调拨入库目的仓落位草稿，不调用 WMS；
     * 批次开关关闭时按 SKU 维度保存，第二个路径参数为 SKU ID。
     *
     * @param inOrderId              调拨入库单id
     * @param sourceTransferDetailId 来源调拨出库货源明细 ID，不是产品行 ID；批次开关关闭时为 SKU ID
     * @param saveReqVo              完整目标落位集合
     * @return 保存结果
     */
    @PostMapping(value = "warehouse/set/{inOrderId}/{sourceTransferDetailId}")
    @ApiOperation(value = "库存调拨入库单来源批次目的仓落位数量设置")
    @SysLog(value = "库存调拨入库单来源批次目的仓落位数量设置", logType = LogEnumType.UPDATE)
    public BaseResult<WmsTransferInPlacementSaveRespVo> setWarehousePosition(
            @PathVariable("inOrderId") Long inOrderId,
            @PathVariable("sourceTransferDetailId") Long sourceTransferDetailId,
            @Validated @RequestBody WmsTransferInPlacementSaveReqVo saveReqVo) {
        return transferInOrderService.setWarehousePosition(inOrderId, sourceTransferDetailId, saveReqVo);
    }


    /**
     * 按 SKU 覆盖保存目的仓落位草稿：批次开关关闭时按来源明细先进先出拆分到隐藏批次行；
     * 开启时以作用域批次对收敛覆盖范围，仅覆盖该批次对草稿（空集合=清空该批次对），其他批次对草稿不动。
     *
     * @param inOrderId  调拨入库单 ID
     * @param skuPdId    SKU ID
     * @param saveReqVo  作用域批次对目标落位集合
     * @return 保存结果
     */
    @PostMapping(value = "warehouse/sku/set/{inOrderId}/{skuPdId}")
    @ApiOperation(value = "库存调拨入库单 SKU 目的仓落位数量设置（按作用域批次对覆盖）")
    @SysLog(value = "库存调拨入库单 SKU 目的仓落位数量设置", logType = LogEnumType.UPDATE)
    public BaseResult<WmsTransferInPlacementSaveRespVo> setSkuWarehousePosition(
            @PathVariable("inOrderId") Long inOrderId,
            @PathVariable("skuPdId") Long skuPdId,
            @Validated @RequestBody WmsTransferInPlacementSaveReqVo saveReqVo) {
        return transferInOrderService.setSkuWarehousePosition(inOrderId, skuPdId, saveReqVo);
    }

    /**
     * 查询 SKU 维度在途批次下拉选项：按来源系统批次分组嵌套外部批次。
     * 数据源为该调拨单关联出库货源的 WMS 在途剩余量（继承型入库，批次只能从在途货源中选择），
     * 不是目的仓现存库存批次；批次开关关闭时返回空集合。
     *
     * @param inOrderId 调拨入库单 ID
     * @param skuPdId   SKU ID
     * @return 系统批次分组选项
     */
    @PostMapping(value = "warehouse/batch/options/{inOrderId}/{skuPdId}")
    @ApiOperation(value = "查询库存调拨入库单SKU在途批次选项")
    public BaseResult<List<WmsTransferInBatchOptionRespVo>> querySkuBatchOptions(
            @PathVariable("inOrderId") Long inOrderId,
            @PathVariable("skuPdId") Long skuPdId) {
        return transferInOrderService.querySkuBatchOptions(inOrderId, skuPdId);
    }


    /**
     * 查询 SKU 当前目的仓落位草稿：批次开关关闭时按仓位聚合（批次与效期字段为空），
     * 开启时落位行携带来源批次与效期只读快照（效期按来源行在途快照回填）。
     *
     * @param inOrderId 调拨入库单 ID
     * @param skuPdId   SKU ID
     * @return SKU 落位详情
     */
    @PostMapping(value = "warehouse/sku/get/{inOrderId}/{skuPdId}")
    @ApiOperation(value = "查询库存调拨入库单 SKU 目的仓落位草稿")
    public BaseResult<WmsTransferInPlacementDetailRespVo> getSkuWarehousePosition(
            @PathVariable("inOrderId") Long inOrderId,
            @PathVariable("skuPdId") Long skuPdId) {
        return transferInOrderService.getSkuWarehousePosition(inOrderId, skuPdId);
    }


    /**
     * 查询一个来源批次的当前在途和目的仓落位草稿；批次开关关闭时按 SKU 维度查询，
     * 第二个路径参数为 SKU ID。
     *
     * @param inOrderId              调拨入库单id
     * @param sourceTransferDetailId 来源调拨出库货源明细 ID，不是产品行 ID；批次开关关闭时为 SKU ID
     * @return 落位查询结果
     */
    @PostMapping(value = "warehouse/get/{inOrderId}/{sourceTransferDetailId}")
    @ApiOperation(value = "查询库存调拨入库单来源批次当前在途和目的仓落位草稿")
    @SysLog(value = "查询库存调拨入库单来源批次当前在途和目的仓落位草稿", logType = LogEnumType.UPDATE)
    public BaseResult<List<WmsTransferInProductDetail>> warehousePositionSet(
            @PathVariable("inOrderId") Long inOrderId,
            @PathVariable("sourceTransferDetailId") Long sourceTransferDetailId) {
        return transferInOrderService.getLegacyWarehousePosition(inOrderId, sourceTransferDetailId);
    }

    /**
     * 查询一个来源批次的当前在途和目的仓落位扩展详情。
     *
     * @param inOrderId              调拨入库单 ID
     * @param sourceTransferDetailId 来源货源明细 ID
     * @return 扩展落位详情
     */
    @PostMapping(value = "warehouse/detail/{inOrderId}/{sourceTransferDetailId}")
    @ApiOperation(value = "查询库存调拨入库单来源批次落位扩展详情")
    public BaseResult<WmsTransferInPlacementDetailRespVo> warehousePositionDetail(
            @PathVariable("inOrderId") Long inOrderId,
            @PathVariable("sourceTransferDetailId") Long sourceTransferDetailId) {
        return transferInOrderService.getWarehousePosition(inOrderId, sourceTransferDetailId);
    }


    /**
     * 提交库存调拨入库单：按全部来源明细确认实收并冲减调拨在途
     *
     * @param inOrderId 库存调拨入库单id
     * @return 提交结果
     */
    @PostMapping(value = "submit/{inOrderId}")
    @ApiOperation(value = "提交库存调拨入库单")
    @SysLog(value = "提交库存调拨入库单", logType = LogEnumType.UPDATE)
    public BaseResult<WmsTransferInSubmitRespVo> submit(@PathVariable("inOrderId") Long inOrderId) {
        return transferInOrderService.submit(inOrderId);
    }


    /**
     * 库存调拨入库单取消提交：调拨入库无审批流程实例，固定返回不支持取消的稳定业务错误
     *
     * @param inOrderId 库存调拨入库单id
     * @return 取消提交结果
     */
    @ApiOperation("库存调拨入库单取消提交")
    @PostMapping("/cancel/submit/{inOrderId}")
    @SysLog(value = "库存调拨入库单取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("inOrderId") Long inOrderId) {
        return transferInOrderService.cancelSubmit(inOrderId);
    }

}
