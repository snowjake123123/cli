package com.huake.erp.fms.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.service.FmsInvoiceNotificationService;
import com.huake.erp.fms.vo.req.FmsInvNotifySelBillReqVo;
import com.huake.erp.fms.vo.req.FmsInvoiceNotificationReqVo;
import com.huake.erp.fms.vo.req.FmsInvoiceNotificationSendVo;
import com.huake.erp.fms.vo.req.FmsInvoiceNotificationUpsertVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceNotificationDetailVo;
import com.huake.erp.fms.vo.resp.FmsInvoiceNotificationPageVo;
import com.huake.erp.fms.vo.resp.FmsPurchaseListRespVo;
import com.huake.erp.fms.vo.resp.FmsPurchaseProductListVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.validation.UpdateGroup;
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
import javax.validation.Valid;
import java.util.List;

/**
 * 开票通知单基础信息表(FmsInvoiceNotificationOld)表控制层
 *
 * @author kimi
 * @since 2023-06-10
 */
@RestController
@Api(tags = "开票通知单")
@RequestMapping(ApiUrlConstant.FMS + "invoiceNotification")
public class FmsInvoiceNotificationController {
    /**
     * 服务对象
     */
    @Resource
    private FmsInvoiceNotificationService fmsInvoiceNotificationService;

    @ApiOperation(value = "获取可关联来源单据下拉列表")
    @PostMapping("/relSourceBill/list")
    public BaseResult<Page<FmsPurchaseListRespVo>> getSelectOrderList(@RequestBody FmsInvNotifySelBillReqVo reqVo) {
        return BaseResult.ofSuccess(fmsInvoiceNotificationService.getSelectOrderList(reqVo));
    }

    /**
     * 获取制单人
     *
     * @return 查询结果
     */
    @ApiOperation("获取可关联来源单据下拉列表- 制单人动态漏斗")
    @PostMapping("/relSourceBill/funnel/creators")
    public BaseResult<Page<SysUser>> getSelectOrderFunnelCreators(@RequestBody FmsInvNotifySelBillReqVo reqVo) {
        return BaseResult.ofSuccess(fmsInvoiceNotificationService.getSelectOrderFunnelCreators(reqVo));
    }

    @ApiOperation(value = "获取关联来源单据产品及费用信息")
    @PostMapping("/relSourceBill/detail/{relOrderId}")
    public BaseResult<FmsPurchaseProductListVo> getRelOrderSelectProductAndCostInfo(@PathVariable Long relOrderId) {
        return BaseResult.ofSuccess(fmsInvoiceNotificationService.getRelOrderSelectProductAndCostInfo(relOrderId));
    }

    @ApiOperation(value = "按采购订单填充开票通知单新增页面数据（母单按子单展开多卡片）")
    @PostMapping("/relSourceBill/fill/{relOrderId}")
    public BaseResult<FmsInvoiceNotificationUpsertVo> fillRelCardByPurchaseOrder(@PathVariable Long relOrderId) {
        return BaseResult.ofSuccess(fmsInvoiceNotificationService.fillRelCardByPurchaseOrder(relOrderId));
    }

    /**
     * 列表查询
     *
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "查询列表")
    public BaseResult<Page<FmsInvoiceNotificationPageVo>> findPage(@RequestBody FmsInvoiceNotificationReqVo reqVo) {
        return fmsInvoiceNotificationService.findPage(reqVo);
    }

    /**
     * 列表查询
     *
     * @return 查询结果
     */
    @PostMapping("list/funnel/creators")
    @ApiOperation(value = "查询列表")
    public BaseResult<Page<SysUser>> creatorFunnel(@RequestBody FmsInvoiceNotificationReqVo reqVo) {
        return fmsInvoiceNotificationService.creatorFunnel(reqVo);
    }


    /**
     * 通过主键查询单条数据
     *
     * @param id 主键
     * @return 单条数据
     */
    @GetMapping("detail/{id}")
    @ApiOperation(value = "查询详情")
    public BaseResult<FmsInvoiceNotificationDetailVo> getDetail(@PathVariable Long id) {
        return fmsInvoiceNotificationService.getDetail(id);
    }

    /**
     * 新增数据
     *
     * @param upsertVo 实体
     * @return 新增结果
     */
    @PostMapping("insert")
    @ApiOperation(value = "新增")
    @SysLog(value = "新增", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@Valid @RequestBody FmsInvoiceNotificationUpsertVo upsertVo) {
        return fmsInvoiceNotificationService.insert(upsertVo);
    }

    /**
     * 编辑数据
     *
     * @param upsertVo 实体
     * @return 编辑结果
     */
    @PostMapping("update")
    @ApiOperation(value = "修改")
    @SysLog(value = "修改", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@RequestBody @Validated(UpdateGroup.class)  FmsInvoiceNotificationUpsertVo upsertVo) {
        return fmsInvoiceNotificationService.update(upsertVo);
    }

    /**
     * 删除数据
     *
     * @param idList 主键
     * @return 删除是否成功
     */
    @PostMapping("delete")
    @ApiOperation(value = "删除开票通知单基础信息表")
    @SysLog(value = "删除开票通知单基础信息表", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return fmsInvoiceNotificationService.delete(idList);
    }

    /**
     * 删除数据
     *
     * @param sendDTO 主键
     * @return 删除是否成功
     */
    @PostMapping("update/sendStatus")
    @ApiOperation(value = "邮件发送成功 状态变更")
    @SysLog(value = "邮件发送成功 状态变更", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateSendStatus(@RequestBody FmsInvoiceNotificationSendVo sendDTO) {
        return fmsInvoiceNotificationService.updateSendStatus(sendDTO);
    }

}

