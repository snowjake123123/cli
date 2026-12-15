package com.huake.erp.pm.service.wms;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.pm.dao.PmOutsourcingPackingBaseMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingPackingBase;
import com.huake.erp.pm.service.PmOutsourcingOrderService;
import com.huake.erp.saga.SagaStepCommand;
import com.huake.erp.saga.SagaStepHandler;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.enums.SagaCompensationPolicyEnum;
import com.huake.erp.saga.enums.SagaFactLevelEnum;
import com.huake.erp.saga.enums.SagaStepTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 逆向 Saga 收尾再检查处理器（TX-173 时序洞）。
 *
 * <p>已出库链路作废时，撤拣/取消分配/释放占用的离散登记在作废事务内按 WMS 当前
 * 预约关系取数，量已被出库消耗恒为零而静默跳过；量要等冲销出库/撤拣提交后派发
 * 落地才恢复。本处理器作为冲销类 Saga 的收尾本地步骤，在前置冲销完成后重跑对应
 * 层级的登记方法完成级联收敛：分配释放已有活动 Saga 时收尾退避重试，待其终态再按
 * 恢复量补登记；量为零才允许跳过。仅当源单据已作废/关闭才补登记释放，单据仍存活
 * 说明逆向只到本层为止，不得释放其占用。</p>
 *
 * @author 杨海生
 * @since 2026-10-14
 */
@Slf4j
@Service
public class ReverseFollowUpSagaHandler implements SagaStepHandler {

    /**
     * 收尾再检查步骤路由键。
     */
    public static final String HANDLER_KEY = "REVERSE_FOLLOW_UP";

    @Resource
    private BizProductionOrderBaseMapper productionOrderBaseMapper;
    @Resource
    private PmOutsourcingOrderService outsourcingOrderService;
    @Resource
    private PmOutsourcingPackingBaseMapper outsourcingPackingBaseMapper;
    @Resource
    private ProductionInventoryReverseService productionInventoryReverseService;
    @Resource
    private OutsourcingInventoryReverseService outsourcingInventoryReverseService;
    @Autowired
    private ObjectProvider<MaterialOrderCancelService> materialOrderCancelService;

    @Override
    public String handlerKey() {
        return HANDLER_KEY;
    }

    /**
     * 构造收尾再检查本地步骤。
     *
     * @param stepNo 步骤号
     * @param dependsOnStepNo 前置冲销/撤拣步骤号
     * @param context 冻结的再检查目标
     * @return 收尾步骤命令
     */
    public static SagaStepCommand followUpStep(int stepNo, Integer dependsOnStepNo, ReverseFollowUpContext context) {
        SagaStepCommand step = new SagaStepCommand();
        step.setStepNo(stepNo);
        step.setStepType(SagaStepTypeEnum.LOCAL.getValue());
        step.setDependsOnStepNo(dependsOnStepNo);
        step.setFactLevel(SagaFactLevelEnum.ERP_LOCAL.getValue());
        step.setFailurePolicy(SagaCompensationPolicyEnum.RETRY_ONLY.getValue());
        step.setHandlerKey(HANDLER_KEY);
        step.setHandlerPayload(JSON.toJSONString(context));
        return step;
    }

    /**
     * 冲销/撤拣完成后的层级逆向收敛再检查。
     *
     * @param saga Saga 实例
     * @param step 当前本地步骤，含固化的再检查目标
     */
    @Override
    public void execute(SagaInstance saga, SagaStep step) {
        ReverseFollowUpContext context = JSON.parseObject(step.getHandlerPayload(), ReverseFollowUpContext.class);
        // 释放登记失败必须交由本地步骤退避重试，不能将未清理的恢复量标为收尾成功。
        if (context.getProductionOrderId() != null && !materialOrderCancelService.getObject().isActive(
                BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), context.getProductionOrderId())) {
            recheckProductionRelease(saga, context.getProductionOrderId());
        }
        if (context.getOutsourcingOrderId() != null && !materialOrderCancelService.getObject().isActive(
                BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), context.getOutsourcingOrderId())) {
            recheckOutsourcingRelease(saga, context.getOutsourcingOrderId());
        }
    }

    /**
     * 生产领料逆向收尾：生产订单终止时重跑取消分配/释放占用登记。
     */
    private void recheckProductionRelease(SagaInstance saga, Long productionOrderId) {
        BizProductionOrderBase order = productionOrderBaseMapper.selectById(productionOrderId);
        if (order == null) {
            log.warn("生产订单不存在，跳过逆向收尾再检查，sagaId={}，productionOrderId={}",
                    saga.getId(), productionOrderId);
            return;
        }
        if (!terminated(order.getOrderStatus())) {
            // 单独作废/撤回领料单时生产订单仍存活，恢复的分配属其正常占用，不得释放
            log.info("生产订单未终止，跳过逆向收尾再检查，sagaId={}，orderCode={}，orderStatus={}",
                    saga.getId(), order.getOrderCode(), order.getOrderStatus());
            return;
        }
        if (!productionInventoryReverseService.registerCancelAllocationAndRelease(order)) {
            // 活动任务的冻结报文不含本次撤拣恢复量，必须等其结束后重新取数登记。
            throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
    }

    /**
     * 委外逆向收尾：先重跑已作废拣配单的撤销拣货登记，委外订单终止时再重跑
     * 取消分配/释放占用登记，两级登记各自按量幂等收敛。
     */
    private void recheckOutsourcingRelease(SagaInstance saga, Long outsourcingOrderId) {
        PmOutsourcingOrder order = outsourcingOrderService.getById(outsourcingOrderId);
        if (order == null) {
            log.warn("委外订单不存在，跳过逆向收尾再检查，sagaId={}，outsourcingOrderId={}",
                    saga.getId(), outsourcingOrderId);
            return;
        }
        List<PmOutsourcingPackingBase> packings = outsourcingPackingBaseMapper.selectList(
                new LambdaQueryWrapper<PmOutsourcingPackingBase>()
                        .eq(PmOutsourcingPackingBase::getOutsourceOrderId, order.getOrderId())
                        .eq(PmOutsourcingPackingBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue()));
        for (PmOutsourcingPackingBase packing : packings) {
            // 与作废侧 cancelPick 同口径：仅审批通过/无审批流完成的拣配单才有拣货事实可撤
            if (!Boolean.TRUE.equals(PcsFlowStateEnum.agree(packing.getFlowStatus()))) {
                continue;
            }
            try {
                outsourcingInventoryReverseService.registerCancelPackingPick(order, packing);
            } catch (RuntimeException exception) {
                log.error("委外拣配撤销拣货收尾再登记失败，sagaId={}，packingId={}",
                        saga.getId(), packing.getOrderId(), exception);
            }
        }
        if (!terminated(order.getBillStatus())) {
            // 委外订单仍存活（如仅作废拣配/出库单）时恢复的分配属其正常占用，不得释放
            log.info("委外订单未终止，跳过释放占用收尾再检查，sagaId={}，billCode={}，billStatus={}",
                    saga.getId(), order.getBillCode(), order.getBillStatus());
            return;
        }
        if (!outsourcingInventoryReverseService.registerCancelAllocationAndRelease(order)) {
            throw new ServiceException(WmsErrorCode.WMS_SAGA_PROCESSING);
        }
    }

    /**
     * 单据状态是否已终止（作废/关闭）。
     */
    private boolean terminated(Integer status) {
        return Objects.equals(status, BizOrderStatusEnum.CANCELLED.getValue())
                || Objects.equals(status, BizOrderStatusEnum.CLOSED.getValue());
    }
}
