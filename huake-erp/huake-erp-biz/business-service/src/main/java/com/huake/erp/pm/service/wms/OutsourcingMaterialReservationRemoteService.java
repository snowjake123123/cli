package com.huake.erp.pm.service.wms;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.business.service.wms.common.MaterialReservationRemoteSupport;
import com.huake.erp.business.service.wms.common.MaterialReservationSagaService;
import com.huake.erp.business.service.wms.common.MaterialMovementOriginService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.pm.dao.PmOutsourcingOrderMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.service.PmOutsourcingOrderMaterialService;
import com.huake.erp.pm.vo.resp.PmOutsourcingOrderMaterialDetailRespVo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 委外订单辅料的 WMS 占用、自动分配及释放。
 */
@Service
public class OutsourcingMaterialReservationRemoteService {

    private static final String OPERATION_PREFIX = "ERP-OUT-MAT";

    @Resource
    private PmOutsourcingOrderMaterialService outsourcingOrderMaterialService;
    @Resource
    private PmOutsourcingOrderMapper outsourcingOrderMapper;
    @Resource
    private MaterialReservationSagaService materialReservationSagaService;
    @Resource
    private MaterialMovementOriginService materialMovementOriginService;

    public void reserveAndAllocateAfterSubmission(PmOutsourcingOrder order) {
        // 提交路径传入的是内存 VO 对象，未携带状态刷新事务写入的更新时间，须以事务内重查结果为准
        PmOutsourcingOrder current = requireOrder(order.getOrderId());
        materialReservationSagaService.registerReserveAndAllocate(toBill(current), loadLines(order.getOrderId()), OPERATION_PREFIX);
    }

    public void cancelAndRelease(PmOutsourcingOrder order) {
        PmOutsourcingOrder current = requireOrder(order.getOrderId());
        materialReservationSagaService.registerCancelAndRelease(toBill(current), loadLines(order.getOrderId()), OPERATION_PREFIX);
    }

    /**
     * 在当前业务事务内重查委外订单，确保事件时间取到状态刷新事务刚写入的更新时间。
     *
     * @param orderId 委外订单 ID
     * @return 委外订单实体
     */
    private PmOutsourcingOrder requireOrder(Long orderId) {
        PmOutsourcingOrder order = outsourcingOrderMapper.selectById(orderId);
        if (order == null) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, orderId);
        }
        return order;
    }

    private List<MaterialReservationRemoteSupport.MaterialReservationLine> loadLines(Long orderId) {
        List<PmOutsourcingOrderMaterialDetailRespVo> materials = outsourcingOrderMaterialService
                .getPmOutsourcingMaterialByOrderId(orderId);
        if (CollUtil.isEmpty(materials)) {
            return List.of();
        }
        List<MaterialReservationRemoteSupport.MaterialReservationLine> lines = new ArrayList<>();
        Set<Long> lineIds = new HashSet<>();
        for (PmOutsourcingOrderMaterialDetailRespVo material : materials) {
            BigDecimal quantity = material.getIssueMaterialQuantity();
            if (quantity == null || quantity.signum() <= 0) {
                continue;
            }
            if (material.getMaterialId() == null || material.getPdId() == null || material.getSkuPdId() == null) {
                throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_FIELD_MISSING, orderId);
            }
            if (!lineIds.add(material.getMaterialId())) {
                throw new ServiceException(WmsErrorCode.WMS_BILL_LINE_DUPLICATED, orderId, material.getMaterialId());
            }
            lines.add(new MaterialReservationRemoteSupport.MaterialReservationLine(material.getMaterialId(),
                    material.getPdId(), material.getSkuPdId(), quantity));
        }
        return lines;
    }

    private MaterialReservationRemoteSupport.MaterialReservationBill toBill(PmOutsourcingOrder order) {
        // 事件时间取事务内刷新的更新时间：提交与驳回路径均写入该字段，重复回调摘要一致
        return new MaterialReservationRemoteSupport.MaterialReservationBill(order.getOrgId(),
                BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue(), order.getOrderId(), order.getBillCode(),
                order.getPreparedBy(), MaterialReservationRemoteSupport.eventTime(order.getUpdateTime()),
                materialMovementOriginService.outsourcing(order));
    }
}
