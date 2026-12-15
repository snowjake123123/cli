package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.annotation.CancelOrderOperateCheck;
import com.huake.erp.common.tools.annotation.OperationPermissionCheck;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.pm.dao.PmOutsourcingOrderMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.service.wms.OutsourcingInTransitService;
import com.huake.erp.pm.service.wms.OutsourcingMaterialReservationRemoteService;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderMaterialUpsertVo;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderUpsertVo;
import com.huake.erp.pm.vo.resp.PmOutsourcingOrderBaseRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysContractService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 委外订单流程服务类
 *
 * @author heyangyang
 * @since 2025-08-06
 */

@Service
public class PmOutsourcingOrderProcessService extends ServiceImpl<PmOutsourcingOrderMapper, PmOutsourcingOrder> {

    @Resource
    private SysContractService sysContractService;
    @Resource
    private PmOutsourcingOrderService pmOutsourcingOrderService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private OutsourcingInTransitService outsourcingInTransitService;
    @Resource
    private OutsourcingMaterialReservationRemoteService outsourcingMaterialReservationRemoteService;

    /**
     * 委外订单-提交
     *
     * @param reqVo 委外订单-提交参数
     * @return 提交结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> submit(PmOutsourcingOrderUpsertVo reqVo) {
        RecordTimeUtil.task("提交委外订单");
        PmOutsourcingOrder order = reqVo.getOrder();
        RecordTimeUtil.start("基础数据调整");

        // 校验提交的数据是否合法
        ErrorCodeModel errorCodeModel = checkSubmitData(reqVo);
        if (Objects.nonNull(errorCodeModel)) {
            return BaseResult.ofFail(errorCodeModel);
        }

        // 不存在新增
        if (Objects.isNull(order.getOrderId())) {
            BaseResult<Object> insert = pmOutsourcingOrderService.insert(reqVo);
            if (!insert.isSuccess()) {
                throw new ServiceException(insert.errorCode());
            }
        } else {
            // 存在修改
            BaseResult<PmOutsourcingOrderBaseRespVo> edit = pmOutsourcingOrderService.edit(reqVo);
            if (!edit.isSuccess()) {
                throw new ServiceException(edit.errorCode());
            }
        }

        SecurityUserInfo user = SecurityUtil.getUser().getOriginalUser();
        // 修改当前单据状态
        LambdaUpdateWrapper<PmOutsourcingOrder> updateWrapper = new LambdaUpdateWrapper<PmOutsourcingOrder>()
                .set(PmOutsourcingOrder::getFlowStatus, PcsFlowStateEnum.PENDING.getCode())
                .set(PmOutsourcingOrder::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .set(PmOutsourcingOrder::getUpdateBy, user.getUserId())
                .set(PmOutsourcingOrder::getUpdateTime, new Date())
                .eq(PmOutsourcingOrder::getOrderId, order.getOrderId());
        update(updateWrapper);
        RecordTimeUtil.stop();

        RecordTimeUtil.start("WMS辅料占用并自动分配");
        outsourcingMaterialReservationRemoteService.reserveAndAllocateAfterSubmission(order);
        RecordTimeUtil.stop();

        RecordTimeUtil.start("流程提交");
        //提交审核
        processOperation.createProcess(getPcsSubmitParam(order.getInstanceId(), order.getOrderId(), order.getBillCode(), order))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approved)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejected)
                .setStateColumn(PmOutsourcingOrder::getFlowStatus)
                .start();
        RecordTimeUtil.stop();
        RecordTimeUtil.printAndClear();

        // 提交与审批均按落库状态判断合同生成，避免受流程顺序影响。
        sysContractService.tryGenerateBusinessContract(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), order.getOrderId(), true);
        return BaseResult.ofSuccess();
    }

    /**
     * 委外订单-取消提交
     *
     * @param orderId 委外订单ID
     * @return 取消结果
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingOrder.class, ids = "#orderId", statusColumn = "bill_status")
    @OperationPermissionCheck(objClass = PmOutsourcingOrder.class, ids = "#orderId")
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancel(Long orderId) {
        PmOutsourcingOrder orderBase = baseMapper.selectById(orderId);
        if (ObjectUtil.isNull(orderBase)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_SELECTED_DATA_NOT_EXIST);
        }

        //判断状态
        if (ObjectUtil.notEqual(orderBase.getFlowStatus(), PcsFlowStateEnum.PENDING.getCode())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PROCESS_CANCEL_STATUS_ERROR);
        }

        orderBase.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        orderBase.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        baseMapper.updateById(orderBase);

        outsourcingMaterialReservationRemoteService.cancelAndRelease(orderBase);
        return processOperation.cancel(orderId);
    }

    /**
     * 生产任务单审核通过操作
     *
     * @param formId 订单id
     * @return 是否成功
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingOrder.class, ids = "#formId", statusColumn = "bill_status")
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approved(Long formId) {
        PmOutsourcingOrder pmOutsourcingOrder = baseMapper.selectById(formId);
        outsourcingInTransitService.formAfterApproved(pmOutsourcingOrder);
        pmOutsourcingOrder.setFlowStatus(PcsFlowStateEnum.AGREED.getCode());
        updateById(pmOutsourcingOrder);
        // 提交与审批均按落库状态判断合同生成，避免受流程顺序影响。
        sysContractService.tryGenerateBusinessContract(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), formId, false);
        return PcsBizEventResult.success();
    }

    /**
     * 生产任务单审核驳回操作
     *
     * @param formId 订单id
     * @return 是否成功
     */
    @CancelOrderOperateCheck(objClass = PmOutsourcingOrder.class, ids = "#formId", statusColumn = "bill_status")
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult rejected(Long formId) {
        PmOutsourcingOrder pmOutsourcingOrder = baseMapper.selectById(formId);
        pmOutsourcingOrder.setFlowStatus(PcsFlowStateEnum.REJECTED.getCode());
        pmOutsourcingOrder.setBillStatus(BizOrderStatusEnum.UN_COMPLETED.getValue());
        updateById(pmOutsourcingOrder);

        outsourcingMaterialReservationRemoteService.cancelAndRelease(pmOutsourcingOrder);
        return PcsBizEventResult.success();
    }

    /**
     * 获取提交参数
     *
     * @param instanceId 流程实例id
     * @param orderId    订单id
     * @param orderCode  订单编号
     * @param order      订单对象
     * @return pcs提交参数
     */
    private PcsSubmitParam getPcsSubmitParam(Long instanceId, Long orderId, String orderCode, PmOutsourcingOrder order) {
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(instanceId);
        p.setFormId(orderId);
        p.setFormCode(orderCode);
        p.setPreparedBy(order.getPreparedBy());
        p.setPreparedName(order.getPreparedName());
        p.setBillDate(order.getBillDate());
        p.setBillType(BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
        p.setBizFormData(order);
        return p;
    }

    /**
     * 提交数据校验
     *
     * @param reqVo 请求参数
     * @return 错误码
     */
    private ErrorCodeModel checkSubmitData(PmOutsourcingOrderUpsertVo reqVo) {
        // 提交的产品数据发货数量校验
        List<PmOutsourcingOrderMaterialUpsertVo> orderProductList = reqVo.getOrderMaterialList();
        if (CollUtil.isNotEmpty(orderProductList)) {
            for (PmOutsourcingOrderMaterialUpsertVo orderProduct : orderProductList) {
                if (ObjectUtil.isNull(orderProduct.getIssueMaterialQuantity()) || orderProduct.getIssueMaterialQuantity().compareTo(BigDecimal.ZERO) <= 0) {
                    return PmErrorCode.PM_OUTSOURCING_MATERIAL_PRODUCTION_NUM_ERROR;
                }
            }
        }
        return null;
    }
}
