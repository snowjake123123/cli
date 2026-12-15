package com.huake.erp.pm.service;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.annotation.BizOrderStatusChange;
import com.huake.erp.business.enums.BizOrderComplateStatusEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizProductionMaterialService;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.req.OrderQuantityTransmissionVo;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizOrderOperateTypeEnum;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.pm.dao.PmProductionRequisitionMapper;
import com.huake.erp.pm.entity.PmProductionRequisition;
import com.huake.erp.pm.service.wms.ProductionRequisitionWmsService;
import com.huake.erp.pm.service.wms.ProductionRequisitionDispatchContext;
import com.huake.erp.pm.service.wms.ProductionRequisitionMaterialDispatchContext;
import com.huake.erp.pm.vo.req.PmProductionRequisitionUpsertReqVo;
import com.huake.erp.pm.vo.req.PmRequisitionUpsertReqVo;
import com.huake.erp.pm.vo.resp.PMProductionRequisitionRespVo;
import com.huake.erp.pm.vo.resp.PmProductionRequisitionMaterialRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.enums.BizOrderSourceMappingEnum;
import com.huake.erp.wms.api.dto.AllocatedInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.AllocatedInventoryRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.PickAndOutboundConfirmRespDto;
import com.huake.erp.wms.service.WmsTakeStockBillService;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 生产领料单基础信息表 服务实现类
 *
 * @author heyangyang
 * @since 2025-07-21
 */
@Service
public class PmProductionRequisitionProcessService extends ServiceImpl<PmProductionRequisitionMapper, PmProductionRequisition> {

    @Resource
    private PmProductionRequisitionService productionRequisitionService;
    @Resource
    private PmProductionRequisitionMaterialService pmProductionRequisitionMaterialService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private BizProductionMaterialService bizProductionMaterialService;
    @Resource
    private ProductionRequisitionWmsService productionRequisitionWmsService;
    @Resource
    private SagaCoordinatorService sagaService;
    @Resource
    private BizProductionOrderBaseMapper productionOrderBaseMapper;
    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private WmsTakeStockBillService takeStockBillService;

    /**
     * 取消提交生产领料单
     *
     * @param requisitionId 生产领料单id
     * @return 取消提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmProductionRequisition.class, ids = "#requisitionId", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmProductionRequisition.class, ids = "#requisitionId")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PRODUCTION_MATERIAL, operateType = BizOrderOperateTypeEnum.REVOKE, ids = "#requisitionId")
    public BaseResult<Object> cancelSubmit(Long requisitionId) {
        return cancelSubmitIgorePermission(requisitionId);
    }

    /**
     * 取消提交忽略权限。
     *
     * <p>有审批流单据要求处于审批中；无审批流单据（flow_state=EMPTY）没有流程实例，
     * 仅要求单据仍在执行中且无活动 Saga（WMS 结果未知时禁止撤回）。</p>
     *
     * @param requisitionId 生产领料单id
     * @return 取消提交结果
     */
    public BaseResult<Object> cancelSubmitIgorePermission(Long requisitionId) {
        // 1. 校验单据存在与可撤回状态：无审批流单据放行 EMPTY+执行中，有审批流单据仅放行审批中
        PmProductionRequisition requisition = getById(requisitionId);
        if (Objects.isNull(requisition)) {
            return BaseResult.ofFail(PmErrorCode.PM_REQUISITION_NOT_EXIST);
        }

        // 2. 无审批流单据提交后 flow_state 为 EMPTY 且没有流程实例可取消：
        // 仅执行中（Saga 已终态失败或未登记）允许撤回，已完成的历史单据不放行
        boolean noApproveFlowBill = Objects.equals(requisition.getFlowState(), PcsFlowStateEnum.EMPTY.getCode());
        if (!noApproveFlowBill) {
            if (!Objects.equals(requisition.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
                return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
            }
        } else if (!Objects.equals(requisition.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
        }
        // 3. WMS 结果未知或 Saga 未终态时禁止撤回，避免重复登记出库
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue(), requisitionId)) {
            return BaseResult.ofFail(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }

        // 4. 有审批流单据取消流程实例后重置单据状态
        if (!noApproveFlowBill) {
            BaseResult<Object> cancel = processOperation.cancel(requisitionId);
            if (!cancel.isSuccess()) {
                return cancel;
            }
        }

        LambdaUpdateWrapper<PmProductionRequisition> updateWrapper = new LambdaUpdateWrapper<PmProductionRequisition>()
                .set(PmProductionRequisition::getFlowState, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(PmProductionRequisition::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(PmProductionRequisition::getUpdateBy, SecurityUtil.getUser().getOriginalUser().getUserId())
                .set(PmProductionRequisition::getUpdateTime, new Date())
                .eq(PmProductionRequisition::getRequisitionId, requisitionId);
        update(updateWrapper);

        return BaseResult.ofSuccess();
    }

    /**
     * 提交生产领料单信息
     *
     * @param reqVo 修改参数
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> submit(PmRequisitionUpsertReqVo reqVo) {
        PmProductionRequisitionUpsertReqVo requisition = reqVo.getRequisition();
        BaseResult<Integer> result = checkSubmitParam(reqVo);
        if (Objects.nonNull(result)) {
            return result;
        }
        // 提交前按生产订单分配事实反查仓库，校验是否处于盘点期间（全盘与按商品盘点同口径整仓锁定），
        // 命中直接拦截，避免审批通过后领料出库 Saga 在 WMS 侧被 51014 拒绝滞留执行中
        checkRequisitionStocktakeGuard(requisition);

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 修改当前单据状态
        LambdaUpdateWrapper<PmProductionRequisition> updateWrapper = new LambdaUpdateWrapper<PmProductionRequisition>()
                .set(PmProductionRequisition::getFlowState, PcsFlowStateEnum.PENDING.getCode())
                .set(PmProductionRequisition::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .set(PmProductionRequisition::getUpdateBy, user.getUserId())
                .set(PmProductionRequisition::getUpdateTime, new Date())
                .eq(PmProductionRequisition::getRequisitionId, requisition.getRequisitionId());
        update(updateWrapper);

        // 提交审核
        processOperation
                // 创建流程参数 流程ID, 单据ID, 单据编码, 单据类型, 单据数据
                .createProcess(getPcsSubmitParam(requisition))
                // 内置触发器 - 通过, 多个触发器add多次
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::reject)
                .setStateColumn(PmProductionRequisition::getFlowState)
                // 启动流程
                .start();
        return BaseResult.ofSuccess();
    }

    /**
     * 按生产订单分配事实反查仓库并校验是否处于盘点期间。
     *
     * <p>生产任务单提交时已按动作 24 建立占用与分配，领料出库按生产订单身份查找分配；
     * 与出库查找同锚（占用单据=生产任务单）查询后取仓库集合。 </p>
     *
     * @param requisition 生产领料单
     */
    private void checkRequisitionStocktakeGuard(PmProductionRequisitionUpsertReqVo requisition) {
        BizProductionOrderBase productionOrder = productionOrderBaseMapper.selectById(requisition.getSourceOrderId());
        if (productionOrder == null) {
            return;
        }
        BusinessBillInfoDto sourceBill = new BusinessBillInfoDto();
        sourceBill.setBusinessBillType(BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue());
        sourceBill.setBusinessBillId(productionOrder.getId());
        sourceBill.setBusinessBillCode(productionOrder.getOrderCode());
        sourceBill.setBusinessBillCreatorId(productionOrder.getPreparedBy());
        AllocatedInventoryBatchQueryReqDto query = new AllocatedInventoryBatchQueryReqDto();
        query.setOrgId(productionOrder.getOrgId());
        query.setSourceBill(sourceBill);
        takeStockBillService.checkWarehousesForOutbound(
                wmsInvRemoteQueryService.allocatedInventoryBatchQuery(query).stream()
                        .map(AllocatedInventoryRespDto::getWarehouseId).filter(Objects::nonNull)
                        .collect(Collectors.toSet()));
    }

    /**
     * 审核通过
     *
     * @param requisitionId 生产领料单id
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmProductionRequisition.class, ids = "#requisitionId", statusColumn = "bill_status")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PRODUCTION_MATERIAL, operateType = BizOrderOperateTypeEnum.APPROVAL_AGREE, ids = "#requisitionId")
    public PcsBizEventResult approved(Long requisitionId) {
        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue(), requisitionId)) {
            return PcsBizEventResult.success();
        }
        PMProductionRequisitionRespVo requisition = baseMapper.getDetailByRequisitionId(requisitionId, user.getOrgId());
        if (Objects.isNull(requisition)) {
            return PcsBizEventResult.fail(PmErrorCode.PM_REQUISITION_NOT_EXIST);
        }

        List<PmProductionRequisitionMaterialRespVo> materialList = pmProductionRequisitionMaterialService.listMaterialByRequisition(requisition);
        materialList = materialList.stream().filter(material -> material.getMaterialQuantity().compareTo(BigDecimal.ZERO) > 0)
                .collect(Collectors.toList());

        requisition.setUpdateBy(user.getUserId());
        productionRequisitionWmsService.registerPickAndOutbound(requisition, materialList);
        return PcsBizEventResult.success();
    }

    /**
     * 新四步链路完成处理：动作 21 已成功，只按登记快照做状态 CAS 和生产任务数量回写。
     *
     * @param context 审批登记时固化的完成上下文
     */
    public void finishApproved(ProductionRequisitionDispatchContext context) {
        updateApprovedStatus(context);
        updateProductionMaterial(context);
    }

    /**
     * 存量两步链路完成处理：WMS 成功后在完成事务内结转成本、直调动作 21 并回写状态。
     *
     * @param context     审批登记时固化的完成上下文
     * @param operationId WMS 操作号
     * @param response    WMS 拣货出库响应
     */
    public void completeApproved(ProductionRequisitionDispatchContext context,
                                 String operationId, PickAndOutboundConfirmRespDto response) {
        productionRequisitionWmsService.completePickAndOutbound(context, operationId, response);
        updateApprovedStatus(context);
        updateProductionMaterial(context);
    }

    /**
     * 按登记时状态快照 CAS 更新领料单为已审核完成，重复恢复不会二次推进。
     *
     * <p>CAS 只比对单据状态与领料状态快照：审批触发器执行后流程引擎会把 flow_state 推进为
     * 已通过/无流程（AGREED/EMPTY），与登记快照的“审批中”必然不一致，不能作为 CAS 条件。</p>
     */
    private void updateApprovedStatus(ProductionRequisitionDispatchContext context) {
        Integer targetFlowState = context.getTargetFlowState();
        if (targetFlowState == null) {
            PmProductionRequisition current = getById(context.getRequisitionId());
            targetFlowState = BizCommonCheckUtils.stableApprovalStatus(current == null ? null : current.getInstanceId());
        }
        LambdaUpdateWrapper<PmProductionRequisition> updateWrapper = new LambdaUpdateWrapper<PmProductionRequisition>()
                .set(PmProductionRequisition::getFlowState, targetFlowState)
                .set(PmProductionRequisition::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue())
                .set(PmProductionRequisition::getRequisitionStatus, BizOrderComplateStatusEnum.COMPLETED.getValue())
                .set(PmProductionRequisition::getUpdateBy, context.getOperatorId())
                .set(PmProductionRequisition::getUpdateTime, new Date())
                .eq(PmProductionRequisition::getRequisitionId, context.getRequisitionId())
                .eq(PmProductionRequisition::getBillStatus, context.getBillStatus())
                .eq(PmProductionRequisition::getRequisitionStatus, context.getRequisitionStatus());
        if (!update(updateWrapper)) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
    }

    /**
     * 拒绝
     *
     * @param requisitionId 生产领料单id
     */
    @Transactional(rollbackFor = Exception.class)
    @CancelOrderOperateCheck(objClass = PmProductionRequisition.class, ids = "#requisitionId", statusColumn = "bill_status")
    @BizOrderStatusChange(orderSourceEnum = BizOrderSourceMappingEnum.PRODUCTION_MATERIAL, operateType = BizOrderOperateTypeEnum.APPROVAL_REJECT, ids = "#requisitionId")
    public PcsBizEventResult reject(Long requisitionId) {
        PmProductionRequisition requisition = getById(requisitionId);
        if (Objects.isNull(requisition)) {
            return PcsBizEventResult.fail(PmErrorCode.PM_REQUISITION_NOT_EXIST);
        }
        if (sagaService.existsActiveSaga(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue(), requisitionId)) {
            return PcsBizEventResult.fail(WmsErrorCode.WMS_SAGA_ACTIVE_CONFLICT);
        }

        // 修改单据状态以及审核状态
        LambdaUpdateWrapper<PmProductionRequisition> updateWrapper = new LambdaUpdateWrapper<PmProductionRequisition>()
                .set(PmProductionRequisition::getFlowState, PcsFlowStateEnum.REJECTED.getCode())
                .set(PmProductionRequisition::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .set(PmProductionRequisition::getUpdateTime, new Date())
                .set(PmProductionRequisition::getUpdateBy, SecurityUtil.getUser().getOriginalUser().getUserId())
                .eq(PmProductionRequisition::getRequisitionId, requisitionId);
        update(updateWrapper);

        return PcsBizEventResult.success();
    }

    /**
     * 创建流程参数
     *
     * @param requisition 生产领料单
     * @return 创建结果
     */
    private PcsSubmitParam getPcsSubmitParam(PmProductionRequisitionUpsertReqVo requisition) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(requisition.getInstanceId());
        p.setFormId(requisition.getRequisitionId());
        p.setFormCode(requisition.getBillCode());
        p.setPreparedBy(requisition.getPreparedBy());
        p.setPreparedName(requisition.getPreparedName());
        p.setBillDate(requisition.getBillDate());
        p.setBillType(BizSourceBillTypeEnum.PRODUCTION_MATERIAL.getValue());
        p.setBizFormData(requisition);
        return p;
    }

    /**
     * 校验提交数据
     *
     * @param reqVo 领料单
     * @return 校验结果
     */
    private BaseResult<Integer> checkSubmitParam(PmRequisitionUpsertReqVo reqVo) {
        // 领料数量必须存在值
        if (reqVo.getMaterialList().stream().allMatch(material -> material.getMaterialQuantity().compareTo(BigDecimal.ZERO) == 0)) {
            return BaseResult.ofFail(PmErrorCode.PM_REQUISITION_MATERIAL_QUANTITY_NOT_EXIST);
        }
        // 领料数量必须小于等于剩余领料数量
        if (reqVo.getMaterialList().stream().anyMatch(material -> material.getMaterialQuantity().compareTo(material.getResidueMaterialQuantity()) > 0)) {
            return BaseResult.ofFail(PmErrorCode.PM_REQUISITION_MATERIAL_QUANTITY_ERROR);
        }

        // 校验新增、修改是否有误
        PmProductionRequisitionUpsertReqVo requisition = reqVo.getRequisition();
        if (BizCommonCheckUtils.isNewOrder(requisition.getRequisitionId())) {
            BaseResult<Integer> insertResult = productionRequisitionService.insert(reqVo);
            if (!insertResult.isSuccess()) {
                return insertResult;
            }
        } else {
            BaseResult<Integer> editResult = productionRequisitionService.edit(reqVo);
            if (!editResult.isSuccess()) {
                return editResult;
            }
        }
        return null;
    }

    private void updateProductionMaterial(ProductionRequisitionDispatchContext context) {
        Map<Long, BigDecimal> materialMap = context.getMaterials().stream()
                .filter(material -> material.getMaterialQuantity() != null
                        && material.getMaterialQuantity().compareTo(BigDecimal.ZERO) > 0)
                .collect(Collectors.toMap(ProductionRequisitionMaterialDispatchContext::getProductionMaterialId,
                        ProductionRequisitionMaterialDispatchContext::getMaterialQuantity));

        // 组装生产领料单的数据
        OrderQuantityTransmissionVo transmission = new OrderQuantityTransmissionVo();
        transmission.setId(context.getSourceOrderId());

        List<OrderQuantityTransmissionVo.PdNum> pdNums = Lists.newArrayList();
        for (Map.Entry<Long, BigDecimal> entry : materialMap.entrySet()) {
            OrderQuantityTransmissionVo.PdNum pdNum = new OrderQuantityTransmissionVo.PdNum();
            pdNum.setSkuPdId(entry.getKey());
            pdNum.setNormalQuantity(entry.getValue());
            pdNums.add(pdNum);
        }
        transmission.setPdNums(pdNums);
        bizProductionMaterialService.updateMaterialReceiveMaterialQuantity(transmission);
    }

}
