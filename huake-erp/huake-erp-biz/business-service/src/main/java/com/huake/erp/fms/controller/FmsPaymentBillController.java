package com.huake.erp.fms.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsPaymentRelationBill;
import com.huake.erp.fms.service.FmsPaymentBillBaseService;
import com.huake.erp.fms.service.redflush.FmsPaymentRedFlushService;
import com.huake.erp.fms.vo.redflush.FmsPaymentRedConfirmDTO;
import com.huake.erp.fms.vo.redflush.FmsPaymentRedFlushPopDetailVO;
import com.huake.erp.fms.vo.redflush.FmsPaymentSubOrderVO;
import com.huake.erp.fms.vo.req.FmsPaymentBillReqVo;
import com.huake.erp.fms.vo.req.FmsPaymentBillVo;
import com.huake.erp.fms.vo.resp.FmsPaymentBillDetailVo;
import com.huake.erp.fms.vo.resp.FmsPaymentBillListVo;
import com.huake.erp.fms.vo.resp.FmsPaymentBillUserInfoVo;
import com.huake.erp.fms.vo.resp.cancel.FmsBillCheckCancelVo;
import com.huake.erp.log.annotation.SysLog;
import com.huake.erp.log.util.LogEnumType;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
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
 * 付款单接口
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-29
 */
@Api(tags = "付款单接口")
@RestController
@RequestMapping(ApiUrlConstant.FMS + "payment")
public class FmsPaymentBillController {

    /**
     * 付款单服务
     */
    @Resource
    private FmsPaymentBillBaseService paymentBillBaseService;
    @Resource
    private FmsPaymentRedFlushService fmsPaymentRedFlushService;

    /**
     * 【接口1】红冲前置校验 writeOffCheck
     *
     * @param paymentBillId 付款单主键ID
     * @return 校验通过返回成功，异常抛出业务错误
     * @Desc 单据红冲准入校验：单据状态、权限、源单类型(借款单拦截)、红冲额度、合并单标记
     */
    @ApiOperation("新红冲-前置校验")
    @SysLog(value = "新红冲-前置校验", logType = LogEnumType.QUERY)
    @PostMapping("/write/off/check/{paymentBillId}")
    public BaseResult<Object> writeOffCheck(@PathVariable Long paymentBillId) {
        fmsPaymentRedFlushService.writeOffCheck(paymentBillId);
        return BaseResult.ofSuccess();
    }

    /**
     * 【接口2】合并单子单弹窗查询 writeOffSubOrder
     *
     * @param paymentBillId 付款单ID
     * @return 子单集合：applyId、applyCode、is_all_redReverse
     * @Desc 付款单为合并母单时，查询所有关联子单，统计子单是否全部红冲、已全红冲子单前端置灰不可选
     */
    @ApiOperation("新红冲-子单弹窗(合并单专用)")
    @SysLog(value = "新红冲-子单弹窗", logType = LogEnumType.QUERY)
    @PostMapping("/write/off/subOrder/{paymentBillId}")
    public BaseResult<List<FmsPaymentSubOrderVO>> writeOffSubOrder(@PathVariable Long paymentBillId) {
        return BaseResult.ofSuccess(fmsPaymentRedFlushService.writeOffSubOrder(paymentBillId));
    }

    /**
     * 【接口3】红冲明细预览接口 writeOffInfo
     *
     * @param paymentBillId 付款单ID
     * @return 源单基础信息+明细行、累计已红冲金额
     * @Desc 选中子单/普通单后，加载源单+明细列表；差旅报销单不展示明细仅整单，已红冲明细置灰不可勾选
     */
    @ApiOperation("新红冲-红冲明细弹窗预览")
    @SysLog(value = "新红冲-红冲明细弹窗", logType = LogEnumType.QUERY)
    @PostMapping("/write/off/info/{paymentBillId}")
    public BaseResult<FmsPaymentRedFlushPopDetailVO> writeOffInfo(@PathVariable Long paymentBillId) {
        return BaseResult.ofSuccess(fmsPaymentRedFlushService.writeOffInfo(paymentBillId));
    }

    /**
     * 【接口4】确认执行部分红冲 writeOffPart
     *
     * @param dto 勾选明细入参：源单ID、勾选明细行集合
     * @return 红冲结果
     * @Desc 前端勾选明细提交，开启事务+分布式锁、生成负数红单、更新行标记、累计红冲金额、上游源单、联动发票红冲
     */
    @ApiOperation("新红冲-执行部分红冲(核心落地接口)")
    @SysLog(value = "新红冲-执行部分红冲", logType = LogEnumType.UPDATE)
    @PostMapping("/write/off/part")
    public BaseResult<Object> writeOffPart(@RequestBody FmsPaymentRedConfirmDTO dto) {
        return BaseResult.ofSuccess(fmsPaymentRedFlushService.writeOffPart(dto));
    }

    /**
     * 修改付款单
     *
     * @param id            付款单id
     * @param paymentBillVo 付款单参数实体类
     * @return 是否成功
     */
    @ApiOperation("修改付款单")
    @PostMapping("/update/{id}")
    @SysLog(value = "修改付款单", logType = LogEnumType.UPDATE)
    public BaseResult<String> update(@PathVariable("id") Long id, @RequestBody FmsPaymentBillVo paymentBillVo) {
        return paymentBillBaseService.edit(id, paymentBillVo);
    }

    /**
     * 未完成列表
     * 该接口用于查询付款单列表，支持分页查询
     *
     * @param reqVo 查询参数，包含查询条件、分页信息等
     * @return 付款单列表
     */
    @ApiOperation("列表")
    @PostMapping("/list")
    public BaseResult<Page<FmsPaymentBillListVo>> findList(@RequestBody FmsPaymentBillReqVo reqVo) {
        return paymentBillBaseService.listPaymentBill(reqVo);
    }

    /**
     * 根据id查询付款单详情
     *
     * @param id 付款单id
     * @return 付款单详情
     */
    @ApiOperation("根据id查询付款单详情")
    @PostMapping("/get/{id}")
    public BaseResult<FmsPaymentBillDetailVo> findById(@PathVariable("id") Long id) {
        return paymentBillBaseService.getPaymentBill(id);
    }

    /**
     * 合并付款
     *
     * @param ids 付款单id
     * @return 是否成功
     */
    @ApiOperation("合并付款")
    @PostMapping("/merge")
    @SysLog(value = "合并付款", logType = LogEnumType.UPDATE)
    public BaseResult<String> mergePay(@RequestBody List<Long> ids) {
        return paymentBillBaseService.mergePay(ids);
    }

    /**
     * 提交
     *
     * @param id 付款单id
     * @return 是否成功
     */
    @ApiOperation("提交")
    @PostMapping("/submit/{id}")
    @SysLog(value = "提交", logType = LogEnumType.UPDATE)
    public BaseResult<String> submit(@PathVariable("id") Long id, @RequestBody FmsPaymentBillVo paymentBillVo) {
        return paymentBillBaseService.submit(id, paymentBillVo);
    }

    /**
     * 取消提交
     *
     * @param id 付款单id
     * @return 是否成功
     */
    @ApiOperation("取消提交")
    @PostMapping("/cancel/{id}")
    @SysLog(value = "取消提交", logType = LogEnumType.UPDATE)
    public BaseResult<Object> cancelSubmit(@PathVariable("id") Long id) {
        return paymentBillBaseService.cancelSubmit(id);
    }

    /**
     * 获取单据所有制单人信息 1:未完成，2：已完成
     *
     * @return 制单人信息集合
     */
    @ApiOperation("获取单据所有制单人信息")
    @PostMapping("/list_prepare")
    public BaseResult<List<FmsPaymentBillUserInfoVo>> findPrepareByType() {
        return paymentBillBaseService.listPrepareByType();
    }

    /**
     * 获取单据所有申请人信息
     *
     * @return 制单人信息集合
     */
    @ApiOperation("获取单据所有申请人信息")
    @PostMapping("/list_applicant")
    public BaseResult<List<FmsPaymentBillUserInfoVo>> findApplicantByType() {
        return paymentBillBaseService.listApplicantByType();
    }

    @ApiOperation("漏斗-收款账户")
    @PostMapping("/funnel/account")
    public BaseResult<List<String>> funnelAccountName() {
        return paymentBillBaseService.funnelAccountName();
    }

    @ApiOperation("漏斗-付款账户")
    @PostMapping("/funnel/payment/account")
    public BaseResult<List<String>> funnelPaymentAccountName() {
        return paymentBillBaseService.funnelPaymentAccountName();
    }

    /**
     * 根据id查询付款单关联订单
     *
     * @param id 付款单id
     * @return 关联订单
     */
    @ApiOperation("根据id查询付款单关联订单")
    @GetMapping("/getRelationBill/{id}")
    public BaseResult<List<FmsPaymentRelationBill>> getRelationBillById(@PathVariable("id") Long id) {
        return paymentBillBaseService.getRelationBillById(id);
    }

    @ApiOperation("提交时检查是否有作废/关闭的关联订单")
    @PostMapping("/checkCancelRelationBill")
    public BaseResult<FmsBillCheckCancelVo> checkCancelRelationBill(@RequestBody Long id) {
        return paymentBillBaseService.checkCancelRelationBill(id);
    }

    /**
     * 文件上传
     *
     * @param fileReq 业务附件信息
     * @return 上传文件数量
     */
    @PostMapping("/uploadFile")
    @ApiOperation(value = "上传附件")
    @SysLog(value = "上传附件", logType = LogEnumType.INSERT)
    public BaseResult<String> uploadFile(@RequestBody List<BizFileReq> fileReq) {
        return paymentBillBaseService.uploadFile(fileReq);
    }

    /**
     * 删除附件
     *
     * @param fileReq 附件ids
     * @return 删除成功数量
     */
    @PostMapping("/deleteFile")
    @ApiOperation(value = "删除附件")
    @SysLog(value = "删除附件", logType = LogEnumType.DEL)
    public BaseResult<String> deleteFile(@RequestBody List<BizFileReq> fileReq) {
        return paymentBillBaseService.deleteFile(fileReq);
    }

    @ApiOperation("付款单退回校验")
    @PostMapping("/back/check/{id}")
    public BaseResult<Object> backCheck(@PathVariable("id") Long id) {
        return paymentBillBaseService.backCheck(id);
    }

    @ApiOperation("付款单退回")
    @PostMapping("/back/{id}")
    @SysLog(value = "付款单退回", logType = LogEnumType.DEL)
    public BaseResult<String> back(@PathVariable("id") Long id) {
        return paymentBillBaseService.back(id);
    }

    /**
     * firstId 第一个为母单ID
     * secondId 第二个为子单ID
     *
     * @return 是否成功
     */
    @ApiOperation("是否红冲进项发票")
    @GetMapping("/has/input/invoice")
    public BaseResult<Boolean> hasInputInvoice(@RequestParam Long billId) {
        return paymentBillBaseService.hasInputInvoice(billId);
    }

}
