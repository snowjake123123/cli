package com.huake.erp.business.service;

import com.huake.erp.crm.service.CrmCustomerBaseService;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.controller.BizSaleOrderCommonService;
import com.huake.erp.business.dao.BizEcommerceOrderBaseMapper;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizEcommerceOrderProduct;
import com.huake.erp.business.entity.BizEcommerceOrderProductSku;
import com.huake.erp.business.entity.BizEcommerceOutboundBase;
import com.huake.erp.business.entity.BizEcommerceOutboundProductSku;
import com.huake.erp.business.enums.BizEcommerceOrderLogActionEnum;
import com.huake.erp.business.enums.BizEcommerceOrderTypeEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.util.BizEcommerceOrderSubmitUtil;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.vo.req.BizEcommerceOrderAddReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderApprovalReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderBaseAdd;
import com.huake.erp.business.vo.req.BizEcommerceOrderProcessReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderProductReqVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.service.BizCommonService;
import com.huake.erp.crm.service.CustomerBaseOrderService;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.IResultCode;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;
import com.huake.erp.wms.api.dto.ReserveAndAllocateItemDto;
import com.huake.erp.wms.api.dto.ReserveAndAllocateReqDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.workflow.util.process.ProcessOperation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 电商订单流程服务
 *
 * @author 杨海生
 * @since 2026-04-28
 */
@Service
public class BizEcommerceOrderProcessService extends ServiceImpl<BizEcommerceOrderBaseMapper, BizEcommerceOrderBase> {

    @Resource
    private BizEcommerceOrderService bizEcommerceOrderService;
    @Resource
    private BizEcommerceOrderProductService bizEcommerceOrderProductService;
    @Resource
    private BizEcommerceOrderProductSkuService bizEcommerceOrderProductSkuService;
    @Resource
    private BizEcommerceOrderAmountService bizEcommerceOrderAmountService;
    @Resource
    private BizEcommerceOrderLogService bizEcommerceOrderLogService;
    @Resource
    private BizEcommerceOrderListLogService bizEcommerceOrderListLogService;
    @Resource
    private BizEcommerceOutboundGenerateService bizEcommerceOutboundGenerateService;
    @Resource
    private BizEcommerceOutboundProductSkuService bizEcommerceOutboundProductSkuService;
    @Resource
    private EcommerceOrderReservationSagaService ecommerceOrderReservationSagaService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private BizCommonService bizCommonService;
    @Resource
    private BizSaleOrderCommonService bizSaleOrderCommonService;
    @Resource
    private CustomerBaseOrderService customerBaseOrderService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;


    /**
     * 电商订单发起审核
     *
     * @param reqVo 审批入参
     * @return 审批结果
     */
    public BaseResult<Object> approve(BizEcommerceOrderProcessReqVo reqVo) {
        BaseResult<Long> prepareResult = prepareProcessOrder(reqVo, reqVo.getInstanceId(), true);
        if (!prepareResult.isSuccess()) {
            return copyResult(prepareResult);
        }
        BaseResult<BizEcommerceOrderBase> freezeResult = freezeSubmitAuditAndRecalculate(prepareResult.getData());
        if (!freezeResult.isSuccess()) {
            return copyResult(freezeResult);
        }
        BizEcommerceOrderBase dbBase = freezeResult.getData();
        checkTotalOrderAmountNonNegative(dbBase);
        processOperation.createProcess(getPcsSubmitParam(dbBase))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .setStateColumn(BizEcommerceOrderBase::getFlowStatus)
                .start();
        recordStartApprovalLog(dbBase);
        if (JHLongUtil.isNotNullOrZero(dbBase.getCustomerId())) {
            crmCustomerBaseService.updateEcommerceOrderTransactionStatus(dbBase.getCustomerId(), dbBase.getOrderId(),
                    dbBase.getOrderType(), SecurityUtil.getSimpleUser().getUserId());
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 电商订单提交
     *
     * @param reqVo 提交入参
     * @return 提交结果
     */
    public BaseResult<Object> submit(BizEcommerceOrderProcessReqVo reqVo) {
        BaseResult<Object> checkResult = checkProcessReqVo(reqVo, false, false);
        if (!checkResult.isSuccess()) {
            return checkResult;
        }

        BizEcommerceOrderApprovalReqVo orderInfo = reqVo.getOrderInfo();
        BizEcommerceOrderBaseAdd orderBase = orderInfo.getOrderBase();
        Long orderId = orderBase.getOrderId();
        BizEcommerceOrderBase dbBase;

        if (!JHLongUtil.isNotNullOrZero(orderId)) {
            if (isApprovalEnabled(reqVo.getInstanceId())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT);
            }
            BaseResult<Long> prepareResult = prepareProcessOrder(reqVo, null, false);
            if (!prepareResult.isSuccess()) {
                return copyResult(prepareResult);
            }
            BaseResult<BizEcommerceOrderBase> freezeResult = freezeSubmitAuditAndRecalculate(prepareResult.getData());
            if (!freezeResult.isSuccess()) {
                return copyResult(freezeResult);
            }
            dbBase = freezeResult.getData();
        } else {
            dbBase = getById(orderId);
            if (Objects.isNull(dbBase)) {
                return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
            }
            if (ecommerceOrderReservationSagaService.isActive(dbBase.getOrderType(), dbBase.getOrderId())) {
                return BaseResult.ofSuccess((Object) dbBase.getOrderId());
            }
            BaseResult<Object> submitBaseCheck = checkSubmitBase(dbBase);
            if (!submitBaseCheck.isSuccess()) {
                return submitBaseCheck;
            }
            BaseResult<Object> approvalCheck = checkSubmitApprovalStatus(reqVo.getInstanceId(), dbBase);
            if (!approvalCheck.isSuccess()) {
                return approvalCheck;
            }
            if (!Objects.equals(dbBase.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())) {
                BaseResult<Long> prepareResult = prepareProcessOrder(reqVo, null, false);
                if (!prepareResult.isSuccess()) {
                    return copyResult(prepareResult);
                }
                BaseResult<BizEcommerceOrderBase> freezeResult = freezeSubmitAuditAndRecalculate(prepareResult.getData());
                if (!freezeResult.isSuccess()) {
                    return copyResult(freezeResult);
                }
                dbBase = freezeResult.getData();
            } else {
                // 审批通过后最终提交前，允许提交链路保存本次表单差异。
                Long instanceId = reqVo.getInstanceId();
                BaseResult<Long> saveResult = saveProcessOrder(orderInfo, instanceId, Boolean.FALSE, true);
                if (!saveResult.isSuccess()) {
                    return copyResult(saveResult);
                }
                BaseResult<BizEcommerceOrderBase> freezeResult =
                        freezeSubmitAuditAndRecalculate(saveResult.getData());
                if (!freezeResult.isSuccess()) {
                    return copyResult(freezeResult);
                }
                dbBase = freezeResult.getData();
            }
        }

        if (Objects.isNull(dbBase)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }

        return doSubmit(dbBase);
    }


    /**
     * 电商订单执行提交
     *
     * @param dbBase 当前数据库主表
     * @return 提交结果
     */
    private BaseResult<Object> doSubmit(BizEcommerceOrderBase dbBase) {
        if (!BizEcommerceOrderSubmitUtil.getLock(dbBase.getOrderId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_ORDER_LOCK);
        }
        BizEcommerceOrderSubmitUtil.releaseLockAfterTransaction(dbBase.getOrderId());

        BaseResult<Object> submitBaseCheck = checkSubmitBase(dbBase);
        if (!submitBaseCheck.isSuccess()) {
            return submitBaseCheck;
        }

        List<BizEcommerceOrderProduct> dbProducts = bizEcommerceOrderProductService.listFlowFieldsByOrderId(dbBase.getOrderId());
        if (CollUtil.isEmpty(dbProducts)) {
            return BaseResult.ofFail(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
        }
        BaseResult<IResultCode> productCheckResult = checkDbProductStatus(dbProducts);
        if (!productCheckResult.isSuccess()) {
            return copyResult(productCheckResult);
        }

        List<Long> spuSnapshotIds = dbProducts.stream()
                .map(BizEcommerceOrderProduct::getSpuSnapshotId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList();
        List<BizEcommerceOrderProductSku> dbSkus = bizEcommerceOrderProductSkuService.listBySpuSnapshotIds(spuSnapshotIds);
        BaseResult<Object> productSkuCheckResult = bizEcommerceOrderProductService.checkDbProductSku(dbProducts, dbSkus);
        if (!productSkuCheckResult.isSuccess()) {
            return productSkuCheckResult;
        }
        checkTotalOrderAmountNonNegative(dbBase);
        BizEcommerceOutboundBase outboundBase = bizEcommerceOutboundGenerateService.generate(dbBase, dbProducts, dbSkus);
        if (Objects.isNull(outboundBase)) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        Integer nextFlowStatus = getSubmitFlowStatus(dbBase);
        Date submitDate = dbBase.getSubmitDate();
        if (submitDate == null) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, dbBase.getOrderCode());
        }
        WarehouseOperationReqDto<ReserveAndAllocateReqDto> request =
                buildReserveRequest(dbBase, dbProducts, dbSkus, outboundBase);
        ecommerceOrderReservationSagaService.register(dbBase, outboundBase, nextFlowStatus, submitDate, request);
        return BaseResult.ofSuccess((Object) dbBase.getOrderId());
    }




    private WarehouseOperationReqDto<ReserveAndAllocateReqDto> buildReserveRequest(
            BizEcommerceOrderBase order, List<BizEcommerceOrderProduct> products,
            List<BizEcommerceOrderProductSku> skus, BizEcommerceOutboundBase outboundBase) {
        BizEcommerceOrderTypeEnum orderType = BizEcommerceOrderTypeEnum.getByValue(order.getOrderType());
        if (orderType == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
        }
        Map<Long, BizEcommerceOrderProduct> productMap = new HashMap<>();
        for (BizEcommerceOrderProduct product : products) {
            if (productMap.put(product.getSpuSnapshotId(), product) != null) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
            }
        }
        Map<Long, BizEcommerceOutboundProductSku> outboundSkuMap = bizEcommerceOutboundProductSkuService
                .listByOutboundId(outboundBase.getBillId()).stream()
                .collect(java.util.stream.Collectors.toMap(BizEcommerceOutboundProductSku::getSkuSnapshotId,
                        sku -> sku, (left, right) -> {
                            throw new ServiceException(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
                        }));

        BusinessBillInfoDto sourceBill = new BusinessBillInfoDto();
        sourceBill.setBusinessBillType(orderType.getBillTypeEnum().getValue());
        sourceBill.setBusinessBillId(order.getOrderId());
        sourceBill.setBusinessBillCode(order.getOrderCode());
        sourceBill.setBusinessBillCreatorId(order.getPreparedBy());
        // 源头单据=电商订单本身，与来源业务单据同一身份
        OriginSourceBillInfoDto originSourceBill = toOriginSourceBill(sourceBill);

        List<ReserveAndAllocateItemDto> items = new java.util.ArrayList<>();
        Set<String> lineKeys = new HashSet<>();
        for (BizEcommerceOrderProductSku sku : skus) {
            BigDecimal quantity = defaultBigDecimal(sku.getSkuQuantity());
            if (!JHLongUtil.isNotNullOrZero(sku.getId()) || !JHLongUtil.isNotNullOrZero(sku.getPdId())
                    || !JHLongUtil.isNotNullOrZero(sku.getSkuPdId()) || quantity.signum() <= 0) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
            }
            BizEcommerceOrderProduct product = productMap.get(sku.getSpuSnapshotId());
            BizEcommerceOutboundProductSku outboundSku = outboundSkuMap.get(sku.getSkuSnapshotId());
            if (product == null || outboundSku == null || sku.getStockType() == null) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
            }
            String lineKey = String.valueOf(sku.getId());
            if (!lineKeys.add(lineKey)) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
            }
            SourceBillProductInfoDto sourceProduct = new SourceBillProductInfoDto();
            sourceProduct.setSourceBillPdId(product.getId());
            sourceProduct.setLineKey(lineKey);
            ExecutionBillProductInfoDto executionProduct = new ExecutionBillProductInfoDto();
            executionProduct.setExecutionBillPdId(outboundSku.getId());
            executionProduct.setLineKey(lineKey);

            ReserveAndAllocateItemDto item = new ReserveAndAllocateItemDto();
            item.setSourceBillProduct(sourceProduct);
            item.setExecutionBillProduct(executionProduct);
            item.setPdId(sku.getPdId());
            item.setSkuPdId(sku.getSkuPdId());
            item.setStockUpType(sku.getStockType());
            item.setWarehouseType(WarehouseTypeEnum.STANDARD.getValue());
            item.setTargetReservationQuantity(quantity);
            item.setTargetAllocationQuantity(quantity);
            item.setOriginSourceBill(originSourceBill);
            items.add(item);
        }
        if (items.isEmpty()) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
        }

        // 分配族流水的节点单据按赋值矩阵取电商订单自身（占用/分配节点=电商订单），
        // 出库单仅通过行级 executionBillProduct 绑定出库 SKU 行，供动作 14 匹配分配
        ExecutionBillInfoDto executionBill = new ExecutionBillInfoDto();
        executionBill.setExecutionBillType(orderType.getBillTypeEnum().getValue());
        executionBill.setExecutionBillId(order.getOrderId());
        executionBill.setExecutionBillCode(order.getOrderCode());
        executionBill.setExecutionBillCreatorId(order.getPreparedBy());
        ReserveAndAllocateReqDto data = new ReserveAndAllocateReqDto();
        data.setSourceBill(sourceBill);
        data.setOriginSourceBill(originSourceBill);
        data.setExecutionBill(executionBill);
        data.setItems(items);

        WarehouseOperationReqDto<ReserveAndAllocateReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId("ERP-ECOM-RA-" + order.getOrderId() + "-" + outboundBase.getBillId());
        request.setOrgId(order.getOrgId());
        request.setEffectiveAt(requireSubmitTime(order.getSubmitDate(), order.getOrderCode()));
        request.setData(data);
        return request;
    }

    private LocalDateTime requireSubmitTime(Date submitDate, String billCode) {
        if (submitDate == null) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, billCode);
        }
        return LocalDateTime.ofInstant(submitDate.toInstant(), ZoneId.systemDefault());
    }

    /**
     * 将业务单据身份映射为 WMS 源头单据身份：电商链路的源头单据即电商订单本身。
     *
     * @param sourceBill 来源业务单据身份
     * @return 源头单据身份
     */
    private OriginSourceBillInfoDto toOriginSourceBill(BusinessBillInfoDto sourceBill) {
        if (sourceBill == null) {
            return null;
        }
        OriginSourceBillInfoDto originSourceBill = new OriginSourceBillInfoDto();
        originSourceBill.setOriginSourceBillType(sourceBill.getBusinessBillType());
        originSourceBill.setOriginSourceBillId(sourceBill.getBusinessBillId());
        originSourceBill.setOriginSourceBillCode(sourceBill.getBusinessBillCode());
        originSourceBill.setOriginSourceBillCreatorId(sourceBill.getBusinessBillCreatorId());
        return originSourceBill;
    }




    /**
     * 校验开启审批的电商订单必须审批通过后才能提交。
     *
     * @param requestInstanceId 本次请求流程id
     * @param dbBase            当前数据库主表
     * @return 校验结果
     */
    private BaseResult<Object> checkSubmitApprovalStatus(Long requestInstanceId, BizEcommerceOrderBase dbBase) {
        if (!isApprovalEnabled(requestInstanceId)) {
            return BaseResult.ofSuccess();
        }
        if (Objects.equals(dbBase.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())) {
            return BaseResult.ofSuccess();
        }
        return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT);
    }


    /**
     * 审核、提交时订单金额不能小于0。
     *
     * @param orderBase 订单主表
     */
    private void checkTotalOrderAmountNonNegative(BizEcommerceOrderBase orderBase) {
        if (Objects.isNull(orderBase)) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        if (defaultBigDecimal(orderBase.getTotalOrderAmount()).compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_ORDER_AMOUNT_CANNOT_BE_NEGATIVE);
        }
    }


    /**
     * 提交后的审批状态：审批通过单据保持通过，未开启审批直接提交写为空状态。
     *
     * @param dbBase 当前数据库主表
     * @return 提交后审批状态
     */
    private Integer getSubmitFlowStatus(BizEcommerceOrderBase dbBase) {
        if (Objects.equals(dbBase.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())) {
            return PcsFlowStateEnum.AGREED.getCode();
        }
        return PcsFlowStateEnum.EMPTY.getCode();
    }


    /**
     * 保留动态错误文案与国际化参数，统一返回 Object 泛型结果
     *
     * @param source 原始结果
     * @return 统一后的返回结果
     */
    private BaseResult<Object> copyResult(BaseResult<?> source) {
        BaseResult<Object> result = source.isSuccess()
                ? BaseResult.ofSuccess(source.getCode(), source.getMsg(), source.getData(), source.getArgs())
                : BaseResult.ofFail(source.getCode(), source.getMsg(), source.getData(), source.getArgs());
        if (Objects.nonNull(source.getI18nKey())) {
            result.setI18nKey(source.getI18nKey());
        }
        return result;
    }


    /**
     * 记录发起审核操作，单据状态保持发起审核前状态。
     *
     * @param dbBase 发起审核前的主表数据
     */
    private void recordStartApprovalLog(BizEcommerceOrderBase dbBase) {
        if (Objects.isNull(dbBase) || !JHLongUtil.isNotNullOrZero(dbBase.getOrderId())) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        BizEcommerceOrderBase newBase = getListChangeOrderBase(dbBase.getOrderId());
        bizEcommerceOrderListLogService.recordListChange(dbBase, newBase, BizOrderOperateTypeEnum.START_APPROVAL);
        bizEcommerceOrderLogService.recordOperationLog(newBase, BizEcommerceOrderLogActionEnum.START_APPROVAL);
    }


    /**
     * 电商订单撤回审核
     *
     * @param id 订单id
     * @return 处理结果
     */
    public BaseResult<Object> cancel(Long id) {
        if (!JHLongUtil.isNotNullOrZero(id)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_ID_NOT_EXIST);
        }
        BizEcommerceOrderBase orderBase = getCancelOrderBase(id);
        if (Objects.isNull(orderBase)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (!Objects.equals(orderBase.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                && !Objects.equals(orderBase.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
        }

        if (ecommerceOrderReservationSagaService.isActive(orderBase.getOrderType(), orderBase.getOrderId())) {
            return BaseResult.ofFail(CommonErrorCode.FORBID_EDIT);
        }
        BaseResult<Object> cancelResult;
        if (Objects.equals(orderBase.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode())) {
            processOperation.backEnd(id);
            cancelResult = processOperation.disable(id);
        } else {
            cancelResult = processOperation.cancel(id);
        }
        if (!cancelResult.isSuccess()) {
            return cancelResult;
        }

        bizEcommerceOrderService.clearSubmitAuditForLog(id, PcsFlowStateEnum.NONE_COMMIT.getCode());
        bizSaleOrderCommonService.updateCustomerDealStatus(orderBase.getCustomerId(), getOrderBillType(orderBase.getOrderType()), id);
        BizEcommerceOrderBase newBase = getListChangeOrderBase(id);
        bizEcommerceOrderListLogService.recordListChange(orderBase, newBase, BizOrderOperateTypeEnum.REVOKE);
        bizEcommerceOrderLogService.recordOperationLog(newBase, BizEcommerceOrderLogActionEnum.REVOKE_APPROVAL);
        return BaseResult.ofSuccess();
    }


    /**
     * 审批通过回调
     *
     * @param formId 订单id
     * @return 回调结果
     */
    public PcsBizEventResult approved(Long formId) {
        BizEcommerceOrderBase oldBase = getListChangeOrderBase(formId);
        update(new LambdaUpdateWrapper<BizEcommerceOrderBase>()
                .set(BizEcommerceOrderBase::getFlowStatus, PcsFlowStateEnum.AGREED.getCode())
                .eq(BizEcommerceOrderBase::getOrderId, formId));
        BizEcommerceOrderBase newBase = getListChangeOrderBase(formId);
        bizEcommerceOrderListLogService.recordListChange(oldBase, newBase, BizOrderOperateTypeEnum.APPROVAL_AGREE);
        return PcsBizEventResult.success();
    }


    /**
     * 审批驳回回调
     *
     * @param formId 订单id
     * @return 回调结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult rejected(Long formId) {
        BizEcommerceOrderBase oldBase = getCancelOrderBase(formId);
        clearSubmitAuditAndRecalculateIfNeeded(formId, PcsFlowStateEnum.REJECTED.getCode());
        BizEcommerceOrderBase newBase = getListChangeOrderBase(formId);
        bizEcommerceOrderListLogService.recordListChange(oldBase, newBase, BizOrderOperateTypeEnum.APPROVAL_REJECT);
        if (PcsFlowStateEnum.PENDING.getCode().equals(oldBase.getFlowStatus()) && oldBase.getSubmitDate() != null) {
            bizSaleOrderCommonService.updateCustomerDealStatus(oldBase.getCustomerId(), getOrderBillType(oldBase.getOrderType()), formId);
        }
        return PcsBizEventResult.success();
    }


    /**
     * 审批/提交公共入参校验
     *
     * @param reqVo             流程入参
     * @param requireProducts   是否强制校验产品
     * @param requireInstanceId 是否强制校验流程id
     * @return 校验结果
     */
    private BaseResult<Object> checkProcessReqVo(BizEcommerceOrderProcessReqVo reqVo, boolean requireProducts, boolean requireInstanceId) {
        if (Objects.isNull(reqVo) || Objects.isNull(reqVo.getOrderInfo()) || Objects.isNull(reqVo.getOrderInfo().getOrderBase())) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        if (requireInstanceId && !JHLongUtil.isNotNullOrZero(reqVo.getInstanceId())) {
            return BaseResult.ofFail(CommonErrorCode.INSTANCE_ID_NOT_BE_NULL);
        }
        if (requireProducts && CollUtil.isEmpty(reqVo.getOrderInfo().getOrderProducts())) {
            return BaseResult.ofFail(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 保存流程中的单据数据
     *
     * @param orderInfo  单据数据
     * @param instanceId 流程id
     * @param isTemp     是否暂存
     * @return 订单id
     */
    private BaseResult<Long> saveProcessOrder(BizEcommerceOrderApprovalReqVo orderInfo, Long instanceId, Boolean isTemp) {
        return saveProcessOrder(orderInfo, instanceId, isTemp, false);
    }

    /**
     * 保存流程中的单据数据
     *
     * @param orderInfo          单据数据
     * @param instanceId         流程id
     * @param isTemp             是否暂存
     * @param allowSubmittedEdit 是否允许已审核待提交单据保存表单差异
     * @return 订单id
     */
    private BaseResult<Long> saveProcessOrder(BizEcommerceOrderApprovalReqVo orderInfo,
                                              Long instanceId,
                                              Boolean isTemp,
                                              boolean allowSubmittedEdit) {
        BizEcommerceOrderAddReqVo addReqVo = new BizEcommerceOrderAddReqVo();
        addReqVo.setIsTemp(isTemp);
        addReqVo.setOrderBase(orderInfo.getOrderBase());
        addReqVo.setOrderProducts(orderInfo.getOrderProducts());
        addReqVo.setOrderCosts(orderInfo.getOrderCosts());
        addReqVo.setLogisticsInfo(orderInfo.getLogisticsInfo());
        addReqVo.setFinancialInfo(orderInfo.getFinancialInfo());

        BaseResult<String> saveResult;
        if (JHLongUtil.isNotNullOrZero(orderInfo.getOrderBase().getOrderId())) {
            saveResult = allowSubmittedEdit
                    ? bizEcommerceOrderService.editForSubmitProcess(addReqVo, instanceId)
                    : bizEcommerceOrderService.editForProcess(addReqVo, instanceId);
        } else {
            saveResult = bizEcommerceOrderService.insertForProcess(addReqVo, instanceId);
        }
        if (!saveResult.isSuccess()) {
            return BaseResult.ofFailWithArgs(saveResult.errorCode(), saveResult.getArgs());
        }
        return BaseResult.ofSuccess(Long.valueOf(saveResult.getData()));
    }


    /**
     * 审批/直接提交前统一准备单据数据
     *
     * @param reqVo             流程入参
     * @param instanceId        本次要写入的流程id
     * @param requireInstanceId 是否强制要求流程id
     * @return 订单id
     */
    private BaseResult<Long> prepareProcessOrder(BizEcommerceOrderProcessReqVo reqVo,
                                                 Long instanceId,
                                                 boolean requireInstanceId) {
        BaseResult<Object> checkResult = checkProcessReqVo(reqVo, true, requireInstanceId);
        if (!checkResult.isSuccess()) {
            return BaseResult.ofFailWithArgs(checkResult.errorCode(), checkResult.getArgs());
        }
        BaseResult<IResultCode> productCheckResult = checkProductStatus(reqVo.getOrderInfo().getOrderProducts());
        if (!productCheckResult.isSuccess()) {
            return BaseResult.ofFailWithArgs(productCheckResult.errorCode(), productCheckResult.getArgs());
        }
        IResultCode resultCode = checkCustomerPermission(reqVo.getOrderInfo());
        if (Objects.nonNull(resultCode)) {
            return BaseResult.ofFail(resultCode);
        }
        BaseResult<Long> saveResult = saveProcessOrder(reqVo.getOrderInfo(), instanceId, Boolean.FALSE);
        if (!saveResult.isSuccess()) {
            return BaseResult.ofFailWithArgs(saveResult.errorCode(), saveResult.getArgs());
        }
        return BaseResult.ofSuccess(saveResult.getData());
    }


    /**
     * 冻结提交审计字段并按冻结汇率重算本位币金额
     *
     * @param orderId 订单id
     * @return 最新主表数据
     */
    private BaseResult<BizEcommerceOrderBase> freezeSubmitAuditAndRecalculate(Long orderId) {
        if (!JHLongUtil.isNotNullOrZero(orderId)) {
            return BaseResult.ofFail(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        BizEcommerceOrderBase orderBase = getById(orderId);
        if (Objects.isNull(orderBase)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        Date submitDate = new Date();
        BigDecimal submitDateRate = CurrencyRateConvertUtil.getCurrencyRate(orderBase.getCurrencyName());
        update(new LambdaUpdateWrapper<BizEcommerceOrderBase>()
                .set(BizEcommerceOrderBase::getSubmitDate, submitDate)
                .set(BizEcommerceOrderBase::getSubmitDateRate, submitDateRate)
                .eq(BizEcommerceOrderBase::getOrderId, orderId));
        // 审批发起或直接提交时冻结汇率，避免后续执行阶段受实时汇率波动影响
        bizEcommerceOrderAmountService.refreshBaseCurrencyAmounts(orderId, orderBase.getCurrencyName(), submitDateRate, submitDate);
        BizEcommerceOrderBase latestBase = getById(orderId);
        if (Objects.isNull(latestBase)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        return BaseResult.ofSuccess(latestBase);
    }


    /**
     * 清空提交审计字段，并切回实时汇率重算本位币金额
     *
     * @param orderId    订单id
     * @param flowStatus 要回写的流程状态
     */
    private void clearSubmitAuditAndRecalculateIfNeeded(Long orderId, Integer flowStatus) {
        BizEcommerceOrderBase orderBase = getSubmitRateRefreshOrderBase(orderId);
        LambdaUpdateWrapper<BizEcommerceOrderBase> updateWrapper = new LambdaUpdateWrapper<BizEcommerceOrderBase>()
                .set(BizEcommerceOrderBase::getSubmitDate, null)
                .set(BizEcommerceOrderBase::getSubmitDateRate, null)
                .eq(BizEcommerceOrderBase::getOrderId, orderId);
        if (Objects.nonNull(flowStatus)) {
            updateWrapper.set(BizEcommerceOrderBase::getFlowStatus, flowStatus);
        }
        if (Objects.nonNull(orderBase) && !JHLongUtil.isNotNullOrZero(orderBase.getOutboundBillId())) {
            updateWrapper.set(BizEcommerceOrderBase::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue());
        }
        update(updateWrapper);
        if (Objects.nonNull(orderBase)) {
            bizEcommerceOrderAmountService.refreshBaseCurrencyAmounts(orderId, orderBase.getCurrencyName(), null, null);
        }
    }


    /**
     * 提交前校验订单状态
     *
     * @param base 订单主表
     * @return 校验结果
     */
    private BaseResult<Object> checkSubmitBase(BizEcommerceOrderBase base) {
        if (Objects.isNull(base)) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (JHLongUtil.isNotNullOrZero(base.getOutboundBillId())) {
            return BaseResult.ofFail(CommonErrorCode.CANNOT_SUBMIT);
        }
        boolean executableAfterApproval = Objects.equals(base.getOrderStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                && Objects.equals(base.getFlowStatus(), PcsFlowStateEnum.AGREED.getCode());
        if (!Objects.equals(base.getOrderStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue()) && !executableAfterApproval) {
            return BaseResult.ofFail(CommonErrorCode.CANNOT_SUBMIT);
        }
        if (Objects.equals(base.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                || Objects.equals(base.getFlowStatus(), PcsFlowStateEnum.REJECTED.getCode())) {
            return BaseResult.ofFail(CommonErrorCode.CANNOT_SUBMIT);
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 是否启用审批
     *
     * @param instanceId 流程id
     * @return 是否启用审批
     */
    private boolean isApprovalEnabled(Long instanceId) {
        return JHLongUtil.isNotNullOrZero(instanceId);
    }



    /**
     * 校验产品是否已下架
     *
     * @param products 产品列表
     * @return 校验结果
     */
    private BaseResult<IResultCode> checkProductStatus(List<BizEcommerceOrderProductReqVo> products) {
        if (CollUtil.isEmpty(products)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SPU_NOT_EXISTS);
        }
        return checkProductStatusByPdIds(products.stream()
                .map(BizEcommerceOrderProductReqVo::getPdId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList());
    }

    private BaseResult<IResultCode> checkDbProductStatus(List<BizEcommerceOrderProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SPU_NOT_EXISTS);
        }
        bizEcommerceOrderProductService.fillProductPdIdBySnapshot(products);
        return checkProductStatusByPdIds(products.stream()
                .map(BizEcommerceOrderProduct::getPdId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList());
    }


    private BaseResult<IResultCode> checkProductStatusByPdIds(List<Long> pdIdList) {
        if (CollUtil.isEmpty(pdIdList)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SPU_NOT_EXISTS);
        }
        return bizCommonService.checkPdSpu(pdIdList);
    }


    /**
     * 构建审批流程入参
     *
     * @param orderBase 订单主表
     * @return 流程入参
     */
    private PcsSubmitParam getPcsSubmitParam(BizEcommerceOrderBase orderBase) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        BizSourceBillTypeEnum billTypeEnum = getOrderBillType(orderBase.getOrderType());
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(orderBase.getInstanceId());
        param.setUserId(simpleUser.getUserId());
        param.setFormId(orderBase.getOrderId());
        param.setFormCode(orderBase.getOrderCode());
        param.setPreparedBy(orderBase.getPreparedBy());
        param.setPreparedName(orderBase.getPreparedName());
        param.setDeptId(orderBase.getSaleDepartmentId());
        param.setDeptName(orderBase.getSaleDepartment());
        param.setBillDate(orderBase.getOrderDate());
        param.setBillName(billTypeEnum.getDesc());
        param.setBillType(billTypeEnum.getValue());
        param.setSourceBillType(billTypeEnum.getValue());
        param.setBizFormData(orderBase);
        return param;
    }


    /**
     * 查询列表状态记录所需主表字段
     *
     * @param orderId 订单id
     * @return 订单主表
     */
    private BizEcommerceOrderBase getListChangeOrderBase(Long orderId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<BizEcommerceOrderBase>()
                .select(BizEcommerceOrderBase::getOrderId,
                        BizEcommerceOrderBase::getOrderCode,
                        BizEcommerceOrderBase::getOrderType,
                        BizEcommerceOrderBase::getOrderStatus)
                .eq(BizEcommerceOrderBase::getOrderId, orderId));
    }


    /**
     * 查询撤回审核所需主表字段
     *
     * @param orderId 订单id
     * @return 订单主表
     */
    private BizEcommerceOrderBase getCancelOrderBase(Long orderId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<BizEcommerceOrderBase>()
                .select(BizEcommerceOrderBase::getOrderId,
                        BizEcommerceOrderBase::getOrderCode,
                        BizEcommerceOrderBase::getCustomerId,
                        BizEcommerceOrderBase::getOrderType,
                        BizEcommerceOrderBase::getOrderStatus,
                        BizEcommerceOrderBase::getFlowStatus,
                        BizEcommerceOrderBase::getSubmitDate)
                .eq(BizEcommerceOrderBase::getOrderId, orderId));
    }


    /**
     * 查询切换提交汇率所需主表字段
     *
     * @param orderId 订单id
     * @return 订单主表
     */
    private BizEcommerceOrderBase getSubmitRateRefreshOrderBase(Long orderId) {
        return baseMapper.selectOne(new LambdaQueryWrapper<BizEcommerceOrderBase>()
                .select(BizEcommerceOrderBase::getOrderId,
                        BizEcommerceOrderBase::getCurrencyName,
                        BizEcommerceOrderBase::getOutboundBillId)
                .eq(BizEcommerceOrderBase::getOrderId, orderId));
    }


    private BizSourceBillTypeEnum getOrderBillType(Integer orderType) {
        return getOrderTypeEnum(orderType).getBillTypeEnum();
    }


    /**
     * 获取电商订单类型枚举
     *
     * @param orderType 订单类型
     * @return 电商订单类型枚举
     */
    private BizEcommerceOrderTypeEnum getOrderTypeEnum(Integer orderType) {
        BizEcommerceOrderTypeEnum orderTypeEnum = BizEcommerceOrderTypeEnum.getByValue(orderType);
        if (Objects.isNull(orderTypeEnum)) {
            throw new ServiceException(BusinessCenterErrorCode.E39571);
        }
        return orderTypeEnum;
    }

    /**
     * 清除提交审计并重算金额，供动作 24 明确拒绝后的失败日志处理器调用。
     *
     * @param orderId 电商订单 ID
     * @param flowStatus 失败前冻结的审批状态
     * @return 成功结果
     */
    public BaseResult<Object> clearSubmitAuditForLog(Long orderId, Integer flowStatus) {
        clearSubmitAuditAndRecalculateIfNeeded(orderId, flowStatus);
        return BaseResult.ofSuccess();
    }

    private BigDecimal defaultBigDecimal(BigDecimal value) {
        return Objects.nonNull(value) ? value : BigDecimal.ZERO;
    }

    /**
     * 检查客户权限
     *
     * @param orderInfo 订单信息
     * @return 客户权限
     */
    private IResultCode checkCustomerPermission(BizEcommerceOrderApprovalReqVo orderInfo) {
        Long id = orderInfo.getOrderBase().getOrderId();
        //  已审批的不做校验
        if (Objects.nonNull(id)) {
            BizEcommerceOrderBase base = getById(id);
            List<Integer> flowStateList = Arrays.asList(PcsFlowStateEnum.EMPTY.getCode(), PcsFlowStateEnum.AGREED.getCode());
            if (Objects.nonNull(base) && flowStateList.contains(base.getFlowStatus())) {
                return null;
            }
        }
        // 散客单未关联客户，无客户权限可校验，直接放行
        if (!JHLongUtil.isNotNullOrZero(orderInfo.getOrderBase().getCustomerId())) {
            return null;
        }

        // 在线订单、跨境订单的客户选择均按出口口径（前端选客户时传 type=1）
        return customerBaseOrderService.checkCustomerPermission(orderInfo.getOrderBase().getCustomerId(), 1);
    }
}
