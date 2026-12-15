package com.huake.erp.wms.service;

import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.wms.dao.WmsOutboundDeliveryBaseMapper;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.enums.WmsOutboundStatusEnum;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.internal.model.InvoiceOutboundShipmentPlan;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * 普通仓销售出库审批通过后的业务编排服务。
 *
 * <p>本服务只负责单据锁、状态重读和整单出库受理；冻结报文构造与 Saga 技术登记
 * 分别由库存支持组件和通用销售出库 Saga 服务承担。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class InvoiceOutboundApprovalService {

    @Resource
    private WmsOutboundDeliveryBaseMapper outboundDeliveryBaseMapper;

    @Resource
    private WmsOutboundDeliveryLockService outboundDeliveryLockService;

    @Resource
    private WmsInvoiceAllocationSupport allocationSupport;

    @Resource
    private InvoiceOutboundSagaService outboundSagaService;

    /**
     * 判断普通销售出库单是否已有活动出库 Saga。
     *
     * <p>门禁按出库子单粒度判断：同一根出运计划下直发或分配链路的活动 Saga
     * 不阻断本单出库受理。</p>
     *
     * @param billId 普通销售出库单 ID
     * @return 是否处于库存操作处理中
     */
    public boolean isProcessing(Long billId) {
        return outboundSagaService.isActive(billId);
    }

    /**
     * 在同单据锁内登记普通仓整单动作 9 四阶段 Saga。
     *
     * @param billId 普通销售出库单 ID
     */
    public void registerStandardOutbound(Long billId) {
        log.info("开始受理普通仓销售整单出库 Saga，billId={}", billId);
        // 1. 首次读取只用于确定稳定锁键。
        WmsOutboundDeliveryBase initial = requireOutbound(billId);
        outboundDeliveryLockService.acquire(initial.getTenantId(), initial.getOrgId(), billId);

        // 2. 锁内重读状态；终态或本单已有活动 Saga 均按幂等成功处理。
        WmsOutboundDeliveryBase current = requireOutbound(billId);
        if (isCompleted(current) || outboundSagaService.isActive(billId)) {
            log.info("普通销售出库审批回调幂等跳过，billId={}，billStatus={}，approvalStatus={}",
                    billId, current.getBillStatus(), current.getApprovalStatus());
            return;
        }
        validateStandardOutbound(current);

        // 3. 全部产品和 SKU 按销售订单固化为动作 9 请求并登记四阶段 Saga（合并单 N 条线性串联）。
        InvoiceOutboundShipmentPlan plan = allocationSupport.buildOutboundShipmentPlan(current);
        outboundSagaService.register(current.getBillId(), current.getBillCode(), WmsActionTypeEnum.OUTBOUND,
                plan.requests(), plan.context());
        log.info("普通仓销售整单出库 Saga 已受理，billId={}，requestCount={}，firstOperationId={}",
                billId, plan.requests().size(), plan.requests().get(0).getOperationId());
    }

    /**
     * 查询必须存在的出库单。
     */
    private WmsOutboundDeliveryBase requireOutbound(Long billId) {
        WmsOutboundDeliveryBase outbound = outboundDeliveryBaseMapper.queryById(billId);
        if (outbound == null) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_NOT_EXIST);
        }
        return outbound;
    }

    /**
     * 校验当前回调确属普通仓销售出库且仍允许登记。
     */
    private void validateStandardOutbound(WmsOutboundDeliveryBase outbound) {
        Integer stableApprovalStatus = stableApprovalStatus(outbound);
        if (!Objects.equals(outbound.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                || !Objects.equals(outbound.getBillStatus(), WmsOutboundStatusEnum.UN_OUTBOUND.getValue())
                || (!Objects.equals(outbound.getApprovalStatus(), PcsFlowStateEnum.PENDING.getCode())
                && !Objects.equals(outbound.getApprovalStatus(), stableApprovalStatus))) {
            throw new ServiceException(WmsErrorCode.NOT_SUBMITTED);
        }
    }

    /**
     * 判断出库单是否已完成审批和全部出库。
     */
    private boolean isCompleted(WmsOutboundDeliveryBase outbound) {
        return Objects.equals(outbound.getBillStatus(), WmsOutboundStatusEnum.ALL_OUTBOUND.getValue())
                && Objects.equals(outbound.getApprovalStatus(), stableApprovalStatus(outbound));
    }

    /**
     * 获取流程结束后业务表应保持的审批状态。
     */
    private Integer stableApprovalStatus(WmsOutboundDeliveryBase outbound) {
        return BizCommonCheckUtils.stableApprovalStatus(outbound.getInstanceId());
    }
}
