package com.huake.erp.pm.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.pm.entity.PmProductionEntryProduct;
import com.huake.erp.pm.service.PmProductionEntryService;
import com.huake.erp.pm.service.cancel.PmProductionEntryCancelService;
import com.huake.erp.pm.vo.req.PmProductionEntryBatchEditReqVo;
import com.huake.erp.pm.vo.req.PmProductionEntryReqVo;
import com.huake.erp.pm.vo.req.PmProductionEntryUpsertVo;
import com.huake.erp.pm.vo.resp.PmProductionEntryDetailRespVo;
import com.huake.erp.pm.vo.resp.PmProductionEntryPageRespVo;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.wms.vo.req.WmsOrderProductSelVo;
import com.huake.erp.wms.vo.resp.trace.WmsEntryTraceProductVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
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
import java.util.Set;

/**
 * 生产入库单基础信息表(PmProductionEntry)表控制层
 *
 * @author kimi
 * @since 2025-07-10
 */
@RestController
@Api(tags = "生产入库单基础信息表管理")
@RequestMapping(ApiUrlConstant.PM + "/entry")
public class PmProductionEntryController {
    /**
     * 服务对象
     */
    @Resource
    private PmProductionEntryService pmProductionEntryService;
    @Resource
    private PmProductionEntryCancelService pmProductionEntryCancelService;

    /**
     * 选单
     *
     * @return 选单列表
     */
    @PostMapping("/order")
    @ApiOperation("选单")
    public BaseResult<Page<BizProductionOrderBase>> order(@RequestBody PageVO pageVO) {
        return BaseResult.ofSuccess(pmProductionEntryService.selectOrder(pageVO));
    }

    /**
     * 选单
     *
     * @return 选单列表
     */
    @GetMapping("/order/check")
    @ApiOperation("选单校验")
    public BaseResult<Object> orderCheck(@RequestParam(value = "orderId") Long orderId) {
        return pmProductionEntryService.orderCheck(orderId);
    }

    /**
     * 选产品
     *
     * @param selVo 生产入库单选产品查询入参
     * @return 选产品
     */
    @PostMapping("/selectPd")
    @ApiOperation("选产品")
    public BaseResult<Page<PmProductionEntryProduct>> selectPd(@RequestBody WmsOrderProductSelVo selVo) {
        return BaseResult.ofSuccess(pmProductionEntryService.selectPd(selVo));
    }

    /**
     * 送检
     *
     * @param upsertVo 入参
     * @return 是否成功
     */
    @PostMapping("/inspection")
    @ApiOperation("送检")
    @SysLog(value = "送检", logType = LogEnumType.UPDATE)
    public BaseResult<Object> sendInspection(@RequestBody @Validated PmProductionEntryUpsertVo upsertVo) {
        return pmProductionEntryService.sendInspection(upsertVo);
    }

    /**
     * 获取是否开启超量入库
     *
     * @return true开启false否
     */
    @ApiOperation("获取是否开启超量入库")
    @PostMapping("/excessStorageParams")
    public BaseResult<Boolean> getExcessStorageParams() {
        return pmProductionEntryService.getExcessStorageParams();
    }

    /**
     * 获取是否开启质检
     *
     * @return true开启false否
     */
    @ApiOperation("获取是否开启质检")
    @PostMapping("/inQualityParams")
    public BaseResult<Boolean> getInQualityParams() {
        return BaseResult.ofSuccess(pmProductionEntryService.getInQualityParams());
    }

    /**
     * 查询源制单人列表
     *
     * @return 详情
     */
    @ApiOperation("查询源制单人列表")
    @PostMapping("/sourceCreator")
    public BaseResult<List<SysUserListVo>> getSourceCreate(
            @RequestBody PmProductionEntryReqVo wmsProductionEntry) {
        return pmProductionEntryService.getSourceCreate(wmsProductionEntry);
    }

    /**
     * 查询制单人列表
     *
     * @return 详情
     */
    @ApiOperation("查询制单人列表")
    @PostMapping("/prepared")
    public BaseResult<List<SysUserListVo>> getPrepared(
            @RequestBody PmProductionEntryReqVo wmsProductionEntry) {
        return pmProductionEntryService.getPrepared(wmsProductionEntry);
    }

    @ApiOperation("查询协作人人列表")
    @PostMapping("/cooper")
    public BaseResult<List<SysUserListVo>> cooper(
            @RequestBody PmProductionEntryReqVo wmsProductionEntry) {
        return pmProductionEntryService.cooper(wmsProductionEntry);
    }

    @ApiOperation("查询创建人列表")
    @PostMapping("/creator")
    public BaseResult<List<SysUserListVo>> creator(
            @RequestBody PmProductionEntryReqVo wmsProductionEntry) {
        return pmProductionEntryService.creator(wmsProductionEntry);
    }

    /**
     * 列表查询
     *
     * @param wmsProductionEntry 筛选条件
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "查询生产入库单基础信息表列表")
    @SysLog(value = "查询生产入库单基础信息表列表", logType = LogEnumType.QUERY)
    public BaseResult<Page<PmProductionEntryPageRespVo>> getWmsProductionEntryList(
            @RequestBody PmProductionEntryReqVo wmsProductionEntry) {
        return pmProductionEntryService.getWmsProductionEntryByList(wmsProductionEntry);
    }

    /**
     * 分页查询生产入库单的产品信息
     *
     * @param id 入库单id
     * @return 生产入库单产品信息分页列表
     */
    @ApiOperation("分页查询生产入库单产品信息分页列表")
    @PostMapping("/productPage/{id}")
    public BaseResult<Page<PmProductionEntryProduct>> getProductPageByEntryId(
            @PathVariable("id") Long id, @RequestBody PageVO pageVO) {
        return pmProductionEntryService.getProductPage(id, pageVO);
    }

    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("/{id}")
    @ApiOperation(value = "查询生产入库单基础信息表详情")
    @SysLog(value = "查询生产入库单基础信息表详情", logType = LogEnumType.QUERY)
    public BaseResult<PmProductionEntryDetailRespVo> getInfo(@PathVariable("id") Long id) {
        return pmProductionEntryService.getInfo(id);
    }

    /**
     * 新增数据
     *
     * @param wmsProductionEntryVo 实体
     * @return 新增结果
     */
    @PostMapping("/add")
    @ApiOperation(value = "新增生产入库单基础信息表")
    @SysLog(value = "新增生产入库单基础信息表", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@Valid @RequestBody PmProductionEntryUpsertVo wmsProductionEntryVo) {
        return pmProductionEntryService.add(wmsProductionEntryVo, wmsProductionEntryVo.getEntry().getSource());
    }

    /**
     * 编辑数据
     *
     * @param wmsProductionEntryVo 实体
     * @return 编辑结果
     */
    @PostMapping("edit/{id}")
    @ApiOperation(value = "修改生产入库单基础信息表")
    @SysLog(value = "修改生产入库单基础信息表", logType = LogEnumType.UPDATE)
    public BaseResult<Object> edit(@PathVariable("id") Long id, @Validated({UpdateGroup.class}) @RequestBody PmProductionEntryUpsertVo wmsProductionEntryVo) {
        return pmProductionEntryService.edit(id, wmsProductionEntryVo);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping("/delete")
    @ApiOperation(value = "删除生产入库单基础信息表")
    @SysLog(value = "删除生产入库单基础信息表", logType = LogEnumType.DEL)
    public BaseResult<Boolean> delete(@RequestBody List<Long> idList) {
        return pmProductionEntryService.delete(idList);
    }

    /**
     * 提交生产入库单(只能单个提交审核)
     *
     * @param upsertVo 生产入库单提交审核入参对象
     * @return 提交的订单数
     */
    @ApiOperation("提交生产入库单")
    @PostMapping("/submit")
    @SysLog(value = "提交生产入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@Validated({SubmitGroup.class, UpdateGroup.class})
                                     @RequestBody PmProductionEntryUpsertVo upsertVo) {
        return pmProductionEntryService.submit(upsertVo);
    }

    /**
     * 取消提交生产入库单(只能单个取消)
     *
     * @param id 主键
     * @return 结果
     */
    @ApiOperation("取消提交生产入库单")
    @PostMapping("/countermandSubmit")
    @SysLog(value = "取消提交生产入库单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> countermandSubmit(@RequestParam("id") Long id) {
        return pmProductionEntryService.countermandSubmit(id);
    }

    /**
     * 生产订单-生产入库单跟踪记录
     *
     * @param productionId 生产订单id
     * @return {@link BaseResult }<{@link WmsEntryTraceProductVo }>
     */
    @ApiOperation("生产任务单订单-生产入库单跟踪记录")
    @GetMapping("/trace/record/{purchaseId}")
    public BaseResult<List<WmsEntryTraceProductVo>> traceRecord(@PathVariable("purchaseId") Long productionId) {
        return BaseResult.ofSuccess(pmProductionEntryService.traceRecord(productionId));
    }

    @ApiOperation("生产任务单协作人调整")
    @PostMapping("/update/coordinator")
    @SysLog(value = "生产任务单协作人调整", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody PmProductionEntryBatchEditReqVo reqVo) {
        return pmProductionEntryService.updateBatchCoordinator(reqVo);
    }


    // 临时入口-逆向测试

    /**
     * 根据生产订单获取入库单制单人数据集合
     *
     * @param sourceOrderIds 生产订单id集合
     * @return 制单人数据集合
     */
    @PostMapping("/cancel/creator")
    @ApiOperation("临时入口-逆向测试-根据生产订单获取入库单制单人数据集合")
    public BaseResult<List<BizOrderCreatorVO>> getOrderCreatorList(@RequestBody Set<Long> sourceOrderIds) {
        Boolean excludeCompleted = false;
        return BaseResult.ofSuccess(pmProductionEntryCancelService.getOrderCreatorList(sourceOrderIds, excludeCompleted));
    }

    /**
     * 作废校验：库存校验
     *
     * @param sourceOrderIds 采购、生产订单id集合
     */
    @PostMapping("/cancel/check/inv")
    @ApiOperation("临时入口-逆向测试-作废校验：库存校验")
    public BaseResult<Object> checkInv(@RequestBody Set<Long> sourceOrderIds) {
        pmProductionEntryCancelService.checkInv(sourceOrderIds);
        return BaseResult.ofSuccess();
    }

    /**
     * 入库单冻结
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @PostMapping("/cancel/freeze")
    @ApiOperation("临时入口-逆向测试-入库单冻结")
    public BaseResult<Object> freezeOrderWithBackward(@RequestBody Set<Long> sourceOrderIds) {
        pmProductionEntryCancelService.freezeOrderWithBackward(sourceOrderIds);
        return BaseResult.ofSuccess();

    }

    /**
     * 入库单解冻
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @PostMapping("/cancel/unfreeze")
    @ApiOperation("临时入口-逆向测试-入库单解冻")
    public BaseResult<Object> unFreezeOrderWithBackward(@RequestBody Set<Long> sourceOrderIds) {
        pmProductionEntryCancelService.unFreezeOrderWithBackward(sourceOrderIds);
        return BaseResult.ofSuccess();
    }

    /**
     * 入库单作废
     *
     * @param sourceOrderIds 采购、生产订单ids
     */
    @PostMapping("/cancel/cancel")
    @ApiOperation("临时入口-逆向测试-入库单作废")
    public BaseResult<Object> updateEntryCancel(@RequestBody Set<Long> sourceOrderIds) {
        BizOrderOperateTypeEnum operateTypeEnum = BizOrderOperateTypeEnum.CANCEL;
        pmProductionEntryCancelService.doCancelOrder(sourceOrderIds, operateTypeEnum);
        return BaseResult.ofSuccess();
    }

    @PostMapping("/cancel/check/revoke")
    @ApiOperation("临时入口-逆向测试-入库单作废-检查是否可撤回")
    public BaseResult<Boolean> checkRevoke(@RequestBody List<Long> sourceOrderIds) {
        return BaseResult.ofSuccess(pmProductionEntryCancelService.checkRevoke(sourceOrderIds));
    }

    /**
     * 根据生产订单获取未完成以及执行中入库单制单人数据集合（关闭调用）
     *
     * @param sourceOrderIds 采购、生产订单id集合
     * @return 制单人数据集合
     */
    @PostMapping("/cancel/close/creator")
    @ApiOperation("临时入口-逆向测试-根据生产订单获取未完成以及执行中入库单制单人数据集合（关闭调用）")
    public BaseResult<List<BizOrderCreatorVO>> getCloseSourceOrderCreatorList(@RequestBody Set<Long> sourceOrderIds) {
        return BaseResult.ofSuccess(pmProductionEntryCancelService.getCloseSourceOrderCreatorList(sourceOrderIds));
    }

    /**
     * 源单据关闭后的入库业务处理
     */
    @PostMapping("/cancel/close")
    @ApiOperation("临时入口-逆向测试-源单据关闭后的入库业务处理")
    public BaseResult<Object> sourceCloseOrderCancel(@RequestBody Set<Long> sourceOrderIds) {
        BizOrderOperateTypeEnum operateTypeEnum = BizOrderOperateTypeEnum.CANCEL;
        pmProductionEntryCancelService.sourceCloseOrderCancel(sourceOrderIds, operateTypeEnum);
        return BaseResult.ofSuccess();
    }

}

