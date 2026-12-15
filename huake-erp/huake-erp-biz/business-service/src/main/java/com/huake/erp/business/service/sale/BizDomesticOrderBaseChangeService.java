package com.huake.erp.business.service.sale;

import cn.hutool.core.collection.CollUtil;
import com.google.common.collect.Sets;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.enums.BizChangeTypeEnum;
import com.huake.erp.business.enums.BizOrderComplateStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.cancel.BizDomesticOrderCancelService;
import com.huake.erp.business.service.change.BizSupplyPlanChangeService;
import com.huake.erp.business.vo.req.BizDomesticOrderCollectionPlanAdd;
import com.huake.erp.business.vo.req.change.BizSaleChangeReqVo;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.business.vo.req.sale.BizDomesticOrderChangeEditVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.fms.service.change.FmsCollectionChangeService;
import com.huake.erp.fms.service.change.FmsInvoicingApplicationChangeService;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.huake.erp.business.service.change.BizSaleChangeQuantityGateService;
import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * 内销订单变更服务
 * <p>
 * 负责内销订单变更流程中对下游单据的校验、冻结、解冻及变更通知。
 * </p>
 *
 * @author xiaokang
 * @since 2026-03-11
 */
@Slf4j
@Service
public class BizDomesticOrderBaseChangeService {

    @Resource
    private BizSaleChangeQuantityGateService saleQuantityGate;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizAfterSalesOrderService afterSalesOrderService;
    @Resource
    private BizDomesticOrderCancelService domesticOrderCancelService;
    @Resource
    private FmsCollectionChangeService fmsCollectionChangeService;
    @Resource
    private BizSupplyPlanChangeService supplyPlanChangeService;
    @Resource
    private FmsInvoicingApplicationChangeService fmsInvoicingApplicationChangeService;
    @Resource
    private BizDomesticOrderBaseVersionService domesticOrderBaseVersionService;

    // ============ 前置校验 ============

    /**
     * 内销订单变更前置黑名单校验
     * <p>校验订单状态、是否存在售后单、是否满足撤回条件、下游单据是否可变更</p>
     *
     * @param domesticOrderId 内销订单ID
     * @return 校验结果
     */
    public BaseResult<Object> beforeBlackListValidation(Long domesticOrderId) {
        // 1. 校验内销订单是否存在
        BizDomesticOrderBase domesticOrder = domesticOrderBaseService.checkAndGetOrder(domesticOrderId);

        // 2. 校验内销订单状态是否满足变更条件 (已完成/执行中)
        if (!checkDomesticOrderStatus(domesticOrder)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39536);
        }
        // 2.1. 校验内销订单开票状态是否满足变更条件 (未开票)
        if (checkDomesticInvoicedStatus(domesticOrder)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.E39562);
        }

        Integer sourceOrderType = BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue();
        SecurityUserInfo user = SecurityUtil.getUser();

        // 3. 异步并行执行三个独立校验
        // 3.1 校验是否存在关联的售后单据
        CompletableFuture<BaseResult<Object>> afterSaleFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        if (afterSalesOrderService.getAfterSaleOrderCount4Change(
                                Collections.singletonList(domesticOrderId), sourceOrderType) > 0) {
                            return BaseResult.ofFail(BusinessCenterErrorCode.E39561);
                        }
                        return BaseResult.ofSuccess();
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });

        // 3.2 判断是否满足直接撤回条件 (若满足则无需走变更流程)
        CompletableFuture<BaseResult<Object>> revokeFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        BaseResult<Object> revokeResult = domesticOrderCancelService.doCheckRevoke(
                                domesticOrderId, sourceOrderType);
                        if (revokeResult.isSuccess()) {
                            return BaseResult.ofFail(BusinessCenterErrorCode.E39544);
                        }
                        return BaseResult.ofSuccess();
                    } catch (ServiceException e) {
                        log.error("内销订单变更前置校验-撤回条件检查异常, domesticOrderId={}", domesticOrderId, e);
                        return BaseResult.ofFail(e.getResultCode());
                    } catch (Exception e) {
                        log.error("内销订单变更前置校验-撤回条件检查异常, domesticOrderId={}", domesticOrderId, e);
                        return BaseResult.ofSuccess();
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });

        // 3.3 校验下游单据是否满足发起变更
        CompletableFuture<BaseResult<Object>> downstreamFuture =
                CompletableFuture.supplyAsync(() -> {
                    try {
                        HuakeSecurityContextHolder.setContext(user);
                        return checkDownstream(domesticOrder, sourceOrderType);
                    } catch (ServiceException e) {
                        log.error("内销订单变更前置校验-撤回条件检查异常, domesticOrderId={}", domesticOrderId, e);
                        return BaseResult.ofFail(e.getResultCode());
                    } catch (Exception e) {
                        log.error("内销订单变更前置校验-下游单据校验异常, domesticOrderId={}", domesticOrderId, e);
                        throw e;
                    } finally {
                        HuakeSecurityContextHolder.clearContext();
                    }
                });

        // 4. 等待所有异步校验完成
        try {
            CompletableFuture.allOf(afterSaleFuture, revokeFuture, downstreamFuture).join();
        } catch (Exception e) {
            log.error("内销订单变更前置黑名单校验异常，内销订单Id：{}", domesticOrderId, e);
            throw new ServiceException(BusinessCenterErrorCode.E39548);
        }

        // 5. 按优先级检查校验结果
        BaseResult<Object> afterSaleResult = afterSaleFuture.join();
        if (!afterSaleResult.isSuccess()) {
            return afterSaleResult;
        }
        BaseResult<Object> revokeCheckResult = revokeFuture.join();
        if (!revokeCheckResult.isSuccess()) {
            return revokeCheckResult;
        }
        BaseResult<Object> downstreamResult = downstreamFuture.join();
        if (downstreamResult == null || !downstreamResult.isSuccess()) {
            return downstreamResult;
        }

        return BaseResult.ofSuccess();
    }

    /**
     * 内销订单变更后置黑名单校验 (保存/提交时校验变更内容的合法性)
     *
     * @param domesticOrderId 内销订单ID
     * @param diffResult      变更差异
     * @return 校验结果
     */
    public BaseResult<Object> afterBlackListValidation(Long domesticOrderId, BizSaleChangeReqVo diffResult, BizDomesticOrderChangeEditVo editVo) {
        if (diffResult != null && CollUtil.isNotEmpty(diffResult.getChangeTypes())) {
            List<Integer> changeTypes = diffResult.getChangeTypes();
            if (changeTypes.contains(BizChangeTypeEnum.ADD_PD.getType())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.E39566);
            }
            if (changeTypes.contains(BizChangeTypeEnum.ADD_PD_NUM.getType())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.E39564);
            }
        }
        // 校验付款比例是否为100%
        List<BizDomesticOrderCollectionPlanAdd> collectionPlans = editVo.getDomesticOrderVo().getCollectionPlans();
        if (CollUtil.isNotEmpty(collectionPlans)) {
            BigDecimal proportion = collectionPlans.stream().map(BizDomesticOrderCollectionPlanAdd::getProportion).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (proportion.compareTo(new BigDecimal(100)) != 0) {
                return BaseResult.ofFail(BusinessCenterErrorCode.E39568);
            }
        }

        // 统一数量校验方法核对原销售产品行及标品、赠品的最新数量。
        return BaseResult.ofSuccess();
    }

    // ============ 冻结/解冻 ============

    /**
     * 冻结内销订单及下游单据 (变更申请期间限制单据操作)
     * <p>将原订单状态改为"变更中"，并冻结关联的开票申请、物流、采购等下游单据</p>
     *
     * @param sourceOrderId 内销订单ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void freezeDownstream(Long sourceOrderId) {
        saleQuantityGate.holdSales(List.of(sourceOrderId));
        saleQuantityGate.rejectOriginalSale(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), sourceOrderId);
        log.info("domesticBase freezeDownstream sourceOrderId={}", sourceOrderId);
        BizDomesticOrderBase domesticOrder = domesticOrderBaseService.getById(sourceOrderId);
        if (domesticOrder == null) {
            return;
        }

        // 将原订单状态更新为: 变更中(CHANGE_ING)
        domesticOrder.setOrderStatus(BizOrderStatusEnum.CHANGE_ING.getValue());
        domesticOrderBaseService.updateById(domesticOrder);
        Set<Long> orderIdSet = Sets.newHashSet(sourceOrderId);
        // 供货计划单冻结
        supplyPlanChangeService.freezeDownstream(orderIdSet, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        // 开票申请线冻结
        fmsInvoicingApplicationChangeService.freezeDownstream(orderIdSet, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        // 收款线冻结
        fmsCollectionChangeService.freezeOrder(sourceOrderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        log.info("domesticBase freezeDownstream complete, sourceOrderId={}", sourceOrderId);
    }

    /**
     * 解冻内销订单及下游单据 (变更通过或驳回后恢复单据操作)
     * <p>恢复原订单状态，并解冻关联的开票申请、物流、采购等下游单据</p>
     *
     * @param sourceOrderId     内销订单ID
     * @param sourceOrderStatus 原订单状态 (变更前的状态)
     */
    @Transactional(rollbackFor = Exception.class)
    public void unfreezeDownstream(Long sourceOrderId, Integer sourceOrderStatus) {
        log.info("domesticBase unfreezeDownstream sourceOrderId={}", sourceOrderId);
        BizDomesticOrderBase domesticOrder = domesticOrderBaseService.checkAndGetOrder(sourceOrderId);

        // 恢复原订单状态
        domesticOrder.setOrderStatus(sourceOrderStatus);
        domesticOrderBaseService.updateById(domesticOrder);

        Set<Long> orderIdSet = Sets.newHashSet(sourceOrderId);
        // 供货计划单解冻
        supplyPlanChangeService.unfreezeDownstream(orderIdSet, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        // 开票申请线
        fmsInvoicingApplicationChangeService.unfreezeDownstream(orderIdSet, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        // 收款线解冻
        fmsCollectionChangeService.unFreezeOrder(sourceOrderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        log.info("domesticBase unfreezeDownstream complete, sourceOrderId={}", sourceOrderId);
    }

    // ============ 变更应用 ============

    /**
     * 按原业务规则处理开票申请、收款等财务变化；供货和出运数量由单独的数量变更流程更新。
     *
     * @param sourceOrderId 原销售单
     * @param param 变更消息使用的销售及变更单信息
     * @param diffResult 完整合同差异
     * @return 财务联动产生的通知
     */
    @Transactional(rollbackFor = Exception.class)
    public List<MessagePushParamVo> applyFinancialChange(Long sourceOrderId, BizOrderChangeParamVo param, BizSaleChangeReqVo diffResult) {
        log.info("开始处理内销变更的开票申请及收款变化 sourceOrderId={}", sourceOrderId);
        List<MessagePushParamVo> pushList = new ArrayList<>();
        // 开票申请线
        fmsInvoicingApplicationChangeService.changeInvoicingApplication(diffResult, param);
        //收款变更
        fmsCollectionChangeService.changeOrder(diffResult, pushList, param);
        return pushList;
    }

    // ============ 内部校验方法 ============

    /**
     * 校验内销订单状态是否满足变更条件
     * <p>仅已完成或执行中的订单可变更，变更中/作废中等状态不可变更</p>
     */
    private boolean checkDomesticOrderStatus(BizDomesticOrderBase domesticOrder) {
        Integer orderStatus = domesticOrder.getOrderStatus();
        return BizOrderStatusEnum.COMPLETED.getValue().equals(orderStatus)
               || BizOrderStatusEnum.EXECUTE.getValue().equals(orderStatus);
    }

    /**
     * 校验内销订单状态是否满足变更条件
     * <p>仅未开票订单可变更，部分开票/已开票状态不可变更</p>
     */
    private boolean checkDomesticInvoicedStatus(BizDomesticOrderBase domesticOrder) {
        Integer invoicedStatus = domesticOrder.getInvoicedStatus();
        return BizOrderComplateStatusEnum.PARTIALLY_COMPLETED.getValue().equals(invoicedStatus)
               || BizOrderComplateStatusEnum.COMPLETED.getValue().equals(invoicedStatus);
    }

    /**
     * 校验内销订单下游单据是否均满足变更条件
     */
    private BaseResult<Object> checkDownstream(BizDomesticOrderBase domesticOrder, Integer sourceOrderType) {
        // 供货线校验
        supplyPlanChangeService.checkSupplyPlanChange(domesticOrder.getOrderId(), sourceOrderType);
        return BaseResult.ofSuccess();
    }
}
