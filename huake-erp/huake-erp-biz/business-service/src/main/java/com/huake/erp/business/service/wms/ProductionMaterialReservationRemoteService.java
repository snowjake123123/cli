package com.huake.erp.business.service.wms;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.business.dao.BizProductionOrderBaseMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.service.BizProductionMaterialService;
import com.huake.erp.business.service.wms.common.MaterialReservationRemoteSupport;
import com.huake.erp.business.service.wms.common.MaterialReservationSagaService;
import com.huake.erp.business.service.wms.common.MaterialMovementOriginService;
import com.huake.erp.business.vo.resp.BizProductionMaterialRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 生产订单辅料的 WMS 占用、自动分配及释放。
 */
@Service
public class ProductionMaterialReservationRemoteService {

    private static final String OPERATION_PREFIX = "ERP-PROD-MAT";

    @Resource
    private BizProductionOrderBaseMapper productionOrderBaseMapper;
    @Resource
    private BizProductionMaterialService productionMaterialService;
    @Resource
    private MaterialReservationSagaService materialReservationSagaService;
    @Resource
    private MaterialMovementOriginService materialMovementOriginService;

    public void reserveAndAllocateAfterSubmission(Long orderId) {
        BizProductionOrderBase order = requireOrder(orderId);
        materialReservationSagaService.registerReserveAndAllocate(toBill(order), loadLines(orderId), OPERATION_PREFIX);
    }

    public void cancelAndRelease(Long orderId) {
        BizProductionOrderBase order = requireOrder(orderId);
        materialReservationSagaService.registerCancelAndRelease(toBill(order), loadLines(orderId), OPERATION_PREFIX);
    }

    private BizProductionOrderBase requireOrder(Long orderId) {
        BizProductionOrderBase order = productionOrderBaseMapper.selectById(orderId);
        if (order == null) {
            throw new ServiceException(WmsErrorCode.WMS_SOURCE_BILL_NOT_FOUND, orderId);
        }
        return order;
    }

    private List<MaterialReservationRemoteSupport.MaterialReservationLine> loadLines(Long orderId) {
        List<BizProductionMaterialRespVo> materials = productionMaterialService
                .getBizProductionMaterialStockPriceByOrderId(orderId);
        if (CollUtil.isEmpty(materials)) {
            return List.of();
        }
        List<MaterialReservationRemoteSupport.MaterialReservationLine> lines = new ArrayList<>();
        Set<Long> lineIds = new HashSet<>();
        for (BizProductionMaterialRespVo material : materials) {
            BigDecimal quantity = material.getMaterialQuantity();
            if (quantity == null || quantity.signum() <= 0) {
                continue;
            }
            // 关键字段缺失与物料行重复属于不同数据问题，分别抛出场景化错误码，保持原短路判定顺序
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

    private MaterialReservationRemoteSupport.MaterialReservationBill toBill(BizProductionOrderBase order) {
        // 事件时间取事务内刷新的更新时间：提交与驳回路径均写入该字段，重复回调摘要一致
        return new MaterialReservationRemoteSupport.MaterialReservationBill(order.getOrgId(),
                BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue(), order.getId(), order.getOrderCode(),
                order.getPreparedBy(), MaterialReservationRemoteSupport.eventTime(order.getUpdateTime()),
                // 仅提升流水源头，物料占用、分配仍按生产订单匹配。
                materialMovementOriginService.production(order));
    }
}
