package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizOrderTransPlanCard;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.AuxiliaryConstantsEnum;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.pm.dao.PmOutsourcingOutboundMapper;
import com.huake.erp.pm.entity.PmOutsourcingOutbound;
import com.huake.erp.pm.entity.PmOutsourcingOutboundMaterial;
import com.huake.erp.pm.service.wms.OutsourcingAllocationQueryService;
import com.huake.erp.pm.service.wms.OutsourcingOutboundSagaContext;
import com.huake.erp.pm.service.wms.OutsourcingOutboundWmsService;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.pm.vo.req.PmOutsourcingOutboundUpsertVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.entity.WmsSettlementBase;
import com.huake.erp.wms.entity.WmsSettlementRelateOrders;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsSettlementBaseService;
import com.huake.erp.wms.vo.resp.WmsSettlementDetailVo;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 委外出库单流程服务类
 *
 * @author heyangyang
 * @since 2025-08-23
 */

@Service
@Slf4j
public class PmOutsourcingOutboundProcessService extends ServiceImpl<PmOutsourcingOutboundMapper, PmOutsourcingOutbound> {

    @Resource
    private ProcessOperation processOperation;
    @Resource
    private PmOutsourcingOutboundService pmOutsourcingOutboundService;
    @Resource
    private PmOutsourcingIssueProcessService pmOutsourcingIssueProcessService;
    @Resource
    private PmOutsourcingOutboundMaterialService pmOutsourcingOutboundMaterialService;
    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private WmsSettlementBaseService wmsSettlementBaseService;
    @Resource
    private BizOrderTransPlanService bizOrderTransPlanService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private SysParamSettingService sysParamSettingService;

    @Resource
    private OutsourcingOutboundWmsService outsourcingOutboundWmsService;

    @Resource
    private SagaCoordinatorService sagaService;

    @Resource
    private PmOutsourcingOrderService outsourcingOrderService;

    @Resource
    private OutsourcingAllocationQueryService outsourcingAllocationQueryService;

    /**
     * 提交
     *
     * @return BaseResult<Integer>
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingOutbound.class, ids = "#reqVo.outbound.outboundId", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmOutsourcingOutbound.class, ids = "#reqVo.outbound.outboundId")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> submit(PmOutsourcingOutboundUpsertVo reqVo) {
        PmOutsourcingOutbound outbound = reqVo.getOutbound();
        String lockKey = RedisDataKeyEnum.MESSAGE_TEMPORARY.getRealKey(outbound.getTenantId(),
                outbound.getOrgId(), outbound.getOutboundId());
        // 尝试获取分布式锁
        if (!RedisUtil.strSetIfAbsent(lockKey, "1", RedisDataKeyEnum.MESSAGE_TEMPORARY.getExpire())) {
            //键不存在：设置键值对，并返回 true 表示设置成功。
            //键已存在：不进行任何操作，并返回 false 表示设置失败
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_OUTBOUND_BEING_OPERATED);
        }

        try {
            BaseResult<Integer> result = checkSubmitParam(reqVo);
            if (Objects.nonNull(result)) {
                // 强制回滚事务
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return result;
            }
            // 提交前按委外订单分配事实反查仓库，校验是否处于盘点期间（全盘与按商品盘点同口径整仓锁定），
            // 命中直接拦截，避免审批通过后出库 Saga 在 WMS 侧被 51014 拒绝滞留执行中
            outsourcingAllocationQueryService.checkOrderAllocationStocktakeGuard(
                    outsourcingOrderService.getById(outbound.getOrderId()));

            SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
            // 修改当前单据状态
            LambdaUpdateWrapper<PmOutsourcingOutbound> updateWrapper = new LambdaUpdateWrapper<PmOutsourcingOutbound>()
                    .set(PmOutsourcingOutbound::getFlowStatus, PcsFlowStateEnum.PENDING.getCode())
                    .set(PmOutsourcingOutbound::getUpdateBy, user.getUserId())
                    .set(PmOutsourcingOutbound::getUpdateTime, new Date())
                    .eq(PmOutsourcingOutbound::getOutboundId, outbound.getOutboundId());
            update(updateWrapper);

            // 提交审核
            processOperation
                    // 创建流程参数 流程ID, 单据ID, 单据编码, 单据类型, 单据数据
                    .createProcess(getPcsSubmitParam(outbound))
                    // 内置触发器 - 通过, 多个触发器add多次
                    .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                    .addTrigger(PcsHiTriggerEnum.REJECT, this::reject)
                    .setStateColumn(PmOutsourcingOutbound::getFlowStatus)
                    // 启动流程
                    .start();
            return BaseResult.ofSuccess();
        } finally {
            // 释放分布式锁
            RedisUtil.delete(lockKey);
        }
    }

    /**
     * 拒绝
     *
     * @return PcsBizEventResult
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingOutbound.class, ids = "#outboundId", statusColumn = "bill_status")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.OUTSOURCING_OUTBOUND, operateType = BizOrderOperateTypeEnum.APPROVAL_REJECT, ids = "#outboundId")
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult reject(Long outboundId) {
        PmOutsourcingOutbound pmOutsourcingOutbound = getById(outboundId);
        if (Objects.isNull(pmOutsourcingOutbound)) {
            return PcsBizEventResult.fail(PmErrorCode.PM_OUTSOURCING_OUTBOUND_NOT_EXIST);
        }

        // 修改单据状态以及审核状态
        LambdaUpdateWrapper<PmOutsourcingOutbound> updateWrapper = new LambdaUpdateWrapper<PmOutsourcingOutbound>()
                .set(PmOutsourcingOutbound::getFlowStatus, PcsFlowStateEnum.REJECTED.getCode())
                .set(PmOutsourcingOutbound::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(PmOutsourcingOutbound::getUpdateTime, new Date())
                .set(PmOutsourcingOutbound::getUpdateBy, SecurityUtil.getUser().getOriginalUser().getUserId())
                .eq(PmOutsourcingOutbound::getOutboundId, outboundId);
        update(updateWrapper);

        return PcsBizEventResult.success();
    }

    /**
     * 通过
     *
     * @return PcsBizEventResult
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingOutbound.class, ids = "#outboundId", statusColumn = "bill_status")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.OUTSOURCING_OUTBOUND, operateType = BizOrderOperateTypeEnum.APPROVAL_AGREE, ids = "#outboundId")
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approved(Long outboundId) {
        PmOutsourcingOutbound pmOutsourcingOutbound = getById(outboundId);
        if (Objects.isNull(pmOutsourcingOutbound)) {
            return PcsBizEventResult.fail(PmErrorCode.PM_OUTSOURCING_OUTBOUND_NOT_EXIST);
        }
        // 已有活动 Saga 时按幂等成功返回，避免流程重触发重复登记
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue(), outboundId)) {
            return PcsBizEventResult.success();
        }

        // 获取出库产品信息
        List<PmOutsourcingOutboundMaterial> materialList = pmOutsourcingOutboundMaterialService.selectByOutboundId(outboundId);

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();

        // 审核事务内登记四步骤 Saga（动作 9 -> 成本 -> 动作 21 -> 完成），提交后再驱动 WMS 出库
        outsourcingOutboundWmsService.registerConfirmShipment(pmOutsourcingOutbound, materialList, user.getUserId());
        return PcsBizEventResult.success();
    }

    /**
     * 新四步链路完成处理：动作 21 已成功，按登记快照 CAS 更新出库单状态并刷新下游单据。
     *
     * <p>CAS 只比对单据状态快照：审批触发器执行后流程引擎会把 flow_status 推进为
     * 已通过/无流程（AGREED/EMPTY），与登记快照的“审批中”必然不一致，不能作为 CAS 条件。</p>
     *
     * @param context 审核登记时固化的完成上下文
     */
    public void finishApproved(OutsourcingOutboundSagaContext context) {
        Integer targetFlowStatus = context.getTargetFlowStatus();
        if (targetFlowStatus == null) {
            PmOutsourcingOutbound current = getById(context.getOutboundId());
            targetFlowStatus = BizCommonCheckUtils.stableApprovalStatus(current == null ? null : current.getInstanceId());
        }
        boolean updated = update(new LambdaUpdateWrapper<PmOutsourcingOutbound>()
                .set(PmOutsourcingOutbound::getFlowStatus, targetFlowStatus)
                .set(PmOutsourcingOutbound::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(PmOutsourcingOutbound::getUpdateBy, context.getOperatorId())
                .set(PmOutsourcingOutbound::getUpdateTime, new Date())
                .eq(PmOutsourcingOutbound::getOutboundId, context.getOutboundId())
                .eq(PmOutsourcingOutbound::getBillStatus, context.getBillStatus()));
        if (!updated) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        PmOutsourcingOutbound outbound = getById(context.getOutboundId());
        if (outbound == null) {
            throw new ServiceException(CommonErrorCode.NOT_EXIST);
        }
        // 刷新发料单出库状态并生成物流结算单
        updateOutsourcingIssueStatus(outbound);
        outboundToSettlement(context.getOutboundId(), outbound);
    }


    public BaseResult<Object> outboundToSettlementTest(Long billId) {
        PmOutsourcingOutbound pmOutsourcingOutbound = getById(billId);
        outboundToSettlement(billId, pmOutsourcingOutbound);
        return BaseResult.ofSuccess();
    }

    /**
     * 委外出库单自动生成物流结算单
     *
     * @param billId 出库单ID
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmOutsourcingOutbound.class, ids = "#billId", statusColumn = "bill_status")
    public void outboundToSettlement(Long billId, PmOutsourcingOutbound outsourcingOutbound) {
        log.info("[委外出库单生成物流结算单] billId = {}, outsourcingOutbound = {}", billId, JSON.toJSONString(outsourcingOutbound));
        // 出库单
        if (Objects.isNull(outsourcingOutbound)) {
            log.info("[委外出库单自动生成物流结算单] - 委外出库单 is null.");
            return;
        }
        // 运输方案
        List<BizOrderTransPlanCard> transPlanCards = bizOrderTransPlanService.getTransPlanBySaleId(billId,
                Objects.equals(outsourcingOutbound.getBillStatus(), BizOrderStatusEnum.CANCELLED.getValue()));
        if (CollUtil.isEmpty(transPlanCards)) {
            // 没有运输方案
            log.info("[委外出库单自动生成物流结算单] - 运输方案卡片 is empty.");
            return;
        }
        BizOrderTransPlanCard card = transPlanCards.get(0);
        if (CollUtil.isEmpty(card.getTransPlans())) {
            // 没有运输方案
            log.info("[委外出库单自动生成物流结算单] - 运输方案 is empty.");
            return;
        }
        List<BizOrderTransPlan> transPlanList = card.getTransPlans();
        List<WmsSettlementDetailVo> detailVoList = createSettlement(outsourcingOutbound, transPlanList);
        wmsSettlementBaseService.insert(detailVoList);
    }

    /**
     * 取消提交。
     *
     * <p>有审批流单据要求处于审批中且单据未完成；无审批流单据（flow_status=EMPTY）
     * 没有流程实例可取消，单据未完成即可撤回，但仍受活动 Saga 门禁约束。</p>
     *
     * @param outboundId 委外出库单id
     * @return 取消提交结果
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingOutbound.class, ids = "#outboundId", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmOutsourcingOutbound.class, ids = "#outboundId")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.OUTSOURCING_OUTBOUND, operateType = BizOrderOperateTypeEnum.REVOKE, ids = "#outboundId")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancelSubmit(Long outboundId) {
        PmOutsourcingOutbound pmOutsourcingOutbound = getById(outboundId);
        if (Objects.isNull(pmOutsourcingOutbound)) {
            return BaseResult.ofFail(PmErrorCode.PM_OUTSOURCING_OUTBOUND_NOT_EXIST);
        }

        // 无审批流单据提交后 flow_status 为 EMPTY 且没有流程实例可取消
        boolean noApproveFlowBill = Objects.equals(pmOutsourcingOutbound.getFlowStatus(), PcsFlowStateEnum.EMPTY.getCode());
        if (!Objects.equals(pmOutsourcingOutbound.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                || (!noApproveFlowBill
                && !Objects.equals(pmOutsourcingOutbound.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
        }
        // WMS 结果未知或 Saga 未终态时禁止撤回，避免重复登记出库
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue(), outboundId)) {
            return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }

        if (!noApproveFlowBill) {
            BaseResult<Object> cancel = processOperation.cancel(outboundId);
            if (!cancel.isSuccess()) {
                return cancel;
            }
        }

        LambdaUpdateWrapper<PmOutsourcingOutbound> updateWrapper = new LambdaUpdateWrapper<PmOutsourcingOutbound>()
                .set(PmOutsourcingOutbound::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(PmOutsourcingOutbound::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(PmOutsourcingOutbound::getUpdateBy, SecurityUtil.getUser().getOriginalUser().getUserId())
                .set(PmOutsourcingOutbound::getUpdateTime, new Date())
                .eq(PmOutsourcingOutbound::getOutboundId, outboundId);
        update(updateWrapper);

        return BaseResult.ofSuccess();
    }

    /**
     * 获取销售订单单据编号、制单人、制单人名称
     *
     * @return [单据编号、制单人、制单人名称]
     */
    private Object[] getSaleCodeAndCreateBy(WmsOrderTrace orderTrace) {
        String saleCode = "";
        Long saleCreateBy = 0L;
        String saleCreateName = "";
        Long orderId = orderTrace.getOrderId();
        if (Objects.equals(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue(), orderTrace.getOrderType())) {
            // 内销订单
            BizDomesticOrderBase domesticOrderBase = domesticOrderBaseService.checkAndGetOrder(orderId);
            saleCode = domesticOrderBase.getOrderCode();
            saleCreateBy = domesticOrderBase.getPreparedBy();
            saleCreateName = domesticOrderBase.getPreparedName();
        }
        if (Objects.equals(BizSourceBillTypeEnum.EXPORT_ORDER.getValue(), orderTrace.getOrderType())) {
            // 出口订单
            BizExportOrderBase exportOrderBase = exportOrderBaseService.checkAndGetOrder(orderId);
            saleCode = exportOrderBase.getCode();
            saleCreateBy = exportOrderBase.getCreateBy();
            saleCreateName = exportOrderBase.getCreateName();
        }
        return new Object[]{saleCode, saleCreateBy, saleCreateName};
    }

    /**
     * 生成物流结算单
     *
     * @param outsourcingOutbound 出库单
     * @param transPlanList       运输方案
     * @return 物流结算单
     */
    private List<WmsSettlementDetailVo> createSettlement(PmOutsourcingOutbound outsourcingOutbound,
                                                         List<BizOrderTransPlan> transPlanList) {
        // 过滤掉结算类型为厂家结算和客户结算的运输方案 (不生成物流结算单)
        transPlanList = transPlanList.stream().filter(v -> !AuxiliaryConstantsEnum.SETTLEMENT_METHOD_MANUFACTURER.getCnName().equals(v.getSettlementMethodName())
                && !AuxiliaryConstantsEnum.SETTLEMENT_METHOD_CUSTOMER.getCnName().equals(v.getSettlementMethodName())).toList();
        if (CollUtil.isEmpty(transPlanList)) {
            return new ArrayList<>();
        }


        // 对运输方案按照'承运商+结算类型+币别'进行分组
        Map<String, List<BizOrderTransPlan>> transPlanMap = transPlanList.stream().collect(Collectors.groupingBy(tp ->
                CollUtil.toList(tp.getCarrierId(), tp.getSettlementMethodId(), tp.getCurrencyId())
                        .stream()
                        .map(String::valueOf)
                        .collect(Collectors.joining("_"))
        ));

        List<WmsSettlementDetailVo> detailVoList = new ArrayList<>();
        WmsSettlementBase base = new WmsSettlementBase();
        List<WmsSettlementRelateOrders> relateOrders = new ArrayList<>();
        for (List<BizOrderTransPlan> transPlans : transPlanMap.values()) {
            BizOrderTransPlan fTp = transPlans.get(0);

            base.setCurrencyId(fTp.getCurrencyId());
            base.setPlanId(fTp.getId());
            base.setCurrencyName(fTp.getCurrencyName());
            base.setSourceBillType(BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue());
            base.setSourceBillId(outsourcingOutbound.getOutboundId());
            base.setSourceBillCode(outsourcingOutbound.getBillCode());
            base.setCarrierId(fTp.getCarrierId());
            base.setCarrierName(fTp.getCarrierName());
            base.setApplySource(NumberConstants.TWO);
            base.setSourceCreateBy(outsourcingOutbound.getPreparedBy());
            base.setSourceCreateName(outsourcingOutbound.getPreparedName());
            base.setSettlementMethodId(fTp.getSettlementMethodId());
            base.setSettlementMethodName(fTp.getSettlementMethodName());
            base.setTrackingNumber(fTp.getTrackingNumber());
            base.setContactPerson(fTp.getContactPerson());
            base.setContactNumber(fTp.getContactNumber());

            for (BizOrderTransPlan tp : transPlans) {
                WmsSettlementRelateOrders r = new WmsSettlementRelateOrders();
                r.setOrderId(outsourcingOutbound.getSaleId());
                r.setOrderType(outsourcingOutbound.getSaleType());
                r.setOrderCode(outsourcingOutbound.getSaleCode());
                r.setSaleCreateBy(outsourcingOutbound.getSaleCreateBy());
                r.setSaleCreateName(outsourcingOutbound.getSaleCreateName());
                r.setCostTypeId(tp.getCostTypeId());
                r.setCostTypeName(tp.getCostTypeName());
                r.setAmount(tp.getCostAmount());
                r.setRemark(tp.getRemark());
                relateOrders.add(r);
            }

            WmsSettlementDetailVo detailVo = new WmsSettlementDetailVo();
            detailVo.setBase(base);
            detailVo.setRelateOrders(relateOrders);
            detailVoList.add(detailVo);

            base = new WmsSettlementBase();
            relateOrders = new ArrayList<>();
        }
        return detailVoList;
    }

    /**
     * 验证参数
     *
     * @param reqVo 委外出库单
     * @return BaseResult<Integer> 验证结果
     */
    private BaseResult<Integer> checkSubmitParam(PmOutsourcingOutboundUpsertVo reqVo) {
        // 校验新增、修改是否有误
        if (BizCommonCheckUtils.isNewOrder(reqVo.getOutbound().getOutboundId())) {
            BaseResult<Integer> insertResult = pmOutsourcingOutboundService.insert(reqVo);
            if (!insertResult.isSuccess()) {
                return insertResult;
            }
        } else {
            BaseResult<Integer> editResult = pmOutsourcingOutboundService.edit(reqVo);
            if (!editResult.isSuccess()) {
                return editResult;
            }
        }
        return null;
    }

    /**
     * 创建流程参数
     *
     * @param outbound 委外出库单
     * @return PcsSubmitParam
     */
    private PcsSubmitParam getPcsSubmitParam(PmOutsourcingOutbound outbound) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(outbound.getInstanceId());
        p.setFormId(outbound.getOutboundId());
        p.setFormCode(outbound.getBillCode());
        p.setPreparedBy(outbound.getPreparedBy());
        p.setPreparedName(outbound.getPreparedName());
        p.setBillDate(outbound.getBillDate());
        p.setBillType(BizSourceBillTypeEnum.OUTSOURCING_OUTBOUND.getValue());
        p.setBizFormData(outbound);
        return p;
    }

    /**
     * 更新委外发料单 发料状态
     *
     * @param pmOutsourcingOutbound 委外出库单
     */
    private void updateOutsourcingIssueStatus(PmOutsourcingOutbound pmOutsourcingOutbound) {
        // 通过订单朔源 查询委外订单信息
        List<WmsOrderTrace> wmsOrderTraces = orderTraceService.queryTrace(WmsOrderTraceDirectionEnum.FORWARD.getValue(),
                Lists.newArrayList(BizSourceBillTypeEnum.OUTSOURCING_ISSUE.getValue()), pmOutsourcingOutbound.getSourceOrderId());


        if (CollUtil.isEmpty(wmsOrderTraces)) {
            return;
        }

        Long issueId = wmsOrderTraces.get(0).getOrderId();
        pmOutsourcingIssueProcessService.updateShipmentStatus(issueId);

    }
}
