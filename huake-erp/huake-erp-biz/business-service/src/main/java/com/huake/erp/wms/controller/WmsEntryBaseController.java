package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.vo.resp.BizPurchaseOrderSaleFollowerRespVo;
import com.huake.erp.business.vo.resp.BizSaleFollowerRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.service.WmsEntryBaseService;
import com.huake.erp.wms.service.trace.WmsEntryTraceService;
import com.huake.erp.wms.vo.req.WmsEntryBaseReqVo;
import com.huake.erp.wms.vo.req.WmsEntryBaseUpsertVo;
import com.huake.erp.wms.vo.req.WmsEntryPageReqVo;
import com.huake.erp.wms.vo.req.WmsEntryManagementSwitchReqVo;
import com.huake.erp.wms.vo.req.WmsOrderProductSelVo;
import com.huake.erp.wms.vo.resp.WmsEntryProductRespVo;
import com.huake.erp.wms.vo.resp.WmsEntryManagementSwitchRespVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryFollowerRespVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryInfoVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryPageRespVo;
import com.huake.erp.wms.vo.resp.entry.WmsEntryPageVo;
import com.huake.erp.wms.vo.resp.trace.WmsEntryTraceProductVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 入库单控制层
 *
 * @author kimi
 * @since 2023-04-03
 **/
@Api(tags = "入库单")
@RestController
@RequestMapping(ApiUrlConstant.WMS + "entry")
@Slf4j
public class WmsEntryBaseController {

    @Resource
    private WmsEntryBaseService baseService;

    @Resource
    private WmsEntryTraceService entryTraceService;

    @GetMapping("/saleFollower/{entryId}")
    @ApiOperation("根据入库单ID获取销售单跟单员")
    public BaseResult<BizSaleFollowerRespVo> saleFollower(@PathVariable("entryId") Long entryId) {
        return BaseResult.ofSuccess(baseService.saleFollower(entryId));
    }

    /**
     * 选单
     *
     * @return 选单列表
     */
    @PostMapping("/selectOrder")
    @ApiOperation("选单")
    public BaseResult<List<BizPurchaseOrderSaleFollowerRespVo>> selectOrder(@RequestParam("supplierId") Long supplierId) {
        return BaseResult.ofSuccess(baseService.selectOrder(supplierId));
    }

    /**
     * 选产品
     *
     * @param selVo 入库单选产品查询入参
     * @return 选产品
     */
    @PostMapping("/selectPd")
    @ApiOperation("选产品")
    public BaseResult<Page<WmsEntryProductRespVo>> selectPd(@RequestBody WmsOrderProductSelVo selVo) {
        return BaseResult.ofSuccess(baseService.selectPd(selVo));
    }

    /**
     * 送检
     *
     * @param upsertVo 入参
     * @return 是否成功
     */
    @PostMapping("/sendInspection")
    @ApiOperation("送检")
    @SysLog(value = "送检", logType = LogEnumType.UPDATE)
    public BaseResult<Object> sendInspection(@RequestBody @Validated WmsEntryBaseUpsertVo upsertVo) {
        return baseService.sendInspection(upsertVo);
    }

    /**
     * 新增入库单
     *
     * @param upsertVo 入参
     * @return 是否成功
     */
    @PostMapping("/add")
    @ApiOperation("新增入库单")
    @SysLog(value = "新增入库单", logType = LogEnumType.INSERT)
    public BaseResult<Object> add(@RequestBody @Validated WmsEntryBaseUpsertVo upsertVo) {
        return baseService.add(upsertVo, BizOrderSourceEnum.CREATE.getValue());
    }

    /**
     * 删除
     *
     * @param idList 入参
     * @return 是否成功
     */
    @PostMapping("/delete")
    @ApiOperation("删除入库单")
    @SysLog(value = "删除入库单", logType = LogEnumType.DEL)
    public BaseResult<Object> deleteById(@RequestBody List<Long> idList) {
        return baseService.delete(idList);
    }

    /**
     * 获取是否开启超量入库
     *
     * @return true开启false否
     */
    @ApiOperation("获取是否开启超量入库")
    @PostMapping("/getExcessStorageParams")
    public BaseResult<Boolean> getExcessStorageParams() {
        return baseService.getExcessStorageParams();
    }

    /**
     * 获取是否开启质检
     *
     * @return true开启false否
     */
    @ApiOperation("获取是否开启质检")
    @PostMapping("/getInQualityParams")
    public BaseResult<Boolean> getInQualityParams() {
        return BaseResult.ofSuccess(baseService.getInQualityParams());
    }

    /**
     * 查询入库仓位、批次和效期开关及产品保质期。
     *
     * @param reqVo 仓库和 SPU 产品查询条件
     * @return 当前实时管理开关和产品保质期
     */
    @ApiOperation("查询入库仓位、批次、效期开关和保质期")
    @PostMapping("/warehouse/product/switches")
    public BaseResult<WmsEntryManagementSwitchRespVo> getManagementSwitches(
            @Validated @RequestBody WmsEntryManagementSwitchReqVo reqVo) {
        return BaseResult.ofSuccess(baseService.getManagementSwitches(reqVo));
    }

    /**
     * 分页查询未完成入库单列表
     *
     * @param reqVo 查询参数包装类
     * @return 分页查询未完成入库单列表
     */
    @ApiOperation("分页查询入库单列表")
    @PostMapping("/page")
    public BaseResult<Page<WmsEntryPageVo>> page(@RequestBody WmsEntryBaseReqVo reqVo) {
        return baseService.getPage(reqVo);
    }

    /**
     * 分页查询未完成入库单列表(无数据权限)
     *
     * @param reqVo 查询参数包装类
     * @return 分页查询未完成入库单列表
     */
    @ApiOperation("分页查询入库单列表(无数据权限)")
    @PostMapping("/pageNoPermission")
    public BaseResult<Page<WmsEntryFollowerRespVo>> pageNoPermission(@RequestBody WmsEntryBaseReqVo reqVo) {
        reqVo.setTargetBillType(BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue());
        return baseService.getPageNoPermission(reqVo);
    }

    /**
     * 物流结算单获取入库单
     *
     * @param reqVo 查询参数包装类
     * @return 入库单列表
     */
    @ApiOperation("物流结算单获取入库单")
    @PostMapping("/order/page")
    public BaseResult<Page<WmsEntryPageRespVo>> pageOrder(@RequestBody WmsEntryPageReqVo reqVo) {
        return baseService.pageOrder(reqVo);
    }

    /**
     * 分页查询入库单的产品信息
     *
     * @param id 入库单id
     * @return 入库单产品信息分页列表
     */
    @ApiOperation("分页查询入库单产品信息分页列表")
    @PostMapping("/productPage")
    public BaseResult<Page<WmsEntryProductRespVo>> getProductPageByEntryId(@RequestParam("id") Long id, @RequestBody PageVO pageVO) {
        return baseService.getProductPage(id, pageVO);
    }

    /**
     * 获取入库单详情
     *
     * @param id 入库单id
     * @return 获取入库单对象
     */
    @ApiOperation("获取入库单详情")
    @GetMapping("detail/{id}")
    public BaseResult<WmsEntryInfoVo> detail(@PathVariable("id") Long id) {
        return baseService.getInfo(id);
    }

    /**
     * 修改入库单
     *
     * @param upsertVo 修改参数实体类
     * @return 是否成功
     */
    @ApiOperation("修改入库单")
    @PostMapping("/edit")
    @SysLog(value = "修改入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@Validated({UpdateGroup.class}) @RequestBody
                                     WmsEntryBaseUpsertVo upsertVo) {
        return baseService.edit(upsertVo);
    }

    /**
     * 提交入库单(只能单个提交审核)
     *
     * @param upsertVo 入库单提交审核入参对象
     * @return 提交的订单数
     */
    @ApiOperation("提交入库单")
    @PostMapping("/submit")
    @SysLog(value = "提交入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@Validated({SubmitGroup.class, UpdateGroup.class})
                                     @RequestBody WmsEntryBaseUpsertVo upsertVo) {
        return baseService.submit(upsertVo);
    }

    /**
     * 取消提交入库单(只能单个取消)
     *
     * @param id 主键
     * @return 结果
     */
    @ApiOperation("取消提交入库单")
    @PostMapping("/countermandSubmit")
    @SysLog(value = "取消提交入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> countermandSubmit(@RequestParam("id") Long id) {
        return baseService.countermandSubmit(id);
    }

    /**
     * 采购订单-入库单跟踪记录
     *
     * @param purchaseId 采购订单id
     * @return {@link BaseResult }<{@link WmsEntryTraceProductVo }>
     */
    @ApiOperation("采购订单-入库单跟踪记录")
    @GetMapping("/trace/record/{purchaseId}")
    public BaseResult<List<WmsEntryTraceProductVo>> traceRecord(@PathVariable("purchaseId") Long purchaseId) {
        return BaseResult.ofSuccess(entryTraceService.traceRecord(purchaseId));
    }

    /**
     * 跟单员列表
     *
     * @param reqVo 查询参数
     * @return 跟单员列表
     */
    @ApiOperation("跟单员列表")
    @PostMapping("funnel/follower")
    public BaseResult<Page<com.huake.erp.user.entity.SysUser>> follower(@RequestBody WmsEntryBaseReqVo reqVo) {
        return baseService.follower(reqVo);
    }

    @PostMapping("/funnel/creator")
    @ApiOperation("创建人漏斗筛选")
    public BaseResult<Page<SysUserListVo>> funnelCreator(@RequestBody WmsEntryBaseReqVo reqVo) {
        return baseService.funnelCreator(reqVo);
    }

    /**
     * 查询源制单人列表
     *
     * @return 详情
     */
    @ApiOperation("查询源制单人列表")
    @PostMapping("funnel/getSourceCreate")
    public BaseResult<Page<SysUserListVo>> getSourceCreate(@RequestBody WmsEntryBaseReqVo reqVo) {
        return baseService.getSourceCreate(reqVo);
    }

    /**
     * 查询制单人列表
     *
     * @return 详情
     */
    @ApiOperation("查询制单人列表")
    @PostMapping("funnel/getPrepared")
    public BaseResult<Page<SysUserListVo>> getPrepared(@RequestBody WmsEntryBaseReqVo reqVo) {
        return baseService.getPrepared(reqVo);
    }
}
