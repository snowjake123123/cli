package com.huake.erp.business.service.pv.ultimate;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizDomesticOrderFinancialInfo;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.SalesOrderProductTypeEnum;
import com.huake.erp.business.service.BizAutoGenerationOrderService;
import com.huake.erp.business.service.BizCostService;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizDomesticOrderFinancialInfoService;
import com.huake.erp.business.service.BizDomesticOrderProductService;
import com.huake.erp.business.service.BizDomesticOrderTradeService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizProductionOrderBaseService;
import com.huake.erp.business.service.BizPurchaseOrderApproveService;
import com.huake.erp.business.service.BizPurchaseOrderService;
import com.huake.erp.business.service.imports.ErpService;
import com.huake.erp.business.service.pv.util.SupplyVersionUtil;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.business.service.wms.ProductionInTransitRemoteService;
import com.huake.erp.business.service.wms.ProductionMaterialReservationRemoteService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.BizDomesticOrderAddReqVo;
import com.huake.erp.business.vo.req.BizDomesticOrderBaseAdd;
import com.huake.erp.business.vo.req.BizDomesticOrderProductAdd;
import com.huake.erp.business.vo.req.BizExportOrderUpsertVo;
import com.huake.erp.business.vo.req.BizOrderApprovalReqVo;
import com.huake.erp.business.vo.req.BizProductionOrderApprovalReqVo;
import com.huake.erp.business.vo.req.BizProductionOrderBaseUpdateVo;
import com.huake.erp.business.vo.req.BizProductionOrderUpdateVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderBaseVo;
import com.huake.erp.business.vo.req.BizPurchaseOrderVo;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanEditVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.crm.service.CrmCustomerDetailService;
import com.huake.erp.fms.entity.FmsCollectionClaim;
import com.huake.erp.fms.entity.FmsCollectionClaimRelate;
import com.huake.erp.fms.service.FmsCollectionClaimRelateService;
import com.huake.erp.fms.service.FmsCollectionClaimService;
import com.huake.erp.fms.service.cancel.FmsCollectionCancelService;
import com.huake.erp.fms.service.cancel.FmsCollectionClaimCancelService;
import com.huake.erp.fms.service.cancel.FmsForeignExchangeToBillCancelService;
import com.huake.erp.follower.service.FollowerAllocationService;
import com.huake.erp.inter.VersionErp;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizOrderIsCancelEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.system.entity.SysBaseData;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysBaseDataService;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.workbenches.dao.StatMonthOrderCollectionMapper;
import com.huake.erp.workbenches.entity.StatTimeOrderCollection;
import com.huake.erp.workbenches.service.StatTimeOrderCollectionService;
import com.huake.erp.workbenches.vo.resp.StatMonthOrderCollectionTopVo;
import org.springframework.beans.BeanUtils;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import static com.huake.erp.follower.service.FollowerConfigService.DOMESTIC_FOLLOWER_TYPE;
import static com.huake.erp.follower.service.FollowerConfigService.EXPORT_FOLLOWER_TYPE;

@VersionErp
public class IndependentUltimateVersionErpService implements ErpService {

    @Resource
    BizProductionOrderBaseService bizProductionOrderBaseService;
    @Resource
    ProductionInTransitRemoteService productionInTransitService;
    @Resource
    ProductionMaterialReservationRemoteService productionMaterialReservationRemoteService;
    @Resource
    private BizPurchaseOrderApproveService approveService;
    @Resource
    private BizPurchaseOrderService purchaseOrderService;
    @Resource
    private BizAutoGenerationOrderService bizAutoGenerationOrderService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizDomesticOrderFinancialInfoService financialInfoService;
    @Resource
    private BizDomesticOrderProductService domesticOrderProductService;
    @Resource
    private BizCostService bizCostService;
    @Resource
    private BizDomesticOrderTradeService tradeService;
    @Resource
    private CrmCustomerBaseService customerBaseService;
    @Resource
    private CrmCustomerDetailService customerDetailService;
    @Resource
    private SysBaseDataService sysBaseDataService;
    @Resource
    private BizDomesticOrderBaseService bizDomesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService bizExportOrderBaseService;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private StatTimeOrderCollectionService statTimeOrderCollectionService;
    @Resource
    private StatMonthOrderCollectionMapper statMonthOrderCollectionMapper;
    @Resource
    private BizSupplyPlanService supplyPlanService;
    @Resource
    private FmsCollectionClaimService fmsCollectionClaimService;
    @Resource
    private FmsCollectionClaimRelateService fmsCollectionClaimRelateService;
    @Resource
    private SysParamSettingService sysParamSettingService;
    @Resource
    private FmsCollectionClaimCancelService fmsCollectionClaimCancelService;
    @Resource
    private FmsCollectionCancelService fmsCollectionCancelService;
    @Resource
    private FmsForeignExchangeToBillCancelService fmsForeignExchangeToBillCancelService;
    @Resource
    private FollowerAllocationService followerAllocationService;
    @Override
    public void performBusinessLogic() {
        // 企业版业务逻辑
    }

    @Override
    public void cancelClaim(FmsCollectionClaim byId, List<FmsCollectionClaimRelate> allRelateList, SecurityUserInfo user) {
        if (CollUtil.isNotEmpty(allRelateList)) {
            // 收款认领单 订单金额与收款累计和的误差下限参数
            BigDecimal value = sysParamSettingService.getBigDecimalValue(
                    SysParamKeyEnum.SALES_ORDER_RECEIPT_STATUS, user.getOrgId());
            // 重新设置 内销订单、出口订单的收款状态及收款机呢，以及订单状态
            Map<Integer, List<FmsCollectionClaimRelate>> map = allRelateList.stream().collect(Collectors.groupingBy(FmsCollectionClaimRelate::getSourceOrderType));
            if (map.containsKey(BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
                List<FmsCollectionClaimRelate> exportOrderList = map.get(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                Map<Long, BigDecimal> cancelAmountMap = exportOrderList.stream()
                        .collect(Collectors.toMap(FmsCollectionClaimRelate::getRelatedOrderId, FmsCollectionClaimRelate::getClaimAmount));
                if (CollUtil.isNotEmpty(exportOrderList)) {
                    fmsCollectionClaimCancelService.expHandle(value, exportOrderList, cancelAmountMap, true);
                }
            }
            if (map.containsKey(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
                List<FmsCollectionClaimRelate> domesticOrderList = map.get(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
                Map<Long, BigDecimal> cancelAmountMap = domesticOrderList.stream()
                        .collect(Collectors.toMap(FmsCollectionClaimRelate::getRelatedOrderId, FmsCollectionClaimRelate::getClaimAmount));
                if (CollUtil.isNotEmpty(domesticOrderList)) {
                    fmsCollectionClaimCancelService.domHandle(value, domesticOrderList, cancelAmountMap, true);
                }

            }
            if (map.containsKey(BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue())) {
                List<FmsCollectionClaimRelate> crossBorderOrderList = map.get(BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue());
                Map<Long, BigDecimal> cancelAmountMap = crossBorderOrderList.stream()
                        .collect(Collectors.toMap(FmsCollectionClaimRelate::getRelatedOrderId, FmsCollectionClaimRelate::getClaimAmount));
                if (CollUtil.isNotEmpty(crossBorderOrderList)) {
                    fmsCollectionClaimCancelService.ecommerceHandle(BizSourceBillTypeEnum.CROSS_BORDER_ORDER.getValue(),
                            crossBorderOrderList, cancelAmountMap, true);
                }
            }
            if (map.containsKey(BizSourceBillTypeEnum.ONLINE_ORDER.getValue())) {
                List<FmsCollectionClaimRelate> onlineOrderList = map.get(BizSourceBillTypeEnum.ONLINE_ORDER.getValue());
                Map<Long, BigDecimal> cancelAmountMap = onlineOrderList.stream()
                        .collect(Collectors.toMap(FmsCollectionClaimRelate::getRelatedOrderId, FmsCollectionClaimRelate::getClaimAmount));
                if (CollUtil.isNotEmpty(onlineOrderList)) {
                    fmsCollectionClaimCancelService.ecommerceHandle(BizSourceBillTypeEnum.ONLINE_ORDER.getValue(),
                            onlineOrderList, cancelAmountMap, true);
                }
            }
        }
        Long claimId = byId.getOrderId();
        fmsCollectionClaimService.pushClaimOrderChangeMessage(claimId, byId.getOrderCode(),
                CollUtil.newHashSet(byId.getSubmitBy(), byId.getCreateBy()), byId.getOrderStatus(),
                BizOrderStatusEnum.UN_COMPLETED.getValue(), byId.getCreateBy());
        fmsCollectionClaimService.update(new LambdaUpdateWrapper<FmsCollectionClaim>().eq(FmsCollectionClaim::getOrderId, claimId)
                .set(FmsCollectionClaim::getOrderStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(FmsCollectionClaim::getIsPublish, Boolean.FALSE));
        // 收款认领实时收款统计作废
        statTimeOrderCollectionService.update(new LambdaUpdateWrapper<StatTimeOrderCollection>()
                .eq(StatTimeOrderCollection::getCollectionClaimOrderId, claimId)
                .ne(StatTimeOrderCollection::getIsCancel, BizOrderIsCancelEnum.CANCEL.getValue())
                .set(StatTimeOrderCollection::getIsCancel, BizOrderIsCancelEnum.CANCEL.getValue()));
        // 外汇到账单 作废
        fmsForeignExchangeToBillCancelService.doCancelOrder(claimId);
        // 收款单红冲
        fmsCollectionCancelService.redFlush(claimId);
    }

    @Override
    public void claimDown(Long id) {
        FmsCollectionClaim claim = fmsCollectionClaimService.getById(id);
        List<FmsCollectionClaimRelate> relatedList = fmsCollectionClaimRelateService.getAllRelateList(Collections.singletonList(id));
        //  2023/6/20 销售订单收汇金额回填
        Map<Long, Integer> receiptStateMap = new ConcurrentHashMap<>();
        // 更新销售订单收款状态
        fmsCollectionClaimService.handleSaleOrder(claim, relatedList, receiptStateMap, true);
        //  2023/5/31  生成下游单据，提交时，实收金额是否填写，如果填写，提交后自动生成收款单，收款单制单人为提交人；
        //  如果没有填写，提交后自动生成”外汇到账单“单据状态未完成，制单人为”系统制单“；
        //  实收金额填写的”0“也算填写，即不是空值；
        //  逐条判断每一个关联单据的实收金额是否填写；
        fmsCollectionClaimService.downstreamHandle(claim, relatedList);
        // 提交成功推送消息给采购和销售
        fmsCollectionClaimService.pushMsgToSaleAndPurchase(id, relatedList, receiptStateMap);
    }


    @Override
    public List<StatMonthOrderCollectionTopVo> top(Long orgId, DateTime beginOfMonth) {
        //当月销售额top倒序
        return statMonthOrderCollectionMapper.top(orgId, beginOfMonth);
    }

    /**
     * 团队每日战报数据获取
     *
     * @return 团队每日战报数据获取
     */
    @Override
    public List<StatTimeOrderCollection> statDailyReportVoBaseResult(Date start, Date end) {
        return statTimeOrderCollectionService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<StatTimeOrderCollection>()
                        .eq(StatTimeOrderCollection::getOrgId, SecurityUtil.getUser().getOrgId())
                        .eq(StatTimeOrderCollection::getIsCancel, BizOrderIsCancelEnum.NORMAL.getValue())
                        .le(StatTimeOrderCollection::getSubmitTime, end)
                        .ge(StatTimeOrderCollection::getSubmitTime,
                                start));
    }

    /**
     * 每日战报（员工）数据获取
     *
     * @return 每日战报（员工）数据获取
     */
    @Override
    public List<StatTimeOrderCollection> employeeDailyReport(Date start, Date end) {
        //获取过去30天收款认领单关联的所属部门
        return statTimeOrderCollectionService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<StatTimeOrderCollection>()
                        .eq(StatTimeOrderCollection::getOrgId, SecurityUtil.getUser().getOrgId())
                        .eq(StatTimeOrderCollection::getIsCancel, BizOrderIsCancelEnum.NORMAL.getValue())
                        .le(StatTimeOrderCollection::getSubmitTime, end)
                        .ge(StatTimeOrderCollection::getSubmitTime,
                                start));
    }

    @Override
    public void performBusinessLogic(Long id, BizPurchaseOrderVo purchaseOrderVo) {
        // 采购订单基础信息
        purchaseOrderVo.getPurchaseBaseVo().setFlowState(PcsFlowStateEnum.EMPTY.getCode());
        purchaseOrderVo.getPurchaseBaseVo().setOrderStatus(BizOrderStatusEnum.EXECUTE.getValue());
        purchaseOrderVo.setIsTemp(Boolean.FALSE);
        // 设置提交时间
        purchaseOrderVo.getPurchaseBaseVo().setSubmitDate(new Date());
        // 设置提交时汇率
        purchaseOrderVo.getPurchaseBaseVo().setSubmitDateRate(CurrencyRateConvertUtil.getCurrencyRate(purchaseOrderVo.getPurchaseBaseVo().getCurrencyName()));
        // 校验是否是新增单据直接提交
        if (BizCommonCheckUtils.isNewOrder(id)) {
            id = handleNewOrder(purchaseOrderVo);
        } else {
            handleExistingOrder(id, purchaseOrderVo);
        }
        purchaseOrderVo.getPurchaseBaseVo().setOrderId(id);
        // 提交之后执行后续业务
        approveService.proceedAfterSubmission(id);
    }

    private void handleExistingOrder(Long id, BizPurchaseOrderVo purchaseOrderVo) {
        BizPurchaseOrderBase orderBase = purchaseOrderService.checkAndGetOrder(id);
        // 单据状态不为未完成不允许提交
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(orderBase.getOrderStatus())
                || PcsFlowStateEnum.PENDING.getCode().equals(orderBase.getFlowState())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_INCOMPLETE_CANNOT_SUBMIT);
        }
        // 开启审批且未审批通过的不允许提交
        if (BizCommonCheckUtils.isEnableApproval(purchaseOrderVo.getPurchaseBaseVo().getInstanceId())) {
            if (!PcsFlowStateEnum.AGREED.getCode().equals(orderBase.getFlowState())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT);
            }
            // 更改订单状态
            boolean update = purchaseOrderService.update(new LambdaUpdateWrapper<BizPurchaseOrderBase>()
                    .set(BizPurchaseOrderBase::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue())
                    .and(wrapper -> wrapper.eq(BizPurchaseOrderBase::getOrderId, id)
                            .or()
                            .eq(BizPurchaseOrderBase::getMasterOrderId, id)));
            if (!update) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_SUBMIT_AND_EDIT_FAILED);
            }
        } else {
            BaseResult<Long> result = purchaseOrderService.edit(id, purchaseOrderVo);
            if (!result.isSuccess()) {
                throw new ServiceException(result.errorCode());
            }
        }
    }

    private Long handleNewOrder(BizPurchaseOrderVo purchaseOrderVo) {
        BizPurchaseOrderBaseVo purchaseBaseVo = purchaseOrderVo.getPurchaseBaseVo();
        // 开启审批的情况下，新增单据不允许直接提交
        if (BizCommonCheckUtils.isEnableApproval(purchaseBaseVo.getInstanceId())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT);
        }
        // 未开启审批的情况下，先保存单据信息
        BaseResult<Long> saveResult = purchaseOrderService.save(purchaseOrderVo);
        if (!saveResult.isSuccess()) {
            throw new ServiceException(saveResult.errorCode());
        }
        return saveResult.getData();
    }

    @Override
    public void performBusinessLogic(BizProductionOrderApprovalReqVo approvalReqVo) {
        BizProductionOrderUpdateVo orderInfo = approvalReqVo.getOrderInfo();
        BizProductionOrderBaseUpdateVo baseVo = orderInfo.getBase();
        boolean update = true;
        RecordTimeUtil.task("生产订单提交");
        // 不存在新增
        if (Objects.isNull(baseVo.getId())) {
            RecordTimeUtil.start("生产订单新增");
            bizProductionOrderBaseService.insert(orderInfo);
            update = false;
            RecordTimeUtil.stop();
        }
        BizProductionOrderBase orderBase = bizProductionOrderBaseService.getById(baseVo.getId());
        if (Objects.isNull(orderBase)) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }
        // 单据状态不为未完成不允许提交
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(orderBase.getOrderStatus())
                || PcsFlowStateEnum.PENDING.getCode().equals(orderBase.getFlowStatus())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_INCOMPLETE_CANNOT_SUBMIT);
        }
        // 开启审批且未审批通过的不允许提交
        if (Objects.nonNull(approvalReqVo.getInstanceId())
                && !NumberConstants.LONG_ZERO.equals(approvalReqVo.getInstanceId())) {
            if (!PcsFlowStateEnum.AGREED.getCode().equals(orderBase.getFlowStatus())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT);
            }
            bizProductionOrderBaseService.update(new LambdaUpdateWrapper<BizProductionOrderBase>()
                    .set(BizProductionOrderBase::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue())
                    .eq(BizProductionOrderBase::getId, orderBase.getId()));
        } else {
            if (update) {
                bizProductionOrderBaseService.update(orderInfo, approvalReqVo.getInstanceId());
            }
            RecordTimeUtil.start("生产订单状态更新及冻结物料");
            bizProductionOrderBaseService.update(new LambdaUpdateWrapper<BizProductionOrderBase>()
                    .set(BizProductionOrderBase::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue())
                    .set(BizProductionOrderBase::getFlowStatus, PcsFlowStateEnum.EMPTY.getCode())
                    .eq(BizProductionOrderBase::getId, orderBase.getId()));
            RecordTimeUtil.stop();
        }
        productionMaterialReservationRemoteService.reserveAndAllocateAfterSubmission(orderBase.getId());
        productionInTransitService.formAfterSubmission(orderBase.getId());
        RecordTimeUtil.printAndClear();
    }

    @Override
    public void performBusinessLogic(BizOrderApprovalReqVo approvalReqVo) {
        // 订单基本信息
        BizDomesticOrderBaseAdd orderBaseVo = approvalReqVo.getOrderInfo().getOrderBase();
        // 设置提交时间和提交时汇率
        orderBaseVo.setSubmitDate(new Date());
        orderBaseVo.setSubmitDateRate(CurrencyRateConvertUtil.getCurrencyRate(orderBaseVo.getCurrencyType()));
        BizDomesticOrderAddReqVo bizDomesticOrderAddReqVo = new BizDomesticOrderAddReqVo();
        BeanUtils.copyProperties(approvalReqVo.getOrderInfo(), bizDomesticOrderAddReqVo);
        BizDomesticOrderBaseAdd baseAdd = bizDomesticOrderAddReqVo.getOrderBase();
        baseAdd.setOrderStatus(BizOrderStatusEnum.EXECUTE.getValue());
        baseAdd.setFlowStatus(PcsFlowStateEnum.EMPTY.getCode());
        bizDomesticOrderAddReqVo.setIsTemp(Boolean.FALSE);

        // 是否是新增单据直接提交
        if (BizCommonCheckUtils.isNewOrder(orderBaseVo.getOrderId())) {
            handleNewOrderApproval(bizDomesticOrderAddReqVo, approvalReqVo);
        } else {
            handleExistingOrderApproval(orderBaseVo, bizDomesticOrderAddReqVo, approvalReqVo);
        }

        //修改参数为实时数据（修改参数内所有根据id获取的信息)
        frozenData(orderBaseVo.getOrderId(), Boolean.FALSE);
        BizDomesticOrderBase orderBase = domesticOrderBaseService.getById(orderBaseVo.getOrderId());
        if (Objects.isNull(orderBase.getFollowerId())) {
            Long followerId = followerAllocationService.allocateFollower(DOMESTIC_FOLLOWER_TYPE,
                    orderBase.getCustomerId(),
                    orderBase.getPreparedBy(),
                    orderBase.getSaleDepartmentId(),
                    orderBase.getOrgId(),
                    orderBase.getTenantId());
            orderBase.setFollowerId(followerId);
        }
        domesticOrderBaseService.updateById(orderBase);
        // 提交之后的业务处理
        proceedAfterSubmissionApproval(orderBaseVo.getOrderId(), orderBaseVo.getCustomerId());
    }

    private void handleExistingOrderApproval(BizDomesticOrderBaseAdd orderBaseVo,
                                             BizDomesticOrderAddReqVo bizDomesticOrderAddReqVo,
                                             BizOrderApprovalReqVo approvalReqVo) {
        BizDomesticOrderBase orderBase = bizDomesticOrderBaseService.checkAndGetOrder(orderBaseVo.getOrderId());
        // 单据状态不为未完成不允许提交
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(orderBase.getOrderStatus())
                || PcsFlowStateEnum.PENDING.getCode().equals(orderBase.getFlowStatus())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_INCOMPLETE_CANNOT_SUBMIT);
        }
        // 开启审批且未审批通过的不允许提交
        if (BizCommonCheckUtils.isEnableApproval(approvalReqVo.getInstanceId())) {
            if (!PcsFlowStateEnum.AGREED.getCode().equals(orderBase.getFlowStatus())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT);
            }
            // 更改订单状态
            boolean update = bizDomesticOrderBaseService.update(new LambdaUpdateWrapper<BizDomesticOrderBase>()
                    .eq(BizDomesticOrderBase::getOrderId, orderBase.getOrderId())
                    .set(BizDomesticOrderBase::getOrderStatus, BizOrderStatusEnum.EXECUTE.getValue()));
            if (!update) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_SUBMIT_AND_EDIT_FAILED);
            }
        } else {
            // 未开启审批，更新数据
            BaseResult<Long> edit = domesticOrderBaseService.edit(bizDomesticOrderAddReqVo);
            if (!edit.isSuccess()) {
                throw new ServiceException(edit.errorCode());
            }
        }
    }

    private void handleNewOrderApproval(BizDomesticOrderAddReqVo bizDomesticOrderAddReqVo,
                                        BizOrderApprovalReqVo approvalReqVo) {
        // 如果开启审批，则不允许新增单据直接提交
        if (BizCommonCheckUtils.isEnableApproval(approvalReqVo.getInstanceId())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT);
        }
        // 未开启审批，直接提交校验参数合法性
        ErrorCodeModel checkResult = paramCheck(bizDomesticOrderAddReqVo);
        if (Objects.nonNull(checkResult)) {
            throw new ServiceException(checkResult);
        }
        //新增数据
        BaseResult<Long> addResult = domesticOrderBaseService.add(bizDomesticOrderAddReqVo, null);
        if (!addResult.isSuccess()) {
            throw new ServiceException(addResult.errorCode());
        }
        approvalReqVo.getOrderInfo().getOrderBase().setOrderId(addResult.getData());
    }

    private ErrorCodeModel paramCheck(BizDomesticOrderAddReqVo bizDomesticOrderAddReqVo) {
        //1.订单超过有效期，则报错“所选单据已过期”
        Date validityPeriod = bizDomesticOrderAddReqVo.getOrderBase().getValidityPeriod();
        if (DateUtil.compare(DateUtil.endOfDay(validityPeriod), new Date()) < 0) {
            return BusinessCenterErrorCode.BIZ_BASE_ORDER_EXPIRED;
        }
        //2.提交时产品必填
        List<BizDomesticOrderProductAdd> orderProducts = bizDomesticOrderAddReqVo.getOrderProducts();
        if (CollUtil.isEmpty(orderProducts)) {
            return BusinessCenterErrorCode.BIZ_BASE_ORDER_WITHOUT_PRODUCT;
        }

        for (BizDomesticOrderProductAdd product : orderProducts) {
            if (SalesOrderProductTypeEnum.STANDARD.getCode().equals(product.getProductType())) {
                if (product.getUnitPrice() == null || BigDecimal.ZERO.compareTo(product.getUnitPrice()) >= 0) {
                    return BusinessCenterErrorCode.BIZ_BASE_ORDER_WITHOUT_PRODUCT_UNIT_PRICE;
                }
                if (product.getCount() == null || BigDecimal.ZERO.compareTo(product.getCount()) >= 0) {
                    return BusinessCenterErrorCode.BIZ_BASE_ORDER_WITHOUT_PRODUCT_QUANTITY;
                }
                if (product.getOrderAmount() == null || BigDecimal.ZERO.compareTo(product.getOrderAmount()) >= 0) {
                    return BusinessCenterErrorCode.BIZ_BASE_ORDER_WITHOUT_PRODUCT_AMOUNT;
                }
            }
        }

        //3.赠品单中赠品数量必须大于0
        // 20241017 无赠品单逻辑
        /*if (Integer.valueOf(NumberConstants.FOUR).equals(bizDomesticOrderAddReqVo.getOrderBase().getSaleType())) {
            BigDecimal reduce = bizDomesticOrderAddReqVo.getOrderProducts().stream()
                    .map(BizDomesticOrderProductAdd::getGiveawayCount)
                    .filter(ObjectUtil::isNotNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (NumberUtil.isLessOrEqual(reduce, BigDecimal.ZERO)) {
                return BusinessCenterErrorCode.GIVEAWAYS_MUST_GREATER_THAN_ZERO;
            }
        } else {
            long count = bizDomesticOrderAddReqVo.getOrderProducts().stream()
                    .filter(item -> ObjectUtil.isNotNull(item.getGiveawayCount())).count();
            if (count > 0) {
                return BusinessCenterErrorCode.NOT_ALLOWED_HAVE_GIVEAWAYS;
            }
        }*/

        return null;
    }


    /**
     * 提交成功之后的业务处理
     *
     * @param orderId 单据id
     */
    private void proceedAfterSubmissionApproval(Long orderId, Long customerId) {
        // 提交之后业务
        bizAutoGenerationOrderService.domesticOrderToSupplyPlan(orderId);
        // 更新客户成交状态
        customerBaseService.updateDomesticSalesOrdersTransactionStatus(customerId, orderId);
    }

    /**
     * 实时修改参数
     *
     * @param id 订单id
     */
    @Transactional(rollbackFor = Exception.class)
    public void frozenData(Long id, Boolean isApprove) {
        //获取基础信息
        BizDomesticOrderBase domesticOrderBase = bizDomesticOrderBaseService.checkAndGetOrder(id);
        //获取财务信息
        BizDomesticOrderFinancialInfo financialInfo = financialInfoService.getFinancialInfoByOrderId(id);

        //更新产品信息
        Integer warehousingStatus = domesticOrderProductService.frozenData(id, domesticOrderBase.getCurrencyType(),
                financialInfo.getIsTax(), domesticOrderBase.getSubmitDateRate(),
                ObjectUtil.defaultIfNull(domesticOrderBase.getSubmitDate(), domesticOrderBase.getCreateTime()));

        //更新费用信息
        bizCostService.frozenData(id, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(),
                domesticOrderBase.getCurrencyType());

        //更新交易信息
        tradeService.frozenData(id);

        //更新财务信息
        financialInfoService.frozenData(id);

        //更新基础信息
        doFrozenData(id, warehousingStatus, isApprove);

    }

    @Transactional(rollbackFor = Exception.class)
    public void doFrozenData(Long id, Integer warehousingStatus, Boolean isApprove) {
        List<BizDomesticOrderBase> orderBases = bizDomesticOrderBaseService.getBaseMapper().selectList(new LambdaQueryWrapper<BizDomesticOrderBase>()
                .eq(BizDomesticOrderBase::getOrderId, id));

        //查询所有客户列表
        List<Long> customerIds = orderBases.stream().map(BizDomesticOrderBase::getCustomerId)
                .toList();
        List<CrmCustomerBase> customerList = customerBaseService.listByIds(customerIds);
        List<CrmCustomerDetail> customerDetails = customerDetailService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<CrmCustomerDetail>()
                        .in(CrmCustomerDetail::getCustomerId, customerIds));

        //查询所有币别列表
        List<Long> currencyTypeIds = orderBases.stream().map(BizDomesticOrderBase::getCurrencyTypeId)
                .toList();
        List<SysBaseData> dataList = sysBaseDataService.selectListByIds(currencyTypeIds);
        BizDomesticOrderBaseService.buildParam(orderBases, customerList, customerDetails, dataList, warehousingStatus, isApprove);

        bizDomesticOrderBaseService.updateBatchById(orderBases);
    }

    @Override
    public void performBusinessLogic(BizExportOrderUpsertVo orderUpsertVo) {
        // 出口订单基础信息
        BizExportOrderBase orderBaseVo = orderUpsertVo.getBase();
        // 设置订单审批状态为空
        orderBaseVo.setFlowState(PcsFlowStateEnum.EMPTY.getCode());
        // 设置订单单据状态为执行中
        orderBaseVo.setDocumentStatus(BizOrderStatusEnum.EXECUTE.getValue());
        orderUpsertVo.setIsTemp(Boolean.FALSE);


        // 判断是否是新增单据
        if (BizCommonCheckUtils.isNewOrder(orderBaseVo.getId())) {
            Long orderId = handleNewOrderExportOrder(orderUpsertVo);
            orderUpsertVo.getBase().setId(orderId);
        } else {
            handleExistingOrderExportOrder(orderBaseVo, orderUpsertVo);
        }
        BizExportOrderBase orderBase = bizExportOrderBaseService.getById(orderBaseVo.getId());
        if (Objects.isNull(orderBase.getFollowerId())) {
            Long followerId = followerAllocationService.allocateFollower(EXPORT_FOLLOWER_TYPE,
                    orderBase.getCustomerId(),
                    orderBase.getPreparedBy(),
                    orderBase.getDeptId(),
                    orderBase.getOrgId(),
                    orderBase.getTenantId());
            orderBase.setFollowerId(followerId);
        }
        bizExportOrderBaseService.updateById(orderBase);

        // 提交之后的业务处理
        triggerPostSubmitActions(orderBaseVo.getId(), orderBaseVo.getCustomerId());
    }

    @Override
    public void performBusinessLogic(BizSupplyPlanBase supplyPlanBase, BizSupplyPlanEditVo editVo) {
        // 数据处理
        supplyPlanService.dataProcessing(supplyPlanBase, editVo);
        // 提交之后生成业务
        List<BizSupplyPlanProduct> supplyPlanProducts = editVo.getSupplyPlanProducts();
        Map<Long, BigDecimal> lockQuantities = SupplyVersionUtil.getInventory(supplyPlanProducts);
        // 校验是否产品备货方式是否全部是库存 如不是 需要生成采购、生产、委外订单其他单据
        if (!SupplyVersionUtil.allInventory(supplyPlanProducts)) {
            // 生成下游单据
            bizAutoGenerationOrderService.supplyDownstreamBill(supplyPlanBase.getId(), editVo.getSignPlace());
            // 更新入库状态并设置入库数量
            if (CollUtil.isNotEmpty(lockQuantities)) {
                supplyPlanService.updateEntryStatusAndSetReceiptQuantity(supplyPlanBase, WmsEntryStatusEnum.PART_ENTRY);
            }
        } else {
            if (CollUtil.isNotEmpty(lockQuantities)) {
                supplyPlanService.updateEntryStatusAndSetReceiptQuantity(supplyPlanBase, WmsEntryStatusEnum.IS_ENTRY);
            }
        }
        // 物流（提交后聚合生成/更新出运计划单：首次生成要求源单下存在库存备货或已入库量，出运单已存在则按聚合更新数量/新增sku行）
        bizAutoGenerationOrderService.supplyPlanToWmsInvoice(supplyPlanBase.getId());
    }


    private void triggerPostSubmitActions(Long id, Long customerId) {
        bizAutoGenerationOrderService.exportOrderToSupplyPlan(id);
        // 更新客户成交状态
        crmCustomerBaseService.updateExportOrderTransactionStatus(customerId, id);
    }

    private Long handleNewOrderExportOrder(BizExportOrderUpsertVo orderUpsertVo) {
        BizExportOrderBase baseVo = orderUpsertVo.getBase();
        if (BizCommonCheckUtils.isEnableApproval(baseVo.getInstanceId())) {
            // 开启审批的情况下，新增单据不能直接提交
            throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT);
        }
        BizExportOrderBase base = orderUpsertVo.getBase();
        base.setSubmitDate(new Date());
        base.setSubmitDateRate(CurrencyRateConvertUtil.getCurrencyRate(base.getCurrencyName()));
        // 没有开启审批的情况下，先保存数据
        BaseResult<String> insert = bizExportOrderBaseService.insert(orderUpsertVo, Collections.emptyList());
        if (!insert.isSuccess()) {
            throw new ServiceException(insert.errorCode());
        }
        baseVo.setId(Long.valueOf(insert.getData()));
        return baseVo.getId();
    }

    private void handleExistingOrderExportOrder(BizExportOrderBase orderBaseVo, BizExportOrderUpsertVo orderUpsertVo) {
        // 已存在数据，获取数据信息
        BizExportOrderBase orderBase = bizExportOrderBaseService.checkAndGetOrder(orderBaseVo.getId());
        // 无论是否开启审批，单据状态不是未完成不允许提交
        if (!BizOrderStatusEnum.UN_COMPLETED.getValue().equals(orderBase.getDocumentStatus())
                || PcsFlowStateEnum.PENDING.getCode().equals(orderBase.getFlowState())) {
            throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_INCOMPLETE_CANNOT_SUBMIT);
        }
        // 开启审批且未审批通过的不允许提交
        if (BizCommonCheckUtils.isEnableApproval(orderBaseVo.getInstanceId())) {
            if (!PcsFlowStateEnum.AGREED.getCode().equals(orderBase.getFlowState())) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_NOT_APPROVED_PASS_CANNOT_SUBMIT);
            }
            // 审批通过的情况下，仅更改订单状态
            boolean update = bizExportOrderBaseService.update(new LambdaUpdateWrapper<BizExportOrderBase>()
                    .eq(BizExportOrderBase::getId, orderBaseVo.getId())
                    .set(BizExportOrderBase::getDocumentStatus, BizOrderStatusEnum.EXECUTE.getValue())
                    .set(BizExportOrderBase::getSubmitDate, new Date())
                    .set(BizExportOrderBase::getSubmitDateRate, CurrencyRateConvertUtil.getCurrencyRate(orderBase.getCurrencyName())));
            if (!update) {
                throw new ServiceException(BusinessCenterErrorCode.BIZ_SUBMIT_AND_EDIT_FAILED);
            }
        } else {
            BizExportOrderBase base = orderUpsertVo.getBase();
            base.setSubmitDate(new Date());
            base.setSubmitDateRate(CurrencyRateConvertUtil.getCurrencyRate(base.getCurrencyName()));

            // 没有开启审批的情况下，更新订单信息并修改顶顶那状态
            BaseResult<String> edit = bizExportOrderBaseService.edit(orderUpsertVo);
            if (!edit.isSuccess()) {
                throw new ServiceException(edit.errorCode());
            }
        }
    }
}
