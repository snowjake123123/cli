package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.service.BizEcommerceOrderService;
import com.huake.erp.business.vo.req.BizEcommerceOrderAddReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderCoordinatorReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderEditReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderPageReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderProcessReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderProductPageReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderSkuListReqVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderDetailVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderPageRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderProductRespVo;
import com.huake.erp.business.vo.resp.BizEcommerceOrderSkuRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductCountResp;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.base.vo.UserIdName;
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
import java.util.Map;

/**
 * 电商订单控制层
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Api(tags = "电商订单")
@Validated
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "ecommerce/order")
public class BizEcommerceOrderController {

    @Resource
    private BizEcommerceOrderService bizEcommerceOrderService;

    /**
     * 电商订单新增
     *
     * @param reqVo 新增入参
     * @return 订单id
     */
    @ApiOperation("电商订单-新增")
    @PostMapping("/insert")
    @SysLog(value = "电商订单-新增", logType = LogEnumType.INSERT)
    public BaseResult<String> insert(@Valid @RequestBody BizEcommerceOrderAddReqVo reqVo) {
        return bizEcommerceOrderService.insert(reqVo);
    }

    /**
     * 电商订单修改
     *
     * @param reqVo 修改入参
     * @return 订单id
     */
    @ApiOperation("电商订单-修改")
    @PostMapping("/edit")
    @SysLog(value = "电商订单-修改", logType = LogEnumType.UPDATE)
    public BaseResult<String> edit(@Valid @RequestBody BizEcommerceOrderEditReqVo reqVo) {
        return bizEcommerceOrderService.edit(reqVo);
    }

    /**
     * 电商订单详情
     *
     * @param id 订单id
     * @return 订单详情
     */
    @ApiOperation("电商订单-详情")
    @GetMapping("/detail/{id}")
    public BaseResult<BizEcommerceOrderDetailVo> detail(@PathVariable("id") Long id) {
        return bizEcommerceOrderService.detail(id);
    }

    /**
     * 电商订单产品列表
     *
     * @param reqVo 查询条件
     * @return 产品分页数据
     */
    @ApiOperation("电商订单-产品列表")
    @PostMapping("/products")
    public BaseResult<Page<BizEcommerceOrderProductRespVo>> findProducts(@RequestBody BizEcommerceOrderProductPageReqVo reqVo) {
        return bizEcommerceOrderService.findProducts(reqVo);
    }

    /**
     * 电商订单分页列表
     *
     * @param reqVo 查询条件
     * @return 分页数据
     */
    @ApiOperation("电商订单-分页列表")
    @PostMapping("/page")
    public BaseResult<Page<BizEcommerceOrderPageRespVo>> page(@RequestBody BizEcommerceOrderPageReqVo reqVo) {
        return bizEcommerceOrderService.page(reqVo);
    }

    /**
     * 电商订单列表相关数量
     *
     * @param reqVo 查询条件
     * @return 相关数量统计
     */
    @ApiOperation("电商订单列表相关数量")
    @PostMapping("/page/num")
    public BaseResult<BizSaleOrderProductCountResp> findListCorrelationQuantity(@RequestBody BizEcommerceOrderPageReqVo reqVo) {
        return bizEcommerceOrderService.findListCorrelationQuantity(reqVo);
    }

    /**
     * 电商订单部门漏斗
     *
     * @param reqVo 查询条件
     * @return 部门分页
     */
    @ApiOperation("电商订单-部门漏斗")
    @PostMapping("/funnelDept")
    public BaseResult<Page<DeptIdName>> funnelDept(@RequestBody BizEcommerceOrderPageReqVo reqVo) {
        return bizEcommerceOrderService.funnelDept(reqVo);
    }

    /**
     * 创建人漏斗
     *
     * @param reqVo 查询条件
     * @return 创建人分页
     */
    @ApiOperation("电商订单-创建人漏斗")
    @PostMapping("/creators")
    public BaseResult<Page<UserIdName>> creators(@RequestBody BizEcommerceOrderPageReqVo reqVo) {
        return bizEcommerceOrderService.creators(reqVo);
    }

    /**
     * 制单人漏斗
     *
     * @param reqVo 查询条件
     * @return 制单人分页
     */
    @ApiOperation("电商订单-制单人漏斗")
    @PostMapping("/prepared")
    public BaseResult<Page<UserIdName>> prepared(@RequestBody BizEcommerceOrderPageReqVo reqVo) {
        return bizEcommerceOrderService.prepared(reqVo);
    }

    /**
     * 电商订单删除前置校验
     *
     * @param idList 订单id列表
     * @return 校验结果
     */
    @ApiOperation("电商订单-删除前置校验")
    @PostMapping("/check/delete")
    public BaseResult<String> checkDelete(@RequestBody List<Long> idList) {
        return bizEcommerceOrderService.checkDelete(idList);
    }

    /**
     * 电商订单删除
     *
     * @param idList 订单id列表
     * @return 删除数量
     */
    @ApiOperation("电商订单-删除")
    @PostMapping("/delete")
    @SysLog(value = "电商订单-删除", logType = LogEnumType.DEL)
    public BaseResult<Integer> del(@RequestBody List<Long> idList) {
        return bizEcommerceOrderService.del(idList);
    }

    /**
     * 电商订单发起审核
     *
     * @param reqVo 审批入参
     * @return 处理结果
     */
    @ApiOperation("电商订单-发起审核")
    @PostMapping("/approve")
    @SysLog(value = "电商订单-发起审核", logType = LogEnumType.UPDATE)
    public BaseResult<Object> approve(@Validated({UpdateGroup.class}) @RequestBody BizEcommerceOrderProcessReqVo reqVo) {
        return bizEcommerceOrderService.approve(reqVo);
    }

    /**
     * 电商订单提交
     *
     * @param reqVo 提交入参
     * @return 处理结果
     */
    @ApiOperation("电商订单-提交")
    @PostMapping("/submit")
    @SysLog(value = "电商订单-提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@Validated({UpdateGroup.class}) @RequestBody BizEcommerceOrderProcessReqVo reqVo) {
        return bizEcommerceOrderService.submit(reqVo);
    }

    /**
     * 电商订单撤回审核
     *
     * @param id 订单id
     * @return 处理结果
     */
    @ApiOperation("电商订单-撤回审核")
    @PostMapping("/cancel")
    @SysLog(value = "电商订单-撤回审核", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@RequestBody Long id) {
        return bizEcommerceOrderService.cancel(id);
    }

    /**
     * 变更协作人
     *
     * @param reqVo 调整入参
     * @return 处理结果
     */
    @ApiOperation("电商订单-变更协作人")
    @PostMapping("/update/coordinator")
    @SysLog(value = "电商订单-协作人批量调整", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody BizEcommerceOrderCoordinatorReqVo reqVo) {
        return bizEcommerceOrderService.updateBatchCoordinator(reqVo);
    }

    /**
     * 批量查询产品对应SKU
     *
     * @param reqVo 查询入参
     * @return 产品SKU映射
     */
    @ApiOperation("按产品批量查询SKU")
    @PostMapping("/product/sku/list")
    public BaseResult<Map<Long, List<BizEcommerceOrderSkuRespVo>>> skuList(@Valid @RequestBody BizEcommerceOrderSkuListReqVo reqVo) {
        return bizEcommerceOrderService.skuList(reqVo);
    }

}
