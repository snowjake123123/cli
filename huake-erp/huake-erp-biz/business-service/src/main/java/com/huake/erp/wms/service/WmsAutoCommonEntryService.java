package com.huake.erp.wms.service;

import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.business.entity.BizArrivalWarnBase;
import com.huake.erp.business.entity.BizDomesticOrderBase;
import com.huake.erp.business.entity.BizExportOrderBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.service.BizDomesticOrderBaseService;
import com.huake.erp.business.service.BizExportOrderBaseService;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * 自动生成入库单的公共处理。
 *
 * @author kimi
 */
@Slf4j
@Service
public class WmsAutoCommonEntryService {
    @Resource
    private BizSupplyPlanService supplyPlanService;
    @Resource
    private BizDomesticOrderBaseService domesticOrderBaseService;
    @Resource
    private BizExportOrderBaseService exportOrderBaseService;

    /**
     * 根据关联单据补全入库通知单中的销售订单信息。
     *
     * @param orderType 来源单据类型
     * @param orderId 来源单据 ID
     * @param arrivalWarnBase 入库通知单
     */
    public void buildSaleOrderInfo(Integer orderType, Long orderId, BizArrivalWarnBase arrivalWarnBase) {
        log.info("buildSaleOrderInfo::orderType: {}, orderId: {}", orderType, orderId);
        if (Objects.equals(orderType, BizSourceBillTypeEnum.SUPPLY_PLAN.getValue())) {
            buildSupplyPlanOrderInfo(orderId, arrivalWarnBase);
        }
        if (Objects.equals(orderType, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            buildDomesticOrderInfo(orderId, arrivalWarnBase);
        }
        if (Objects.equals(orderType, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            buildExportOrderInfo(orderId, arrivalWarnBase);
        }
    }

    private void buildSupplyPlanOrderInfo(Long orderId, BizArrivalWarnBase arrivalWarnBase) {
        BizSupplyPlanBase supplyPlanBase = supplyPlanService.getById(orderId);
        if (Objects.nonNull(supplyPlanBase)) {
            arrivalWarnBase.setSalesOrderId(supplyPlanBase.getSourceOrderId());
            arrivalWarnBase.setSalesOrderCode(supplyPlanBase.getSourceOrderCode());
            arrivalWarnBase.setSalesOrderType(supplyPlanBase.getSourceOrderType());
            arrivalWarnBase.setSalesOrderBy(supplyPlanBase.getSourceOrderBy());
            arrivalWarnBase.setSalesOrderByName(supplyPlanBase.getSourceOrderByName());
        }
    }

    private void buildExportOrderInfo(Long orderId, BizArrivalWarnBase arrivalWarnBase) {
        BizExportOrderBase exportOrder = exportOrderBaseService.getById(orderId);
        if (ObjectUtil.isNotNull(exportOrder)) {
            arrivalWarnBase.setSalesOrderId(exportOrder.getId());
            arrivalWarnBase.setSalesOrderCode(exportOrder.getCode());
            arrivalWarnBase.setSalesOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
            arrivalWarnBase.setSalesOrderBy(exportOrder.getCreateBy());
            arrivalWarnBase.setSalesOrderByName(exportOrder.getCreateName());
        }
    }

    private void buildDomesticOrderInfo(Long orderId, BizArrivalWarnBase arrivalWarnBase) {
        BizDomesticOrderBase domesticOrder = domesticOrderBaseService.getById(orderId);
        if (ObjectUtil.isNotNull(domesticOrder)) {
            arrivalWarnBase.setSalesOrderId(domesticOrder.getOrderId());
            arrivalWarnBase.setSalesOrderCode(domesticOrder.getOrderCode());
            arrivalWarnBase.setSalesOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            arrivalWarnBase.setSalesOrderBy(domesticOrder.getCreateBy());
            arrivalWarnBase.setSalesOrderByName(domesticOrder.getPreparedName());
        }
    }
}
