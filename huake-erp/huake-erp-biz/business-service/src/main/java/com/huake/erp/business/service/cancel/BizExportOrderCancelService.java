package com.huake.erp.business.service.cancel;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.controller.BizSaleOrderCommonService;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.cancel.BizOrderCancelFlow;
import com.huake.erp.business.entity.cancel.BizOrderCancelFlowRel;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizExportOrderProductService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.cancel.BizOrderCreatorVO;
import com.huake.erp.common.annotation.RevokeHandler;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.service.cancel.FmsCollectionClaimCancelService;
import com.huake.erp.fms.service.cancel.FmsInvoicingApplicationCancelService;
import com.huake.erp.fms.service.change.FmsOutputInvoiceChangeService;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.service.WmsDeclarationDocumentsService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsOutboundDeliveryBaseService;
import com.huake.erp.wms.service.cancel.WmsInvoiceCancelService;
import com.huake.erp.wms.service.cancel.WmsSettlementCancelService;
import com.huake.erp.wms.vo.req.WmsOrderTraceReq;
import com.huake.erp.wms.vo.resp.WmsOrderTraceTable;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 出口订单逆向服务类
 *
 * @author heyangyang
 * @since 2024-11-08
 */
@Service("bizExportOrderCancelService")
@Slf4j
@RevokeHandler(billType = BizSourceBillTypeEnum.EXPORT_ORDER)
public class BizExportOrderCancelService implements IOrderRevokeService {

    @Resource
    private WmsInvoiceCancelService wmsInvoiceCancelService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizExportOrderProductService exportOrderProductService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;
    @Resource
    private FmsCollectionClaimCancelService fmsCollectionClaimCancelService;
    @Resource
    private BizAfterSalesOrderService afterSalesOrderService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private BizSupplyPlanCancelService supplyPlanCancelService;
    @Resource
    private BizPurchaseOrderCancelService bizPurchaseOrderCancelService;
    @Resource
    private WmsSettlementCancelService settlementCancelService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private BizSaleOrderCommonService bizSaleOrderCommonService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsOutboundDeliveryBaseService wmsOutboundDeliveryBaseService;
    @Resource
    private WmsDeclarationDocumentsService declarationDocumentsService;
    @Resource
    private FmsInvoicingApplicationCancelService fmsInvoicingApplicationCancelService;
    @Resource
    private FmsOutputInvoiceChangeService fmsOutputInvoiceChangeService;

    /**
     * 校验出口订单据是否可作废
     * 发起作废审批的前置条件
     * ● 作废中和已作废的不能再次发起作废
     * ● 当前订单未在审批中操作
     * ● 两个销售订单生成下游的采购订单合并了也不能发起作废   袁野
     * ● 两个销售订单生成的下游的出运计划单合并了也不能发起作废 贺洋洋
     * ● 不存在售后服务单(退款申请单、售后服务单、销售退货单、采购退货单)
     * ● 超量采购的销售订单商品被其他销售订单引用不能发起作废  袁野+康敏
     * ● 和销售订单有关的采购订单(合并库存采购的采购)入库被被其他非本单单据引用了 袁野+康敏
     * ● 付款单实付金额和应付金额不一致时  贺洋洋+袁野+李伟康  (销售订单+采购单)
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     * @return #{@link BizOrderCancelFlow}
     */
    @OperationPermissionCheck(objClass = BizExportOrderBase.class, ids = "#sourceOrderId")
    public BaseResult<BizOrderCancelFlow> checkOrderCancel(Long sourceOrderId, Integer sourceOrderType) {
        // 校验订单是否可作废
        BizExportOrderBase exportOrder = exportOrderBaseService.checkAndGetOrder(sourceOrderId);
        SecurityUserInfo user = SecurityUtil.getUser();
        BaseResult<BizOrderCancelFlow> baseResult = baseCheck(exportOrder, user);
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }

        // 是否存在售后服务单
        if (getHasAfterSale(Collections.singletonList(sourceOrderId), sourceOrderType, false)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_AFTER_SALE_ORDER);
        }

        // 物流线校验
        wmsInvoiceCancelService.checkOrderCancel(sourceOrderId, sourceOrderType, BizOrderOperateTypeEnum.CANCEL);
        // 采购线
        bizPurchaseOrderCancelService.checkPurchaseOrderCancel(sourceOrderId);
        // 付款线
        settlementCancelService.checkOrderCancel(Collections.singleton(sourceOrderId), sourceOrderType, BizOrderOperateTypeEnum.CANCEL);

        // 如果可作废 生成作废记录
        List<BizOrderCancelFlowRel> flowRels = new ArrayList<>();
        BizOrderCancelFlowRel cancelFlowRel = new BizOrderCancelFlowRel();
        cancelFlowRel.setIsMasterOrder(true);
        cancelFlowRel.setSourceOrderId(sourceOrderId);
        cancelFlowRel.setSourceOrderType(sourceOrderType);
        cancelFlowRel.setSourceOrderCode(exportOrder.getCode());
        cancelFlowRel.setSourceOrderStatus(exportOrder.getDocumentStatus());
        flowRels.add(cancelFlowRel);
        BizOrderCancelFlow cancelFlow = new BizOrderCancelFlow();
        cancelFlow.setFlowRels(flowRels);
        return BaseResult.ofSuccess(cancelFlow);
    }


    private BaseResult<BizOrderCancelFlow> baseCheck(BizExportOrderBase exportOrder, SecurityUserInfo user) {
        Integer documentStatus = exportOrder.getDocumentStatus();
        // 已作废的不能再次作废
        if (BizOrderStatusEnum.CANCELLED.getValue().equals(documentStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCELLED);
        }
        // 已关闭的不能作废
        if (BizOrderStatusEnum.CLOSED.getValue().equals(documentStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CLOSED);
        }
        // 作废中、关闭中、变更中不能作废
        if (BizOrderStatusEnum.TO_CANCEL.getValue().equals(documentStatus) ||
                BizOrderStatusEnum.TO_CLOSE.getValue().equals(documentStatus) ||
                BizOrderStatusEnum.CHANGE_ING.getValue().equals(documentStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_CANCEL_DOWNSTREAM_DOCUMENT_ERROR);
        }
        // 校验是否开启审批流且在审批中
        Long instanceId = exportOrder.getInstanceId();
        if (BizCommonCheckUtils.isEnableApproval(instanceId)
                && ObjectUtil.equals(exportOrder.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_APPROVAL_PROGRESS);
        }
        return null;
    }

    /**
     * 查询出口订单是否有售后服务单 (退款申请单、售后服务单、销售退货单、采购|生产退货单)
     *
     * @param sourceOrderIds  单据ID
     * @param sourceOrderType 单据类型
     * @param isClose         是否关闭订单
     * @return boolean
     */
    public boolean getHasAfterSale(List<Long> sourceOrderIds, Integer sourceOrderType, Boolean isClose) {
        // 判断是否存在售后服务单(退款申请单、售后服务单、销售退货单、采购|生产退货单)
        long count = afterSalesOrderService.getAfterSaleOrderCount(sourceOrderIds, sourceOrderType, isClose);
        return count > 0;
    }

    /**
     * 获取可作废订单的创建人列表
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     * @return #{@link BizOrderCreatorVO}
     */
    public List<BizOrderCreatorVO> getOrderCreatorByCancel(Long sourceOrderId, Integer sourceOrderType) {
        BizExportOrderBase exportOrderBase = exportOrderBaseService.checkAndGetOrder(sourceOrderId);
        log.info("getOrderCreatorByCancel sourceOrderId = {} sourceOrderType = {}", sourceOrderId, sourceOrderType);
        // 物流线
        List<BizOrderCreatorVO> orderCreatorList = wmsInvoiceCancelService.getOrderCreatorList(sourceOrderId, sourceOrderType);
        // 采购线
        orderCreatorList.addAll(supplyPlanCancelService.getOrderCreatorList(sourceOrderId, sourceOrderType));
        // 判断下游出库单是否已出库，如已出库，需要给上级主管发送审批待办，待上级审批后才冻结下游订单
        // 判断出库状态调整
        int quantityAlreadyShipped = wmsOutboundDeliveryBaseService.quantityAlreadyShipped(sourceOrderId, sourceOrderType);
        if (quantityAlreadyShipped > 0) {
            SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
            SysUser sysUser = sysUserQueryService.selectUserImmediateLimitGeneralManager(user.getUserId(), exportOrderBase.getOrgId());
            if (Objects.nonNull(sysUser)) {
                BizOrderCreatorVO creatorVO = new BizOrderCreatorVO();
                creatorVO.setCreateBy(sysUser.getUserId());
                creatorVO.setCreateName(sysUser.getRealName());
                creatorVO.setIsSuperiors(true);
                orderCreatorList.add(creatorVO);
            }
        }
        return orderCreatorList;
    }


    /**
     * 获取可关闭订单的创建人列表
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     * @return #{@link BizOrderCreatorVO}
     */
    public List<BizOrderCreatorVO> getOrderCreatorByClose(Long sourceOrderId, Integer sourceOrderType) {
        BizExportOrderBase exportOrderBase = exportOrderBaseService.checkAndGetOrder(sourceOrderId);
        log.info("getOrderCreatorByClose sourceOrderId = {} sourceOrderType = {}", sourceOrderId, sourceOrderType);
        // 物流线
        List<BizOrderCreatorVO> orderCreatorList = wmsInvoiceCancelService.getOrderCreatorByClose(sourceOrderId, sourceOrderType);
        // 采购线
        orderCreatorList.addAll(supplyPlanCancelService.getOrderCreatorByClose(sourceOrderId, sourceOrderType));
        // 关闭时需要给上级主管发送审批待办，待上级审批后才冻结下游订单
        SecurityUserInfo user = SecurityUtil.getUser();
        SysUser sysUser = sysUserQueryService.selectUserImmediateLimitGeneralManager(user.getUserId(), exportOrderBase.getOrgId());
        if (Objects.nonNull(sysUser)) {
            BizOrderCreatorVO creatorVO = new BizOrderCreatorVO();
            creatorVO.setCreateBy(sysUser.getUserId());
            creatorVO.setCreateName(sysUser.getRealName());
            creatorVO.setIsSuperiors(true);
            orderCreatorList.add(creatorVO);
        }
        return orderCreatorList;
    }


    /**
     * 作废订单并冻结下游订单
     *
     * @param sourceOrderId   订单id
     * @param sourceOrderType 单据类型
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.EXPORT_ORDER, operateType = BizOrderOperateTypeEnum.TO_CANCEL, ids = "#sourceOrderId")
    public void toCancelOrderAndFreezeBackwardOrder(Long sourceOrderId, Integer sourceOrderType) {
        log.info("exportOrder toCancelOrderAndFreezeBackwardOrder sourceOrderId = {}, sourceOrderType = {} ", sourceOrderId, sourceOrderType);
        BizExportOrderBase exportOrder = exportOrderBaseService.checkAndGetOrder(sourceOrderId);
        // 校验源单是否未完成 未完成的单据可以直接作废
        if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(exportOrder.getDocumentStatus())) {
            directCancel(exportOrder);
            return;
        }
        // 修改源单状态为作废中
        toCancel(exportOrder, BizOrderStatusEnum.TO_CANCEL);
        // 开票申请-销项票线
        fmsInvoicingApplicationCancelService.freezeOrderWithBackward(sourceOrderId, sourceOrderType);
        // 收款线 冻结
//        fmsCollectionClaimCancelService.freezeOrderWithBackward(sourceOrderId, sourceOrderType);
        // 物流发货线
        wmsInvoiceCancelService.freezeOrderWithBackward(sourceOrderId, sourceOrderType);
        // 采购线
        supplyPlanCancelService.freezeOrderWithBackward(sourceOrderId, sourceOrderType);
    }


    /**
     * 源单关闭中-冻结下游订单
     *
     * @param sourceOrderId   订单id
     * @param sourceOrderType 单据类型
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.EXPORT_ORDER, operateType = BizOrderOperateTypeEnum.TO_CLOSE, ids = "#sourceOrderId")
    public void toCloseOrderAndFreezeBackwardOrder(Long sourceOrderId, Integer sourceOrderType) {
        log.info("exportOrder closeOrderAndFreezeBackwardOrder sourceOrderId = {}, sourceOrderType = {} ", sourceOrderId, sourceOrderType);
        BizExportOrderBase exportOrder = exportOrderBaseService.checkAndGetOrder(sourceOrderId);
        // 非执行中的单据不能关闭
        if (!BizOrderStatusEnum.EXECUTE.getValue().equals(exportOrder.getDocumentStatus())) {
            log.error("exportOrder orderStatus = {} so can't to close", exportOrder.getDocumentStatus());
            throw new ServiceException(OrderCancelErrorCode.ORDER_NOT_ALLOW_CLOSE);
        }
        // 修改源单状态为关闭中
        toCancel(exportOrder, BizOrderStatusEnum.TO_CLOSE);
        // 开票申请-销项票线
        fmsInvoicingApplicationCancelService.freezeOrderWithBackward(sourceOrderId, sourceOrderType);
        // 收款线 冻结
//        fmsCollectionClaimCancelService.freezeOrderWithBackward(sourceOrderId, sourceOrderType);
        // 物流发货线
        wmsInvoiceCancelService.freezeOrderWithBackward(sourceOrderId, sourceOrderType);
        // 采购线
        supplyPlanCancelService.freezeOrderWithBackward(sourceOrderId, sourceOrderType);
    }

    /**
     * 直接作废流程
     *
     * @param exportOrder 出口订单
     */
    public void directCancel(BizExportOrderBase exportOrder) {
        exportOrderBaseService.updateBaseStatus(exportOrder.getId(), BizOrderStatusEnum.CANCELLED.getValue());
        if (exportOrder.getSubmitDate() != null
                && (PcsFlowStateEnum.PENDING.getCode().equals(exportOrder.getFlowState())
                    || PcsFlowStateEnum.AGREED.getCode().equals(exportOrder.getFlowState()))) {
            bizSaleOrderCommonService.updateCustomerDealStatus(exportOrder.getCustomerId(),
                    BizSourceBillTypeEnum.EXPORT_ORDER, exportOrder.getId());
        }
    }


    /**
     * 修改订单状态为作废中
     *
     * @param exportOrder 出口订单
     */
    public void toCancel(BizExportOrderBase exportOrder, BizOrderStatusEnum status) {
        exportOrderBaseService.updateBaseStatus(exportOrder.getId(), status.getValue());
    }


    /**
     * 取消作废源订单并解冻下游订单
     *
     * @param cancelFlowRelList 单据ID
     */
    public void revertOrderAndUnFreezeBackwardOrder(List<BizOrderCancelFlowRel> cancelFlowRelList) {
        if (CollUtil.isEmpty(cancelFlowRelList)) {
            return;
        }
        BizOrderCancelFlowRel cancelFlowRel = cancelFlowRelList.get(0);
        Long sourceOrderId = cancelFlowRel.getSourceOrderId();
        Integer sourceOrderType = cancelFlowRel.getSourceOrderType();
        Integer orderOldStatus = cancelFlowRel.getSourceOrderStatus();
        log.info("exportOrder revertOrderAndUnFreezeBackwardOrder sourceOrderId = {}, sourceOrderType = {} ", sourceOrderId, sourceOrderType);
        BizExportOrderBase exportOrder = exportOrderBaseService.checkAndGetOrder(sourceOrderId);
        // 取消作废源订单，恢复源订单原状态
        updateOrderStatus(exportOrder, orderOldStatus);
        // 解冻下游订单
        unFreezeOrder(sourceOrderId, sourceOrderType);
    }


    /**
     * 出运计划单取消作废处理
     *
     * @param sourceOrderId   源单ID
     * @param sourceOrderType 源单类型
     */
    public void unFreezeOrder(Long sourceOrderId, Integer sourceOrderType) {
        // 解冻物流发货线
        wmsInvoiceCancelService.unFreezeOrderWithBackward(sourceOrderId, sourceOrderType);
        // 开票申请-销项票线
        fmsInvoicingApplicationCancelService.unFreezeOrderWithBackward(sourceOrderId, sourceOrderType);
//        // 解冻收款线
//        fmsCollectionClaimCancelService.unFreezeOrderWithBackward(sourceOrderId, sourceOrderType);
        // 解冻采购线
        supplyPlanCancelService.unFreezeOrderWithBackward(sourceOrderId, sourceOrderType);
    }


    /**
     * 执行作废-作废源订单
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     * @param operateName     操作人名称
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.EXPORT_ORDER, operateType = BizOrderOperateTypeEnum.CANCEL, ids = "#sourceOrderId")
    public void doCancelOrder(Long sourceOrderId, Integer sourceOrderType, String operateName) {
        BizExportOrderBase exportOrder = exportOrderBaseService.checkAndGetOrder(sourceOrderId);
        // 物流发货线
        List<Long> invoiceRevokeSagaIds = wmsInvoiceCancelService.doCancelOrder(sourceOrderId, sourceOrderType,
                BizOrderOperateTypeEnum.CANCEL, operateName);
        // 开票申请-销项票线
        fmsInvoicingApplicationCancelService.doCancelOrder(sourceOrderId, sourceOrderType, BizOrderOperateTypeEnum.CANCEL, operateName);
        // 供货线：本次出运撤销 Saga 透传给下游采购入库冲销，冲销须等其完成再放行门禁准备
        supplyPlanCancelService.doCancelOrder(sourceOrderId, sourceOrderType, BizOrderOperateTypeEnum.CANCEL,
                operateName, invoiceRevokeSagaIds);
        // 收款线 作废
        fmsCollectionClaimCancelService.doCancelOrder(sourceOrderId, sourceOrderType, BizOrderOperateTypeEnum.CANCEL);
        // 变更单据状态为 已作废
        updateOrderStatus(exportOrder, BizOrderStatusEnum.CANCELLED.getValue());
        // 作废成功后同步撤销订单依据，按原周期重算待跟进和强开。
        bizSaleOrderCommonService.updateCustomerDealStatus(exportOrder.getCustomerId(),
                BizSourceBillTypeEnum.EXPORT_ORDER, sourceOrderId);
        // TODO: 2025/8/4 收款认领单提交人发消息
        List<BizOrderCreatorVO> submitList = fmsCollectionClaimCancelService.getOrderSubmitList(sourceOrderId);
        if (CollUtil.isNotEmpty(submitList)) {
            submitList.forEach(s -> {
                MessagePushParam messagePushParam = new MessagePushParam();
                MessageBodyParam messageBodyParam = new MessageBodyParam();
                messagePushParam.setToIds(CollUtil.newArrayList(s.getCreateBy()));
                // 消息体占位符
                Object[] contentParams = {
                        s.getOrderCode(),
                        BizSourceBillTypeEnum.EXPORT_ORDER.getDesc(),
                        exportOrder.getCode()};
                List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
                messageJumpParamVos.add(new MessageJumpParamVo(s.getOrderId(),
                        BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue(), s.getOrderCode(), s.getCreateBy()));
                messageJumpParamVos.add(new MessageJumpParamVo(exportOrder.getId(),
                        BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), exportOrder.getCode(), exportOrder.getPreparedBy()));
                messageBodyParam.setContentParams(contentParams);
                messagePushParam.setBodyParam(messageBodyParam);
                messagePushParam.setMessageJumpParamVos(messageJumpParamVos);
                MessagePushUtil.syncPushMessage(MessageKeyEnum.SALE_CANCEL_CLAIM_MSG, messagePushParam);
            });
        }
    }


    /**
     * 订单状态回滚
     *
     * @param exportOrder    出口订单
     * @param documentStatus 订单原状态
     */
    public void updateOrderStatus(BizExportOrderBase exportOrder, Integer documentStatus) {
        exportOrderBaseService.updateBaseStatus(exportOrder.getId(), documentStatus);
    }


    /**
     * 校验出口订单是否可以撤回
     *
     * @param sourceOrderId   出口订单ID
     * @param sourceOrderType 出口订单类型
     */
    @Override
    @OperationPermissionCheck(objClass = BizExportOrderBase.class, ids = "#sourceOrderId")
    public BaseResult<Object> doCheckRevoke(Long sourceOrderId, Integer sourceOrderType) {
        // 校验订单是否可作废
        BizExportOrderBase exportOrder = exportOrderBaseService.checkAndGetOrder(sourceOrderId);
        SecurityUserInfo user = SecurityUtil.getUser();
        BaseResult<Object> baseResult = baseCheckRevoke(exportOrder, user);
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }

        // 是否存在售后服务
        if (getHasAfterSale(Collections.singletonList(sourceOrderId), sourceOrderType, false)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_AFTER_SALE_ORDER_FORBID_REVOKE);
        }

        // 供货计划单校验
        boolean hasSupplyPlan = supplyPlanCancelService.checkRevoke(sourceOrderId);
        if (hasSupplyPlan) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
        }
        // 收款认领单
        boolean hasCollection = fmsCollectionClaimCancelService.checkRevoke(sourceOrderId);
        if (hasCollection) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
        }
        // 已完成报关单证 校验
        List<WmsDeclarationDocumentsBase> documents = declarationDocumentsService.getDocumentsByExportOrderIds(Collections.singletonList(sourceOrderId),
                Collections.singletonList(BizOrderStatusEnum.COMPLETED.getValue()));
        if (!documents.isEmpty()) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
        }
        // 销项发票
        fmsOutputInvoiceChangeService.checkRevoke(sourceOrderId, sourceOrderType);

        return BaseResult.ofSuccess();
    }

    private MessagePushParam buildSupplyMsg(BizExportOrderBase exportOrder, BizSupplyPlanBase supplyPlanBase) {
        MessagePushParam messagePushParam = new MessagePushParam();
        MessageBodyParam messageBodyParam = new MessageBodyParam();
        messagePushParam.setToIds(Collections.singleton(supplyPlanBase.getPreparedBy()));
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        // 消息体占位符
        Object[] contentParams = {userInfo.getRealName(), BizSourceBillTypeEnum.EXPORT_ORDER.getDesc(), exportOrder.getCode(),
                BizSourceBillTypeEnum.SUPPLY_PLAN.getDesc(), supplyPlanBase.getCode()};
        List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
        messageJumpParamVos.add(new MessageJumpParamVo(exportOrder.getId(),
                BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), exportOrder.getCode(), exportOrder.getPreparedBy()));
        messageJumpParamVos.add(new MessageJumpParamVo(supplyPlanBase.getId(),
                BizSourceBillTypeEnum.SUPPLY_PLAN.getValue(), supplyPlanBase.getCode(), supplyPlanBase.getPreparedBy()));
        messageBodyParam.setContentParams(contentParams);
        messagePushParam.setBodyParam(messageBodyParam);
        messagePushParam.setMessageJumpParamVos(messageJumpParamVos);
        return messagePushParam;
    }

    private BaseResult<Object> baseCheckRevoke(BizExportOrderBase exportOrder,
                                               SecurityUserInfo user) {
        Integer documentStatus = exportOrder.getDocumentStatus();
        //若单据未开启审批流时选择未提交订单，点击撤回提示：单据未提交，无需撤回
        if (BizOrderStatusEnum.UN_COMPLETED.getValue().equals(documentStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_SUBMIT_FORBID_REVOKE);
        }
        // 已完成、已作废、作废中、关闭中、已关闭状态的订单，点击撤回提示：所选单据不允许撤回：：即只有执行中单据可撤回
        if (!BizOrderStatusEnum.EXECUTE.getValue().equals(documentStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_REVOKE);
        }
        // 校验是否开启审批流
        Long instanceId = exportOrder.getInstanceId();
        if (BizCommonCheckUtils.isEnableApproval(instanceId)) {
            //若单据开启审批流时选择待审核的订单，点击撤回提示：待单据审核完成后才可以撤回
            if (ObjectUtil.equals(exportOrder.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
                return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_APPROVE_FORBID_REVOKE);
            }
            //若单据开启审批流时选择审核驳回的订单，点击撤回提示：单据已驳回，无需撤回
            if (ObjectUtil.equals(exportOrder.getFlowState(), PcsFlowStateEnum.REJECTED.getCode())) {
                return BaseResult.ofFail(OrderCancelErrorCode.ORDER_REJECT_NOT_NEED_REVOKE);
            }
        }
        return null;
    }

    /**
     * 撤回出口订单
     *
     * @param orderId   单据ID
     * @param orderType 单据类型
     * @return 撤回结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.EXPORT_ORDER, operateType = BizOrderOperateTypeEnum.REVOKE, ids = "#orderId")
    public BaseResult<Object> doRevoke(Long orderId, Integer orderType) {
        BizExportOrderBase exportOrder = exportOrderBaseService.checkAndGetOrder(orderId);
        // 校验是否开启审批流
        Long instanceId = exportOrder.getInstanceId();
        if (BizCommonCheckUtils.isEnableApproval(instanceId)
                && Objects.equals(exportOrder.getFlowState(), PcsFlowStateEnum.AGREED.getCode())) {
            processOperation.disable(orderId);
        }
        exportOrder.setDocumentStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        exportOrder.setFlowState(PcsFlowStateEnum.NONE_COMMIT.getCode());
        exportOrderBaseService.updateById(exportOrder);
        exportOrderBaseService.clearSubmitDate(orderId);
        // 订单撤回与取消审批共用回溯流程，不等待定时任务恢复提醒。
        bizSaleOrderCommonService.updateCustomerDealStatus(exportOrder.getCustomerId(),
                BizSourceBillTypeEnum.EXPORT_ORDER, orderId);
        //    【订单作废】因‘销售制单人’发起销售订单‘0001’的撤回流程，#供货计划单#‘002’已作废；点击消息的单据编号可新页签跳转至单据查看页(数据权限)。
        //供货计划制单人发消息（拆单后逐张计划单给制单人发消息）
        List<BizSupplyPlanBase> supplyPlanBaseList = supplyPlanCancelService.listSupplyPlanBase(orderId);
        List<MessagePushParam> messagePushParams = Lists.newArrayList();
        supplyPlanBaseList.stream()
                .filter(supplyPlanBase -> !Objects.equals(CommonConstants.SYSTEM_BY, supplyPlanBase.getPreparedBy()))
                .forEach(supplyPlanBase -> messagePushParams.add(buildSupplyMsg(exportOrder, supplyPlanBase)));
//        //收款认领单制单人发消息:
//        List<FmsCollectionClaimRelate> relates = fmsCollectionClaimRelateService.getBaseMapper().getRelateOrderBySaleId(orderId);
//        if (CollUtil.isNotEmpty(relates)) {
//            List<Long> orderIds = relates.stream().map(FmsCollectionClaimRelate::getOrderId).collect(Collectors.toList());
//            List<FmsCollectionClaim> claims = fmsCollectionClaimCancelService.listByIds(orderIds);
//            // 过滤掉系统制单
//            claims = claims.stream().filter(v -> !CommonConstants.SYSTEM_BY.equals(v.getCreateBy())
//                    && !BizOrderStatusEnum.CANCELLED.getValue().equals(v.getOrderStatus())).collect(Collectors.toList());
//            if (CollUtil.isNotEmpty(claims)) {
//                messagePushParams.add(buildClaimMsg(exportOrder, claims));
//            }
//        }
        // 供货计划单作废
        supplyPlanCancelService.doCancelOrder(orderId, orderType, BizOrderOperateTypeEnum.REVOKE, SecurityUtil.getUser().getRealName());
        // 收款认领单作废
        fmsCollectionClaimCancelService.doCancelOrder(orderId, orderType, BizOrderOperateTypeEnum.REVOKE);
        // 开票申请作废
        fmsInvoicingApplicationCancelService.doCancelOrder(orderId, orderType, BizOrderOperateTypeEnum.REVOKE, SecurityUtil.getUser().getRealName());
        if (CollUtil.isNotEmpty(messagePushParams)) {
            messagePushParams.forEach(m -> MessagePushUtil.syncPushMessage(MessageKeyEnum.ORDER_REVOKE_CANCEL_SUBORDER_MSG, m));
        }
        // 拷贝订单产品快照
        copyProductSnapshot(exportOrder);
        // 未完成的报关单证删除
        declarationDocumentsService.deleteUnCompletedDeclarationDocumentsByExportOrderId(exportOrder.getId());
        return BaseResult.ofSuccess();
    }

    private void copyProductSnapshot(BizExportOrderBase exportOrder) {
        List<BizExportOrderProduct> exportOrderProducts = exportOrderProductService.getProductBaseListByOrderId(exportOrder.getId());
        List<Long> spuSnapshotIds = exportOrderProducts.stream().map(BizExportOrderProduct::getSpuSnapshotId).collect(Collectors.toList());
        Map<Long, BizExportOrderProduct> spuSnapshotMap = exportOrderProducts.stream().collect(Collectors.toMap(BizExportOrderProduct::getSpuSnapshotId, Function.identity()));
        List<BizProductSpuSnapshot> spuSnapshots = productSpuSnapshotService.querySpuSnapshotByIds(spuSnapshotIds);
        List<BizProductSpuSnapshot> saveSpuSnapshots = new ArrayList<>();
        List<BizExportOrderProduct> updateProducts = new ArrayList<>();
        Date date = new Date();
        for (BizProductSpuSnapshot s : spuSnapshots) {
            BizExportOrderProduct exportOrderProduct = spuSnapshotMap.get(s.getSpuSnapshotId());
            s.setSpuSnapshotId(IdWorker.getId());
            s.setCreateTime(date);
            saveSpuSnapshots.add(s);
            if (Objects.nonNull(exportOrderProduct)) {
                exportOrderProduct.setSpuSnapshotId(s.getSpuSnapshotId());
                updateProducts.add(exportOrderProduct);
            }
        }
        if (CollUtil.isNotEmpty(saveSpuSnapshots)) {
            productSpuSnapshotService.saveBatch(saveSpuSnapshots);
        }
        if (CollUtil.isNotEmpty(updateProducts)) {
            exportOrderProductService.updateBatchById(updateProducts);
        }
    }


    private MessagePushParam buildClaimMsg(BizExportOrderBase exportOrder, List<FmsCollectionClaim> claims) {
        MessagePushParam messagePushParam = new MessagePushParam();
        MessageBodyParam messageBodyParam = new MessageBodyParam();
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        messagePushParam.setToIds(claims.stream().map(FmsCollectionClaim::getCreateBy).collect(Collectors.toSet()));
        // 消息体占位符
        Object[] contentParams = {userInfo.getRealName(), BizSourceBillTypeEnum.EXPORT_ORDER.getDesc(), exportOrder.getCode(),
                BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getDesc(),
                CollUtil.join(claims.stream().map(FmsCollectionClaim::getOrderCode).collect(Collectors.toSet()), StrPool.COMMA)};
        List<MessageJumpParamVo> messageJumpParamVos = Lists.newArrayList();
        messageJumpParamVos.add(new MessageJumpParamVo(exportOrder.getId(),
                BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), exportOrder.getCode(), exportOrder.getPreparedBy()));
        claims.forEach(c -> messageJumpParamVos.add(new MessageJumpParamVo(c.getOrderId(),
                BizSourceBillTypeEnum.COLLECTION_CLAIM_FORM.getValue(), c.getOrderCode(), c.getCreateBy())));
        messageBodyParam.setContentParams(contentParams);
        messagePushParam.setBodyParam(messageBodyParam);
        messagePushParam.setMessageJumpParamVos(messageJumpParamVos);
        return messagePushParam;
    }


    /**
     * 校验出口订单是否可以关闭
     *
     * @param sourceOrderId   订单ID
     * @param sourceOrderType 订单类型
     * @return #{@return BizOrderCancelFlow}
     */
    @OperationPermissionCheck(objClass = BizExportOrderBase.class, ids = "#sourceOrderId")
    public BaseResult<BizOrderCancelFlow> checkOrderClose(Long sourceOrderId, Integer sourceOrderType) {
        // 校验订单是否可关闭
        SecurityUserInfo user = SecurityUtil.getUser();
        BizExportOrderBase exportOrder = exportOrderBaseService.checkAndGetOrder(sourceOrderId);
        BaseResult<BizOrderCancelFlow> baseResult = baseCheckClose(exportOrder, user);
        if (Objects.nonNull(baseResult)) {
            return baseResult;
        }
        // 2、多个销售订单下游的采购订单合并后，不能发起关闭
        bizPurchaseOrderCancelService.checkPurchaseOrderClose(sourceOrderId);
        // 3、销售订单下游的出运计划单合并后，不能发起关闭
        wmsInvoiceCancelService.checkOrderCancel(sourceOrderId, sourceOrderType, BizOrderOperateTypeEnum.CLOSED);
        // 4、是否存在售后服务
        if (getHasAfterSale(Collections.singletonList(sourceOrderId), sourceOrderType, true)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_HAS_AFTER_SALE_ORDER_FORBID_CLOSE);
        }


        // 如果可作废 生成关闭记录
        List<BizOrderCancelFlowRel> flowRels = new ArrayList<>();
        BizOrderCancelFlowRel cancelFlowRel = new BizOrderCancelFlowRel();
        cancelFlowRel.setIsMasterOrder(true);
        cancelFlowRel.setSourceOrderId(sourceOrderId);
        cancelFlowRel.setSourceOrderType(sourceOrderType);
        cancelFlowRel.setSourceOrderCode(exportOrder.getCode());
        cancelFlowRel.setSourceOrderStatus(exportOrder.getDocumentStatus());
        flowRels.add(cancelFlowRel);
        BizOrderCancelFlow cancelFlow = new BizOrderCancelFlow();
        cancelFlow.setFlowRels(flowRels);
        return BaseResult.ofSuccess(cancelFlow);
    }

    private void validateHasCompleteBackwardOrder(Long sourceOrderId) {
        WmsOrderTraceReq req = new WmsOrderTraceReq();
        req.setOrderId(sourceOrderId);
        List<WmsOrderTraceTable> orderTraceTables = orderTraceService.getBackwardTable(req);
        long completeCount = orderTraceTables.stream().filter(v -> Objects.equals(v.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())).count();
        if (completeCount < 1) {
            throw new ServiceException(OrderCancelErrorCode.ORDER_NOT_ALLOW_CLOSE);
        }
    }


    /**
     * 出口订单关闭-基础校验
     *
     * @param exportOrder 出口订单信息
     * @param user        当前用户
     * @return @#{return BizOrderCancelFlow}
     */
    private BaseResult<BizOrderCancelFlow> baseCheckClose(BizExportOrderBase exportOrder, SecurityUserInfo user) {
        Integer documentStatus = exportOrder.getDocumentStatus();
        // 未完成、已完成、已作废、作废中、关闭中、已关闭状态的订单，点击关闭提示：所选单据不允许关闭：：即只有执行中单据可关闭
        if (!BizOrderStatusEnum.EXECUTE.getValue().equals(documentStatus)) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_ALLOW_CLOSE);
        }
        // 校验是否开启审批流  若单据开启审批流时选择待审核的订单，点击关闭提示：待单据审核完成后才可以关闭
        Long instanceId = exportOrder.getInstanceId();
        if (BizCommonCheckUtils.isEnableApproval(instanceId) && (ObjectUtil.equals(exportOrder.getFlowState(), PcsFlowStateEnum.PENDING.getCode()))) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_NOT_APPROVE_FORBID_CLOSE);
        }
        return null;
    }


    /**
     * 执行关闭-关闭源订单
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     * @param createName 操作人名称
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.EXPORT_ORDER, operateType = BizOrderOperateTypeEnum.CLOSED, ids = "#sourceOrderId")
    public void doCloseOrder(Long sourceOrderId, Integer sourceOrderType, String createName) {
        BizExportOrderBase exportOrder = exportOrderBaseService.checkAndGetOrder(sourceOrderId);
        // 物流发货线
        List<Long> closeSagaIds = wmsInvoiceCancelService.doCloseOrder(sourceOrderId, sourceOrderType, createName);
        // 开票申请-销项票线
        fmsInvoicingApplicationCancelService.doCloseOrder(sourceOrderId, sourceOrderType, createName);
        // 采购线
        supplyPlanCancelService.doCloseOrder(sourceOrderId, sourceOrderType, createName, closeSagaIds);
        //销售订单客户的成交状态处理
        crmCustomerBaseService.crmDealStatusRevoke(exportOrder.getCustomerId());
        // 变更单据状态为 已作废
        updateOrderStatus(exportOrder, BizOrderStatusEnum.CLOSED.getValue());
    }


    /**
     * 校验出口订单是否可以撤回作废
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     * @return 是否可以撤回作废
     */
    @OperationPermissionCheck(objClass = BizExportOrderBase.class, ids = "#sourceOrderId")
    public BaseResult<Object> checkOrderRevokeCancel(Long sourceOrderId, Integer sourceOrderType) {
        BizExportOrderBase exportOrder = exportOrderBaseService.checkAndGetOrder(sourceOrderId);
        // 只有作废中单据可进行撤回作废
        if (!BizOrderStatusEnum.TO_CANCEL.getValue().equals(exportOrder.getDocumentStatus())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ONLY_CANCELING_ORDER);
        }
        // 校验是否开启审批流且在审批中
        Long instanceId = exportOrder.getInstanceId();
        if (BizCommonCheckUtils.isEnableApproval(instanceId)
                && ObjectUtil.equals(exportOrder.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_APPROVAL_REVOKE_CANCEL);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 校验出口订单是否可以撤回关闭
     *
     * @param sourceOrderId   单据ID
     * @param sourceOrderType 单据类型
     * @return 是否可以撤回关闭
     */
    @OperationPermissionCheck(objClass = BizExportOrderBase.class, ids = "#sourceOrderId")
    public BaseResult<Object> checkOrderRevokeClose(Long sourceOrderId, Integer sourceOrderType) {
        BizExportOrderBase exportOrder = exportOrderBaseService.checkAndGetOrder(sourceOrderId);
        // 只有关闭中单据可进行撤回关闭
        if (!BizOrderStatusEnum.TO_CLOSE.getValue().equals(exportOrder.getDocumentStatus())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ONLY_CLOSING_ORDER);
        }
        // 校验是否开启审批流且在审批中
        Long instanceId = exportOrder.getInstanceId();
        if (BizCommonCheckUtils.isEnableApproval(instanceId)
                && ObjectUtil.equals(exportOrder.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
            return BaseResult.ofFail(OrderCancelErrorCode.ORDER_APPROVAL_REVOKE_CLOSE);
        }
        return BaseResult.ofSuccess();
    }

    /**
     * 撤回作废出口订单
     *
     * @param cancelFlowRelList 流程关联信息
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.EXPORT_ORDER, operateType = BizOrderOperateTypeEnum.REVOKE_CANCEL, ids = "#cancelFlowRelList.![sourceOrderId]")
    public void revokeCancelOrder(List<BizOrderCancelFlowRel> cancelFlowRelList) {
        revertOrderAndUnFreezeBackwardOrder(cancelFlowRelList);
    }

    /**
     * 撤回关闭出口订单
     *
     * @param cancelFlowRelList 流程关联信息
     */
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.EXPORT_ORDER, operateType = BizOrderOperateTypeEnum.REVOKE_CLOSE, ids = "#cancelFlowRelList.![sourceOrderId]")
    public void revokeCloseOrder(List<BizOrderCancelFlowRel> cancelFlowRelList) {
        revertOrderAndUnFreezeBackwardOrder(cancelFlowRelList);
    }

    /**
     * 审核驳回作废出口订单
     *
     * @param cancelFlowRelList 流程关联信息
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.EXPORT_ORDER, operateType = BizOrderOperateTypeEnum.REJECT_CANCEL, ids = "#cancelFlowRelList.![sourceOrderId]")
    public void rejectCancelOrder(List<BizOrderCancelFlowRel> cancelFlowRelList) {
        revertOrderAndUnFreezeBackwardOrder(cancelFlowRelList);
    }

    /**
     * 审核驳回关闭出口订单
     *
     * @param cancelFlowRelList 流程关联信息
     */
    @Transactional(rollbackFor = Exception.class)
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.EXPORT_ORDER, operateType = BizOrderOperateTypeEnum.REJECT_CLOSE, ids = "#cancelFlowRelList.![sourceOrderId]")
    public void rejectCloseOrder(List<BizOrderCancelFlowRel> cancelFlowRelList) {
        revertOrderAndUnFreezeBackwardOrder(cancelFlowRelList);
    }


}
