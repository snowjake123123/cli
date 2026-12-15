package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.entity.BizFactoryInvoiceProduct;
import com.huake.erp.business.service.BizFactoryInvoiceOrderService;
import com.huake.erp.business.vo.req.BizFactoryInvoiceBatchEditReqVo;
import com.huake.erp.business.vo.req.BizFactoryInvoiceOrderPageReqVo;
import com.huake.erp.business.vo.req.BizFactoryInvoiceOrderSaveVo;
import com.huake.erp.business.vo.resp.BizFactoryInvoiceOrderDetailVo;
import com.huake.erp.business.vo.resp.BizFactoryInvoiceOrderPageRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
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
 * 工厂发货单控制层
 *
 * @author jiangzc
 * @since 2023-04-03
 */
@Api(tags = "工厂发货单控制层")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "factory/invoice")
public class BizFactoryInvoiceOrderController {

    @Resource
    private BizFactoryInvoiceOrderService factoryInvoiceOrderService;

    /**
     * 分页查询工厂发货单列表
     *
     * @param reqVo 查询参数包装类
     * @return 工厂发货单列表
     */
    @ApiOperation("分页查询工厂发货单列表")
    @PostMapping("/page")
    public BaseResult<Page<BizFactoryInvoiceOrderPageRespVo>> findList(@RequestBody BizFactoryInvoiceOrderPageReqVo reqVo) {
        return factoryInvoiceOrderService.findList(reqVo);
    }


    /**
     * 创建人列表
     *
     * @return 创建人列表
     */
    @ApiOperation("创建人列表")
    @PostMapping("/creators")
    public BaseResult<List<SysUser>> creators(@RequestBody BizFactoryInvoiceOrderPageReqVo reqVo) {
        return factoryInvoiceOrderService.creators(reqVo);
    }

    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    @ApiOperation("制单人列表")
    @PostMapping("/prepareds")
    public BaseResult<List<SysUser>> prepareds(@RequestBody BizFactoryInvoiceOrderPageReqVo reqVo) {
        return factoryInvoiceOrderService.prepareds(reqVo);
    }

    /**
     * 协作人列表
     *
     * @return 协作人列表
     */
    @ApiOperation("协作人列表")
    @PostMapping("/coordinators")
    public BaseResult<List<SysUser>> coordinators(@RequestBody BizFactoryInvoiceOrderPageReqVo reqVo) {
        return factoryInvoiceOrderService.coordinators(reqVo);
    }

    @ApiOperation("跟单人列表")
    @PostMapping("/follower")
    public BaseResult<Page<SysUser>> follower(@RequestBody BizFactoryInvoiceOrderPageReqVo reqVo) {
        return factoryInvoiceOrderService.follower(reqVo);
    }
    /**
     * 供货商分管人列表
     *
     * @return 供货商分管人列表
     */
    @ApiOperation("供货商分管人列表")
    @PostMapping("/supplierChargeUser")
    public BaseResult<List<SysUser>> supplierChargeUser(@RequestBody BizFactoryInvoiceOrderPageReqVo reqVo) {
        return factoryInvoiceOrderService.supplierChargeUser(reqVo);
    }

    /**
     * 根据工厂发货单id分页获取相关产品信息列表
     *
     * @param noticeId 工厂发货单id
     * @param pageVO   分页参数
     * @return 产品信息列表
     */
    @ApiOperation("根据工厂发货单id获取相关产品信息列表")
    @PostMapping("/products/{id}")
    public BaseResult<Page<BizFactoryInvoiceProduct>> findProductByOrderId(@PathVariable("id") Long noticeId,
                                                                           @RequestBody PageVO pageVO) {
        return factoryInvoiceOrderService.findProductByOrderId(noticeId, pageVO);
    }

    /**
     * 获取工厂发货单详情
     *
     * @param noticeId 工厂发货单id
     * @return 获取工厂发货单对象
     */
    @ApiOperation("获取工厂发货单详情")
    @GetMapping("detail/{id}")
    public BaseResult<BizFactoryInvoiceOrderDetailVo> detail(@PathVariable("id") Long noticeId) {
        return factoryInvoiceOrderService.detail(noticeId);
    }

    /**
     * 保存工厂发货单
     *
     * @param saveVo 实例对象
     * @return 是否成功
     */
    @ApiOperation("保存工厂发货单")
    @PostMapping("/save")
    @SysLog(value = "保存工厂发货单", logType = LogEnumType.UPDATE)
    public BaseResult<BizFactoryInvoiceOrder> save(@Validated @RequestBody BizFactoryInvoiceOrderSaveVo saveVo) {
        return factoryInvoiceOrderService.upsert(saveVo);
    }

    /**
     * 提交工厂发货单(只能单个提交)
     *
     * @param approvalReqVo 提交入参对象
     * @return 是否成功
     */
    @ApiOperation("提交工厂发货单")
    @PostMapping("/submit")
    @SysLog(value = "提交工厂发货单", logType = LogEnumType.UPDATE)
    public BaseResult<BizFactoryInvoiceOrder> submit(@Validated @RequestBody BizFactoryInvoiceOrderSaveVo approvalReqVo) {
        return factoryInvoiceOrderService.submit(approvalReqVo);
    }

    @ApiOperation("取消提交工厂发货单")
    @PostMapping("/cancel/{noticeId}")
    @SysLog(value = "取消委外出库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("noticeId") Long noticeId) {
        return factoryInvoiceOrderService.cancelSubmit(noticeId);
    }

    /**
     * 删除工厂发货单
     *
     * @param ids ids
     * @return 是否成功
     */
    @ApiOperation("删除工厂发货单")
    @PostMapping("/delete")
    @SysLog(value = "删除工厂发货单", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody List<Long> ids) {
        return factoryInvoiceOrderService.delete(ids, true);
    }

    @ApiOperation("工厂发货单协作人调整")
    @PostMapping("/update/coordinator")
    @SysLog(value = "工厂发货单协作人调整", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody BizFactoryInvoiceBatchEditReqVo reqVo) {
        return factoryInvoiceOrderService.updateBatchCoordinator(reqVo);
    }
}
