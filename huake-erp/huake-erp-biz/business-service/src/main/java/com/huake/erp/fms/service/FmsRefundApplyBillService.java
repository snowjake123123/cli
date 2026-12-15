package com.huake.erp.fms.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.enums.BizAfterSaleOrderOtherStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.cancel.IOrderRevokeService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.vo.resp.BizRefundApplyInfosForSaleProfitDTO;
import com.huake.erp.common.annotation.RevokeHandler;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsRefundApplyBillMapper;
import com.huake.erp.fms.entity.FmsApplyBillRelationExpense;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsRefundApplyBillBase;
import com.huake.erp.fms.enums.FmsRefundStatusEnum;
import com.huake.erp.fms.vo.redflush.FmsPaymentRedFlushPopDetailVO;
import com.huake.erp.fms.vo.req.FmsApplyBillSelectBillReqVO;
import com.huake.erp.fms.vo.req.FmsRefundApplyBillBaseReqVo;
import com.huake.erp.fms.vo.req.FmsRefundApplyBillBaseVo;
import com.huake.erp.fms.vo.req.FmsRefundRecordPageVo;
import com.huake.erp.fms.vo.resp.CurrentMonthRefundApplyVo;
import com.huake.erp.fms.vo.resp.FmsApplyBillSelectBillPageVO;
import com.huake.erp.fms.vo.resp.FmsRefundApplyBillBaseDetailVo;
import com.huake.erp.fms.vo.resp.FmsRefundApplyBillBasePageVo;
import com.huake.erp.fms.vo.resp.FmsRefundRecordRespVo;
import com.huake.erp.i18n.util.CommonI18nParamUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.service.WmsOrderRemarkService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 退款申请单服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-06-29
 */
@Slf4j
@Service
@RevokeHandler(billType = BizSourceBillTypeEnum.REFUND_APPLY_BILL)
public class FmsRefundApplyBillService extends ServiceImpl<FmsRefundApplyBillMapper, FmsRefundApplyBillBase> implements IOrderRevokeService {

    @Resource
    private FmsRefundApplyBillService refundApplyBillService;
    /**
     * 申请单关联费用信息服务
     */
    @Resource
    private FmsApplyBillRelationExpenseService applyBillRelationExpenseService;
    /**
     * 申请单关联订单服务
     */
    @Resource
    private FmsApplyBillRelationOrderService applyBillRelationOrderService;
    /**
     * 审核服务
     */
    @Resource
    private ProcessOperation processOperation;
    /**
     * 内销订单服务
     */
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    /**
     * 出口订单服务
     */
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    /**
     * 退款申请单审核触发业务
     */
    @Resource
    private FmsRefundApplyBillApproveService refundApplyBillApproveService;
    /**
     * 订单溯源服务 BizSourceBillTypeEnum
     */
    @Resource
    private WmsOrderTraceService orderTraceService;
    /**
     * 订单备注传递服务
     */
    @Resource
    private WmsOrderRemarkService wmsOrderRemarkService;
    @Resource
    private BizAfterSalesOrderService afterSalesOrderService;
    @Resource
    private FmsPaymentBillBaseService paymentBillBaseService;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    private static void relationExpenseInfoHandle(long id,
                                                  List<FmsApplyBillRelationExpense> applyBillRelationExpenseList,
                                                  FmsApplyBillRelationOrder e) {
//        BigDecimal totalExpense = BigDecimal.ZERO; todo 小数位调整暂时注释
        for (FmsApplyBillRelationExpense i : e.getRelationExpenses()) {
            i.setApplyBillId(id);
            i.setApplyBillType(BizSourceBillTypeEnum.REFUND_APPLY_BILL.getValue());
            i.setRelationBillId(e.getId());
            i.setOrgId(SecurityUtil.getUser().getOrgId());
            if (BigDecimal.ZERO.compareTo(i.getAmount()) > NumberConstants.INTEGER_ZERO) {
                i.setAmount(BigDecimal.ZERO);
            }
//            totalExpense = totalExpense.add(i.getAmount()); todo 小数位调整暂时注释
        }
//        e.setRelationAmount(totalExpense); todo 小数位调整暂时注释
        applyBillRelationExpenseList.addAll(e.getRelationExpenses());
    }

    public boolean generate(FmsRefundApplyBillBaseVo baseVo) {
        BaseResult<Object> baseResult = checkRefundRecordAmount(baseVo);
        if (!baseResult.isSuccess()) {
            throw new ServiceException(baseResult.errorCode());
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        FmsRefundApplyBillBase refundApplyBillBase = new FmsRefundApplyBillBase();
        BeanUtils.copyProperties(baseVo, refundApplyBillBase);
        long id = IdWorker.getId();
        refundApplyBillBase.setBillId(id);
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.REFUND_APPLY_BILL,
                BizSourceBillTypeEnum.REFUND_APPLY_BILL, id, baseVo.getBillCode(), user.getOrgId(), user.getTenantId());
        refundApplyBillBase.setBillCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        refundApplyBillBase.setBillDate(new Date());
        refundApplyBillBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        refundApplyBillBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        refundApplyBillBase.setRefundStatus(FmsRefundStatusEnum.NO_REFUND.getVal());
        refundApplyBillBase.setCreateName(SecurityUtil.getUser().getOriginalUser().getRealName());
        refundApplyBillBase.setOrgId(user.getOrgId());

        for (FmsApplyBillRelationOrder addRelationOrder : baseVo.getAddRelationOrders()) {
            addRelationOrder.setBillId(id);
            addRelationOrder.setBillType(BizSourceBillTypeEnum.REFUND_APPLY_BILL.getValue());
        }

        // 持久化关联订单信息
        applyBillRelationOrderService.saveBatch(baseVo.getAddRelationOrders());

        // 持久化基础信息
        save(refundApplyBillBase);
        insertTrace(refundApplyBillBase, id);
        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(refundApplyBillBase.getBillId(), refundApplyBillBase.getBillCode(), baseVo.getWmsOrderRemark());

        // 修改售后服务单退款状态
        afterSalesOrderService.updateAfterOrderRefundStatus(baseVo.getSourceOrderId(), BizAfterSaleOrderOtherStatusEnum.GENERATED.getCode());

        return true;
    }

    /**
     * 新增
     *
     * @param refundApplyBillBaseVo 退款申请单基础信息
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> insert(FmsRefundApplyBillBaseVo refundApplyBillBaseVo) {
        long id = IdWorker.getId();
        // 处理关联订单
        if (CollUtil.isNotEmpty(refundApplyBillBaseVo.getAddRelationOrders())
                && Boolean.FALSE.equals(relationBillHandle(refundApplyBillBaseVo.getAddRelationOrders(),
                refundApplyBillBaseVo.getSourceOrderType(), id))) {
            return BaseResult.ofFail(FmsErrorCode.REFUND_APPLY_WRONG_AMOUNT_APPLIED);
        }
        if (refundApplyBillBaseVo.getSourceOrderType().equals(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            BaseResult<Object> baseResult = checkRefundRecordAmount(refundApplyBillBaseVo);
            if (!baseResult.isSuccess()) {
                return baseResult;
            }
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        FmsRefundApplyBillBase refundApplyBillBase = new FmsRefundApplyBillBase();
        BeanUtils.copyProperties(refundApplyBillBaseVo, refundApplyBillBase);
        refundApplyBillBase.setBillId(id);
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.REFUND_APPLY_BILL,
                BizSourceBillTypeEnum.REFUND_APPLY_BILL, id, refundApplyBillBaseVo.getBillCode(), user.getOrgId(), user.getTenantId());
        refundApplyBillBase.setBillCode(codeRuleBillService.getCodeAndValidRepeat(paramVo));
        refundApplyBillBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        refundApplyBillBase.setRefundStatus(FmsRefundStatusEnum.NO_REFUND.getVal());
        refundApplyBillBase.setCreateName(SecurityUtil.getUser().getOriginalUser().getRealName());
        refundApplyBillBase.setOrgId(user.getOrgId());
        // 设置本位币
        BigDecimal baseCurrency = CurrencyRateConvertUtil
                .convert(refundApplyBillBase.getCurrencyName(), refundApplyBillBase.getRefundAmount());
        refundApplyBillBase.setBaseCurrencyAmount(baseCurrency);
        // 持久化关联订单信息
        applyBillRelationOrderService.saveBatch(refundApplyBillBaseVo.getAddRelationOrders());
        // 持久化基础信息
        save(refundApplyBillBase);
        insertTrace(refundApplyBillBase, id);
        //增加备注传递信息保存
        wmsOrderRemarkService.orderSaveAddRemark(refundApplyBillBase.getBillId(), refundApplyBillBase.getBillCode(), refundApplyBillBaseVo.getWmsOrderRemark());
        return BaseResult.ofSuccess(refundApplyBillBase);
    }

    private void insertTrace(FmsRefundApplyBillBase refundApplyBillBaseVo, long id) {
        WmsOrderTrace trace = new WmsOrderTrace();
        trace.setOrderId(id);
        trace.setOrderCode(refundApplyBillBaseVo.getBillCode());
        trace.setPreOrderId(refundApplyBillBaseVo.getSourceOrderId());
        trace.setOrderType(BizSourceBillTypeEnum.REFUND_APPLY_BILL.getValue());
        orderTraceService.insertBatch(CollUtil.newArrayList(trace));
    }

    /**
     * 删除
     *
     * @param ids 退款申请单id集合
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> delete(List<Long> ids) {
        List<FmsRefundApplyBillBase> refundApplyBillBases = baseMapper.selectList(new LambdaQueryWrapper<FmsRefundApplyBillBase>()
                .in(FmsRefundApplyBillBase::getBillId, ids));
        boolean noUnCompleted = refundApplyBillBases.stream().anyMatch(r -> !r.getBillStatus().equals(BizOrderStatusEnum.UN_COMPLETED.getValue()));
        if (noUnCompleted) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_DELETE);
        }
        boolean afterGenerate = refundApplyBillBases.stream().anyMatch(r -> Objects.nonNull(r.getSourceOrderType()) &&
                r.getSourceOrderType().equals(BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue()));
        if (afterGenerate) {
            return BaseResult.ofFail(BusinessCenterErrorCode.GENERATED_DOCUMENTS_CANNOT_BE_DELETED);
        }
        // 删除基础信息
        refundApplyBillService.removeBatchByIds(ids);
        deleteRelationOrderAndExpense(ids);
        //删除溯源记录
        orderTraceService.delete(ids);
        wmsOrderRemarkService.batchDeleteRemarkAfterOrderRemove(ids, BizSourceBillTypeEnum.REFUND_APPLY_BILL.getValue());
        return BaseResult.ofSuccess();
    }

    /**
     * 修改
     *
     * @param id                    退款申请单id
     * @param refundApplyBillBaseVo 修改参数实体类
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> edit(Long id, FmsRefundApplyBillBaseVo refundApplyBillBaseVo) {
        FmsRefundApplyBillBase refundApplyBillBase = baseMapper.selectById(id);
        if (ObjectUtil.isNull(refundApplyBillBase)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        if (!PcsFlowStateEnum.NONE_COMMIT.getCode().equals(refundApplyBillBase.getFlowStatus())
                && !PcsFlowStateEnum.REJECTED.getCode().equals(refundApplyBillBase.getFlowStatus())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_UPDATE_OR_SUBMIT);
        }

        BeanUtils.copyProperties(refundApplyBillBaseVo, refundApplyBillBase);
        if (relationOrderAndExpenseInfoHandle(id, refundApplyBillBaseVo)) {
            return BaseResult.ofFail(FmsErrorCode.REFUND_APPLY_WRONG_AMOUNT_APPLIED);
        }
        // 审核驳回订单修改后变更状态
        if (PcsFlowStateEnum.REJECTED.getCode().equals(refundApplyBillBase.getFlowStatus())) {
            processOperation.disable(id);
            refundApplyBillBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        // 设置本位币
        BigDecimal baseCurrency = CurrencyRateConvertUtil
                .convert(refundApplyBillBase.getCurrencyName(), refundApplyBillBase.getRefundAmount());
        refundApplyBillBase.setBaseCurrencyAmount(baseCurrency);
        // 更新数据
        updateById(refundApplyBillBase);
        //删除溯源关系
        orderTraceService.delete(id);
        insertTrace(refundApplyBillBase, id);
        //关联单据修改后，备注信息的重新绑定
        wmsOrderRemarkService.updateRemarkAfterOrderUpdateRelationOrders(refundApplyBillBase.getBillId(), refundApplyBillBase.getBillCode(), BizSourceBillTypeEnum.REFUND_APPLY_BILL.getValue());
        return BaseResult.ofSuccess();
    }

    /**
     * 处理关联订单和费用信息
     *
     * @param id                    退款申请单id
     * @param refundApplyBillBaseVo 修改参数实体类
     * @return 是否成功
     */
    private boolean relationOrderAndExpenseInfoHandle(Long id, FmsRefundApplyBillBaseVo refundApplyBillBaseVo) {
        // 删除关联订单及关联费用信息
        if (CollUtil.isNotEmpty(refundApplyBillBaseVo.getDelRelationOrders())) {
            applyBillRelationOrderService.deleteBatchById(refundApplyBillBaseVo.getDelRelationOrders());
        }
        // 新增关联订单及关联费用信息
        if (CollUtil.isNotEmpty(refundApplyBillBaseVo.getAddRelationOrders())) {
            applyBillRelationOrderService.deleteBatch(Collections.singletonList(id));
            List<FmsApplyBillRelationOrder> addRelationOrders = refundApplyBillBaseVo.getAddRelationOrders();
            if (Boolean.FALSE.equals(relationBillHandle(addRelationOrders,
                    refundApplyBillBaseVo.getSourceOrderType(), id))) {
                return true;
            }

            applyBillRelationOrderService.saveOrUpdateBatch(addRelationOrders);
        }
        return false;
    }

    /**
     * 处理关联订单信息
     *
     * @param id 退款申请单id
     */
    private Boolean relationBillHandle(List<FmsApplyBillRelationOrder> relationOrders,
                                       Integer sourceOrderType, long id) {
        List<FmsApplyBillRelationExpense> applyBillRelationExpenseList = new ArrayList<>();
        SecurityUserInfo user = SecurityUtil.getUser();
        for (FmsApplyBillRelationOrder e : relationOrders) {
            // 校验金额合法性
            if (BigDecimal.ZERO.compareTo(e.getApplyAmount()) > NumberConstants.INTEGER_ZERO) {
                return Boolean.FALSE;
            }
            e.setId(IdWorker.getId());
            e.setBillId(id);
            e.setBillType(BizSourceBillTypeEnum.REFUND_APPLY_BILL.getValue());
            e.setOrgId(user.getOrgId());
            // 处理无源单类型费用信息
            if (BizSourceBillTypeEnum.NONE.getValue().equals(sourceOrderType)) {
                relationExpenseInfoHandle(id, applyBillRelationExpenseList, e);
            }
        }
        // 持久化关联订单的费用信息
        if (CollUtil.isNotEmpty(applyBillRelationExpenseList)) {
            applyBillRelationExpenseService.saveBatch(applyBillRelationExpenseList);
        }
        return Boolean.TRUE;
    }

    /**
     * 根据退款申请单id集合删除关联订单及关联费用信息
     *
     * @param ids 退款申请单id集合
     */
    private void deleteRelationOrderAndExpense(List<Long> ids) {
        // 删除关联信息
        applyBillRelationOrderService.deleteBatch(ids);
    }

    /**
     * 列表
     *
     * @param reqVo 查询参数
     * @return 退款申请单列表
     */
    public BaseResult<Page<FmsRefundApplyBillBasePageVo>> listRefundApplyBill(FmsRefundApplyBillBaseReqVo reqVo) {
        Page<FmsRefundApplyBillBasePageVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        if (ObjectUtil.isNotNull(reqVo.getEndTime())) {
            reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        }
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<FmsRefundApplyBillBasePageVo> iPage = baseMapper.listRefundApplyBill(page, reqVo);

        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 详情
     *
     * @param id 退款申请单id
     * @return 退款申请单详情
     */
    public BaseResult<FmsRefundApplyBillBaseDetailVo> getRefundApplyBill(Long id) {
        FmsRefundApplyBillBase refundApplyBillBase = baseMapper.selectById(id);
        // 单据属于其它组织时按无数据处理
        if (ObjectUtil.isNull(refundApplyBillBase) || !Objects.equals(refundApplyBillBase.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }
        List<FmsApplyBillRelationOrder> applyBillRelationOrders = getFmsApplyBillRelationOrders(id, refundApplyBillBase);
        FmsRefundApplyBillBaseDetailVo refundApplyBillBaseDetailVo = new FmsRefundApplyBillBaseDetailVo();
        BeanUtils.copyProperties(refundApplyBillBase, refundApplyBillBaseDetailVo);
        refundApplyBillBaseDetailVo.setRelationOrders(applyBillRelationOrders);
        return BaseResult.ofSuccess(refundApplyBillBaseDetailVo);
    }

    public List<FmsApplyBillRelationOrder> getFmsApplyBillRelationOrders(Long id,
                                                                         FmsRefundApplyBillBase refundApplyBillBase) {
        List<FmsApplyBillRelationOrder> applyBillRelationOrders;
        // 无源单
        if (BizSourceBillTypeEnum.NONE.getValue().equals(refundApplyBillBase.getSourceOrderType())) {
            applyBillRelationOrders = applyBillRelationOrderService.getBaseMapper()
                    .listApplyRelationBillByBillId(id, SecurityUtil.getUser().getOrgId());
        } else {
            // 获取关联订单集合
            applyBillRelationOrders = applyBillRelationOrderService.getBaseMapper()
                    .listRefundApplyRelationBillByBillId(id, SecurityUtil.getUser().getOrgId());
            // 源单id集合
            List<Long> relationIds =
                    applyBillRelationOrders.stream().map(FmsApplyBillRelationOrder::getRelationId).toList();
            if (CollUtil.isNotEmpty(relationIds)) {
                List<DownListVo> refundAmount =
                        applyBillRelationOrderService.getBaseMapper().getSalesOrderRefundAmount(relationIds);
                Map<Long, String> refundAmountMap = refundAmount.stream()
                        .collect(Collectors.toMap(DownListVo::getId, DownListVo::getValue, (k1, k2) -> k1));
                applyBillRelationOrders.forEach(i -> {
                    if (CollUtil.isNotEmpty(refundAmountMap)) {
                        i.setRefundedAmount(
                                new BigDecimal(refundAmountMap.getOrDefault(i.getRelationId(), "0"))
                        );
                    } else {
                        i.setRefundedAmount(BigDecimal.ZERO);
                    }
                });
            }
        }
        return applyBillRelationOrders;
    }

    /**
     * 提交
     *
     * @param id                    退款申请单id
     * @param refundApplyBillBaseVo 提交时的退款申请单数据
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(Long id, FmsRefundApplyBillBaseVo refundApplyBillBaseVo) {
        FmsRefundApplyBillBase refundApplyBillBase = baseMapper.selectById(id);
        BaseResult<Object> result = BaseResult.ofSuccess();
        refundApplyBillBaseVo.setSubmitDate(new Date());
        if (ObjectUtil.isNull(refundApplyBillBase)) {
            BaseResult<Object> insert = refundApplyBillService.insert(refundApplyBillBaseVo);
            if (!insert.isSuccess()) {
                return insert;
            }
            refundApplyBillBase = (FmsRefundApplyBillBase) insert.getData();
        } else {
            result = refundApplyBillService.edit(id, refundApplyBillBaseVo);
        }
        if (result.isSuccess()) {
            update(new LambdaUpdateWrapper<FmsRefundApplyBillBase>()
                    .set(FmsRefundApplyBillBase::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue())
                    .set(FmsRefundApplyBillBase::getFlowStatus, PcsFlowStateEnum.PENDING.getCode())
                    .eq(FmsRefundApplyBillBase::getBillId, refundApplyBillBase.getBillId()));
            processOperation.createProcess(getPcsSubmitParam(refundApplyBillBase))
                    .addTrigger(PcsHiTriggerEnum.AGREE, refundApplyBillApproveService::approvePass)
                    .addTrigger(PcsHiTriggerEnum.REJECT, refundApplyBillApproveService::reject)
                    .setStateColumn(FmsRefundApplyBillBase::getFlowStatus)
                    .start();
        }

        return result;
    }

    /**
     * 取消提交
     *
     * @param id 退款申请单id
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancel(Long id) {
        FmsRefundApplyBillBase refundApplyBillBase = baseMapper.selectById(id);
        if (!PcsFlowStateEnum.PENDING.getCode().equals(refundApplyBillBase.getFlowStatus())) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_CANNOT_CANCEL_SUBMIT);
        }

        BaseResult<Object> result = processOperation.cancel(id);
        if (result.isSuccess()) {
            update(new LambdaUpdateWrapper<FmsRefundApplyBillBase>()
                    .set(FmsRefundApplyBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .set(FmsRefundApplyBillBase::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .eq(FmsRefundApplyBillBase::getBillId, id));
            refundApplyBillService.clearSubmitDate(id);
        }
        return result;
    }

    /**
     * 选单
     *
     * @param reqVo 查询参数
     * @return 销售订单列表
     */
    public BaseResult<Page<FmsApplyBillSelectBillPageVO>> choiceBill(FmsApplyBillSelectBillReqVO reqVo) {
        Page<FmsApplyBillSelectBillPageVO> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        reqVo.setOrgId(SecurityUtil.getUser().getOrgId());
        Page<FmsApplyBillSelectBillPageVO> iPage = null;
        if (BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(reqVo.getBillType())) {
            iPage = domesticOrderBaseService.choiceBill(page, reqVo.getKeyword(), reqVo.getOrgId());
        }
        if (BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(reqVo.getBillType())) {
            iPage = exportOrderBaseService.choiceBill(page, reqVo.getKeyword(), reqVo.getOrgId());
        }
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 退款记录
     *
     * @param pageVO 分页模型
     * @return 退款记录列表
     */
    public BaseResult<Page<FmsRefundRecordRespVo>> pageRefundRecord(FmsRefundRecordPageVo pageVO) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        Page<FmsRefundRecordRespVo> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        LambdaQueryWrapper<FmsApplyBillRelationOrder> queryWrapper = new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .eq(FmsApplyBillRelationOrder::getRelationId, pageVO.getRelationId())
                .eq(FmsApplyBillRelationOrder::getOrgId, orgId);
        // 修改时，排除自己
        if (Objects.nonNull(pageVO.getId())) {
            queryWrapper.ne(FmsApplyBillRelationOrder::getId, pageVO.getId());
        }
        List<FmsApplyBillRelationOrder> applyBillRelationOrders = applyBillRelationOrderService.getBaseMapper()
                .selectList(queryWrapper);
        if (CollUtil.isNotEmpty(applyBillRelationOrders)) {
            List<Long> billIds = applyBillRelationOrders.stream().map(FmsApplyBillRelationOrder::getBillId)
                    .distinct().toList();
            page = baseMapper.listRefundRecord(page, orgId, billIds, pageVO.getKeyword());
        }
        return BaseResult.ofSuccess(page);
    }

    /**
     * 退款记录
     *
     * @param pageVO 分页模型
     * @return 退款记录列表
     */
    public List<FmsRefundRecordRespVo> listRefundRecord(FmsRefundRecordPageVo pageVO) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        LambdaQueryWrapper<FmsApplyBillRelationOrder> queryWrapper = new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .eq(FmsApplyBillRelationOrder::getRelationId, pageVO.getRelationId())
                .eq(FmsApplyBillRelationOrder::getOrgId, orgId);
        // 修改时，排除自己
        if (Objects.nonNull(pageVO.getId())) {
            queryWrapper.ne(FmsApplyBillRelationOrder::getId, pageVO.getId());
        }
        List<FmsApplyBillRelationOrder> applyBillRelationOrders = applyBillRelationOrderService.getBaseMapper()
                .selectList(queryWrapper);
        if (CollUtil.isNotEmpty(applyBillRelationOrders)) {
            List<Long> billIds = applyBillRelationOrders.stream().map(FmsApplyBillRelationOrder::getBillId)
                    .distinct().toList();
            return baseMapper.listRefundRecord(orgId, billIds, pageVO.getKeyword());
        }
        return Collections.emptyList();
    }

    /**
     * 校验已退金额
     *
     * @param refundApplyBillBaseVo 退款申请单
     * @return {@link BaseResult }<{@link Object }>
     */
    public BaseResult<Object> checkRefundRecordAmount(FmsRefundApplyBillBaseVo refundApplyBillBaseVo) {
        List<FmsApplyBillRelationOrder> addRelationOrders = refundApplyBillBaseVo.getAddRelationOrders();
        FmsApplyBillRelationOrder applyBillRelationOrder = addRelationOrders.get(0);
        FmsRefundRecordPageVo fmsRefundRecordPageVo = new FmsRefundRecordPageVo();
        fmsRefundRecordPageVo.setId(null);
        fmsRefundRecordPageVo.setRelationId(applyBillRelationOrder.getRelationId());
        List<FmsRefundRecordRespVo> refundRecordRespVos = refundApplyBillService.listRefundRecord(fmsRefundRecordPageVo);
        if (CollUtil.isNotEmpty(refundRecordRespVos)) {
            BigDecimal refundedAmounts = refundRecordRespVos.stream().map(FmsRefundRecordRespVo::getRefundAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal totalRefundAmounts = refundApplyBillBaseVo.getRefundAmount() == null ? BigDecimal.ZERO : refundApplyBillBaseVo.getRefundAmount().add(refundedAmounts);
            if (totalRefundAmounts.compareTo(applyBillRelationOrder.getRelationAmount()) > 0) {
                return BaseResult.ofFail(FmsErrorCode.THE_REFUND_AMOUNT_CANNOT_BE_GREATER_THAN_THE_ORDER_AMOUNT);
            }
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 当前外销月退款记录查询
     *
     * @param orgId        组织id
     * @param beginOfMonth 当前月份开始日期
     * @return 当前月退款记录List
     */
    public List<CurrentMonthRefundApplyVo> exportCurrentMonthRefundApplyList(Long orgId, DateTime beginOfMonth) {
        return baseMapper.exportCurrentMonthRefundApplyList(orgId, beginOfMonth);
    }

    /**
     * 当前内销月退款记录查询
     *
     * @param orgId        组织id
     * @param beginOfMonth 当前月份开始日期
     * @return 当前月退款记录List
     */
    public List<CurrentMonthRefundApplyVo> domesticCurrentMonthRefundApplyList(Long orgId, DateTime beginOfMonth) {
        return baseMapper.domesticCurrentMonthRefundApplyList(orgId, beginOfMonth);
    }

    public void clearSubmitDate(Long formId) {
        baseMapper.clearSubmitDate(formId);
    }

    public List<BizRefundApplyInfosForSaleProfitDTO> selectRefundApplyInfosBySaleId(List<Long> saleIds) {
        return baseMapper.selectRefundApplyInfosBySaleId(saleIds);
    }

    /**
     * 获取pcs提交参数
     *
     * @param refundApplyBillBase 退款申请单
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(FmsRefundApplyBillBase refundApplyBillBase) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(refundApplyBillBase.getInstanceId());
        p.setFormId(refundApplyBillBase.getBillId());
        p.setFormCode(refundApplyBillBase.getBillCode());
        p.setPreparedBy(refundApplyBillBase.getCreateBy());
        p.setPreparedName(refundApplyBillBase.getCreateName());
        p.setDeptId(refundApplyBillBase.getDeptId());
        p.setDeptName(refundApplyBillBase.getDeptName());
        p.setBillDate(refundApplyBillBase.getBillDate());
        p.setBillType(BizSourceBillTypeEnum.REFUND_APPLY_BILL.getValue());
        p.setBizFormData(refundApplyBillBase);
        return p;
    }

    /**
     * 付款申请单撤回校验
     *
     * @param sourceOrderId   付款申请单ID
     * @param sourceOrderType 付款申请单类型
     * @return 是否成功
     */
    @Override
    public BaseResult<Object> doCheckRevoke(Long sourceOrderId, Integer sourceOrderType) {
        log.info("FmsRefundApplyBillBase doCheckRevoke sourceOrderId = {} sourceOrderType = {}", sourceOrderId, sourceOrderType);
        FmsRefundApplyBillBase refundApplyBillBase = getById(sourceOrderId);

        // 基础条件验证
        BaseResult<Object> baseResult = baseCheck(refundApplyBillBase);
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }

        // 校验下游单据付款单是否已完成或待审核
        paymentBillBaseService.doCheckRevokeByApplyId(sourceOrderId);

        return BaseResult.ofSuccess();
    }

    private BaseResult<Object> baseCheck(FmsRefundApplyBillBase refundApplyBillBase) {
        if (refundApplyBillBase == null) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        Integer billStatus = refundApplyBillBase.getBillStatus();
        // 非已完成的费用报销单不能发起撤回
        if (!BizOrderStatusEnum.COMPLETED.getValue().equals(billStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
        }

        if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(billStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.DOCUMENTS_IN_UNFINISHED_STATUS_CANNOT_BE_WITHDRAWN);
        }
        return null;
    }

    /**
     * 退款申请单撤回
     *
     * @param sourceOrderId 退款申请单ID
     * @return 是否成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.REFUND_APPLY_BILL, operateType = BizOrderOperateTypeEnum.REVOKE, ids = "#sourceOrderId")
    public BaseResult<Object> doRevoke(Long sourceOrderId, Integer sourceOrderType) {
        FmsRefundApplyBillBase refundApplyBillBase = getById(sourceOrderId);
        if (Objects.isNull(refundApplyBillBase)) {
            return BaseResult.ofFail(FmsErrorCode.FMS_SELECTED_BILL_NOT_EXIST);
        }

        SecurityUserInfo user = SecurityUtil.getUser();
        // 撤回 物理删除下游生成单据
        paymentBillBaseService.physicalDeleteByUpstreamOrderId(sourceOrderId, user.getOrgId());

        // 撤回 撤回单据状态回归为未完成
        processOperation.disable(sourceOrderId);
        update(new LambdaUpdateWrapper<FmsRefundApplyBillBase>()
                .set(FmsRefundApplyBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(FmsRefundApplyBillBase::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .eq(FmsRefundApplyBillBase::getBillId, sourceOrderId));

        return BaseResult.ofSuccess();
    }

    /**
     * 付款单红冲处理逻辑
     *
     * @param sourceBillId 退款申请单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void paymentBillWriteOffProcessLogic(Long sourceBillId) {
        FmsRefundApplyBillBase refundApplyBillBase = getById(sourceBillId);
        if (Objects.isNull(refundApplyBillBase)) {
            return;
        }

        // 单据状态更新为未完成、退款状态更新为未退款
        update(new LambdaUpdateWrapper<FmsRefundApplyBillBase>()
                .set(FmsRefundApplyBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(FmsRefundApplyBillBase::getRefundStatus, FmsRefundStatusEnum.NO_REFUND.getVal())
                .set(FmsRefundApplyBillBase::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .eq(FmsRefundApplyBillBase::getBillId, sourceBillId));

        // 如果上游单据是售后服务单，则更新售后服务单的退款状态为未付款
        if (BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(refundApplyBillBase.getSourceOrderType())) {
            afterSalesOrderService.updateAfterOrderRefundStatus(refundApplyBillBase.getSourceOrderId(), BizAfterSaleOrderOtherStatusEnum.GENERATED.getCode());
        }

        processOperation.disable(sourceBillId);

        // 发送消息
        MessagePushParam messagePushParam = new MessagePushParam();
        messagePushParam.setToIds(Collections.singleton(refundApplyBillBase.getCreateBy()));
        messagePushParam.setOrgId(refundApplyBillBase.getOrgId());
        messagePushParam.setTenantId(refundApplyBillBase.getTenantId());
        // 消息模板
        MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{
                CommonI18nParamUtil.getCurlyBracesParam(BizSourceBillTypeEnum.REFUND_APPLY_BILL.getValue()), refundApplyBillBase.getBillCode()});
        messagePushParam.setBodyParam(bodyParam);
        messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(refundApplyBillBase.getBillId(),
                BizSourceBillTypeEnum.REFUND_APPLY_BILL,
                refundApplyBillBase.getBillCode(),
                refundApplyBillBase.getCreateBy()));
        MessagePushUtil.asyncPushMessage(MessageKeyEnum.PAYMENT_BILL_RED_RESERVES_REFUND_APPLY_BILL_MSG, messagePushParam);

    }

    public void queryRefundApplyDetail(Long applyId,
                                       String currencyName,
                                       FmsPaymentRedFlushPopDetailVO result) {
        FmsRefundApplyBillBase applyBillBase = baseMapper.selectById(applyId);
        if (Objects.isNull(applyBillBase)) {
            return;
        }
        result.setSourceOrderPreparedName(applyBillBase.getCreateName());
        result.setPayableAmount(applyBillBase.getRefundAmount());

        if (Objects.equals(applyBillBase.getSourceOrderType(), BizSourceBillTypeEnum.NONE.getValue())) {
            result.setOrderInfo(new ArrayList<>());
            return;
        }
        List<FmsApplyBillRelationOrder> list = applyBillRelationOrderService.getBaseMapper()
                .listApplyRelationBillByBillId(applyId, SecurityUtil.getUser().getOrgId());
        if (CollUtil.isEmpty(list)) {
            return;
        }
        List<FmsPaymentRedFlushPopDetailVO.PaymentOrderItemVO> itemVOList = list.stream().map(item -> {
            FmsPaymentRedFlushPopDetailVO.PaymentOrderItemVO vo = new FmsPaymentRedFlushPopDetailVO.PaymentOrderItemVO();
            vo.setSourceOrderId(item.getRelationId());
            vo.setSourceOrderCode(item.getRelationCode());
            vo.setSourceOrderType(item.getRelationBillType());
            vo.setSourceOrderTypeName(BizSourceBillTypeEnum.getDescByValue(item.getRelationBillType()));
            vo.setSourceOrderPreparedName(item.getRelationBy());
            vo.setPayableAmount(item.getApplyAmount());
            vo.setPayableCurrencyName(applyBillBase.getCurrencyName());
            vo.setActuallyCurrencyName(currencyName);
            vo.setActuallyAmount(item.getActualPaymentStatus() == 1 || item.getActualPaymentStatus() == 3
                    ? item.getApplyAmount() : BigDecimal.ZERO);
            vo.setCanFlush(!item.getIsRedFlush());
            if (Boolean.TRUE.equals(item.getIsRedFlush())) {
                vo.setRedFlushAmount(item.getApplyAmount());
            }
            return vo;
        }).collect(Collectors.toList());
        result.setOrderInfo(itemVOList);
    }
}
