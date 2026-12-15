package com.huake.erp.wms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wms.entity.WmsSettlementBase;
import com.huake.erp.wms.service.WmsSettlementBaseService;
import com.huake.erp.wms.vo.req.WmsSettlementAttachmentReqVo;
import com.huake.erp.wms.vo.req.WmsSettlementListReq;
import com.huake.erp.wms.vo.resp.WmsSettlementDetailRespVo;
import com.huake.erp.wms.vo.resp.WmsSettlementDetailVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;


/**
 * 物流结算单
 *
 * @author wangkai
 * @since 2023-05-25
 */
@RestController
@Api(tags = "物流结算单")
@RequestMapping(ApiUrlConstant.WMS + "settlement")
public class WmsSettlementBaseController {

    @Resource
    private WmsSettlementBaseService wmsSettlementBaseService;

    @PostMapping("/funnel/creator")
    @ApiOperation(value = "获取制单人漏斗数据")
    public BaseResult<Page<SysUser>> getCreatorFunnelData(@RequestBody WmsSettlementListReq req) {
        return wmsSettlementBaseService.getCreatorFunnelData(req);
    }

    @PostMapping("/funnel/carrier")
    @ApiOperation(value = "获取承运商漏斗数据")
    public BaseResult<Page<DownListVo>> getCarrierFunnelData(@RequestBody WmsSettlementListReq req) {
        return wmsSettlementBaseService.getCarrierFunnelData(req);
    }

    /**
     * 列表分页查询
     *
     * @param req 查询参数
     * @return 查询结果
     */
    @PostMapping("list")
    @ApiOperation(value = "列表分页查询")
    public BaseResult<Page<WmsSettlementBase>> page(@RequestBody WmsSettlementListReq req) {
        req.setPaymentStatus(new ArrayList<>());
        return wmsSettlementBaseService.page(req);
    }

    /**
     * 详情查询
     *
     * @param id 主键
     * @return 详情查询
     */
    @PostMapping("detail/{id}")
    @ApiOperation(value = "详情查询")
    public BaseResult<WmsSettlementDetailRespVo> getDetail(@PathVariable Long id) {
        return wmsSettlementBaseService.getDetail(id);
    }

    /**
     * 保存
     *
     * @param detailVo 保存参数
     * @return 结果
     */
    @PostMapping("save")
    @ApiOperation(value = "保存")
    @SysLog(value = "保存", logType = LogEnumType.UPDATE)
    public BaseResult<WmsSettlementBase> save(@RequestBody WmsSettlementDetailVo detailVo) {
        return wmsSettlementBaseService.save(detailVo, false);
    }

    /**
     * 物流结算单提交
     *
     * @param detailVo 保存参数
     * @return 结果
     */
    @PostMapping("submit")
    @ApiOperation(value = "提交")
    @SysLog(value = "提交", logType = LogEnumType.UPDATE)
    public BaseResult<WmsSettlementBase> submit(@RequestBody WmsSettlementDetailVo detailVo) {
        return wmsSettlementBaseService.save(detailVo, true);
    }

    /**
     * 删除
     *
     * @param idList 主键集合
     * @return 删除结果
     */
    @PostMapping("delete")
    @ApiOperation(value = "删除")
    @SysLog(value = "删除", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> idList) {
        return wmsSettlementBaseService.delete(idList);
    }

    /**
     * 生成付款申请单
     *
     * @param idList 物流结算单ID集合
     * @return 结果
     */
    @PostMapping("to_payment_apply_order")
    @ApiOperation(value = "生成付款申请单")
    @SysLog(value = "生成付款申请单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> settlementToPaymentApplyOrder(@RequestBody List<Long> idList) {
        return wmsSettlementBaseService.settlementToPaymentApplyOrder(idList);
    }

    /**
     * 校验是否可以生成费用报销单
     *
     * @param idList 物流结算单ID集合
     * @return 结果
     */
    @PostMapping("settlementToExpenseApplyValid")
    @ApiOperation(value = "校验是否可以生成费用报销单")
    public BaseResult<List<WmsSettlementBase>> validSettlementToExpenseApply(@RequestBody List<Long> idList) {
        return BaseResult.ofSuccess(wmsSettlementBaseService.validSettlementToExpenseApply(idList));
    }

    /**
     * 生成费用报销单
     *
     * @param idList 物流结算单ID集合
     * @return 结果
     */
    @PostMapping("to_reimbursement_order")
    @ApiOperation(value = "生成费用报销单")
    @SysLog(value = "生成费用报销单", logType = LogEnumType.UPDATE)
    @Deprecated
    public BaseResult<Object> generateExpenseApplyOrder(@RequestBody List<Long> idList) {
        return wmsSettlementBaseService.generateExpenseApplyOrder(idList);
    }

    /**
     * 获取物流结算单的关联订单转费用明细
     *
     * @param settlementIds 物流结算单ID集合
     * @return #{@link FmsExpenseApplyItem}
     */
    @PostMapping("relateOrder2ExpenseItem")
    @ApiOperation(value = "获取物流结算单的关联订单转费用明细")
    public BaseResult<List<FmsExpenseApplyItem>> relateOrder2ExpenseItem(@RequestBody List<Long> settlementIds) {
        return wmsSettlementBaseService.relateOrder2ExpenseItem(settlementIds);
    }

    /**
     * 检查物流结算单源头单据是否已经关闭
     *
     * @param settlementIds 物流结算单id
     * @return {@link BaseResult }<{@link Boolean }>
     */
    @PostMapping("checkSourceBillClosed")
    @ApiOperation(value = "检查物流结算单源头单据是否存在已关闭的")
    public BaseResult<List<WmsSettlementBase>> getSourceBillClosed(@RequestBody List<Long> settlementIds) {
        return BaseResult.ofSuccess(wmsSettlementBaseService.getSourceBillClosed(settlementIds));
    }

    /**
     * 更新附件
     *
     * @param reqVo 附件更新请求
     * @return 结果
     */
    @PostMapping("updateAttachment")
    @ApiOperation(value = "更新附件")
    @SysLog(value = "更新附件", logType = LogEnumType.UPDATE)
    public BaseResult<Object> updateAttachment(@RequestBody WmsSettlementAttachmentReqVo reqVo) {
        return wmsSettlementBaseService.updateAttachment(reqVo);
    }

    @ApiOperation("跟单人列表")
    @PostMapping("/funnel/follower")
    public BaseResult<Page<SysUser>> follower(@RequestBody WmsSettlementListReq queryReq) {
        return wmsSettlementBaseService.follower(queryReq);
    }
}

