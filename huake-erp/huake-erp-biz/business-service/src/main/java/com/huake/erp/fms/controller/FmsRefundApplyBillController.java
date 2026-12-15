package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.service.FmsRefundApplyBillService;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.req.FmsRefundApplyBillBaseReqVo;
import com.huake.erp.fms.vo.req.FmsRefundApplyBillBaseVo;
import com.huake.erp.fms.vo.req.FmsRefundRecordPageVo;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.fms.vo.resp.FmsRefundApplyBillBaseDetailVo;
import com.huake.erp.fms.vo.resp.FmsRefundApplyBillBasePageVo;
import com.huake.erp.fms.vo.resp.FmsRefundRecordRespVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 退款申请单接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-29
 */
@Api(tags = "退款申请单接口")
@RestController
@RequestMapping(ApiUrlConstant.FMS + "refund/apply")
public class FmsRefundApplyBillController {

    @Resource
    private FmsRefundApplyBillService refundApplyBillService;

    /**
     * 新增
     *
     * @param refundApplyBillBaseVo 退款申请单基础信息
     * @return 是否成功
     */
    @ApiOperation("新增")
    @PostMapping("/insert")
    @SysLog(value = "新增退款申请单", logType = LogEnumType.INSERT)
    public BaseResult<Object> insert(@RequestBody FmsRefundApplyBillBaseVo refundApplyBillBaseVo) {
        return refundApplyBillService.insert(refundApplyBillBaseVo);
    }

    /**
     * 删除
     *
     * @param ids 退款申请单id集合
     * @return 是否成功
     */
    @ApiOperation("删除")
    @PostMapping("/delete")
    @SysLog(value = "删除退款申请单", logType = LogEnumType.DEL)
    public BaseResult<Object> delete(@RequestBody List<Long> ids) {
        return refundApplyBillService.delete(ids);
    }

    /**
     * 修改
     *
     * @param id                    退款申请单id
     * @param refundApplyBillBaseVo 修改参数实体类
     * @return 是否成功
     */
    @ApiOperation("修改")
    @PostMapping("/update/{id}")
    @SysLog(value = "修改退款申请单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> update(@PathVariable("id") Long id,
                                     @RequestBody FmsRefundApplyBillBaseVo refundApplyBillBaseVo) {
        return refundApplyBillService.edit(id, refundApplyBillBaseVo);
    }

    /**
     * 列表
     *
     * @param reqVo 查询参数
     * @return 退款申请单列表
     */
    @ApiOperation("列表")
    @PostMapping("/list")
    public BaseResult<Page<FmsRefundApplyBillBasePageVo>> findList(@RequestBody FmsRefundApplyBillBaseReqVo reqVo) {
        return refundApplyBillService.listRefundApplyBill(reqVo);
    }

    /**
     * 详情
     *
     * @param id 退款申请单id
     * @return 退款申请单详情
     */
    @ApiOperation("详情")
    @PostMapping("/get/{id}")
    public BaseResult<FmsRefundApplyBillBaseDetailVo> findById(@PathVariable("id") Long id) {
        return refundApplyBillService.getRefundApplyBill(id);
    }

    /**
     * 提交
     *
     * @param id                    退款申请单id
     * @param refundApplyBillBaseVo 提交时的退款申请单数据
     * @return 是否成功
     */
    @ApiOperation("提交")
    @PostMapping("/submit/{id}")
    @SysLog(value = "提交退款申请单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> submit(@PathVariable("id") Long id,
                                     @RequestBody FmsRefundApplyBillBaseVo refundApplyBillBaseVo) {
        return refundApplyBillService.submit(id, refundApplyBillBaseVo);
    }

    /**
     * 取消提交
     *
     * @param id 退款申请单id
     * @return 是否成功
     */
    @ApiOperation("取消提交")
    @PostMapping("/cancel/{id}")
    @SysLog(value = "取消提交退款申请单", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancel(@PathVariable("id") Long id) {
        return refundApplyBillService.cancel(id);
    }

    /**
     * 选单
     *
     * @param applyBillSelectBillReqVo 查询参数
     * @return 销售订单列表
     */
    @ApiOperation("选单")
    @PostMapping("/choice_bill")
    public BaseResult<Page<FmsApplyBillSelectBillPageVO>> choiceBill(
            @RequestBody FmsApplyBillSelectBillReqVO applyBillSelectBillReqVo) {
        return refundApplyBillService.choiceBill(applyBillSelectBillReqVo);
    }

    /**
     * 退款记录
     *
     * @param pageVO 分页模型
     * @return 退款记录列表
     */
    @ApiOperation("退款记录")
    @PostMapping("/refund_record")
    public BaseResult<Page<FmsRefundRecordRespVo>> refundRecord(@RequestBody FmsRefundRecordPageVo pageVO) {
        return refundApplyBillService.pageRefundRecord(pageVO);
    }

}
