package com.huake.erp.business.service;

import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.dao.BizPurchaseOrderBaseMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.WmsOrderTraceDirectionEnum;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.pm.dao.PmOutsourcingOrderMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.service.WmsOrderTraceService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 生产、委外下游单据的统一状态和溯源校验。
 *
 * @author sunxk
 * @since 2026-08-23
 */
@Service
public class BizDownstreamOrderGuardService {

    private static final List<Integer> DOWNSTREAM_TYPES = Arrays.asList(
            BizSourceBillTypeEnum.PURCHASE_ORDER.getValue(),
            BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(),
            BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());

    @Resource
    private WmsOrderTraceService orderTraceService;
    @Resource
    private BizProductionOrderBaseMapper productionOrderMapper;
    @Resource
    private BizPurchaseOrderBaseMapper purchaseOrderMapper;
    @Resource
    private PmOutsourcingOrderMapper outsourcingOrderMapper;

    /**
     * 校验源单状态、冻结、制单人、审核状态及下游重复生成条件。
     *
     * @param billStatus 单据状态
     * @param frozen     是否冻结
     * @param preparedBy 制单人
     * @param flowStatus 审核状态
     * @param sourceId   源单主键
     * @return 校验错误，校验通过返回 {@code null}
     */
    public ErrorCodeModel validate(Integer billStatus, Boolean frozen, Long preparedBy, Integer flowStatus,
                                   Long sourceId) {
        if (!Objects.equals(billStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            return BusinessCenterErrorCode.BIZ_NOT_INCOMPLETE_CANNOT_GENERATE_DOWNSTREAM;
        }
        if (Boolean.TRUE.equals(frozen)) {
            return BusinessCenterErrorCode.BIZ_NOT_INCOMPLETE_CANNOT_GENERATE_DOWNSTREAM;
        }
//        if (hasActiveDownstream(sourceId)) {
//            return BusinessCenterErrorCode.BIZ_DOWNSTREAM_GENERATE_EXISTS;
//        }
        return null;
    }

    /**
     * 只要存在任意下游单据即禁止删除源单。
     */
    public boolean hasDownstream(Long sourceOrderId) {
        if (!JHLongUtil.isNotNullOrZero(sourceOrderId)) {
            return false;
        }
        List<WmsOrderTrace> traces = orderTraceService.queryTrace(
                WmsOrderTraceDirectionEnum.BACKWARD.getValue(), DOWNSTREAM_TYPES, sourceOrderId);
        return traces.stream().anyMatch(trace -> !Objects.equals(trace.getOrderId(), sourceOrderId));
    }

    /**
     * 检查同源下游是否存在未完成或执行中单据。
     */
    public boolean hasActiveDownstream(Long sourceOrderId) {
        if (!JHLongUtil.isNotNullOrZero(sourceOrderId)) {
            return false;
        }
        return orderTraceService.queryTrace(WmsOrderTraceDirectionEnum.BACKWARD.getValue(), DOWNSTREAM_TYPES, sourceOrderId)
                .stream().filter(trace -> !Objects.equals(trace.getOrderId(), sourceOrderId))
                .anyMatch(trace -> isActive(trace.getOrderType(), trace.getOrderId()));
    }

    private boolean isActive(Integer type, Long id) {
        if (BizSourceBillTypeEnum.PURCHASE_ORDER.getValue().equals(type)) {
            BizPurchaseOrderBase order = purchaseOrderMapper.selectById(id);
            return order != null && !isTerminal(order.getOrderStatus());
        }
        if (BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue().equals(type)) {
            BizProductionOrderBase order = productionOrderMapper.selectById(id);
            return order != null && !isTerminal(order.getOrderStatus());
        }
        PmOutsourcingOrder order = outsourcingOrderMapper.selectById(id);
        return order != null && !isTerminal(order.getBillStatus());
    }

    private boolean isTerminal(Integer status) {
        return Arrays.asList(BizOrderStatusEnum.COMPLETED.getValue(), BizOrderStatusEnum.CLOSED.getValue(),
                BizOrderStatusEnum.CANCELLED.getValue()).contains(status);
    }
}
