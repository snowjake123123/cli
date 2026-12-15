package com.huake.erp.business.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.service.BizExportOrderBaseFunnelService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizExportOrderFileService;
import com.huake.erp.business.service.BizExportOrderProcessService;
import com.huake.erp.business.vo.req.BizExportOrderCoordinatorReqVo;
import com.huake.erp.business.vo.req.BizExportOrderHistoryPriceReqVo;
import com.huake.erp.business.vo.req.BizExportOrderSelVo;
import com.huake.erp.business.vo.req.BizExportOrderUpsertVo;
import com.huake.erp.business.vo.req.BizMarkEditVo;
import com.huake.erp.business.vo.req.BizOrderTransPlanEditVo;
import com.huake.erp.business.vo.resp.BizExportMarkVo;
import com.huake.erp.business.vo.resp.BizExportOrderDetailVo;
import com.huake.erp.business.vo.resp.BizExportOrderHistoryPriceRespVo;
import com.huake.erp.business.vo.resp.BizExportOrderVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductCountResp;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.user.entity.SysUser;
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
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

/**
 * 出口订单基础信息 服务类
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Api(tags = "出口订单")
@RestController
@RequestMapping(ApiUrlConstant.BIZ + "export/order/base")
@Slf4j
public class BizExportOrderBaseController {

    @Resource
    private BizExportOrderBaseService bizExportOrderBaseService;
    @Resource
    private BizExportOrderProcessService bizExportOrderProcessService;
    @Resource
    private BizExportOrderFileService bizExportOrderFileService;
    @Resource
    private BizExportOrderBaseFunnelService bizExportOrderBaseFunnelService;

    @ApiOperation("出口订单分页查询-漏斗【部门】")
    @PostMapping("/funnelDept")
    public BaseResult<Page<DeptIdName>> funnelDept(@RequestBody BizExportOrderSelVo orderSelVo) {
        return bizExportOrderBaseFunnelService.funnelDept(orderSelVo);
    }

    @ApiOperation("出口订单分析表-漏斗【部门】")
    @PostMapping("/sale/funnelDept")
    public BaseResult<List<DeptIdName>> saleFunnelDept(@RequestBody BizExportOrderSelVo orderSelVo) {
        return BaseResult.ofSuccess(bizExportOrderBaseFunnelService.saleFunnelDept(orderSelVo));
    }

    /**
     * 获取列表分页数据数据 未完成
     *
     * @return 分页数据
     */
    @ApiOperation("出口订单-获取列表分页数据数据")
    @PostMapping("/page")
    public BaseResult<Page<BizExportOrderVo>> pageExportOrderBaseTodo(@RequestBody BizExportOrderSelVo orderSelVo) {
        return bizExportOrderBaseService.pageExportOrderBase(orderSelVo);
    }

    @ApiOperation("出口订单列表相关数量")
    @PostMapping("/page/num")
    public BaseResult<BizSaleOrderProductCountResp> findListCorrelationQuantity(@RequestBody BizExportOrderSelVo orderSelVo) {
        return bizExportOrderBaseService.findListCorrelationQuantity(orderSelVo);
    }

    /**
     * 制单人列表
     *
     * @return 制单人列表
     */
    @ApiOperation("制单人列表")
    @PostMapping("/creators")
    public BaseResult<Page<SysUser>> creators(@RequestBody BizExportOrderSelVo orderSelVo) {
        return bizExportOrderBaseFunnelService.creators(orderSelVo);
    }

    /**
     * 出口订单分析表-漏斗【部门】
     */
    @ApiOperation("出口订单分析表-漏斗【制单人】")
    @PostMapping("/sale/funnel/creator")
    public BaseResult<List<SysUser>> saleFunnelCreator(@RequestBody BizExportOrderSelVo orderSelVo) {
        return bizExportOrderBaseFunnelService.saleFunnelCreator(orderSelVo);
    }

    /**
     * 创建人列表
     */
    @ApiOperation("创建人列表")
    @PostMapping("/founder")
    public BaseResult<Page<SysUser>> findFounder(@RequestBody BizExportOrderSelVo orderSelVo) {
        return bizExportOrderBaseFunnelService.findFounder(orderSelVo);
    }

    /**
     * 协作人列表
     */
    @ApiOperation("协作人列表")
    @PostMapping("/cooperation")
    public BaseResult<Page<SysUser>> cooperation(@RequestBody BizExportOrderSelVo orderSelVo) {
        return bizExportOrderBaseFunnelService.cooperation(orderSelVo);
    }

    @ApiOperation("跟单人列表")
    @PostMapping("/follower")
    public BaseResult<Page<SysUser>> follower(@RequestBody BizExportOrderSelVo reqVo) {
        return bizExportOrderBaseFunnelService.follower(reqVo);
    }

    /**
     * 客户分管人
     */
    @ApiOperation("客户分管人列表")
    @PostMapping("/customer/charge/user")
    public BaseResult<Page<SysUser>> customerChargeUser(@RequestBody BizExportOrderSelVo orderSelVo) {
        return bizExportOrderBaseFunnelService.customerChargeUser(orderSelVo);
    }

    /**
     * 出口订单-新增
     *
     * @param orderUpsertVo 订单新增数据
     * @return 返回数据
     */
    @ApiOperation("出口订单-新增")
    @PostMapping("/insert")
    @SysLog(value = "出口订单-新增", logType = LogEnumType.INSERT)
    public BaseResult<String> insert(@Valid @RequestBody BizExportOrderUpsertVo orderUpsertVo) {
        return bizExportOrderBaseService.prepareInsert(orderUpsertVo, Collections.emptyList());
    }

    /**
     * 出口订单-根据id获取详细信息
     *
     * @param id 主键id
     * @return 出口订单详细信息
     */
    @ApiOperation("出口订单-根据id获取详细信息")
    @GetMapping("/detail/{id}")
    public BaseResult<BizExportOrderDetailVo> getOrderById(@PathVariable("id") Long id, @RequestParam(required = false) String version) {
        return bizExportOrderBaseService.getOrderById(id, version);
    }

    /**
     * 出口订单 根据订单id获取唛头信息
     *
     * @param id 主键id
     * @return 唛头信息
     */
    @ApiOperation("出口订单-根据id获取唛头信息")
    @GetMapping("/detail/mark/{id}")
    public BaseResult<BizExportMarkVo> getMarkById(@PathVariable("id") Long id) {
        return BaseResult.ofSuccess(bizExportOrderBaseService.getMarkById(id));
    }

    /**
     * 出口订单 - 出口订单唛头信息调整
     *
     * @param bizMarkEditVo 出口订单唛头信息修改
     * @return 是否更新成功
     */
    @ApiOperation("出口订单-修改唛头信息")
    @PostMapping("/edit/mark")
    public BaseResult<Object> editMark(@RequestBody @Validated BizMarkEditVo bizMarkEditVo) {
        return bizExportOrderBaseService.editMark(bizMarkEditVo);
    }

    /**
     * 出口订单 根据订单id运输方案信息
     *
     * @param id 主键id
     * @return 运输方案
     */
    @ApiOperation("出口订单-根据id获取运输方案信息")
    @GetMapping("/detail/trans/plan/{id}")
    public BaseResult<List<BizOrderTransPlanCard>> getTransPlanById(@PathVariable("id") Long id) {
        return bizExportOrderBaseService.getTransPlanById(id);
    }

    /**
     * 出口订单 - 出口订单运输信息更新
     *
     * @param transPlanEditVo 出口订单运输方案
     * @return 是否更新成功
     */
    @ApiOperation("出口订单-修改运输方案信息")
    @PostMapping("/edit/trans/plan")
    public BaseResult<Object> editTransPlan(@RequestBody @Validated BizOrderTransPlanEditVo transPlanEditVo) {
        return bizExportOrderBaseService.editTransPlan(transPlanEditVo);
    }

    /**
     * 出口订单-修改
     *
     * @param orderUpsertVo 订单修改数据局
     * @return 返回数据
     */
    @ApiOperation("出口订单-修改")
    @PostMapping("/edit")
    @SysLog(value = "出口订单-修改", logType = LogEnumType.UPDATE)
    public BaseResult<String> edit(@Valid @RequestBody BizExportOrderUpsertVo orderUpsertVo) {
        return bizExportOrderBaseService.edit(orderUpsertVo);
    }

    /**
     * 出口订单-删除操作
     *
     * @param idList 主键集合
     * @return 返回删除的数量
     */
    @ApiOperation("出口订单-删除操作")
    @PostMapping("/delete")
    @SysLog(value = "出口订单-删除操作", logType = LogEnumType.DEL)
    public BaseResult<Integer> delete(@RequestBody List<Long> idList) {
        return bizExportOrderBaseService.delete(idList);
    }

    /**
     * 出口订单-作废
     *
     * @param idList 出口订单-作废
     * @return 返回作废的数量
     */
    @ApiOperation("出口订单-作废")
    @PostMapping("/to/void")
    @SysLog(value = "出口订单-作废", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> tovoid(@RequestBody List<Long> idList) {
        return bizExportOrderBaseService.toVoid(idList);
    }

    /**
     * 出口订单-取消作废
     *
     * @param idList 出口订单-取消作废
     * @return 返回取消作废的数量
     */
    @ApiOperation("出口订单-取消作废")
    @PostMapping("/cancel/void")
    @SysLog(value = "出口订单-作废", logType = LogEnumType.UPDATE)
    public BaseResult<Integer> cancelVoid(@RequestBody List<Long> idList) {
        return bizExportOrderBaseService.cancelVoid(idList);
    }

    /**
     * 出口订单-产品历史价查询
     *
     * @param historyPriceReqVo 产品历史价查询条件
     * @return 产品历史价
     */
    @ApiOperation("出口订单-产品历史价查询")
    @PostMapping("/history/price")
    public BaseResult<Page<BizExportOrderHistoryPriceRespVo>> getHistoryProductPrice(
            @RequestBody BizExportOrderHistoryPriceReqVo historyPriceReqVo) {
        return bizExportOrderBaseService.getHistoryProductPrice(historyPriceReqVo);
    }

    /**
     * 审批
     *
     * @param orderUpsertVo 出口订单-发起流程提交
     * @return 是否发起成功
     */
    @ApiOperation("审批")
    @PostMapping("/approval")
    @SysLog(value = "审批", logType = LogEnumType.UPDATE)
    public BaseResult<? extends Object> approval(@Validated(value = {UpdateGroup.class}) @RequestBody
                                                 BizExportOrderUpsertVo orderUpsertVo) {
        return bizExportOrderProcessService.approval(orderUpsertVo);
    }

    /**
     * 取消审批
     *
     * @param id 出口订单-取消审批
     * @return 是否发起成功
     */
    @ApiOperation("取消审批")
    @PostMapping("/cancel/approval/{id}")
    @SysLog(value = "取消审批", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelApproval(@PathVariable("id") Long id) {
        return bizExportOrderProcessService.cancelApproval(id);
    }

    /**
     * 提交
     *
     * @param orderUpsertVo 提交
     * @return 是否发起成功
     */
    @ApiOperation("提交")
    @PostMapping("/submit")
    @SysLog(value = "提交", logType = LogEnumType.UPDATE)
    public BaseResult<?> submit(@Validated(value = {UpdateGroup.class}) @RequestBody
                                               BizExportOrderUpsertVo orderUpsertVo) {
        return bizExportOrderProcessService.submit(orderUpsertVo);
    }

    /**
     * 出口订单导入
     *
     * @param file 文件
     * @return 导入结果
     */
    @ApiOperation("出口订单导入")
    @PostMapping("import")
    public BaseResult<Object> importFile(@RequestParam("file") MultipartFile file) throws IOException {
        return bizExportOrderFileService.excelImport(file);
    }

    /**
     * 出口订单数据导出
     */
    @ApiOperation("出口订单数据导出")
    @PostMapping("export")
    public void export(@RequestBody BizExportOrderSelVo orderSelVo, HttpServletResponse response) throws IOException {
        bizExportOrderFileService.excelExport(orderSelVo, response);
    }

    @ApiOperation("标记直发")
    @PostMapping("/mark/direct/shipment/{id}")
    @SysLog(value = "标记直发", logType = LogEnumType.UPDATE)
    public BaseResult<Object> markedDirectShipments(@PathVariable("id") Long id) {
        return bizExportOrderBaseService.markedDirectShipments(id);
    }

    @ApiOperation("取消标记直发")
    @PostMapping("/unflag/direct/shipment/{id}")
    @SysLog(value = "取消标记直发", logType = LogEnumType.UPDATE)
    public BaseResult<Object> unflagDirectShipments(@PathVariable("id") Long id) {
        return bizExportOrderBaseService.unflagDirectShipments(id);
    }

    @ApiOperation("出口订单协调人调整")
    @PostMapping("/update/coordinator")
    @SysLog(value = "出口订单协调人调整", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateBatchCoordinator(@RequestBody BizExportOrderCoordinatorReqVo reqVo) {
        return bizExportOrderBaseService.updateBatchCoordinator(reqVo);
    }

    @PostMapping("/uploadFile")
    @ApiOperation(value = "出口订单-上传附件")
    @SysLog(value = "出口订单-上传附件", logType = LogEnumType.INSERT)
    public BaseResult<List<BizFileResp>> uploadFile(@RequestBody List<BizFileReq> fileReq) {
        return bizExportOrderBaseService.uploadFile(fileReq);
    }

    @PostMapping("/deleteFile")
    @ApiOperation(value = "出口订单-删除附件")
    @SysLog(value = "出口订单-删除附件", logType = LogEnumType.DEL)
    public BaseResult<String> deleteFile(@RequestBody List<BizFileReq> fileReq) {
        return bizExportOrderBaseService.deleteFile(fileReq);
    }
}
