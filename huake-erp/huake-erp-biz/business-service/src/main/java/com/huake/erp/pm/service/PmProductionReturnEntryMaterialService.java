package com.huake.erp.pm.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.business.service.BizProductionMaterialService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.PmErrorCode;
import com.huake.erp.pm.entity.PmProductionReturnEntry;
import com.huake.erp.pm.entity.PmProductionReturnEntryProduct;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 生产、委外退料按来源物料行回写累计数量。
 *
 * @author kimi0614
 * @since 2026-08-13
 */
@Service
public class PmProductionReturnEntryMaterialService {

    @Resource
    private BizProductionMaterialService bizProductionMaterialService;
    @Resource
    private PmOutsourcingOrderMaterialService pmOutsourcingOrderMaterialService;

    /**
     * 锁定本次退料涉及的来源物料行。锁必须发生在审批前的可退量复核之前，
     * 使同一来源物料行的两个退料单串行读取 WMS 可退事实。
     */
    @Transactional(rollbackFor = Exception.class)
    public void lockSourceMaterialRows(PmProductionReturnEntry entry,
                                       List<PmProductionReturnEntryProduct> products) {
        if (entry == null || CollUtil.isEmpty(products)) {
            throw new ServiceException(PmErrorCode.RETURN_ENTRY_SOURCE_MATERIAL_LINE_REQUIRED);
        }
        if (products.stream().anyMatch(product -> product.getSourceMaterialLineId() == null)) {
            throw new ServiceException(PmErrorCode.RETURN_ENTRY_SOURCE_MATERIAL_LINE_REQUIRED);
        }
        List<Long> materialIds = products.stream()
                .map(PmProductionReturnEntryProduct::getSourceMaterialLineId)
                .distinct().toList();
        if (Objects.equals(entry.getSourceBillType(), BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue())) {
            bizProductionMaterialService.lockExactMaterialRows(entry.getSourceBillId(), materialIds);
        } else if (Objects.equals(entry.getSourceBillType(), BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue())) {
            pmOutsourcingOrderMaterialService.lockExactMaterialRows(entry.getSourceBillId(), materialIds);
        } else {
            throw new ServiceException(PmErrorCode.RETURN_ENTRY_SOURCE_TYPE_INVALID);
        }
    }

    /**
     * 按实际来源物料行调整退料累计量。负数仅用于 WMS 冲销成功后的回写。
     */
    public void adjust(PmProductionReturnEntry entry, List<PmProductionReturnEntryProduct> products,
                       BigDecimal direction) {
        if (CollUtil.isEmpty(products) || direction == null || direction.signum() == 0) {
            return;
        }
        Map<Long, BigDecimal> deltas = products.stream().collect(Collectors.toMap(
                PmProductionReturnEntryProduct::getSourceMaterialLineId,
                product -> Objects.requireNonNullElse(product.getEntryCount(), BigDecimal.ZERO).multiply(direction),
                BigDecimal::add));
        if (Objects.equals(entry.getSourceBillType(), BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue())) {
            bizProductionMaterialService.adjustRefundMaterialQuantityExact(entry.getSourceBillId(), deltas);
            return;
        }
        if (Objects.equals(entry.getSourceBillType(), BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue())) {
            pmOutsourcingOrderMaterialService.adjustRefundMaterialQuantityExact(entry.getSourceBillId(), deltas);
            return;
        }
        throw new ServiceException(PmErrorCode.RETURN_ENTRY_SOURCE_TYPE_INVALID);
    }
}
