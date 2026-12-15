package com.huake.erp.fms.service.redflush;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.enums.BizAfterSaleOrderOtherStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.dao.FmsPaymentBillBaseMapper;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.fms.entity.FmsExpenseApply;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import com.huake.erp.fms.entity.FmsPaymentApplyBillBase;
import com.huake.erp.fms.entity.FmsPaymentBillBase;
import com.huake.erp.fms.entity.FmsPaymentRelationBill;
import com.huake.erp.fms.entity.FmsRefundApplyBillBase;
import com.huake.erp.fms.enums.FmsPaymentStatusEnum;
import com.huake.erp.fms.enums.FmsRefundStatusEnum;
import com.huake.erp.fms.service.FmsApplyBillRelationOrderService;
import com.huake.erp.fms.service.FmsExpenseApplyItemService;
import com.huake.erp.fms.service.FmsExpenseApplyService;
import com.huake.erp.fms.service.FmsInputInvoiceService;
import com.huake.erp.fms.service.FmsPaymentApplyBillService;
import com.huake.erp.fms.service.FmsPaymentBillBaseService;
import com.huake.erp.fms.service.FmsPaymentBillMergeRelationService;
import com.huake.erp.fms.service.FmsPaymentRelationBillService;
import com.huake.erp.fms.service.FmsRefundApplyBillService;
import com.huake.erp.fms.service.FmsTravelExpenseApplyService;
import com.huake.erp.fms.service.change.FmsInputInvoiceChangeService;
import com.huake.erp.fms.vo.redflush.FmsPaymentRedConfirmDTO;
import com.huake.erp.fms.vo.redflush.FmsPaymentRedFlushPopDetailVO;
import com.huake.erp.fms.vo.redflush.FmsPaymentSubOrderVO;
import com.huake.erp.fms.vo.resp.FmsTravelExpenseApplyDetailVo;
import com.huake.erp.i18n.util.CommonI18nParamUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.RedisLockKeyEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsSettlementBaseService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 付款单-红冲服务实现类
 * 提供付款单红冲相关的业务逻辑实现，包括红冲前置校验、合并单子单列表、红冲弹窗详情、执行部分红冲等功能
 *
 * @author kimi
 * @since 2026-06-03
 **/

@Slf4j
@Service
public class FmsPaymentRedFlushService extends ServiceImpl<FmsPaymentBillBaseMapper, FmsPaymentBillBase> {
    @Resource
    TransactionDefinition transactionDefinition;
    TransactionStatus transactionStatus = null;
    @Resource
    private FmsPaymentBillBaseService paymentBillBaseService;
    /**
     * 编码规则生成服务 SysRuleBillCodeEnum
     */
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizAfterSalesOrderService afterSalesOrderService;
    /**
     * 付款单关联订单服务
     */
    @Resource
    private FmsPaymentRelationBillService relationBillService;
    /**
     * 审核服务
     */
    @Resource
    private ProcessOperation processOperation;
    /**
     * 合并付款单据关联信息服务
     */
    @Resource
    private FmsPaymentBillMergeRelationService mergeRelationService;
    /**
     * 订单溯源服务 BizSourceBillTypeEnum
     */
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsSettlementBaseService settlementBaseService;
    @Resource
    private FmsPaymentApplyBillService paymentApplyBillService;
    @Resource
    private FmsExpenseApplyService expenseApplyService;
    @Resource
    private FmsExpenseApplyItemService expenseApplyItemService;
    @Resource
    private FmsApplyBillRelationOrderService applyBillRelationOrderService;
    @Resource
    private FmsRefundApplyBillService fmsRefundApplyBillService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private FmsInputInvoiceService inputInvoiceService;
    @Resource
    private DataSourceTransactionManager dataSourceTransactionManager;
    @Resource
    private FmsTravelExpenseApplyService travelExpenseApplyService;
    @Resource
    private FmsInputInvoiceChangeService inputInvoiceChangeService;

    // ==================== 1. 红冲前置校验 ====================
    public void writeOffCheck(Long paymentBillId) {
        // 1. 查询单据
        FmsPaymentBillBase bill = baseMapper.selectById(paymentBillId);
        if (bill == null) {
            throw new ServiceException(FmsErrorCode.E70885);
        }

        // 2. 必须已完成
        if (!Objects.equals(bill.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
            throw new ServiceException(FmsErrorCode.E70886);
        }
        // 3. 禁止借款单红冲
        if (Objects.equals(bill.getSourceBillType(), BizSourceBillTypeEnum.BORROW_MONEY_BILL.getValue())) {
            throw new ServiceException(FmsErrorCode.E70887);
        }
        // 4. 实付金额 <= 0
        if (bill.getActuallyAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException(FmsErrorCode.E70895);
        }
        // 5. 可红冲金额 > 0
        BigDecimal leftAmount = bill.getActuallyAmount().subtract(bill.getRedFlushAmount());
        if (leftAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ServiceException(FmsErrorCode.E70888);
        }
        if (Objects.equals(bill.getCreateBy(), CommonConstants.SYSTEM_BY)) {
            return;
        }
        SimpleUserInfo user = SecurityUtil.getOriginSimpleUser();
        // 6. 操作权限校验
        Set<Long> authUserIds = sysUserQueryService.selectUserAsLeader(user.getUserId(), user.getOrgId());
        authUserIds.add(user.getUserId());
        if (!authUserIds.contains(bill.getCreateBy())) {
            throw new ServiceException(FmsErrorCode.E70867);
        }
    }

    // ==================== 2. 合并单子单列表 ====================

    /**
     * 核销子订单列表
     *
     * @param paymentBillId 支付账单ID
     * @return 子订单列表，包含红冲资格信息
     */
    public List<FmsPaymentSubOrderVO> writeOffSubOrder(Long paymentBillId) {
        // 根据支付账单ID获取子订单列表
        List<FmsPaymentSubOrderVO> subList = mergeRelationService.getSubOrderListByPaymentId(paymentBillId);
        // 如果子列表为空，直接返回
        if (CollUtil.isEmpty(subList)) {
            return subList;
        }

        // 查询各子单是否具备红冲资格（可红冲金额 > 0）
        // 将子订单列表中的账单ID提取出来，查询红冲资格
        List<Map<String, Object>> results = baseMapper.canRedFlushByBillIds(
                subList.stream().map(FmsPaymentSubOrderVO::getBillId).toList());
        Map<Long, Boolean> redByBillMap = results.stream()
                // 把每个 {"key": id, "value": flag} 转成 Map.Entry<Long, Boolean>
                .map(map -> {
                    Long billId = (Long) map.get("key");
                    Boolean canRed = Long.valueOf(1).equals(map.get("value")); // 1 转为 true
                    return new AbstractMap.SimpleEntry<>(billId, canRed);
                })
                // 收集为Map，key重复时取第一个值（或合并逻辑）
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (v1, v2) -> v1 // 防止重复key报错
                ));
        // 遍历子订单列表，设置红冲资格
        for (FmsPaymentSubOrderVO vo : subList) {
            // 使用 getOrDefault 避免 NPE，未查到记录的默认视为不可红冲
            vo.setCanRedReverse(redByBillMap.getOrDefault(vo.getBillId(), Boolean.FALSE));
        }
        return subList;
    }


    // ==================== 3. 红冲弹窗详情 ====================

    /**
     * 获取冲销弹窗详情信息
     *
     * @param paymentBillId 付款单ID
     * @return FmsPaymentRedFlushPopDetailVO 冲销弹窗详情对象
     */
    public FmsPaymentRedFlushPopDetailVO writeOffInfo(Long paymentBillId) {
        // 1. 查询付款单
        FmsPaymentBillBase paymentBill = baseMapper.selectById(paymentBillId);
        if (paymentBill == null) {
            throw new ServiceException(FmsErrorCode.E70889);
        }
        // 2. 填充结果对象及源单信息
        FmsPaymentRedFlushPopDetailVO result = new FmsPaymentRedFlushPopDetailVO();
        result.setPaymentBillId(paymentBillId);
        result.setActuallyAmount(paymentBill.getActuallyAmount());
        result.setTotalRedFlushedAmount(paymentBill.getRedFlushAmount());

        // 判断源单ID是否为单一ID（不包含逗号分隔）
        log.info("付款单源单ID:{}", paymentBill.getSourceBillId());
        if (CharSequenceUtil.contains(paymentBill.getSourceBillId(), ",")) {
            throw new ServiceException(FmsErrorCode.E70889);
        }
        result.setSourceOrderId(Long.valueOf(paymentBill.getSourceBillId()));
        result.setSourceOrderType(paymentBill.getSourceBillType());
        result.setSourceOrderTypeName(BizSourceBillTypeEnum.getDescByValue(paymentBill.getSourceBillType()));
        result.setSourceOrderCode(paymentBill.getSourceBillCode());

        // 3. 根据源单类型查询源单关联订单明细
        queryOrderInfo(result.getSourceOrderType(),
                result.getSourceOrderId(), paymentBill.getCurrencyName(), result);
        return result;
    }

    private void queryOrderInfo(Integer sourceOrderType,
                                Long sourceOrderId,
                                String currencyName,
                                FmsPaymentRedFlushPopDetailVO result) {
        switch (BizSourceBillTypeEnum.getByValue(sourceOrderType)) {
            case PAYMENT_APPLY_BILL ->
                    paymentApplyBillService.queryPaymentApplyDetail(sourceOrderId, currencyName, result);
            case EXPENSE_APPLY_ORDER ->
                    expenseApplyService.queryExpenseApplyDetail(sourceOrderId, currencyName, result);
            case REFUND_APPLY_BILL ->
                    fmsRefundApplyBillService.queryRefundApplyDetail(sourceOrderId, currencyName, result);
            case TRAVEL_EXPENSE_APPLY_ORDER ->
                    travelExpenseApplyService.queryTravelExpenseApplyDetail(sourceOrderId, result);
            default -> throw new ServiceException(FmsErrorCode.E70890);
        }
    }
    // ==================== 4. 执行部分红冲（核心） ====================

    /**
     * 获取所有必要的分布式锁
     */
    private void acquireAllLocks(LockContext ctx, FmsPaymentBillBase masterOrder) {
        // 1. 获取付款单锁
        ctx.paymentBillLockKey = RedisLockKeyEnum.PAYMENT_RED_FLUSH_LOCK.getRealKey(
                ctx.paymentBillId
        );
        Boolean lock = RedisUtil.tryLock(ctx.paymentBillLockKey, 1, 60, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(lock)) {
            throw new ServiceException(FmsErrorCode.E70891);
        }
        ctx.paymentBillLocked = true;

        // 2. 获取母单锁（如果存在）
        if (Objects.nonNull(masterOrder)) {
            ctx.masterOrderLockKey = RedisLockKeyEnum.PAYMENT_RED_FLUSH_LOCK.getRealKey(
                    masterOrder.getBillId()
            );
            Boolean masterLock = RedisUtil.tryLock(ctx.masterOrderLockKey, 1, 60, TimeUnit.SECONDS);
            if (Boolean.FALSE.equals(masterLock)) {
                // 释放已获取的付款单锁
                RedisUtil.unlock(ctx.paymentBillLockKey, 1);
                ctx.paymentBillLocked = false;
                throw new ServiceException(FmsErrorCode.E70891);
            }
            ctx.masterOrderLocked = true;
        }

        // 3. 获取源订单锁（需全部成功，否则释放已获取的）
        for (Long sourceOrderId : ctx.sourceOrderIds) {
            String sourceOrderLockKey = RedisLockKeyEnum.PAYMENT_SOURCE_ORDER_RED_FLUSH_LOCK
                    .getRealKey(sourceOrderId);
            Boolean sourceOrderLock = RedisUtil.tryLock(sourceOrderLockKey, 1, 60, TimeUnit.SECONDS);
            if (Boolean.FALSE.equals(sourceOrderLock)) {
                // 释放已获取的所有锁（付款单、母单、源订单）
                releaseAllLocks(ctx); // 复用释放方法
                throw new ServiceException(FmsErrorCode.E70892);
            }
            ctx.acquiredSourceOrderLocks.add(sourceOrderLockKey);
        }
    }

    /**
     * 执行付款单部分红冲的核心方法
     *
     * @param dto 包含红冲信息的DTO对象，包含付款单ID、申请ID和源订单ID列表
     * @return 返回操作结果，成功为BaseResult.ofSuccess()
     */
    public BaseResult<Object> writeOffPart(FmsPaymentRedConfirmDTO dto) {
        // 1. 参数提取与前置校验（不变）
        Long paymentBillId = dto.getPaymentBillId();
        Long applyId = dto.getApplyId();
        List<Long> sourceOrderIds = dto.getSourceOrderIds();
        writeOffCheck(paymentBillId);

        // 2. 查询基础数据（不变）
        FmsPaymentBillBase bill = baseMapper.selectById(paymentBillId);
        FmsPaymentBillBase masterOrder = mergeRelationService.queryMasterOrder(paymentBillId);
        SimpleUserInfo originSimpleUser = SecurityUtil.getOriginSimpleUser();

        // 3. 初始化锁上下文（贯穿整个方法）
        LockContext lockContext = new LockContext();
        lockContext.paymentBillId = paymentBillId;
        lockContext.originSimpleUser = originSimpleUser;
        lockContext.sourceOrderIds = sourceOrderIds;

        try {
            // 4. 开启事务（必须在获取锁之前，确保事务状态可用）
            transactionStatus = dataSourceTransactionManager.getTransaction(transactionDefinition);

            // 5. 获取所有分布式锁（付款单、母单、源订单）
            acquireAllLocks(lockContext, masterOrder);

            // 6. 执行核心业务逻辑
            executeRedFlushLogic(bill, masterOrder, applyId, sourceOrderIds);

            // 7. 提交事务
            dataSourceTransactionManager.commit(transactionStatus);
            transactionStatus = null; // 标记已提交，避免重复回滚
        } catch (ServiceException e) {
            // 8. 业务异常回滚
            rollbackTransaction();
            throw e;
        } catch (Exception e) {
            // 9. 系统异常回滚
            log.error("执行付款单部分红冲时发生异常：paymentBillId={}", paymentBillId, e);
            rollbackTransaction();
            throw new ServiceException(FmsErrorCode.E70893);
        } finally {
            // 10. 无论成功失败，都要释放锁（但必须在finally中，因为可能抛异常）
            // 注意：这里释放锁是在事务回滚之后，符合"先回滚，后释放"原则
            releaseAllLocks(lockContext);
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 回滚事务（安全处理空状态）
     */
    private void rollbackTransaction() {
        if (transactionStatus != null) {
            dataSourceTransactionManager.rollback(transactionStatus);
            transactionStatus = null;
        }
    }

    /**
     * 释放所有锁（根据上下文状态，只释放已获取的锁）
     */
    private void releaseAllLocks(LockContext ctx) {
        // 1. 释放源订单锁
        if (CollUtil.isNotEmpty(ctx.acquiredSourceOrderLocks)) {
            ctx.acquiredSourceOrderLocks.forEach(k -> RedisUtil.unlock(k, 1));
        }

        // 2. 释放母单锁
        if (ctx.masterOrderLocked && CharSequenceUtil.isNotBlank(ctx.masterOrderLockKey)) {
            RedisUtil.unlock(ctx.masterOrderLockKey, 1);
        }

        // 3. 释放付款单锁（最后释放，与获取顺序相反）
        if (ctx.paymentBillLocked && CharSequenceUtil.isNotBlank(ctx.paymentBillLockKey)) {
            RedisUtil.unlock(ctx.paymentBillLockKey, 1);
        }
    }

    /**
     * 执行业务逻辑（原writeOffPart中的核心逻辑）
     */
    private void executeRedFlushLogic(FmsPaymentBillBase bill, FmsPaymentBillBase masterOrder,
                                      Long applyId, List<Long> sourceOrderIds) {
        AtomicBoolean isAllSourceOrderRedFlushed = new AtomicBoolean(false);
        AtomicBoolean isAbnormal = new AtomicBoolean(bill.getIsAbnormal());
        AtomicReference<BigDecimal> currentRedAmount = new AtomicReference<>(bill.getActuallyAmount());
        Map<Long, BigDecimal> redFlushInvoiceSourceIds = new HashMap<>();
        // 1. 执行源订单红冲
        redFlushSourceOrder(applyId, bill,
                sourceOrderIds,
                currentRedAmount,
                isAllSourceOrderRedFlushed,
                isAbnormal,
                redFlushInvoiceSourceIds);

        // 2. 更新付款单和母单累计红冲金额，判断源单是否全部红冲，如果全部红冲就更新付款单已红冲金额=实付金额
        if (isAllSourceOrderRedFlushed.get()) {
            bill.setRedFlushAmount(bill.getActuallyAmount());
            // 标记已被红冲单据
            bill.setIsAbnormal(isAbnormal.get());
        } else {
            bill.setRedFlushAmount(bill.getRedFlushAmount().add(currentRedAmount.get()));
        }
        bill.setIsRedReverse(Boolean.TRUE);
        baseMapper.updateById(bill);
        // 3. 生成红单
        generateRedBill(bill, currentRedAmount);
        // 4. 更新母单累计红冲金额及状态（如果存在母单）
        if (Objects.nonNull(masterOrder)) {
            // 根据母单ID获取子单列表
            List<FmsPaymentSubOrderVO> subOrderVOS = writeOffSubOrder(masterOrder.getBillId());
            // 如果母单有未红冲完的子单
            if (subOrderVOS.stream().anyMatch(FmsPaymentSubOrderVO::getCanRedReverse)) {
                // 增加母单的红冲金额
                masterOrder.setRedFlushAmount(masterOrder.getRedFlushAmount().add(currentRedAmount.get()));
            } else {
                // 母单红冲金额设置为实付金额
                masterOrder.setRedFlushAmount(masterOrder.getActuallyAmount());
            }
            // 标记母单已红冲
            masterOrder.setIsRedReverse(Boolean.TRUE);
            baseMapper.updateById(masterOrder);
        }
    }

    private void redFlushSourceOrder(Long applyId,
                                     FmsPaymentBillBase bill,
                                     List<Long> sourceOrderIds,
                                     AtomicReference<BigDecimal> currentRedAmount,
                                     AtomicBoolean isAllSourceOrderRedFlushed,
                                     AtomicBoolean isAbnormal,
                                     Map<Long, BigDecimal> redFlushInvoiceSourceIds) {
        switch (BizSourceBillTypeEnum.getByValue(bill.getSourceBillType())) {
            case PAYMENT_APPLY_BILL ->
                    writeOffProcessLogicPaymentApply(applyId, sourceOrderIds, bill, currentRedAmount, isAllSourceOrderRedFlushed, isAbnormal, redFlushInvoiceSourceIds);
            case EXPENSE_APPLY_ORDER ->
                    writeOffProcessLogicExpenseApply(applyId, isAllSourceOrderRedFlushed, isAbnormal, redFlushInvoiceSourceIds, currentRedAmount, bill);
            case REFUND_APPLY_BILL ->
                    writeOffProcessLogicRefundApply(applyId, isAllSourceOrderRedFlushed, currentRedAmount);
            case TRAVEL_EXPENSE_APPLY_ORDER ->
                    writeOffProcessLogicTravelExpenseApply(applyId, isAllSourceOrderRedFlushed, redFlushInvoiceSourceIds, currentRedAmount, bill);
            default -> throw new ServiceException(FmsErrorCode.E70890);
        }
    }

    private static void pushMsg(FmsPaymentApplyBillBase paymentApplyBillBase, boolean isAllSourceOrderRedFlushed) {
        // 发送消息
        MessagePushParam messagePushParam = new MessagePushParam();
        messagePushParam.setToIds(Collections.singleton(paymentApplyBillBase.getCreateBy()));
        messagePushParam.setOrgId(paymentApplyBillBase.getOrgId());
        messagePushParam.setTenantId(paymentApplyBillBase.getTenantId());
        // 消息模板
        MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{
                CommonI18nParamUtil.getCurlyBracesParam(BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue()), paymentApplyBillBase.getBillCode()});
        messagePushParam.setBodyParam(bodyParam);
        messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(paymentApplyBillBase.getBillId(),
                BizSourceBillTypeEnum.PAYMENT_APPLY_BILL,
                paymentApplyBillBase.getBillCode(),
                paymentApplyBillBase.getCreateBy()));

        MessagePushUtil.asyncPushMessage(isAllSourceOrderRedFlushed ? MessageKeyEnum.PAYMENT_BILL_RED_RESERVES_PAYMENT_APPLY_BILL_MSG
                : MessageKeyEnum.PART_PAYMENT_BILL_RED_RESERVES_PAYMENT_APPLY_BILL_MSG, messagePushParam);
    }

    private void writeOffProcessLogicRefundApply(Long applyId,
                                                 AtomicBoolean isAllSourceOrderRedFlushed,
                                                 AtomicReference<BigDecimal> currentRedAmount) {
        FmsRefundApplyBillBase refundApplyBillBase = fmsRefundApplyBillService.getById(applyId);
        if (Objects.isNull(refundApplyBillBase)) {
            return;
        }
        isAllSourceOrderRedFlushed.set(true);

        if (Objects.equals(refundApplyBillBase.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            throw new ServiceException(FmsErrorCode.E70894);
        }
        // 获取与该付款申请单关联的订单信息
        List<FmsApplyBillRelationOrder> relationOrders = applyBillRelationOrderService.list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .eq(FmsApplyBillRelationOrder::getBillId, applyId)
                .eq(FmsApplyBillRelationOrder::getDeleteFlag, 0));
        if (CollUtil.isEmpty(relationOrders)) {
            log.warn(">>> 付款单红冲上游单据付款申请单未找到关联订单信息，请排查，但不影响正常功能：付款申请单ID：{}", applyId);
            return;
        }
        if (BizOrderStatusEnum.CANCELLED.getValue().equals(refundApplyBillBase.getBillStatus())) {
            return;
        }
        // 如果上游单据是售后服务单，则更新售后服务单的退款状态为未付款
        if (BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue().equals(refundApplyBillBase.getSourceOrderType())) {
            //暂不考虑退款申请多源单问题和售后单多个退款申请问题，不扩散需求
            afterSalesOrderService.update(new LambdaUpdateWrapper<BizAfterSalesOrder>()
                    .set(BizAfterSalesOrder::getRefundStatus, BizAfterSaleOrderOtherStatusEnum.GENERATED.getCode())
                    .eq(BizAfterSalesOrder::getId, refundApplyBillBase.getSourceOrderId()));
        }

        // 单据状态更新为未完成、退款状态更新为未退款
        fmsRefundApplyBillService.update(new LambdaUpdateWrapper<FmsRefundApplyBillBase>()
                .set(FmsRefundApplyBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(FmsRefundApplyBillBase::getRefundStatus, FmsRefundStatusEnum.NO_REFUND.getVal())
                .set(FmsRefundApplyBillBase::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .eq(FmsRefundApplyBillBase::getBillId, applyId));
        applyBillRelationOrderService.update(new LambdaUpdateWrapper<FmsApplyBillRelationOrder>()
                .in(FmsApplyBillRelationOrder::getRelationId, relationOrders.stream().map(FmsApplyBillRelationOrder::getRelationId).toList())
                .eq(FmsApplyBillRelationOrder::getBillId, applyId)
                .set(FmsApplyBillRelationOrder::getActualPaymentStatus, 0));

        processOperation.disable(applyId);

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

    /**
     * 处理差旅报销申请单的冲销逻辑
     *
     * @param applyId                    差旅报销申请ID
     * @param isAllSourceOrderRedFlushed 是否所有源订单都已冲销的标志
     * @param redFlushInvoiceSourceIds
     * @param currentRedAmount
     */
    private void writeOffProcessLogicTravelExpenseApply(Long applyId,
                                                        AtomicBoolean isAllSourceOrderRedFlushed,
                                                        Map<Long, BigDecimal> redFlushInvoiceSourceIds,
                                                        AtomicReference<BigDecimal> currentRedAmount,
                                                        FmsPaymentBillBase bill) {
        // 1. 查询差旅报销申请单详情
        BaseResult<FmsTravelExpenseApplyDetailVo> baseResult = travelExpenseApplyService.queryDetailById(applyId);
        if (!baseResult.isSuccess()) {
            throw new ServiceException(baseResult.errorCode());
        }
        FmsTravelExpenseApplyDetailVo data = baseResult.getData();
        if (Objects.isNull(data) || Objects.isNull(data.getBase())) {
            return;
        }
        FmsExpenseApply travelExpenseApply = data.getBase();
        redFlushInvoiceSourceIds.put(travelExpenseApply.getApplyId(), travelExpenseApply.getApplyAmount());
        // 2. 单据状态更新为未完成，审批状态更新为未提交，作废原审批流程
        expenseApplyService.update(new LambdaUpdateWrapper<FmsExpenseApply>()
                .set(FmsExpenseApply::getApplyStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(FmsExpenseApply::getApprovalStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(FmsExpenseApply::getPaymentStatus, FmsPaymentStatusEnum.UNPAID.getVal())
                .eq(FmsExpenseApply::getApplyId, applyId));
        expenseApplyItemService.update(new LambdaUpdateWrapper<FmsExpenseApplyItem>()
                .eq(FmsExpenseApplyItem::getApplyId, applyId)
                .set(FmsExpenseApplyItem::getActualPaymentStatus, 0));
        // 3. 作废原审批流程
        BaseResult<Object> disable = processOperation.disable(applyId);
        if (!disable.isSuccess()) {
            log.warn(">>> 差旅费用报销单 method: writeOffProcessLogicTravelExpenseApply，作废原审批流程异常，applyId: {}，原因: {}", applyId, disable.getMsg());
        }
        isAllSourceOrderRedFlushed.set(true);
        // 4. 借款明细冲销
        if (CollUtil.isNotEmpty(data.getExpenseApplyLoanList())) {
            expenseApplyService.restoreLoanBalance(applyId);
        }
        // 5. 进项发票
        inputInvoiceChangeService.writeOffOrder(applyId, BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue(), bill, Boolean.TRUE);
        // 发送消息
        MessagePushParam messagePushParam = new MessagePushParam();
        messagePushParam.setToIds(Collections.singleton(travelExpenseApply.getCreateBy()));
        messagePushParam.setOrgId(travelExpenseApply.getOrgId());
        messagePushParam.setTenantId(travelExpenseApply.getTenantId());
        // 消息模板
        MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{
                CommonI18nParamUtil.getCurlyBracesParam(BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER.getValue()), travelExpenseApply.getApplyCode()});
        messagePushParam.setBodyParam(bodyParam);
        messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(travelExpenseApply.getApplyId(),
                BizSourceBillTypeEnum.TRAVEL_EXPENSE_APPLY_ORDER,
                travelExpenseApply.getApplyCode(),
                travelExpenseApply.getCreateBy()));
        MessagePushUtil.asyncPushMessage(isAllSourceOrderRedFlushed.get()
                ? MessageKeyEnum.PAYMENT_BILL_RED_RESERVES_TRAVEL_EXPENSE_APPLY_BILL_MSG
                : MessageKeyEnum.PART_PAYMENT_BILL_RED_RESERVES_TRAVEL_EXPENSE_APPLY_BILL_MSG, messagePushParam);
    }

    private void writeOffProcessLogicExpenseApply(Long applyId,
                                                  AtomicBoolean isAllSourceOrderRedFlushed,
                                                  AtomicBoolean isAbnormal,
                                                  Map<Long, BigDecimal> redFlushInvoiceSourceIds,
                                                  AtomicReference<BigDecimal> currentRedAmount,
                                                  FmsPaymentBillBase bill) {
        FmsExpenseApply expenseApply = expenseApplyService.getById(applyId);
        // 校验：如果没查到，直接返回，
        // 如果查到了，但是被冻结，则不能红冲
        // 如果查到了，但是已被作废，则不做任何处理
        if (Objects.isNull(expenseApply)) {
            return;
        }
        isAllSourceOrderRedFlushed.set(true);
        if (Boolean.TRUE.equals(expenseApply.getOrderFreezeStatus())) {
            throw new ServiceException(FmsErrorCode.E70877, expenseApply.getApplyCode());
        }
        // 获取与该费用申请单关联的费用项信息
        List<FmsExpenseApplyItem> applyItems = expenseApplyItemService.list(new LambdaQueryWrapper<FmsExpenseApplyItem>()
                .eq(FmsExpenseApplyItem::getApplyId, applyId)
                .eq(FmsExpenseApplyItem::getActualPaymentStatus, 1));
        if (CollUtil.isEmpty(applyItems)) {
            log.warn(">>> 付款单红冲上游单据费用报销单未找到关联费用项信息，请排查，但不影响正常功能：费用报销单ID：{}", applyId);
            return;
        }
        isAbnormal.set(false);
        redFlushInvoiceSourceIds.put(applyId, expenseApply.getTotalBaseCurrencyAmount());
        if (BizOrderStatusEnum.CANCELLED.getValue().equals(expenseApply.getApplyStatus())) {
            return;
        }
        // 需要处理付款状态的物流结算单
        List<Long> settlementIds = new ArrayList<>();
        if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(expenseApply.getSourceBillType())) {
            // 物流结算单生成的费用报销单，需要处理
            List<Long> relationIds = applyItems.stream().map(FmsExpenseApplyItem::getSourceBillId).filter(Objects::nonNull).toList();
            settlementIds.addAll(relationIds);
        }
        // 进项发票
        inputInvoiceChangeService.writeOffOrder(applyId, BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue(), bill, Boolean.TRUE);

        if (CollUtil.isNotEmpty(settlementIds)) {
            settlementBaseService.paymentBillWriteOffProcessLogic(settlementIds);
        }
        // 单据状态更新为未完成，审批状态更新为未提交，作废原审批流程
        expenseApplyService.update(new LambdaUpdateWrapper<FmsExpenseApply>()
                .set(FmsExpenseApply::getApplyStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(FmsExpenseApply::getApprovalStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(FmsExpenseApply::getPaymentStatus, FmsPaymentStatusEnum.UNPAID.getVal())
                .eq(FmsExpenseApply::getApplyId, applyId));
        expenseApplyItemService.update(new LambdaUpdateWrapper<FmsExpenseApplyItem>()
                .eq(FmsExpenseApplyItem::getApplyId, applyId)
                .set(FmsExpenseApplyItem::getActualPaymentStatus, 0));
        // 作废原审批流程
        BaseResult<Object> disable = processOperation.disable(applyId);
        if (!disable.isSuccess()) {
            log.warn(">>> 费用报销单 method: paymentBillWriteOffProcessLogic，作废原审批流程异常，{}", disable.getMsg());
        }
        // 借款明细冲销
        if (expenseApplyService.hasLoan(applyId)) {
            expenseApplyService.restoreLoanBalance(applyId);
        }
        // 发送消息
        MessagePushParam messagePushParam = new MessagePushParam();
        messagePushParam.setToIds(Collections.singleton(expenseApply.getCreateBy()));
        messagePushParam.setOrgId(expenseApply.getOrgId());
        messagePushParam.setTenantId(expenseApply.getTenantId());
        // 消息模板
        MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{
                CommonI18nParamUtil.getCurlyBracesParam(BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER.getValue()), expenseApply.getApplyCode()});
        messagePushParam.setBodyParam(bodyParam);
        messagePushParam.setMessageJumpParamVos(messagePushParam.addMessageJump(expenseApply.getApplyId(),
                BizSourceBillTypeEnum.EXPENSE_APPLY_ORDER,
                expenseApply.getApplyCode(),
                expenseApply.getCreateBy()));
        MessagePushUtil.asyncPushMessage(isAllSourceOrderRedFlushed.get()
                ? MessageKeyEnum.PAYMENT_BILL_RED_RESERVES_EXPENSE_APPLY_BILL_MSG
                : MessageKeyEnum.PART_PAYMENT_BILL_RED_RESERVES_EXPENSE_APPLY_BILL_MSG, messagePushParam);
    }

    /**
     * 处理付款申请单红冲的业务逻辑
     */
    private void writeOffProcessLogicPaymentApply(Long applyId,
                                                  List<Long> sourceOrderIds,
                                                  FmsPaymentBillBase bill,
                                                  AtomicReference<BigDecimal> currentRedAmount,
                                                  AtomicBoolean isAllSourceOrderRedFlushed,
                                                  AtomicBoolean isAbnormal,
                                                  Map<Long, BigDecimal> redFlushInvoiceSourceIds) {
        // 根据申请ID获取付款申请单基础信息
        FmsPaymentApplyBillBase paymentApplyBillBase = paymentApplyBillService.getById(applyId);
        // 校验：如果没查到，直接返回，如果查到了，但是被冻结，则不能红冲
        if (Objects.isNull(paymentApplyBillBase)) {
            return;
        }

        if (Boolean.TRUE.equals(paymentApplyBillBase.getOrderFreezeStatus())) {
            throw new ServiceException(FmsErrorCode.E70871, paymentApplyBillBase.getBillCode());
        }
        // 获取与该付款申请单关联的订单信息
        List<FmsApplyBillRelationOrder> relationOrders = applyBillRelationOrderService.list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                .eq(FmsApplyBillRelationOrder::getBillId, applyId)
                .eq(FmsApplyBillRelationOrder::getDeleteFlag, 0));
        if (CollUtil.isEmpty(relationOrders)) {
            log.warn(">>> 付款单红冲上游单据付款申请单未找到关联订单信息，请排查，但不影响正常功能：付款申请单ID：{}", applyId);
            return;
        }
        // 用于存储需要红冲的关联订单
        List<FmsApplyBillRelationOrder> redFlushOrders = new ArrayList<>();
        if (CollUtil.isEmpty(sourceOrderIds)) {
            // 如果源订单ID列表为空或者关联订单列表与源订单ID列表大小相等，则全部红冲
            for (FmsApplyBillRelationOrder relationOrder : relationOrders) {
                if (relationOrder.getActualPaymentStatus() != 1) {
                    continue;
                }
                relationOrder.setActualPaymentStatus(3);
                // 累加当前红冲金额
                redFlushOrders.add(relationOrder);
            }
            isAllSourceOrderRedFlushed.set(true);
            redFlushInvoiceSourceIds.put(paymentApplyBillBase.getBillId(), currentRedAmount.get());
        } else {
            currentRedAmount.set(BigDecimal.ZERO);
            for (FmsApplyBillRelationOrder relationOrder : relationOrders) {
                // 如果当前关联订单ID在源订单ID列表中
                if (sourceOrderIds.contains(relationOrder.getRelationId())) {
                    // 如果该关联订单已经红冲，则抛出异常
                    if (relationOrder.getActualPaymentStatus() != 1) {
                        throw new ServiceException(FmsErrorCode.E70878, relationOrder.getRelationCode());
                    }
                    relationOrder.setActualPaymentStatus(3);
                    // 累加当前红冲金额
                    currentRedAmount.updateAndGet(v -> v.add(relationOrder.getApplyAmount()));
                    redFlushOrders.add(relationOrder);
                    redFlushInvoiceSourceIds.put(relationOrder.getRelationId(), relationOrder.getApplyAmount());
                }
            }
        }
        // 如果所有关联订单都已红冲或已扣除，设置isAllSourceOrderRedFlushed为true
        if (relationOrders.stream().allMatch(r -> r.getActualPaymentStatus() == 2 || r.getActualPaymentStatus() == 3)) {
            isAllSourceOrderRedFlushed.set(true);
        }
        // 如果所有已作废关联订单都不是已付款，设置isAbnormal为false
        if (relationOrders.stream().filter(r -> r.getIsCancel() == 1)
                .noneMatch(r -> r.getActualPaymentStatus() == 1)) {
            isAbnormal.set(false);
        }
        // 更新关联订单的红冲状态
        if (CollUtil.isNotEmpty(redFlushOrders)) {
            applyBillRelationOrderService.update(new LambdaUpdateWrapper<FmsApplyBillRelationOrder>()
                    .in(FmsApplyBillRelationOrder::getRelationId, redFlushOrders.stream().map(FmsApplyBillRelationOrder::getRelationId).toList())
                    .eq(FmsApplyBillRelationOrder::getBillId, applyId)
                    .set(FmsApplyBillRelationOrder::getActualPaymentStatus, 3));
        }
        if (BizOrderStatusEnum.CANCELLED.getValue().equals(paymentApplyBillBase.getBillStatus())) {
            log.info(">>> 付款单 method: writeOffProcessLogicPaymentApply，付款单已作废，不处理后续状态混滚等问题");
            return;
        }
        // 需要处理付款状态的采购订单
        List<Long> purchaseOrderIds = new ArrayList<>();
        // 需要处理付款状态的物流结算单
        List<Long> settlementIds = new ArrayList<>();
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(paymentApplyBillBase.getSourceBillType())) {
            // 采购订单生成的付款申请单，需要处理
            List<Long> relationIds = redFlushOrders.stream().filter(r -> r.getIsCancel() != 1)
                    .map(FmsApplyBillRelationOrder::getRelationId).filter(Objects::nonNull).toList();
            purchaseOrderIds.addAll(relationIds);
        }
        if (BizSourceBillTypeEnum.WMS_SETTLEMENT.getValue().equals(paymentApplyBillBase.getSourceBillType())) {
            // 物流结算单生成的付款申请单，需要处理
            List<Long> relationIds = redFlushOrders.stream().filter(r -> r.getIsCancel() != 1)
                    .map(FmsApplyBillRelationOrder::getRelationId).filter(Objects::nonNull).toList();
            settlementIds.addAll(relationIds);
        }
        if (CollUtil.isNotEmpty(purchaseOrderIds)) {
            purchaseOrderService.paymentBillWriteOffProcessLogic(purchaseOrderIds);
        }
        if (CollUtil.isNotEmpty(settlementIds)) {
            settlementBaseService.paymentBillWriteOffProcessLogic(settlementIds);
        }
        if (BizSourceBillTypeEnum.NONE.getValue().equals(paymentApplyBillBase.getSourceBillType())) {
            inputInvoiceChangeService.writeOffOrder(paymentApplyBillBase.getBillId(), BizSourceBillTypeEnum.PAYMENT_APPLY_BILL.getValue(), bill, isAllSourceOrderRedFlushed.get());
        }
        // 如果所有关联订单都已红冲
        if (isAllSourceOrderRedFlushed.get()) {
            // 付款申请单关联订单
            List<FmsApplyBillRelationOrder> fmsPaymentRelationBills = applyBillRelationOrderService.list(new LambdaQueryWrapper<FmsApplyBillRelationOrder>()
                    .in(FmsApplyBillRelationOrder::getBillId, applyId));
            BigDecimal totalApplyAmount = fmsPaymentRelationBills.stream().map(FmsApplyBillRelationOrder::getApplyAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            totalApplyAmount = settingAmountFormat(totalApplyAmount);
            BigDecimal baseCurrencyAmount = CurrencyRateConvertUtil.convert(paymentApplyBillBase.getCurrencyName(), totalApplyAmount);
            // 将付款申请单状态更新为未完成
            paymentApplyBillService.update(new LambdaUpdateWrapper<FmsPaymentApplyBillBase>()
                    .set(FmsPaymentApplyBillBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                    .set(FmsPaymentApplyBillBase::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                    .set(FmsPaymentApplyBillBase::getPaymentStatus, FmsPaymentStatusEnum.UNPAID.getVal())
                    .set(FmsPaymentApplyBillBase::getBaseCurrencyAmount, baseCurrencyAmount)
                    .set(FmsPaymentApplyBillBase::getTotalAmount, totalApplyAmount)
                    .eq(FmsPaymentApplyBillBase::getBillId, applyId));
            applyBillRelationOrderService.update(new LambdaUpdateWrapper<FmsApplyBillRelationOrder>()
                    .eq(FmsApplyBillRelationOrder::getBillId, applyId)
                    .set(FmsApplyBillRelationOrder::getActualPaymentStatus, 0));
            processOperation.disable(applyId);
        }
        pushMsg(paymentApplyBillBase, isAllSourceOrderRedFlushed.get());

    }

    private void generateRedBill(FmsPaymentBillBase paymentBillBase,
                                 AtomicReference<BigDecimal> currentRedAmount) {
        // 生成红单
        FmsPaymentBillBase redBill = new FmsPaymentBillBase();
        // 将原付款单的属性复制到红单
        BeanUtil.copyProperties(paymentBillBase, redBill);
        // 为红单生成唯一ID
        redBill.setBillId(IdWorker.getId());
        // 标记为红单
        redBill.setIsRedBill(Boolean.TRUE);
        // 生成编码并校验
        GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.PAYMENT_BILL, BizSourceBillTypeEnum.PAYMENT_BILL,
                redBill.getBillId(), "", redBill.getOrgId(), redBill.getTenantId());
        redBill.setBillCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
        // 红单的实际金额和应付金额为当前红冲金额的负数
        redBill.setActuallyAmount(currentRedAmount.get().negate());
        redBill.setPayableAmount(currentRedAmount.get().negate());
        Long id = paymentBillBase.getBillId();
        // 设置红单的源单据ID和源单据编码
        redBill.setRedSourceBillId(id);
        redBill.setRedSourceBillCode(paymentBillBase.getBillCode());
        // 标记不是子单
        redBill.setIsSubBill(Boolean.FALSE);
        // 标记无异常
        redBill.setIsAbnormal(Boolean.FALSE);
        redBill.setIsRedReverse(Boolean.FALSE);
        Date now = new Date();
        // 设置创建时间和更新时间
        redBill.setCreateTime(now);
        redBill.setUpdateTime(now);

        // 红单关联订单
        List<FmsPaymentRelationBill> relationBills = relationBillService.list(new LambdaQueryWrapper<FmsPaymentRelationBill>()
                .eq(FmsPaymentRelationBill::getBillId, id));
        List<FmsPaymentRelationBill> relationBillInsertBatch = new ArrayList<>();
        for (FmsPaymentRelationBill relationBill : relationBills) {
            FmsPaymentRelationBill relationBillInsert = new FmsPaymentRelationBill();
            // 复制原关联订单的属性到新的关联订单
            BeanUtil.copyProperties(relationBill, relationBillInsert);
            relationBillInsert.setBillId(redBill.getBillId());
            relationBillInsert.setId(IdWorker.getId());
            relationBillInsert.setIsCancel(BizOrderIsCancelEnum.NORMAL.getValue());
            relationBillInsertBatch.add(relationBillInsert);
        }
        // 订单溯源
        WmsOrderTrace wmsOrderTrace = new WmsOrderTrace();
        wmsOrderTrace.setOrderType(BizSourceBillTypeEnum.PAYMENT_BILL.getValue());
        wmsOrderTrace.setOrderId(redBill.getBillId());
        wmsOrderTrace.setOrderCode(redBill.getBillCode());
        wmsOrderTrace.setPreOrderId(id);
        wmsOrderTrace.setTraceTime(System.currentTimeMillis());

        // 附件处理
        paymentBillBaseService.mergeFiles(Lists.newArrayList(id), paymentBillBase.getCreateBy(), redBill);
        // 保存红单到数据库
        baseMapper.insert(redBill);
        // 批量保存红单关联订单到数据库
        if (CollUtil.isNotEmpty(relationBillInsertBatch)) {
            log.info("保存红单关联数据:{}", relationBillInsertBatch);
            relationBillService.insertBatch(relationBillInsertBatch);
        }
        // 新增订单溯源信息到数据库
        orderTraceService.save(wmsOrderTrace);
    }

    /**
     * 锁上下文对象，贯穿整个红冲生命周期
     */
    private static class LockContext {
        Long paymentBillId;
        SimpleUserInfo originSimpleUser;
        List<Long> sourceOrderIds;

        // 锁状态
        boolean paymentBillLocked = false;
        boolean masterOrderLocked = false;
        List<String> acquiredSourceOrderLocks = new ArrayList<>();

        // 锁key缓存
        String paymentBillLockKey;
        String masterOrderLockKey;
    }

}
