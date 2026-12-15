package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.wms.entity.WmsTransferOutOrder;
import com.huake.erp.wms.entity.WmsTransferOutProductDetail;
import com.huake.erp.wms.service.WmsTransferOutOrderService;
import com.huake.erp.wms.vo.req.WmsTransferOutOrderVo;
import com.huake.erp.wms.vo.req.WmsTransferOutWarehouseQueryReqVo;
import com.huake.erp.wms.vo.req.WmsTransferOutWarehouseSaveReqVo;
import com.huake.erp.wms.vo.resp.WmsTransferOutInvPosVo;
import com.huake.erp.wms.vo.resp.WmsTransferOutOrderDetailVo;
import com.huake.erp.wms.vo.resp.WmsTransferOutProductVo;
import com.huake.erp.wms.vo.resp.WmsTransferOutWarehouseRespVo;
import com.huake.erp.wms.vo.search.WmsTransferOrderSearchVo;
import com.huake.erp.wms.vo.search.WmsTransferOutInvPdReq;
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
 * 库存调拨出库单(WmsTransferOutOrder)表控制层
 *
 * @author sunxk
 * @since 2023-05-24
 */
@RestController
@RequestMapping(ApiUrlConstant.WMS + "transfer/out")
@Api(tags = "库存调拨出库单")
public class WmsTransferOutOrderController {

    @Resource
    private WmsTransferOutOrderService transferOutOrderService;

    /**
     * 分页查询库存调拨出库单
     *
     * @param searchVo 筛选条件
     * @return 查询结果
     */
    @PostMapping("page")
    @ApiOperation(value = "分页查询库存调拨出库单")
    public BaseResult<Page<WmsTransferOutOrder>> getTransferOutOrderPage(
            @RequestBody WmsTransferOrderSearchVo searchVo) {
        return transferOutOrderService.getTransferOutOrderPage(searchVo);
    }

    /**
     * 分页查询库存调拨出库单的库存产品- 查询仓库的所有产品
     *
     * @param req 查询入参
     * @return 查询结果
     */
    @PostMapping("invAvlPd")
    @ApiOperation(value = "分页查询库存调拨出库单的库存产品- 查询仓库的所有产品", notes = "在售产品（包括下架产品）")
    public BaseResult<Page<WmsTransferOutProductVo>> pageInvAvlPd(
            @RequestBody WmsTransferOutInvPdReq req) {
        return BaseResult.ofSuccess(transferOutOrderService.pageInvAvlPd(req));
    }

    /**
     * 分页查询库存调拨出库单的库存产品- 查询产品在仓库的所有仓位
     *
     * @param req 查询入参
     * @return 查询结果
     */
    @PostMapping("invAvlPos")
    @ApiOperation(value = "分页查询库存调拨出库单的库存产品- 查询产品在仓库的所有仓位")
    public BaseResult<List<WmsTransferOutInvPosVo>> pageInvAvlPos(
            @RequestBody WmsTransferOutInvPdReq req) {
        return BaseResult.ofSuccess(transferOutOrderService.pageInvAvlPos(req));
    }

    /**
     * 查询调拨出库单产品当前可调拨批次和已保存明细。
     *
     * @param req 查询条件
     * @return 弹窗汇总及批次明细
     */
    @PostMapping("warehouse/detail")
    @ApiOperation(value = "查询调拨出库单产品仓库仓位批次")
    public BaseResult<WmsTransferOutWarehouseRespVo> queryWarehouseDetail(
            @Validated @RequestBody WmsTransferOutWarehouseQueryReqVo req) {
        return transferOutOrderService.queryWarehouseDetail(req);
    }

    /**
     * 覆盖保存调拨出库单产品仓库仓位批次明细。
     *
     * @param req 保存入参
     * @return 保存结果
     */
    @PostMapping("warehouse/set")
    @ApiOperation(value = "保存调拨出库单产品仓库仓位批次")
    @SysLog(value = "保存调拨出库单产品仓库仓位批次", logType = LogEnumType.UPDATE)
    public BaseResult<Boolean> saveWarehouseDetail(
            @Validated @RequestBody WmsTransferOutWarehouseSaveReqVo req) {
        return transferOutOrderService.saveWarehouseDetail(req);
    }

    /**
     * 查询库存调拨出库单详情
     *
     * @param orderId 库存调拨出库单id
     * @return 单条数据
     */
    @GetMapping("detail/{orderId}")
    @ApiOperation(value = "查询库存调拨出库单详情")
    public BaseResult<WmsTransferOutOrderDetailVo> queryOutOrderDetail(@PathVariable("orderId") Long orderId) {
        return transferOutOrderService.queryOutOrderDetail(orderId);
    }

    /**
     * 分页查询库存调拨出库单产品详情
     *
     * @param orderId 库存调拨出库单id
     * @return 单条数据
     */
    @PostMapping("product/{orderId}")
    @ApiOperation(value = "分页查询库存调拨出库单产品详情")
    public BaseResult<Page<WmsTransferOutProductVo>> queryOutOrderPrdDetail(@PathVariable("orderId") Long orderId,
                                                                            @RequestBody PageVO page) {
        return transferOutOrderService.queryOutOrderPrdDetail(orderId, page);
    }

    /**
     * 新增库存调拨出库单
     *
     * @param outOrderVo 库存调拨出库单新增入参
     * @return 新增结果
     */
    @PostMapping(value = "save")
    @ApiOperation(value = "新增库存调拨出库单")
    @SysLog(value = "新增库存调拨出库单", logType = LogEnumType.INSERT)
    public BaseResult<Object> save(@RequestBody WmsTransferOutOrderVo outOrderVo) {
        return transferOutOrderService.insert(outOrderVo);
    }

    /**
     * 编辑库存调拨出库单
     *
     * @param orderId    库存调拨出库单id
     * @param outOrderVo 库存调拨出库单编辑入参
     * @return 编辑结果
     */
    @PostMapping(value = "edit/{orderId}")
    @ApiOperation(value = "编辑库存调拨出库单")
    @SysLog(value = "编辑库存调拨出库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@PathVariable("orderId") Long orderId,
                                   @RequestBody WmsTransferOutOrderVo outOrderVo) {
        return transferOutOrderService.edit(orderId, outOrderVo);
    }


//    /**
//     * 库存调拨出库单产品仓库仓位出库数量设置
//     *
//     * @param orderId         库存调拨出库单id
//     * @param id              库存调拨出库单没个产品对应的主键id 不是产品id
//     * @param productDetailVo 库存调拨出库单产品仓库仓位设置编辑入参
//     * @return 编辑结果
//     */
//    @PostMapping(value = "warehouse/set/{orderId}/{id}")
//    @ApiOperation(value = "库存调拨出库单产品仓库仓位出库数量设置")
//    @SysLog(value = "库存调拨出库单产品仓库仓位出库数量设置", logType = LogEnumType.UPDATE)
//    public BaseResult<Boolean> setWarehousePosition(
//            @PathVariable("orderId") Long orderId,
//            @PathVariable("id") Long id,
//            @Validated @RequestBody WmsTransferOutProductDetailVo productDetailVo) {
//        return transferOutOrderService.setWarehousePosition(orderId, id, productDetailVo);
//    }


    /**
     * 查询库存调拨出库单产品仓库仓位出库数量设置
     *
     * @param orderId 库存调拨出库单id
     * @param id      库存调拨出库单没个产品对应的主键id 不是产品id
     * @return 结果
     */
    @GetMapping(value = "warehouse/get/{orderId}/{id}")
    @ApiOperation(value = "查询库存调拨出库单产品仓库仓位出库数量设置")
    @SysLog(value = "查询库存调拨出库单产品仓库仓位出库数量设置", logType = LogEnumType.UPDATE)
    public BaseResult<List<WmsTransferOutProductDetail>> getWarehousePosition(
            @PathVariable("orderId") Long orderId,
            @PathVariable("id") Long id) {
        return transferOutOrderService.getWarehousePosition(orderId, id);
    }


    /**
     * 提交库存调拨出库单
     *
     * @param orderId    库存调拨出库单id
     * @param outOrderVo 库存调拨出库单编辑入参
     * @return 提交结果
     */
    @PostMapping(value = "submit/{orderId}")
    @ApiOperation(value = "提交库存调拨出库单")
    @SysLog(value = "提交库存调拨出库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@PathVariable("orderId") Long orderId,
                                     @Validated({UpdateGroup.class, SubmitGroup.class})
                                     @RequestBody WmsTransferOutOrderVo outOrderVo) {
        return transferOutOrderService.submit(orderId, outOrderVo);
    }


    /**
     * 库存调拨出库单取消提交(只能单个取消)
     *
     * @param orderId 库存调拨出库单id
     * @return 取消提交结果
     */
    @ApiOperation("库存调拨出库单取消提交")
    @PostMapping("/cancel/submit/{orderId}")
    @SysLog(value = "库存调拨出库单取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("orderId") Long orderId) {
        return transferOutOrderService.cancelSubmit(orderId);
    }

    /**
     * 删除库存调拨出库单
     *
     * @param orderId 库存调拨出库单id
     * @return 删除是否成功
     */
    @PostMapping(value = "delete/{orderId}")
    @ApiOperation(value = "删除库存调拨出库单")
    @SysLog(value = "删除库存调拨出库单", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteById(@PathVariable("orderId") Long orderId) {
        return transferOutOrderService.deleteByOrderId(orderId);
    }

}

